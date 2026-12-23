package com.starnav.client.screen;

import com.starnav.map.MapMarkerType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The pull-out tool drawer beside the map: colours, size, map symbols, eyedropper, undo, zoom and Done.
 * Kept apart from the screen on purpose: removing it means deleting this file and the lines marked
 * "tool drawer" in {@link MapDrawingScreen}.
 */
final class MapToolsDrawer {
    interface Host {
        int color();

        void pickColor(int color);

        int size();

        void setSize(int size);

        boolean holdingMarker(MapMarkerType type);

        void takeMarker(MapMarkerType type);

        boolean holdingEyedropper();

        void takeEyedropper();

        boolean canUndo();

        void undo();

        void zoom(int direction);

        void showAll();

        void done();
    }

    static final int[] SWATCHES = new int[]{-13621473, -9418964, -13275480, -9066033, -13214154, -9267881, -8947859, -3033492, -5162450, -989753};
    static final String[] SWATCH_KEYS = new String[]{"starnav.tool.charcoal", "starnav.tool.path", "starnav.tool.water", "starnav.color.shallows", "starnav.tool.forest", "starnav.tool.grass", "starnav.tool.mountain", "starnav.tool.sand", "starnav.color.red", "starnav.color.white"};
    static final MapMarkerType[] MARKERS = new MapMarkerType[]{MapMarkerType.SPRUCE, MapMarkerType.BIRCH, MapMarkerType.OAK, MapMarkerType.DARK_OAK, MapMarkerType.ROCK, MapMarkerType.HOUSE, MapMarkerType.DANGER, MapMarkerType.CAMP, MapMarkerType.WATER_SOURCE};
    private static final ResourceLocation[] ACTION_ICONS = {MapUi.icon("tool_eyedropper"), MapUi.icon("tool_undo"), MapUi.icon("zoom_out"), MapUi.icon("zoom_in"), MapUi.icon("zoom_fit")};
    private static final String[] ACTION_KEYS = {"starnav.tool.eyedropper", "starnav.tool.undo", "starnav.view.zoom_out", "starnav.view.zoom_in", "starnav.view.fit"};
    private static final String[] ACTION_HINTS = {"starnav.hint.eyedropper", "starnav.hint.undo", "starnav.hint.zoom", "starnav.hint.zoom", "starnav.hint.fit"};
    static final int MAX_SIZE = 20;

    private final Host host;
    private boolean open;
    private float slide;
    private boolean draggingSize;

    MapToolsDrawer(Host host) {
        this.host = host;
    }

    boolean isOpen() {
        return this.open;
    }

    void toggle() {
        this.open = !this.open;
    }

    void animate(float factor) {
        float target = this.open ? 1.0f : 0.0f;
        this.slide += (target - this.slide) * factor;
        if (Math.abs(target - this.slide) < 0.002f) {
            this.slide = target;
        }
    }

    /** The drawer where it is now; it slides out to the left from under its tab. */
    MapDeskLayout.Rect current(MapDeskLayout layout) {
        float e = 1.0f - (float) Math.pow(1.0f - this.slide, 3.0);
        int x = Math.round(layout.toolsTab.x() - layout.toolsTray.w() * e);
        return new MapDeskLayout.Rect(x, layout.toolsTray.y(), layout.toolsTray.w(), layout.toolsTray.h());
    }

    boolean usable() {
        return this.slide > 0.9f;
    }

    boolean covers(MapDeskLayout layout, double mx, double my) {
        return this.slide > 0.01f && mx < layout.toolsTab.x() && this.current(layout).contains(mx, my);
    }

    void render(GuiGraphics g, Font font, MapDeskLayout layout, int mx, int my) {
        if (this.slide <= 0.001f) {
            return;
        }
        MapDeskLayout.Rect r = this.current(layout);
        g.enableScissor(0, 0, layout.toolsTab.x(), layout.height);
        MapUi.bevel(g, r.x(), r.y(), r.w(), r.h(), MapUi.WOOD, MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        g.fill(r.x() + 3, r.y() + 3, r.right() - 3, r.bottom() - 3, MapUi.OUTLINE);
        g.fill(r.x() + 4, r.y() + 4, r.right() - 4, r.bottom() - 4, MapUi.PARCHMENT);
        g.fill(r.x() + 4, r.y() + 4, r.right() - 4, r.y() + 5, MapUi.PARCHMENT_EDGE);
        int ax = r.x() + MapDeskLayout.COL_A, bx = r.x() + MapDeskLayout.COL_B, w = MapDeskLayout.COL_W;
        g.fill(r.x() + MapDeskLayout.COL_B - 5, r.y() + 8, r.x() + MapDeskLayout.COL_B - 4, r.bottom() - 8, MapUi.PARCHMENT_DARK);
        MapUi.label(g, font, Component.translatable("starnav.panel.color"), ax, r.y() + 6, w);
        for (int i = 0; i < SWATCHES.length; ++i) {
            MapDeskLayout.Rect s = MapDeskLayout.swatch(i).offset(r.x(), r.y());
            boolean selected = this.host.color() == SWATCHES[i];
            if (selected) {
                g.fill(s.x() - 2, s.y() - 2, s.right() + 2, s.bottom() + 2, MapUi.OUTLINE);
                g.fill(s.x() - 1, s.y() - 1, s.right() + 1, s.bottom() + 1, MapUi.BRASS_LIGHT);
            }
            MapUi.inset(g, s.x(), s.y(), s.w(), s.h(), SWATCHES[i]);
            if (!selected && s.contains(mx, my)) {
                g.renderOutline(s.x(), s.y(), s.w(), s.h(), MapUi.IVORY);
            }
        }
        this.drawSize(g, font, r, ax, w);
        MapUi.label(g, font, Component.translatable("starnav.panel.marks"), bx, r.y() + 6, w);
        for (int i = 0; i < MARKERS.length; ++i) {
            MapDeskLayout.Rect b = MapDeskLayout.marker(i).offset(r.x(), r.y());
            boolean selected = this.host.holdingMarker(MARKERS[i]);
            MapUi.button(g, b.x(), b.y(), b.w(), b.h(), b.contains(mx, my), selected, true);
            MapUi.icon(g, MapDrawingScreen.markerIcon(MARKERS[i]), b.x(), b.y(), b.w(), b.h(), selected);
        }
        MapUi.label(g, font, Component.translatable("starnav.panel.view"), bx, r.y() + MapDeskLayout.VIEW_LABEL_Y, w);
        for (int i = 0; i < ACTION_ICONS.length; ++i) {
            MapDeskLayout.Rect b = MapDeskLayout.action(i).offset(r.x(), r.y());
            boolean selected = i == 0 && this.host.holdingEyedropper();
            boolean active = i != 1 || this.host.canUndo();
            MapUi.button(g, b.x(), b.y(), b.w(), b.h(), b.contains(mx, my), selected, active);
            MapUi.icon(g, ACTION_ICONS[i], b.x(), b.y(), b.w(), b.h(), selected);
        }
        MapDeskLayout.Rect d = new MapDeskLayout.Rect(bx, r.y() + MapDeskLayout.DONE_Y, w, MapDeskLayout.CELL);
        boolean hover = d.contains(mx, my);
        MapUi.button(g, d.x(), d.y(), d.w(), d.h(), hover, false, true);
        MapUi.blit(g, MapUi.icon("icon_done"), d.x() + 2, d.y() + 1, 16);
        MapUi.fitted(g, font, Component.translatable("gui.done"), d.x() + 18, d.y() + 5, d.w() - 22, MapUi.LABEL, true);
        g.disableScissor();
    }

    private void drawSize(GuiGraphics g, Font font, MapDeskLayout.Rect r, int x, int w) {
        MapUi.label(g, font, Component.translatable("starnav.panel.size_title"), x, r.y() + MapDeskLayout.SIZE_LABEL_Y, w);
        int sx = r.x() + MapDeskLayout.COL_A;
        int sy = r.y() + MapDeskLayout.SLIDER_Y;
        int sw = MapDeskLayout.SLIDER_W;
        MapUi.inset(g, sx, sy, sw, 5, MapUi.ANDESITE_DEEP);
        int fill = Math.round((float) (this.host.size() - 1) / (MAX_SIZE - 1) * (sw - 2));
        g.fill(sx + 1, sy + 1, sx + 1 + fill, sy + 4, MapUi.BRASS);
        MapUi.bevel(g, sx + 1 + fill - 2, sy - 3, 5, 11, MapUi.BRASS, MapUi.BRASS_LIGHT, MapUi.BRASS_DARK);
        g.drawString(font, this.host.size() + " px", sx + sw + 6, sy - 1, MapUi.LABEL, false);
        // a dot as big as the brush on the parchment below
        int dot = Math.min(20, this.host.size());
        int cy = sy + 12 + 13;
        int cx = sx + sw / 2;
        g.fill(cx - dot / 2, cy - dot / 2, cx - dot / 2 + dot, cy - dot / 2 + dot, this.host.color());
    }

    boolean mouseClicked(MapDeskLayout layout, double mx, double my) {
        if (!this.covers(layout, mx, my)) {
            return false;
        }
        if (!this.usable()) {
            return true;
        }
        MapDeskLayout.Rect r = this.current(layout);
        double lx = mx - r.x(), ly = my - r.y();
        for (int i = 0; i < SWATCHES.length; ++i) {
            if (MapDeskLayout.swatch(i).contains(lx, ly)) {
                this.host.pickColor(SWATCHES[i]);
                return true;
            }
        }
        if (new MapDeskLayout.Rect(MapDeskLayout.COL_A - 3, MapDeskLayout.SLIDER_Y - 4, MapDeskLayout.SLIDER_W + 6, 13).contains(lx, ly)) {
            this.draggingSize = true;
            this.setSize(layout, mx);
            return true;
        }
        for (int i = 0; i < MARKERS.length; ++i) {
            if (MapDeskLayout.marker(i).contains(lx, ly)) {
                this.host.takeMarker(MARKERS[i]);
                return true;
            }
        }
        for (int i = 0; i < ACTION_ICONS.length; ++i) {
            if (MapDeskLayout.action(i).contains(lx, ly)) {
                switch (i) {
                    case 0 -> this.host.takeEyedropper();
                    case 1 -> this.host.undo();
                    case 2 -> this.host.zoom(-1);
                    case 3 -> this.host.zoom(1);
                    default -> this.host.showAll();
                }
                return true;
            }
        }
        if (new MapDeskLayout.Rect(MapDeskLayout.COL_B, MapDeskLayout.DONE_Y, MapDeskLayout.COL_W, MapDeskLayout.CELL).contains(lx, ly)) {
            this.host.done();
        }
        return true;
    }

    boolean mouseDragged(MapDeskLayout layout, double mx) {
        if (!this.draggingSize) {
            return false;
        }
        this.setSize(layout, mx);
        return true;
    }

    void mouseReleased() {
        this.draggingSize = false;
    }

    private void setSize(MapDeskLayout layout, double mx) {
        double x0 = this.current(layout).x() + MapDeskLayout.COL_A;
        double t = Math.max(0.0, Math.min(1.0, (mx - x0) / MapDeskLayout.SLIDER_W));
        this.host.setSize(1 + (int) Math.round(t * (MAX_SIZE - 1)));
    }

    List<Component> tooltip(MapDeskLayout layout, double mx, double my) {
        List<Component> lines = new ArrayList<>();
        if (!this.usable() || !this.covers(layout, mx, my)) {
            return lines;
        }
        MapDeskLayout.Rect r = this.current(layout);
        double lx = mx - r.x(), ly = my - r.y();
        for (int i = 0; i < SWATCHES.length; ++i) {
            if (MapDeskLayout.swatch(i).contains(lx, ly)) {
                lines.add(Component.translatable(SWATCH_KEYS[i]));
            }
        }
        if (new MapDeskLayout.Rect(MapDeskLayout.COL_A - 3, MapDeskLayout.SLIDER_Y - 4, MapDeskLayout.SLIDER_W + 6, 13).contains(lx, ly)) {
            lines.add(Component.translatable("starnav.panel.size_tip", this.host.size()));
        }
        for (int i = 0; i < MARKERS.length; ++i) {
            if (MapDeskLayout.marker(i).contains(lx, ly)) {
                lines.add(Component.translatable("starnav.marker." + MARKERS[i].id()));
                lines.add(Component.translatable("starnav.hint.marker").withStyle(ChatFormatting.GRAY));
            }
        }
        for (int i = 0; i < ACTION_ICONS.length; ++i) {
            if (MapDeskLayout.action(i).contains(lx, ly)) {
                lines.add(Component.translatable(ACTION_KEYS[i]));
                lines.add(Component.translatable(ACTION_HINTS[i]).withStyle(ChatFormatting.GRAY));
            }
        }
        if (new MapDeskLayout.Rect(MapDeskLayout.COL_B, MapDeskLayout.DONE_Y, MapDeskLayout.COL_W, MapDeskLayout.CELL).contains(lx, ly)) {
            lines.add(Component.translatable("starnav.hint.done").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
