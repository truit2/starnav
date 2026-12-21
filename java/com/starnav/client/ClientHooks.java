/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.world.InteractionHand
 */
package com.starnav.client;

import com.starnav.client.screen.MapDrawingScreen;
import com.starnav.client.screen.JournalScreen;
import com.starnav.journal.JournalData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openMapScreen(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen((Screen)new MapDrawingScreen(hand));
        }
    }

    public static void openJournalScreen(InteractionHand hand, JournalData data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.setScreen(new JournalScreen(hand, data));
    }
}

