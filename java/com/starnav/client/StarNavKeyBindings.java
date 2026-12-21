/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.InputConstants
 *  com.mojang.blaze3d.platform.InputConstants$Type
 *  net.minecraft.client.KeyMapping
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.fml.common.EventBusSubscriber$Bus
 *  net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
 */
package com.starnav.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT}, bus=EventBusSubscriber.Bus.MOD)
public final class StarNavKeyBindings {
    public static final String CATEGORY = "key.categories.starnav";
    public static KeyMapping OPEN_FORMULAS;

    private StarNavKeyBindings() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        OPEN_FORMULAS = new KeyMapping("key.starnav.open_formulas", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);
        event.register(OPEN_FORMULAS);
    }
}

