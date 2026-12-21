/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.world.entity.HumanoidArm
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.fml.common.EventBusSubscriber$Bus
 *  net.neoforged.neoforge.client.extensions.common.IClientItemExtensions
 *  net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent
 */
package com.starnav.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starnav.registry.ModItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid="starnav", bus=EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public final class SextantClient {
    private SextantClient() {
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions(){

            public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess) {
                boolean usingThisItem;
                boolean bl = usingThisItem = player.isUsingItem() && player.getUseItem().getItem() == itemInHand.getItem();
                if (!usingThisItem) {
                    return false;
                }
                float side = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
                poseStack.translate(side * 0.035f, -0.025f, -0.3f);
                poseStack.scale(0.62f, 0.62f, 0.62f);
                return false;
            }
        }, new Item[]{(Item)ModItems.SEXTANT.get()});
    }
}

