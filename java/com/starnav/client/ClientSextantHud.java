/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.math.Axis
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.util.Mth
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.fml.common.EventBusSubscriber$Bus
 *  net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
 */
package com.starnav.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.starnav.NavMath;
import com.starnav.item.SextantItem;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT}, bus=EventBusSubscriber.Bus.MOD)
public final class ClientSextantHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"sextant_hud");
    private static boolean active;
    private static long previousNanos;
    private static float previousPitch;
    private static float previousYaw;
    private static float shownDegrees;
    private static float shownVelocity;
    private static float disturbance;
    private static float pointerOffset;
    private static float pointerVelocity;
    private static double noiseClock;

    private ClientSextantHud() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, ClientSextantHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker ignored) {
        double realDegrees;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof SextantItem)) {
            ClientSextantHud.reset();
            return;
        }
        long now = System.nanoTime();
        float dt = previousNanos == 0L ? 0.016666668f : Mth.clamp((float)((float)(now - previousNanos) / 1.0E9f), (float)0.004166667f, (float)0.05f);
        previousNanos = now;
        float pitch = player.getXRot();
        float yaw = player.getYRot();
        double d = realDegrees = NavMath.isNight(player.level()) ? NavMath.polarisAltitudeDeg(player.getZ()) : NavMath.sunAltitudeDeg(player.level());
        if (!active) {
            active = true;
            previousPitch = pitch;
            previousYaw = yaw;
            shownDegrees = (float)realDegrees + ClientSextantHud.randomSigned(8.0f);
            shownVelocity = ClientSextantHud.randomSigned(5.0f);
            disturbance = 10.0f;
            pointerOffset = ClientSextantHud.randomSigned(18.0f);
            pointerVelocity = 0.0f;
        }
        float cameraMotion = Math.abs(pitch - previousPitch) + Math.abs(Mth.degreesDifference((float)previousYaw, (float)yaw));
        previousPitch = pitch;
        previousYaw = yaw;
        disturbance = Mth.clamp((float)(disturbance + cameraMotion * 1.75f), (float)0.0f, (float)65.0f);
        float noise = ((float)Math.sin((noiseClock += (double)dt) * 16.0) * 0.65f + (float)Math.sin(noiseClock * 29.0 + 1.3) * 0.35f) * (disturbance *= (float)Math.exp(-1.45f * dt));
        float target = (float)realDegrees + noise;
        float stiffness = Mth.lerp((float)Mth.clamp((float)(disturbance / 25.0f), (float)0.0f, (float)1.0f), (float)13.0f, (float)5.0f);
        shownVelocity += ((target - shownDegrees) * stiffness - shownVelocity * 5.8f) * dt;
        pointerVelocity += (-pointerOffset * 18.0f - pointerVelocity * 7.0f + shownVelocity * 3.2f + noise * 1.8f) * dt;
        ClientSextantHud.drawScale(graphics, minecraft, shownDegrees += shownVelocity * dt, pointerOffset += pointerVelocity * dt, shownVelocity, disturbance);
    }

    private static void drawScale(GuiGraphics graphics, Minecraft minecraft, float degrees, float offset, float velocity, float energy) {
        int width = graphics.guiWidth();
        int centerX = width / 2;
        int baselineY = Math.round((float)graphics.guiHeight() * 0.62f);
        int left = Math.max(14, width / 8);
        int right = width - left;
        float pixelsPerDegree = 7.0f;
        RenderSystem.enableBlend();
        graphics.fill(left, baselineY - 2, right, baselineY + 3, -1470414307);
        graphics.fill(left, baselineY, right, baselineY + 1, -1918874);
        int first = Mth.floor((float)(degrees - (float)(centerX - left) / pixelsPerDegree)) - 1;
        int last = Mth.ceil((float)(degrees + (float)(right - centerX) / pixelsPerDegree)) + 1;
        for (int mark = first; mark <= last; ++mark) {
            int x = Math.round((float)centerX + ((float)mark - degrees) * pixelsPerDegree);
            if (x < left || x > right) continue;
            boolean major = Math.floorMod(mark, 5) == 0;
            int h = major ? 10 : 6;
            graphics.fill(x, baselineY - h, x + 1, baselineY + h, major ? -731763 : -2643634);
            if (!major) continue;
            graphics.drawCenteredString(minecraft.font, Integer.toString(mark), x, baselineY + 12, -1518691);
        }
        float maxOffset = (float)(right - left) * 0.28f;
        int pointerX = Math.round((float)centerX + Mth.clamp((float)offset, (float)(-maxOffset), (float)maxOffset));
        float tilt = Mth.clamp((float)(velocity * 0.18f), (float)-18.0f, (float)18.0f);
        graphics.pose().pushPose();
        graphics.pose().translate((float)pointerX, (float)(baselineY - 19), 0.0f);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(tilt));
        graphics.fill(-1, -10, 2, 1, -50384);
        graphics.fill(-3, -3, 4, 0, -50384);
        graphics.fill(-5, -1, 6, 1, -50384);
        graphics.pose().popPose();
        String value = String.format(Locale.ROOT, "%.1f\u00b0", Float.valueOf(degrees));
        graphics.drawCenteredString(minecraft.font, value, pointerX, baselineY - 39, energy > 18.0f ? -38050 : -1);
        RenderSystem.disableBlend();
    }

    private static float randomSigned(float amplitude) {
        return (ThreadLocalRandom.current().nextFloat() * 2.0f - 1.0f) * amplitude;
    }

    private static void reset() {
        active = false;
        previousNanos = 0L;
        noiseClock = 0.0;
    }
}

