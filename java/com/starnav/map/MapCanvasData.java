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
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starnav.map.MapMarker;
import io.netty.buffer.ByteBuf;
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
            for (int pixel : entry.getValue()) {
                buffer.writeInt(pixel);
            }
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
            int[] pixels = new int[1024];
            for (int j = 0; j < 1024; ++j) {
                pixels[j] = buffer.readInt();
            }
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

    private record Tile(int x, int y, int[] pixels) {
        static final Codec<Tile> CODEC = RecordCodecBuilder.<Tile>create(instance -> instance.group(Codec.INT.fieldOf("x").forGetter(Tile::x), Codec.INT.fieldOf("y").forGetter(Tile::y), Codec.INT_STREAM.fieldOf("p").forGetter(tile -> IntStream.of(tile.pixels()))).apply(instance, (x, y, pixels) -> new Tile(x, y, pixels.toArray())));
    }

    private record Storage(List<Tile> tiles, List<MapMarker> markers, int compassX, int compassY, boolean compassDocked) {
        static final Codec<Storage> CODEC = RecordCodecBuilder.<Storage>create(instance -> instance.group(Tile.CODEC.listOf().fieldOf("tiles").forGetter(Storage::tiles), MapMarker.CODEC.listOf().optionalFieldOf("markers", List.of()).forGetter(Storage::markers), Codec.INT.optionalFieldOf("compass_x", Integer.MIN_VALUE).forGetter(Storage::compassX), Codec.INT.optionalFieldOf("compass_y", Integer.MIN_VALUE).forGetter(Storage::compassY), Codec.BOOL.optionalFieldOf("compass_docked", false).forGetter(Storage::compassDocked)).apply(instance, Storage::new));
    }
}

