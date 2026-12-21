package com.starnav.item;

import com.starnav.client.ClientHooks;
import com.starnav.journal.JournalData;
import com.starnav.registry.ModDataComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class JournalItem extends Item {
    public JournalItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(ModDataComponents.JOURNAL.get())) stack.set(ModDataComponents.JOURNAL.get(), JournalData.EMPTY);
        if (level.isClientSide) ClientHooks.openJournalScreen(hand, (JournalData) stack.get(ModDataComponents.JOURNAL.get()));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.starnav.journal.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
