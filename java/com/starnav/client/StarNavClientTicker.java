/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.neoforge.client.event.ClientTickEvent$Post
 */
package com.starnav.client;

import com.starnav.client.StarNavKeyBindings;
import com.starnav.client.screen.FormulaScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT})
public final class StarNavClientTicker {
    private StarNavClientTicker() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (StarNavKeyBindings.OPEN_FORMULAS.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null) continue;
            mc.setScreen((Screen)new FormulaScreen());
        }
    }
}

