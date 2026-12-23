package com.starnav.network;

import com.starnav.journal.JournalData;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record JournalSavePayload(boolean mainHand, JournalData data) implements CustomPacketPayload {
    public static final Type<JournalSavePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("starnav", "journal_save"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalSavePayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> { buf.writeBoolean(payload.mainHand); JournalData.SAVE_STREAM_CODEC.encode(buf, payload.data); },
        buf -> new JournalSavePayload(buf.readBoolean(), JournalData.SAVE_STREAM_CODEC.decode(buf))
    );
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(JournalSavePayload payload, IPayloadContext context) {
        if (!payload.data.isWithinSaveLimits()) return;
        context.enqueueWork(() -> {
            var player = context.player();
            InteractionHand hand = payload.mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModItems.JOURNAL.get())) stack.set(ModDataComponents.JOURNAL.get(), payload.data);
        });
    }
}
