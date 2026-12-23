/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.datafixers.kinds.App
 *  com.mojang.datafixers.kinds.Applicative
 *  com.mojang.serialization.Codec
 *  com.mojang.serialization.codecs.RecordCodecBuilder
 *  io.netty.buffer.ByteBuf
 *  net.minecraft.network.codec.StreamCodec
 */
package com.starnav.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.datafixers.util.Pair;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starnav.map.MapMarker;
import io.netty.buffer.ByteBuf;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.network.codec.StreamCodec;

public final class MapCanvasData {
    public static final int TILE = 32;
    public static final int TILE_PIXELS = 1024;
    private static final int MAX_PIXEL_BYTES = 1 + TILE_PIXELS * Integer.BYTES;
    public static final int MAX_TILES = 4096;
    public static final int MAX_MARKERS = 512;
    public static final int NO_COMPASS_POSITION = Integer.MIN_VALUE;
    public static final MapCanvasData EMPTY = new MapCanvasData(Map.of(), List.of(), Integer.MIN_VALUE, Integer.MIN_VALUE, false);
    public static final Codec<MapCanvasData> CODEC = Storage.CODEC.xmap(storage -> MapCanvasData.fromTiles(storage.tiles(), storage.markers(), storage.compassX(), storage.compassY(), storage.compassDocked()), data -> new Storage(data.toTiles(), data.markers, data.compassX, data.compassY, data.compassDocked));
    public static final StreamCodec<ByteBuf, MapCanvasData> STREAM_CODEC = StreamCodec.of((buffer, data) -> {
        buffer.writeInt(data.tiles.size());
        for (Map.Entry<Long, int[]> entry : data.tiles.entrySet()) {
            buffer.writeInt(MapCanvasData.unpackX(entry.getKey()));
            buffer.writeInt(MapCanvasData.unpackY(entry.getKey()));
            byte[] encoded = encodePixels(entry.getValue()).array();
            buffer.writeShort(encoded.length);
            buffer.writeBytes(encoded);
        }
        buffer.writeInt(data.markers.size());
        for (MapMarker marker : data.markers) {
            MapMarker.STREAM_CODEC.encode(buffer, marker);
        }
        buffer.writeInt(data.compassX);
        buffer.writeInt(data.compassY);
        buffer.writeBoolean(data.compassDocked);
    }, buffer -> {
        int tileCount = buffer.readInt();
        if (tileCount < 0 || tileCount > 4096) {
            throw new IllegalArgumentException("Bad tile count: " + tileCount);
        }
        HashMap<Long, int[]> tiles = new HashMap<Long, int[]>();
        for (int i = 0; i < tileCount; ++i) {
            int tx = buffer.readInt();
            int ty = buffer.readInt();
            int length = buffer.readUnsignedShort();
            if (length < 1 || length > MAX_PIXEL_BYTES || length > buffer.readableBytes()) {
                throw new IllegalArgumentException("Bad tile byte count: " + length);
            }
            // The bound is checked before allocating or reading the encoded tile.
            byte[] encoded = new byte[length];
            buffer.readBytes(encoded);
            int[] pixels = decodePixels(ByteBuffer.wrap(encoded));
            tiles.put(MapCanvasData.pack(tx, ty), pixels);
        }
        int markerCount = buffer.readInt();
        if (markerCount < 0 || markerCount > 512) {
            throw new IllegalArgumentException("Bad marker count: " + markerCount);
        }
        ArrayList<MapMarker> markers = new ArrayList<MapMarker>(markerCount);
        for (int i = 0; i < markerCount; ++i) {
            markers.add((MapMarker)MapMarker.STREAM_CODEC.decode(buffer));
        }
        int compassX = buffer.readInt();
        int compassY = buffer.readInt();
        boolean compassDocked = buffer.readBoolean();
        return new MapCanvasData(tiles, markers, compassX, compassY, compassDocked);
    });
    private final Map<Long, int[]> tiles;
    private final List<MapMarker> markers;
    private final int compassX;
    private final int compassY;
    private final boolean compassDocked;

    private MapCanvasData(Map<Long, int[]> tiles, List<MapMarker> markers, int compassX, int compassY, boolean compassDocked) {
        this.tiles = tiles;
        this.markers = markers;
        this.compassX = compassX;
        this.compassY = compassY;
        this.compassDocked = compassDocked;
    }

    public static long pack(int tx, int ty) {
        return (long)tx << 32 | (long)ty & 0xFFFFFFFFL;
    }

    public static int unpackX(long key) {
        return (int)(key >> 32);
    }

    public static int unpackY(long key) {
        return (int)key;
    }

    public static MapCanvasData of(Map<Long, int[]> source, List<MapMarker> markerSource, int compassX, int compassY, boolean compassDocked) {
        ArrayList<MapMarker> cleanMarkers;
        HashMap<Long, int[]> cleanTiles = new HashMap<Long, int[]>();
        for (Map.Entry<Long, int[]> entry : source.entrySet()) {
            int[] pixels = entry.getValue();
            if (pixels == null) continue;
            if (pixels.length != 1024) {
                pixels = Arrays.copyOf(pixels, 1024);
            }
            boolean empty = true;
            for (int pixel : pixels) {
                if (pixel == 0) continue;
                empty = false;
                break;
            }
            if (empty || cleanTiles.size() >= 4096) continue;
            cleanTiles.put(entry.getKey(), (int[])pixels.clone());
        }
        ArrayList<MapMarker> arrayList = cleanMarkers = markerSource.size() > 512 ? new ArrayList<MapMarker>(markerSource.subList(0, 512)) : new ArrayList<MapMarker>(markerSource);
        if (cleanTiles.isEmpty() && cleanMarkers.isEmpty() && compassX == Integer.MIN_VALUE && compassY == Integer.MIN_VALUE && !compassDocked) {
            return EMPTY;
        }
        return new MapCanvasData(cleanTiles, cleanMarkers, compassX, compassY, compassDocked);
    }

    public static MapCanvasData of(Map<Long, int[]> source, List<MapMarker> markerSource, int compassX, int compassY) {
        return MapCanvasData.of(source, markerSource, compassX, compassY, false);
    }

    public static MapCanvasData of(Map<Long, int[]> source, List<MapMarker> markerSource) {
        return MapCanvasData.of(source, markerSource, Integer.MIN_VALUE, Integer.MIN_VALUE, false);
    }

    public static MapCanvasData of(Map<Long, int[]> source) {
        return MapCanvasData.of(source, List.of());
    }

    private static MapCanvasData fromTiles(List<Tile> source, List<MapMarker> markerSource, int compassX, int compassY, boolean compassDocked) {
        HashMap<Long, int[]> tiles = new HashMap<Long, int[]>();
        for (Tile tile : source) {
            if (tiles.size() >= 4096) break;
            int[] pixels = tile.pixels().length == 1024 ? tile.pixels() : Arrays.copyOf(tile.pixels(), 1024);
            tiles.put(MapCanvasData.pack(tile.x(), tile.y()), pixels);
        }
        ArrayList<MapMarker> markers = markerSource.size() > 512 ? new ArrayList<MapMarker>(markerSource.subList(0, 512)) : new ArrayList<MapMarker>(markerSource);
        return new MapCanvasData(tiles, markers, compassX, compassY, compassDocked);
    }

    private List<Tile> toTiles() {
        ArrayList<Tile> result = new ArrayList<Tile>(this.tiles.size());
        for (Map.Entry<Long, int[]> entry : this.tiles.entrySet()) {
            result.add(new Tile(MapCanvasData.unpackX(entry.getKey()), MapCanvasData.unpackY(entry.getKey()), entry.getValue()));
        }
        return result;
    }

    public Map<Long, int[]> copyTiles() {
        HashMap<Long, int[]> copy = new HashMap<Long, int[]>();
        for (Map.Entry<Long, int[]> entry : this.tiles.entrySet()) {
            copy.put(entry.getKey(), (int[])entry.getValue().clone());
        }
        return copy;
    }

    public List<MapMarker> copyMarkers() {
        return new ArrayList<MapMarker>(this.markers);
    }

    public boolean hasCompassPosition() {
        return this.compassX != Integer.MIN_VALUE && this.compassY != Integer.MIN_VALUE;
    }

    public int compassX() {
        return this.compassX;
    }

    public int compassY() {
        return this.compassY;
    }

    public boolean compassDocked() {
        return this.compassDocked;
    }

    public int tileCount() {
        return this.tiles.size();
    }

    public int markerCount() {
        return this.markers.size();
    }

    public boolean isBlank() {
        return this.tiles.isEmpty() && this.markers.isEmpty() && !this.hasCompassPosition() && !this.compassDocked;
    }

    public int getPixel(int x, int y) {
        int[] tile = this.tiles.get(MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32)));
        if (tile == null) {
            return 0;
        }
        return tile[Math.floorMod(y, 32) * 32 + Math.floorMod(x, 32)];
    }

    public boolean equals(Object object) {
        MapCanvasData other;
        block4: {
            block3: {
                if (!(object instanceof MapCanvasData)) break block3;
                other = (MapCanvasData)object;
                if (this.tiles.size() == other.tiles.size() && this.markers.equals(other.markers) && this.compassX == other.compassX && this.compassY == other.compassY && this.compassDocked == other.compassDocked) break block4;
            }
            return false;
        }
        for (Map.Entry<Long, int[]> entry : this.tiles.entrySet()) {
            if (Arrays.equals(entry.getValue(), other.tiles.get(entry.getKey()))) continue;
            return false;
        }
        return true;
    }

    public int hashCode() {
        int hash = this.markers.hashCode();
        hash = 31 * hash + this.compassX;
        hash = 31 * hash + this.compassY;
        hash = 31 * hash + Boolean.hashCode(this.compassDocked);
        for (Map.Entry<Long, int[]> entry : this.tiles.entrySet()) {
            hash ^= entry.getKey().hashCode() * 31 + Arrays.hashCode(entry.getValue());
        }
        return hash;
    }

    // One mode byte, followed by raw ARGB ints or (unsigned short length, ARGB) runs.
    // Pick RLE only when smaller: even incompressible tiles cost at most three extra
    // bytes on the wire (mode plus length), independently of their colour count.
    private static ByteBuffer encodePixels(int[] pixels) {
        int runs = 1;
        for (int i = 1; i < TILE_PIXELS; i++) {
            if (pixels[i] != pixels[i - 1]) runs++;
        }
        boolean rle = runs * 6 < TILE_PIXELS * Integer.BYTES;
        ByteBuffer bytes = ByteBuffer.allocate(1 + (rle ? runs * 6 : TILE_PIXELS * Integer.BYTES));
        bytes.put((byte)(rle ? 1 : 0));
        if (rle) {
            for (int i = 0; i < TILE_PIXELS;) {
                int end = i + 1;
                while (end < TILE_PIXELS && pixels[end] == pixels[i]) end++;
                bytes.putShort((short)(end - i)).putInt(pixels[i]);
                i = end;
            }
        } else {
            for (int pixel : pixels) bytes.putInt(pixel);
        }
        return bytes.flip();
    }

    private static int[] decodePixels(ByteBuffer input) {
        ByteBuffer bytes = input.duplicate();
        if (!bytes.hasRemaining() || bytes.remaining() > MAX_PIXEL_BYTES) {
            throw new IllegalArgumentException("Bad tile byte count: " + bytes.remaining());
        }
        int mode = Byte.toUnsignedInt(bytes.get());
        if (mode == 0) {
            if (bytes.remaining() != TILE_PIXELS * Integer.BYTES) {
                throw new IllegalArgumentException("Bad raw tile length");
            }
            int[] pixels = new int[TILE_PIXELS];
            for (int i = 0; i < TILE_PIXELS; i++) pixels[i] = bytes.getInt();
            return pixels;
        }
        if (mode != 1 || bytes.remaining() == 0 || bytes.remaining() % 6 != 0) {
            throw new IllegalArgumentException("Bad tile encoding");
        }
        int[] pixels = new int[TILE_PIXELS];
        int offset = 0;
        while (bytes.hasRemaining()) {
            int length = Short.toUnsignedInt(bytes.getShort());
            int colour = bytes.getInt();
            if (length == 0 || length > TILE_PIXELS - offset) {
                throw new IllegalArgumentException("Bad tile run length: " + length);
            }
            Arrays.fill(pixels, offset, offset + length, colour);
            offset += length;
        }
        if (offset != TILE_PIXELS) throw new IllegalArgumentException("Incomplete tile runs");
        return pixels;
    }

    private static DataResult<int[]> readPixels(Either<ByteBuffer, IntStream> encoded) {
        return encoded.map(bytes -> {
            try {
                return DataResult.success(decodePixels(bytes));
            } catch (IllegalArgumentException e) {
                return DataResult.error(e::getMessage);
            }
        }, stream -> {
            // Old saves use p: an int array. Preserve the old zero-padding for
            // short arrays, but never materialize unbounded streams.
            int[] pixels = stream.limit(TILE_PIXELS + 1L).toArray();
            if (pixels.length > TILE_PIXELS) return DataResult.error(() -> "Oversized legacy tile");
            return DataResult.success(Arrays.copyOf(pixels, TILE_PIXELS));
        });
    }

    // Check list length before decoding any elements, keeping at most max + 1
    // references even when the input contains an oversized list.
    private static <E> Codec<List<E>> boundedList(Codec<E> element, int max) {
        return new Codec<>() {
            public <T> DataResult<Pair<List<E>, T>> decode(DynamicOps<T> ops, T input) {
                return ops.getStream(input).flatMap(stream -> {
                    List<T> values = stream.limit(max + 1L).toList();
                    if (values.size() > max) return DataResult.error(() -> "Too many map entries");
                    List<E> decoded = new ArrayList<>(values.size());
                    for (T value : values) {
                        DataResult<E> entry = element.parse(ops, value);
                        if (entry.result().isEmpty()) return DataResult.error(() -> "Invalid map entry");
                        decoded.add(entry.result().orElseThrow());
                    }
                    return DataResult.success(Pair.of(decoded, ops.empty()));
                });
            }

            public <T> DataResult<T> encode(List<E> input, DynamicOps<T> ops, T prefix) {
                if (input.size() > max) return DataResult.error(() -> "Too many map entries");
                return element.listOf().encode(input, ops, prefix);
            }
        };
    }

    private record Tile(int x, int y, int[] pixels) {
        private static final com.mojang.serialization.MapCodec<int[]> PIXELS =
                Codec.mapEither(Codec.BYTE_BUFFER.fieldOf("c"), Codec.INT_STREAM.fieldOf("p"))
                        .flatXmap(MapCanvasData::readPixels,
                                pixels -> DataResult.success(Either.left(encodePixels(pixels))));
        static final Codec<Tile> CODEC = RecordCodecBuilder.<Tile>create(instance -> instance.group(Codec.INT.fieldOf("x").forGetter(Tile::x), Codec.INT.fieldOf("y").forGetter(Tile::y), PIXELS.forGetter(Tile::pixels)).apply(instance, Tile::new));
    }

    private record Storage(List<Tile> tiles, List<MapMarker> markers, int compassX, int compassY, boolean compassDocked) {
        static final Codec<Storage> CODEC = RecordCodecBuilder.<Storage>create(instance -> instance.group(boundedList(Tile.CODEC, MAX_TILES).fieldOf("tiles").forGetter(Storage::tiles), boundedList(MapMarker.CODEC, MAX_MARKERS).optionalFieldOf("markers", List.of()).forGetter(Storage::markers), Codec.INT.optionalFieldOf("compass_x", Integer.MIN_VALUE).forGetter(Storage::compassX), Codec.INT.optionalFieldOf("compass_y", Integer.MIN_VALUE).forGetter(Storage::compassY), Codec.BOOL.optionalFieldOf("compass_docked", false).forGetter(Storage::compassDocked)).apply(instance, Storage::new));
    }
}
