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
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.neoforged.neoforge.network.handling.IPayloadContext
 */
package com.starnav.network;

import com.starnav.map.MapCanvasData;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MapSavePayload(boolean mainHand, MapCanvasData data) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<MapSavePayload> TYPE = new CustomPacketPayload.Type(ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"map_save"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapSavePayload> STREAM_CODEC = StreamCodec.composite((StreamCodec)ByteBufCodecs.BOOL, MapSavePayload::mainHand, MapCanvasData.STREAM_CODEC, MapSavePayload::data, MapSavePayload::new);

    public CustomPacketPayload.Type<MapSavePayload> type() {
        return TYPE;
    }

    public static void handle(MapSavePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            InteractionHand hand;
            Player player = context.player();
            ItemStack stack = player.getItemInHand(hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            if (!stack.is((Item)ModItems.HAND_DRAWN_MAP.get())) {
                return;
            }
            if (payload.data().tileCount() > 4096) {
                return;
            }
            stack.set(ModDataComponents.MAP_CANVAS.get(), payload.data());
        });
    }
}

