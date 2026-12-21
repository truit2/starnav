/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.Renderable
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.locale.Language
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.util.Mth
 */
package com.starnav.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public class FormulaScreen
extends Screen {
    private static final int MARGIN = 20;
    private static final int LINE_H = 11;
    private final List<FormattedCharSequence> lines = new ArrayList<FormattedCharSequence>();
    private int scroll = 0;
    private int viewTop;
    private int viewBottom;
    private int viewLeft;
    private int viewRight;
    private static final String[] SECTION_KEYS = new String[]{"starnav.formulas.latitude", "starnav.formulas.astrolabe", "starnav.formulas.longitude", "starnav.formulas.compass", "starnav.formulas.sundial_heading", "starnav.formulas.map"};
    private static final int MAX_PARAGRAPHS = 6;

    public FormulaScreen() {
        super((Component)Component.translatable((String)"starnav.formulas.title"));
    }

    protected void init() {
        this.viewLeft = 20;
        this.viewRight = this.width - 20;
        this.viewTop = 36;
        this.viewBottom = this.height - 36;
        this.lines.clear();
        int wrapWidth = this.viewRight - this.viewLeft;
        for (String key : SECTION_KEYS) {
            this.addSection(key, wrapWidth);
        }
        this.addRenderableWidget(Button.builder((Component)Component.translatable((String)"gui.done"), b -> this.onClose()).bounds(this.width / 2 - 50, this.height - 26, 100, 20).build());
    }

    private void addSection(String baseKey, int wrapWidth) {
        this.addHeading((Component)Component.translatable((String)(baseKey + ".heading")), wrapWidth);
        for (int i = 1; i <= 6; ++i) {
            String pKey = baseKey + ".p" + i;
            if (!Language.getInstance().has(pKey)) break;
            this.addBody((Component)Component.translatable((String)pKey), wrapWidth);
            this.lines.add(FormattedCharSequence.EMPTY);
        }
        this.addBlank();
    }

    private void addHeading(Component text, int wrapWidth) {
        for (FormattedCharSequence line : this.font.split((FormattedText)text, wrapWidth)) {
            this.lines.add(line);
        }
        this.lines.add(FormattedCharSequence.EMPTY);
    }

    private void addBody(Component text, int wrapWidth) {
        for (FormattedCharSequence line : this.font.split((FormattedText)text, wrapWidth)) {
            this.lines.add(line);
        }
    }

    private void addBlank() {
        this.lines.add(FormattedCharSequence.EMPTY);
        this.lines.add(FormattedCharSequence.EMPTY);
    }

    private int maxScroll() {
        int viewLines = (this.viewBottom - this.viewTop) / 11;
        return Math.max(0, this.lines.size() - viewLines);
    }

    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx, mouseX, mouseY, partialTick);
        gfx.drawCenteredString(this.font, this.title, this.width / 2, 14, -1);
        gfx.enableScissor(this.viewLeft, this.viewTop, this.viewRight, this.viewBottom);
        int y = this.viewTop - this.scroll;
        for (FormattedCharSequence line : this.lines) {
            if (y > this.viewTop - 11 && y < this.viewBottom) {
                gfx.drawString(this.font, line, this.viewLeft, y, -1517136, false);
            }
            y += 11;
        }
        gfx.disableScissor();
        if (this.maxScroll() > 0) {
            int trackH = this.viewBottom - this.viewTop;
            int barH = Math.max(16, trackH * trackH / (this.lines.size() * 11));
            int barY = this.viewTop + (trackH - barH) * this.scroll / Math.max(1, this.maxScroll());
            gfx.fill(this.viewRight + 4, this.viewTop, this.viewRight + 6, this.viewBottom, 0x33FFFFFF);
            gfx.fill(this.viewRight + 4, barY, this.viewRight + 6, barY + barH, -1426063361);
        }
        for (Renderable renderable : this.renderables) {
            renderable.render(gfx, mouseX, mouseY, partialTick);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scroll = Mth.clamp((int)(this.scroll - (int)(scrollY * 11.0 * 3.0)), (int)0, (int)(this.maxScroll() * 11));
        return true;
    }

    public boolean isPauseScreen() {
        return false;
    }
}

