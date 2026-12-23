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
 *  net.minecraft.client.resources.language.I18n
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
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
import com.starnav.item.AstrolabeItem;
import com.starnav.item.ChronometerItem;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT}, bus=EventBusSubscriber.Bus.MOD)
public final class ClientInstrumentHud {
    private static final int INK = -14608366;
    private static final int DEEP_INK = -15594230;
    private static final int BRONZE = -6594262;
    private static final int BRASS = -2578090;
    private static final int FACE = -12965345;
    private static final int IVORY = -993376;
    private static final int RED = -3913929;
    private static float minuteAngle;
    private static float hourAngle;
    private static float alidadeAngle;
    private static long previousNanos;

    private ClientInstrumentHud() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"instrument_hud"), ClientInstrumentHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker ignored) {
        ItemStack stack;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        ItemStack itemStack = stack = ClientInstrumentHud.isInstrument(main) ? main : off;
        if (!ClientInstrumentHud.isInstrument(stack)) {
            return;
        }
        long now = System.nanoTime();
        float dt = previousNanos == 0L ? 0.016666668f : Mth.clamp((float)((float)(now - previousNanos) / 1.0E9f), (float)0.004166667f, (float)0.05f);
        previousNanos = now;
        int width = g.guiWidth();
        int height = g.guiHeight();
        int radius = Mth.clamp((int)(Math.min(width, height) / 24), (int)24, (int)30);
        // Keep clear of the crosshair and the survival/hotbar overlays.
        int cx = radius + 10;
        int cy = radius + 10;
        RenderSystem.enableBlend();
        if (stack.getItem() instanceof ChronometerItem) {
            ClientInstrumentHud.drawChronometer(g, mc, (Player)player, cx, cy, radius, dt);
        } else {
            ClientInstrumentHud.drawAstrolabe(g, mc, (Player)player, cx, cy, radius, dt);
        }
        RenderSystem.disableBlend();
    }

    private static boolean isInstrument(ItemStack stack) {
        return stack.getItem() instanceof ChronometerItem || stack.getItem() instanceof AstrolabeItem;
    }

    private static void drawChronometer(GuiGraphics g, Minecraft mc, Player player, int cx, int cy, int r, float dt) {
        long dayTime = Math.floorMod(player.level().getDayTime(), 24000L);
        float hours = (float)((dayTime + 6000L) % 24000L) / 1000.0f;
        minuteAngle = ClientInstrumentHud.approach(minuteAngle, hours % 1.0f * 360.0f, dt * 7.0f);
        hourAngle = ClientInstrumentHud.approach(hourAngle, hours % 12.0f * 30.0f, dt * 7.0f);
        ClientInstrumentHud.drawDial(g, cx, cy, r, -6594262, -12965345);
        ClientInstrumentHud.drawTicks(g, cx, cy, r - 5, 24, -2578090);
        int subR = Math.max(9, r / 5);
        int sx = cx + r / 3;
        int sy = cy - r / 3;
        ClientInstrumentHud.drawMiniDial(g, sx, sy, subR);
        ClientInstrumentHud.drawHand(g, sx, sy, (float)(dayTime % 1000L) * 0.36f, subR - 3, Math.max(1, r / 25), -993376);
        ClientInstrumentHud.drawHub(g, sx, sy, Math.max(2, r / 18));
        ClientInstrumentHud.drawHand(g, cx, cy, hourAngle, Math.round((float)r * 0.47f), Math.max(2, r / 19), -14608366);
        ClientInstrumentHud.drawHand(g, cx, cy, minuteAngle, Math.round((float)r * 0.72f), Math.max(2, r / 25), -3913929);
        ClientInstrumentHud.drawHub(g, cx, cy, Math.max(3, r / 12));
        ClientInstrumentHud.drawCaption(g, mc, NavMath.referenceTime(player.level().getDayTime()), cx, cy + r + 8);
    }

    private static void drawAstrolabe(GuiGraphics g, Minecraft mc, Player player, int cx, int cy, int r, float dt) {
        ClientInstrumentHud.drawDial(g, cx, cy, r, -2578090, -12965345);
        ClientInstrumentHud.drawTicks(g, cx, cy, r - 5, 36, -993376);
        int inner = Math.round((float)r * 0.66f);
        ClientInstrumentHud.drawCircleAA(g, cx, cy, inner, -10337494);
        ClientInstrumentHud.drawCircleAA(g, cx, cy, inner - 3, -12965345);
        ClientInstrumentHud.drawTicks(g, cx, cy, inner - 2, 24, -2578090);
        boolean night = NavMath.isNight(player.level());
        if (!night) {
            ClientInstrumentHud.drawHub(g, cx, cy, Math.max(3, r / 12));
            String msg = I18n.get((String)"starnav.astrolabe.need_night", (Object[])new Object[0]);
            ClientInstrumentHud.drawMessagePlate(g, mc, cx, cy + r + 8, msg);
            return;
        }
        alidadeAngle = ClientInstrumentHud.approach(alidadeAngle, Mth.wrapDegrees((float)player.getYRot()), dt * 8.0f);
        int length = Math.round((float)r * 0.76f);
        ClientInstrumentHud.drawHand(g, cx, cy, alidadeAngle, length, Math.max(3, r / 17), -15594230);
        ClientInstrumentHud.drawHand(g, cx, cy, alidadeAngle, length - 3, Math.max(1, r / 31), -993376);
        ClientInstrumentHud.drawHand(g, cx, cy, alidadeAngle + 180.0f, length, Math.max(3, r / 17), -3913929);
        ClientInstrumentHud.drawHub(g, cx, cy, Math.max(3, r / 12));
        ClientInstrumentHud.drawCaption(g, mc, astrolabeCaption(player.getZ()), cx, cy + r + 8);
    }

    static String astrolabeCaption(double z) {
        double latitude = NavMath.latitudeDeg(z);
        return Math.round(Math.abs(latitude)) + "\u00b0 " + (latitude < 0.0 ? "S" : "N");
    }

    private static void drawDial(GuiGraphics g, int cx, int cy, int r, int rim, int face) {
        ClientInstrumentHud.drawCircleAA(g, cx + 2, cy + 3, r + 6, 0x66000000);
        ClientInstrumentHud.drawGradientDisc(g, cx, cy, r + 4, rim, -10601956);
        ClientInstrumentHud.drawGradientDisc(g, cx, cy, r, face, -14411244);
        ClientInstrumentHud.drawCircleAA(g, cx, cy, r - 4, -11979738);
        ClientInstrumentHud.drawHighlightArc(g, cx, cy, r - 1, 1727324848);
    }

    private static void drawTicks(GuiGraphics g, int cx, int cy, int radius, int count, int color) {
        for (int i = 0; i < count; ++i) {
            float clockAngle = (float)i * 360.0f / (float)count;
            boolean major = i % 3 == 0;
            int outer = radius;
            int inner = radius - (major ? 5 : 2);
            int thickness = major ? 2 : 1;
            g.pose().pushPose();
            g.pose().translate((float)cx, (float)cy, 0.0f);
            g.pose().mulPose(Axis.ZP.rotationDegrees(clockAngle));
            g.fill(-thickness / 2, -outer, thickness / 2 + 1, -inner + 1, color);
            g.pose().popPose();
        }
    }

    private static void drawMiniDial(GuiGraphics g, int cx, int cy, int r) {
        ClientInstrumentHud.drawCircleAA(g, cx + 1, cy + 1, r + 2, 0x55000000);
        ClientInstrumentHud.drawGradientDisc(g, cx, cy, r, -7115970, -10862812);
        ClientInstrumentHud.drawCircleAA(g, cx, cy, r - 3, -14608366);
    }

    private static void drawCircleAA(GuiGraphics g, int cx, int cy, int radius, int color) {
        if (radius <= 0) {
            return;
        }
        for (int y = -radius; y <= radius; ++y) {
            int span = (int)Math.sqrt(Math.max(0.0, (double)radius * (double)radius - (double)y * (double)y));
            g.fill(cx - span, cy + y, cx + span + 1, cy + y + 1, color);
        }
    }

    private static void drawGradientDisc(GuiGraphics g, int cx, int cy, int radius, int outer, int inner) {
        int steps;
        for (int i = steps = Math.max(3, radius / 2); i >= 0; --i) {
            float t = (float)i / (float)steps;
            int rr = Math.round((float)radius * t);
            int color = ClientInstrumentHud.lerpColor(inner, outer, t);
            ClientInstrumentHud.drawCircleAA(g, cx, cy, Math.max(1, rr), 0xFF000000 | color & 0xFFFFFF);
        }
    }

    private static void drawHighlightArc(GuiGraphics g, int cx, int cy, int radius, int color) {
        int a = Math.max(2, radius / 5);
        g.fill(cx - radius + 3, cy - 1, cx - radius + a, cy + 1, color);
        g.fill(cx + radius - a, cy - 1, cx + radius - 3, cy + 1, color);
        g.fill(cx - 1, cy - radius + 3, cx + 1, cy - radius + a, color);
        g.fill(cx - 1, cy + radius - a, cx + 1, cy + radius - 3, color);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = a >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int ab = a & 0xFF;
        int br = b >> 16 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int bb = b & 0xFF;
        int r = Math.round(Mth.lerp((float)t, (float)ar, (float)br));
        int gg = Math.round(Mth.lerp((float)t, (float)ag, (float)bg));
        int bl = Math.round(Mth.lerp((float)t, (float)ab, (float)bb));
        return r << 16 | gg << 8 | bl;
    }

    private static void drawHub(GuiGraphics g, int cx, int cy, int radius) {
        ClientInstrumentHud.drawCircleAA(g, cx, cy, radius + 2, -1442840576);
        ClientInstrumentHud.drawGradientDisc(g, cx, cy, radius, -2578090, -8760285);
        ClientInstrumentHud.drawCircleAA(g, cx, cy, Math.max(1, radius / 2), -3913929);
    }

    private static void drawCaption(GuiGraphics g, Minecraft mc, String text, int cx, int y) {
        ClientInstrumentHud.drawMessagePlate(g, mc, cx, y, text);
    }

    private static void drawMessagePlate(GuiGraphics g, Minecraft mc, int cx, int y, String text) {
        // One-pixel brass frame, two pixels of dark padding around every line.
        int maxTextWidth = Math.min(180, g.guiWidth() - 14);
        List<FormattedCharSequence> lines = mc.font.split(Component.literal(text), maxTextWidth);
        int textWidth = 0;
        for (FormattedCharSequence line : lines) {
            textWidth = Math.max(textWidth, mc.font.width(line));
        }
        int width = Math.max(54, textWidth + 6);
        int height = lines.size() * mc.font.lineHeight + 6;
        int left = Mth.clamp(cx - width / 2, 4, g.guiWidth() - width - 4);
        g.fill(left, y, left + width, y + height, BRASS);
        g.fill(left + 1, y + 1, left + width - 1, y + height - 1, INK);
        for (int i = 0; i < lines.size(); ++i) {
            FormattedCharSequence line = lines.get(i);
            g.drawString(mc.font, line, left + (width - mc.font.width(line)) / 2,
                    y + 3 + i * mc.font.lineHeight, IVORY, false);
        }
    }

    private static void drawHand(GuiGraphics g, int cx, int cy, float angle, int length, int width, int color) {
        g.pose().pushPose();
        g.pose().translate((float)cx, (float)cy, 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        int segments = Math.max(6, length / 3);
        float tipWidth = Math.max(1.0f, (float)width * 0.35f);
        for (int i = 0; i < segments; ++i) {
            float t0 = (float)i / (float)segments;
            float t1 = (float)(i + 1) / (float)segments;
            int y0 = Math.round((float)(-length) + (float)length * t0);
            int y1 = Math.round((float)(-length) + (float)length * t1);
            float w = Mth.lerp((float)t1, (float)tipWidth, (float)width);
            int hw = Math.max(1, Math.round(w / 2.0f));
            g.fill(-hw, y0, hw + 1, y1 + 1, color);
        }
        int tail = Math.max(2, length / 6);
        int tailW = Math.max(2, Math.round((float)width * 0.6f));
        g.fill(-tailW / 2, 0, tailW / 2 + 1, tail, color);
        g.pose().popPose();
    }

    private static float approach(float current, float target, float amount) {
        return current + Mth.wrapDegrees((float)(target - current)) * Mth.clamp((float)amount, (float)0.0f, (float)1.0f);
    }
}

