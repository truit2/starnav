package com.starnav.client.screen;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** Shared drawing helpers for the map screens: dark wood, andesite and brass, light from the top left. */
final class MapUi {
    static final int OUTLINE = 0xFF1B1410;
    static final int WOOD_DARK = 0xFF2E1F15;
    static final int WOOD = 0xFF4A3223;
    static final int WOOD_LIGHT = 0xFF6B4A33;
    static final int ANDESITE = 0xFF8A877F;
    static final int ANDESITE_LIGHT = 0xFFB4B0A5;
    static final int ANDESITE_DARK = 0xFF5C5953;
    static final int ANDESITE_DEEP = 0xFF3F3D39;
    static final int BRASS = 0xFFD9A043;
    static final int BRASS_LIGHT = 0xFFF7D488;
    static final int BRASS_DARK = 0xFF9C6624;
    static final int IVORY = 0xFFF0E5C7;
    static final int LABEL = 0xFF2B1D14;
    static final int MUTED = 0xFF8C8270;
    static final int PARCHMENT = 0xFFE8D9B0;
    static final int PARCHMENT_EDGE = 0xFFCDB884;
    static final int PARCHMENT_DARK = 0xFFAD9461;

    private MapUi() {
    }

    static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath("starnav", "textures/gui/map/" + name + ".png");
    }

    /** One raised block: outline, face, one light pixel row top-left, one dark row bottom-right. */
    static void bevel(GuiGraphics g, int x, int y, int w, int h, int face, int light, int dark) {
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, face);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, light);
        g.fill(x + 1, y + 2, x + 2, y + h - 1, light);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, dark);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 2, dark);
    }

    /** A recessed area: dark top-left, light bottom-right. */
    static void inset(GuiGraphics g, int x, int y, int w, int h, int face) {
        g.fill(x, y, x + w, y + h, ANDESITE_DEEP);
        g.fill(x + 1, y + 1, x + w, y + h, ANDESITE_LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, face);
    }

    /** Dark wood frame around an andesite casing, with brass corner plates. */
    static void casing(GuiGraphics g, int x, int y, int w, int h) {
        bevel(g, x, y, w, h, WOOD, WOOD_LIGHT, WOOD_DARK);
        bevel(g, x + 3, y + 3, w - 6, h - 6, ANDESITE, ANDESITE_LIGHT, ANDESITE_DARK);
        corner(g, x, y);
        corner(g, x + w - 5, y);
        corner(g, x, y + h - 5);
        corner(g, x + w - 5, y + h - 5);
    }

    static void corner(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 5, y + 5, OUTLINE);
        g.fill(x + 1, y + 1, x + 4, y + 4, BRASS);
        g.fill(x + 1, y + 1, x + 4, y + 2, BRASS_LIGHT);
        g.fill(x + 1, y + 2, x + 2, y + 4, BRASS_LIGHT);
        g.fill(x + 3, y + 3, x + 4, y + 4, BRASS_DARK);
    }

    /** Button face. Selected buttons are brass and look pressed; idle ones are andesite. */
    static void button(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean selected, boolean active) {
        if (!active) {
            bevel(g, x, y, w, h, ANDESITE_DARK, ANDESITE, ANDESITE_DEEP);
        } else if (selected) {
            g.fill(x, y, x + w, y + h, OUTLINE);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? BRASS_LIGHT : BRASS);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, BRASS_DARK);
            g.fill(x + 1, y + 2, x + 2, y + h - 1, BRASS_DARK);
            g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, BRASS_LIGHT);
        } else if (hover) {
            bevel(g, x, y, w, h, ANDESITE_LIGHT, 0xFFDAD6CB, ANDESITE);
        } else {
            bevel(g, x, y, w, h, ANDESITE, ANDESITE_LIGHT, ANDESITE_DARK);
        }
    }

    static void blit(GuiGraphics g, ResourceLocation texture, int x, int y, int size) {
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(false, false);
        g.blit(texture, x, y, size, size, 0.0f, 0.0f, 16, 16, 16, 16);
    }

    /** A whole texture of any size, 1 texel = 1 GUI pixel, drawn crisp; w/h smaller than the texture crop it. */
    static void sprite(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, int texW, int texH) {
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(false, false);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(texture, x, y, 0.0f, 0.0f, w, h, texW, texH);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** Icon centred in a box, one pixel lower when the box is pressed. */
    static void icon(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, boolean pressed) {
        blit(g, texture, x + (w - 16) / 2, y + (h - 16) / 2 + (pressed ? 1 : 0), 16);
    }

    /** Draws text no wider than maxWidth, shrinking it when it would not fit. */
    static void fitted(GuiGraphics g, Font font, Component text, int x, int y, int maxWidth, int color, boolean centred) {
        int width = font.width(text);
        float scale = width > maxWidth ? Math.max(0.5f, (float) maxWidth / width) : 1.0f;
        float drawn = width * scale;
        float left = centred ? x + (maxWidth - drawn) / 2.0f : x;
        g.pose().pushPose();
        g.pose().translate(left, y + (1.0f - scale) * 4.0f, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Wrapped text; returns the y below the last line. */
    static int wrapped(GuiGraphics g, Font font, Component text, int x, int y, int maxWidth, int color) {
        return wrapped(g, font, text, x, y, maxWidth, Integer.MAX_VALUE, color);
    }

    /** Wrapped text that also shrinks until it fits {@code maxHeight}. */
    static int wrapped(GuiGraphics g, Font font, Component text, int x, int y, int maxWidth, int maxHeight, int color) {
        // Never break a word in half: if the longest word is wider than the column, draw the text smaller.
        int widest = 1;
        for (String word : text.getString().split("\\s+")) {
            widest = Math.max(widest, font.width(word));
        }
        float scale = widest > maxWidth ? (float) maxWidth / widest : 1.0F;
        while (scale > 0.5F && font.split(text, (int) (maxWidth / scale)).size() * Math.max(6, Math.round(9 * scale)) > maxHeight) {
            scale -= 0.05F;
        }
        int lineH = Math.max(6, Math.round(9 * scale));
        List<FormattedCharSequence> lines = font.split(text, (int) (maxWidth / scale));
        for (FormattedCharSequence line : lines) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, line, 0, 0, color, false);
            g.pose().popPose();
            y += lineH;
        }
        return y;
    }

    /** A small engraved section label on andesite with a brass rule under it. */
    static void label(GuiGraphics g, Font font, Component text, int x, int y, int width) {
        fitted(g, font, text, x, y, width, LABEL, false);
        g.fill(x, y + 9, x + width, y + 10, BRASS_DARK);
    }

    static void fillCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; ++y) {
            int dx = (int) Math.sqrt(r * r - y * y);
            g.fill(cx - dx, cy + y, cx + dx + 1, cy + y + 1, color);
        }
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
