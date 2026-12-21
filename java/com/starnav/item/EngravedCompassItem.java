/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.Item$TooltipContext
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.level.Level
 */
package com.starnav.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class EngravedCompassItem
extends Item {
    public EngravedCompassItem(Item.Properties properties) {
        super(properties);
    }

    public static boolean isMagneticFieldPresent(Level level) {
        return level.dimensionType().natural();
    }

    public static float northRelativeYaw(Player player) {
        float yaw = player.getYRot() % 360.0f;
        if (yaw < 0.0f) {
            yaw += 360.0f;
        }
        return (180.0f - yaw + 360.0f) % 360.0f;
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"item.starnav.engraved_compass.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

