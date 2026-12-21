/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.datafixers.kinds.App
 *  com.mojang.datafixers.kinds.Applicative
 *  com.mojang.serialization.Codec
 *  com.mojang.serialization.codecs.RecordCodecBuilder
 *  io.netty.buffer.ByteBuf
 *  net.minecraft.network.codec.ByteBufCodecs
 *  net.minecraft.network.codec.StreamCodec
 */
package com.starnav.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starnav.map.MapMarkerType;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record MapMarker(int x, int y, MapMarkerType type) {
    public static final Codec<MapMarker> CODEC = RecordCodecBuilder.<MapMarker>create(instance -> instance.group(Codec.INT.fieldOf("x").forGetter(MapMarker::x), Codec.INT.fieldOf("y").forGetter(MapMarker::y), Codec.STRING.fieldOf("type").forGetter(marker -> marker.type().id())).apply(instance, (x, y, typeId) -> new MapMarker(x, y, MapMarkerType.byId(typeId))));
    public static final StreamCodec<ByteBuf, MapMarker> STREAM_CODEC = StreamCodec.of((buf, marker) -> {
        buf.writeInt(marker.x());
        buf.writeInt(marker.y());
        ByteBufCodecs.STRING_UTF8.encode(buf, marker.type().id());
    }, buf -> {
        int x = buf.readInt();
        int y = buf.readInt();
        String typeId = (String)ByteBufCodecs.STRING_UTF8.decode(buf);
        return new MapMarker(x, y, MapMarkerType.byId(typeId));
    });
}

