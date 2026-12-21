/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.RegistryFriendlyByteBuf
 *  net.minecraft.network.codec.ByteBufCodecs
 *  net.minecraft.network.codec.StreamCodec
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.neoforged.neoforge.network.handling.IPayloadContext
 */
package com.starnav.network;

import com.starnav.map.MapCanvasData;
import com.starnav.menu.MapTransferMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MapTransferPayload(int containerId, MapCanvasData data) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<MapTransferPayload> TYPE = new CustomPacketPayload.Type(ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"map_transfer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapTransferPayload> STREAM_CODEC = StreamCodec.composite((StreamCodec)ByteBufCodecs.VAR_INT, MapTransferPayload::containerId, MapCanvasData.STREAM_CODEC, MapTransferPayload::data, MapTransferPayload::new);

    public CustomPacketPayload.Type<MapTransferPayload> type() {
        return TYPE;
    }

    public static void handle(MapTransferPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            AbstractContainerMenu patt0$temp = context.player().containerMenu;
            if (patt0$temp instanceof MapTransferMenu) {
                MapTransferMenu menu = (MapTransferMenu)patt0$temp;
                if (menu.containerId == payload.containerId()) {
                    menu.applyToTarget(payload.data());
                }
            }
        });
    }
}

