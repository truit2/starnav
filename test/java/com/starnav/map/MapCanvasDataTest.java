package com.starnav.map;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.nio.ByteBuffer;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MapCanvasDataTest {
    static int[] pixels(String kind) {
        int[] p = new int[1024];
        if (kind.equals("sparse")) p[500] = 0xff123456;
        if (kind.equals("drawn")) {
            for (int y = 4; y < 28; y++) for (int x = 3; x < 29; x++)
                p[y * 32 + x] = y < 16 ? 0xffff0033 : 0x80123456;
        }
        if (kind.equals("noisy")) { Random r = new Random(42); for (int i = 0; i < p.length; i++) p[i] = r.nextInt(); }
        return p;
    }
    static MapCanvasData data(String kind) {
        return MapCanvasData.of(Map.of(MapCanvasData.pack(-2, 3), pixels(kind)), List.of(), -19, 42, true);
    }
    @Test void roundTripsAndSizes() throws Exception {
        for (String kind : List.of("sparse", "drawn", "noisy")) {
            MapCanvasData source = data(kind);
            ByteBuf wire = Unpooled.buffer();
            try {
                MapCanvasData.STREAM_CODEC.encode(wire, source);
                int bytes = wire.readableBytes();
                assertEquals(source, MapCanvasData.STREAM_CODEC.decode(wire));
                assertEquals(0, wire.readableBytes());
                CompoundTag tag = (CompoundTag) MapCanvasData.CODEC.encodeStart(NbtOps.INSTANCE, source).getOrThrow();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                NbtIo.write(tag, new DataOutputStream(out));
                assertEquals(source, MapCanvasData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
                System.out.printf("SIZE %s network=%d nbt=%d%n", kind, bytes, out.size());
                if (kind.equals("sparse")) {
                    assertTrue(bytes < 100);
                    assertTrue(out.size() < 200);
                } else if (kind.equals("drawn")) {
                    assertTrue(bytes < 500);
                    assertTrue(out.size() < 500);
                } else {
                    assertTrue(bytes <= 4124);
                    assertTrue(out.size() <= 4189);
                }
            } finally { wire.release(); }
        }
    }

    static CompoundTag legacy(int[] pixels) {
        CompoundTag tile = new CompoundTag();
        tile.putInt("x", -2);
        tile.putInt("y", 3);
        tile.putIntArray("p", pixels);
        ListTag tiles = new ListTag();
        tiles.add(tile);
        CompoundTag root = new CompoundTag();
        root.put("tiles", tiles);
        root.put("markers", new ListTag());
        root.putInt("compass_x", -19);
        root.putInt("compass_y", 42);
        root.putBoolean("compass_docked", true);
        return root;
    }

    static CompoundTag compact(byte[] pixels) {
        CompoundTag root = legacy(new int[1024]);
        CompoundTag tile = root.getList("tiles", Tag.TAG_COMPOUND).getCompound(0);
        tile.remove("p");
        tile.putByteArray("c", pixels);
        return root;
    }

    static byte[] run(int count, int colour) {
        return ByteBuffer.allocate(7).put((byte)1).putShort((short)count).putInt(colour).array();
    }

    @Test void oldNbtLoadsAndNextSaveMigrates() throws Exception {
        CompoundTag old = legacy(pixels("drawn"));
        CompoundTag marker = new CompoundTag();
        marker.putInt("x", -7);
        marker.putInt("y", 21);
        marker.putString("type", MapMarkerType.values()[0].id());
        old.getList("markers", Tag.TAG_COMPOUND).add(marker);
        // Exercise real old-format NBT bytes, not a JSON stand-in.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(old, new DataOutputStream(bytes));
        CompoundTag loaded = NbtIo.read(new java.io.DataInputStream(
                new java.io.ByteArrayInputStream(bytes.toByteArray())));
        MapCanvasData decoded = MapCanvasData.CODEC.parse(NbtOps.INSTANCE, loaded).getOrThrow();
        assertArrayEquals(pixels("drawn"), decoded.copyTiles().get(MapCanvasData.pack(-2, 3)));
        assertEquals(List.of(new MapMarker(-7, 21, MapMarkerType.values()[0])), decoded.copyMarkers());
        assertEquals(-19, decoded.compassX());
        assertEquals(42, decoded.compassY());
        assertTrue(decoded.compassDocked());
        CompoundTag saved = (CompoundTag) MapCanvasData.CODEC.encodeStart(NbtOps.INSTANCE, decoded).getOrThrow();
        CompoundTag tile = saved.getList("tiles", Tag.TAG_COMPOUND).getCompound(0);
        assertFalse(tile.contains("p"));
        assertTrue(tile.contains("c", Tag.TAG_BYTE_ARRAY));
        assertEquals(decoded, MapCanvasData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
        ByteBuf wire = Unpooled.buffer();
        try {
            MapCanvasData.STREAM_CODEC.encode(wire, decoded);
            assertEquals(decoded, MapCanvasData.STREAM_CODEC.decode(wire));
        } finally { wire.release(); }

        CompoundTag minimal = new CompoundTag();
        minimal.put("tiles", new ListTag());
        assertEquals(MapCanvasData.EMPTY, MapCanvasData.CODEC.parse(NbtOps.INSTANCE, minimal).getOrThrow());
        // Historical short legacy arrays were zero-padded.
        MapCanvasData shortTile = MapCanvasData.CODEC.parse(NbtOps.INSTANCE, legacy(new int[]{-1})).getOrThrow();
        assertEquals(-1, shortTile.getPixel(-64, 96));
        assertEquals(0, shortTile.getPixel(-63, 96));
    }

    @Test void rejectsMalformedPixelsInBothFormats() {
        byte[][] bad = {
            {}, {(byte)2}, {0}, {1}, {1, 0}, run(0, -1), run(1025, -1), run(1023, -1),
            ByteBuffer.allocate(13).put(run(1024, -1)).putShort((short)1).putInt(0).array(),
            new byte[4098]
        };
        for (byte[] bytes : bad) {
            assertTrue(MapCanvasData.CODEC.parse(NbtOps.INSTANCE, compact(bytes)).error().isPresent());
            ByteBuf wire = Unpooled.buffer();
            try {
                wire.writeInt(1).writeInt(0).writeInt(0).writeShort(bytes.length).writeBytes(bytes);
                assertThrows(RuntimeException.class, () -> MapCanvasData.STREAM_CODEC.decode(wire));
            } finally { wire.release(); }
        }
        assertTrue(MapCanvasData.CODEC.parse(NbtOps.INSTANCE, legacy(new int[1025])).error().isPresent());
        ByteBuf truncated = Unpooled.buffer();
        try {
            truncated.writeInt(1).writeInt(0).writeInt(0).writeShort(4097).writeByte(0);
            assertThrows(IllegalArgumentException.class, () -> MapCanvasData.STREAM_CODEC.decode(truncated));
        } finally { truncated.release(); }
    }

    @Test void rejectsOversizedCounts() {
        for (int count : new int[]{-1, 4097, Integer.MAX_VALUE}) {
            ByteBuf wire = Unpooled.buffer();
            try {
                wire.writeInt(count);
                assertThrows(IllegalArgumentException.class, () -> MapCanvasData.STREAM_CODEC.decode(wire));
            } finally { wire.release(); }
        }
        for (int count : new int[]{-1, 513, Integer.MAX_VALUE}) {
            ByteBuf wire = Unpooled.buffer();
            try {
                wire.writeInt(0).writeInt(count);
                assertThrows(IllegalArgumentException.class, () -> MapCanvasData.STREAM_CODEC.decode(wire));
            } finally { wire.release(); }
        }
        CompoundTag root = compact(run(1024, -1));
        ListTag tiles = root.getList("tiles", Tag.TAG_COMPOUND);
        CompoundTag tile = tiles.getCompound(0);
        for (int i = 1; i <= 4096; i++) tiles.add(tile.copy());
        assertTrue(MapCanvasData.CODEC.parse(NbtOps.INSTANCE, root).error().isPresent());
        root = legacy(pixels("sparse"));
        ListTag markers = root.getList("markers", Tag.TAG_COMPOUND);
        CompoundTag marker = new CompoundTag();
        marker.putInt("x", 0);
        marker.putInt("y", 0);
        marker.putString("type", MapMarkerType.values()[0].id());
        for (int i = 0; i < 513; i++) markers.add(marker.copy());
        assertTrue(MapCanvasData.CODEC.parse(NbtOps.INSTANCE, root).error().isPresent());
    }

    @Test void losslessArgbAndBoundedWorstCase() {
        Random random = new Random(90210);
        for (int sample = 0; sample < 40; sample++) {
            int[] pixels = new int[1024];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = sample < 20 ? random.nextInt() : (i % 2 == 0 ? 0x00123456 : 0x80abcdef);
            }
            MapCanvasData source = MapCanvasData.of(Map.of(MapCanvasData.pack(0, 0), pixels));
            ByteBuf wire = Unpooled.buffer();
            try {
                MapCanvasData.STREAM_CODEC.encode(wire, source);
                assertTrue(wire.readableBytes() <= 4124);
                assertEquals(source, MapCanvasData.STREAM_CODEC.decode(wire));
            } finally { wire.release(); }
            CompoundTag saved = (CompoundTag) MapCanvasData.CODEC.encodeStart(NbtOps.INSTANCE, source).getOrThrow();
            assertTrue(saved.getList("tiles", Tag.TAG_COMPOUND).getCompound(0).getByteArray("c").length <= 4097);
            assertEquals(source, MapCanvasData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
        }
    }

    @Test void acceptsExactTileAndMarkerLimits() {
        int[] pixels = new int[1024];
        java.util.Arrays.fill(pixels, 0x12345678);
        Map<Long, int[]> tiles = new java.util.HashMap<>();
        for (int i = 0; i < MapCanvasData.MAX_TILES; i++) tiles.put(MapCanvasData.pack(i, -i), pixels);
        List<MapMarker> markers = java.util.Collections.nCopies(MapCanvasData.MAX_MARKERS,
                new MapMarker(-5, 4, MapMarkerType.values()[0]));
        MapCanvasData source = MapCanvasData.of(tiles, markers, Integer.MIN_VALUE, Integer.MIN_VALUE, true);
        assertEquals(4096, source.tileCount());
        assertEquals(512, source.markerCount());
        ByteBuf wire = Unpooled.buffer();
        try {
            MapCanvasData.STREAM_CODEC.encode(wire, source);
            assertEquals(source, MapCanvasData.STREAM_CODEC.decode(wire));
        } finally { wire.release(); }
        CompoundTag saved = (CompoundTag) MapCanvasData.CODEC.encodeStart(NbtOps.INSTANCE, source).getOrThrow();
        assertEquals(source, MapCanvasData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
    }
}
