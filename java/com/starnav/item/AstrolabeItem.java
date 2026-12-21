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

import com.starnav.NavMath;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class AstrolabeItem
extends Item {
    public static final int PARALLEL_WIDTH = 256;

    public AstrolabeItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!level.dimensionType().hasSkyLight()) {
            player.displayClientMessage((Component)Component.translatable((String)"starnav.astrolabe.no_sky"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!NavMath.isNight(level)) {
            player.displayClientMessage((Component)Component.translatable((String)"starnav.astrolabe.need_night"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!NavMath.canSeeSky(level, player)) {
            player.displayClientMessage((Component)Component.translatable((String)"starnav.astrolabe.blocked"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
            player.displayClientMessage((Component)Component.translatable((String)"starnav.astrolabe.stand_still"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown((Item)this, 100);
        return InteractionResultHolder.consume(stack);
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"item.starnav.astrolabe.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

