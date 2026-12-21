/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResultHolder
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.Item$TooltipContext
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.level.Level
 */
package com.starnav.item;

import com.starnav.client.ClientHooks;
import com.starnav.map.MapCanvasData;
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

public class HandDrawnMapItem
extends Item {
    public HandDrawnMapItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(ModDataComponents.MAP_CANVAS.get())) {
            stack.set(ModDataComponents.MAP_CANVAS.get(), MapCanvasData.EMPTY);
        }
        if (level.isClientSide) {
            ClientHooks.openMapScreen(hand);
        }
        return InteractionResultHolder.success(stack);
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        MapCanvasData data = (MapCanvasData)stack.get(ModDataComponents.MAP_CANVAS.get());
        if (data == null || data.isBlank()) {
            tooltip.add((Component)Component.translatable((String)"item.starnav.hand_drawn_map.blank"));
        } else {
            tooltip.add((Component)Component.translatable((String)"item.starnav.hand_drawn_map.drawn"));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

