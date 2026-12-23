package com.starnav.client.screen;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where everything sits on the map screen, for a GUI of {@code w} x {@code h}: the parchment held over the world,
 * the column beside it with the pencil, the eraser and the two drawer tabs, and the drawers' open positions.
 * Pure logic so tests can check that nothing overlaps at the smallest GUI sizes.
 */
final class MapDeskLayout {
    record Rect(int x, int y, int w, int h) {
        int right() {
            return this.x + this.w;
        }

        int bottom() {
            return this.y + this.h;
        }

        boolean contains(double px, double py) {
            return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
        }

        boolean overlaps(Rect o) {
            return this.x < o.right() && o.x < this.right() && this.y < o.bottom() && o.y < this.bottom();
        }

        boolean inside(Rect o) {
            return this.x >= o.x && this.y >= o.y && this.right() <= o.right() && this.bottom() <= o.bottom();
        }

        Rect offset(int dx, int dy) {
            return new Rect(this.x + dx, this.y + dy, this.w, this.h);
        }
    }

    static final int MARGIN = 4;
    static final int COLUMN_W = 66;
    /** Room under the parchment for the player's hands. */
    static final int HANDS_H = 20;
    /** Torn edge plus aged band between the sheet's outline and the drawable area. */
    static final int EDGE = 9;
    static final int TAB_W = 58;
    static final int TAB_H = 24;
    /** Desk objects: pencil and eraser sprite sizes and the texel that is the drawing point. */
    static final int PENCIL_SIZE = 52;
    static final int PENCIL_HOT_X = 4;
    static final int PENCIL_HOT_Y = 47;
    static final int ERASER_W = 38;
    static final int ERASER_H = 26;
    static final int ERASER_HOT_X = 3;
    static final int ERASER_HOT_Y = 22;
    static final int COMPASS_TRAY = 80;
    /** Skin texels are drawn at least / at most this many GUI pixels big. */
    static final int ARM_SCALE_MIN = 5;
    static final int ARM_SCALE_MAX = 10;

    // Tool drawer contents, relative to the drawer's top-left corner.
    static final int TOOLS_W = 216;
    static final int TOOLS_H = 120;
    static final int SWATCH = 16;
    static final int CELL = 18;
    static final int COL_A = 6;
    static final int COL_B = 112;
    static final int COL_W = 98;
    static final int SWATCHES_Y = 18;
    static final int SIZE_LABEL_Y = 58;
    static final int SLIDER_Y = 74;
    static final int SLIDER_W = 60;
    static final int MARKERS_Y = 18;
    static final int VIEW_LABEL_Y = 62;
    static final int ACTIONS_Y = 74;
    static final int DONE_Y = 96;

    final int width;
    final int height;
    final Rect sheet;
    final Rect canvas;
    final int columnX;
    final Rect compassTab;
    final Rect toolsTab;
    final Rect pencil;
    final Rect eraser;
    final Rect compassTray;
    final Rect toolsTray;
    final Rect leftArm;
    final Rect rightArm;
    /** GUI pixels per skin texel for the arms, grows with the sheet. */
    final int armScale;

    MapDeskLayout(int width, int height) {
        this.width = width;
        this.height = height;
        this.columnX = width - MARGIN - COLUMN_W;
        int sx = MARGIN + 2;
        int sy = MARGIN + 2;
        this.sheet = new Rect(sx, sy, this.columnX - 6 - sx, height - HANDS_H - sy);
        this.canvas = new Rect(this.sheet.x + EDGE, this.sheet.y + EDGE, this.sheet.w - 2 * EDGE, this.sheet.h - 2 * EDGE);
        int tabX = this.columnX + (COLUMN_W - TAB_W) / 2;
        this.compassTab = new Rect(tabX, MARGIN + 4, TAB_W, TAB_H);
        this.toolsTab = new Rect(tabX, height - MARGIN - 4 - TAB_H, TAB_W, TAB_H);
        int top = this.compassTab.bottom() + 6;
        int bottom = this.toolsTab.y - 6;
        int stack = PENCIL_SIZE + 14 + ERASER_H;
        int y = top + Math.max(0, (bottom - top - stack) / 2);
        this.pencil = new Rect(this.columnX + (COLUMN_W - PENCIL_SIZE) / 2, y, PENCIL_SIZE, PENCIL_SIZE);
        this.eraser = new Rect(this.columnX + (COLUMN_W - ERASER_W) / 2, y + PENCIL_SIZE + 14, ERASER_W, ERASER_H);
        this.compassTray = new Rect(this.compassTab.x - COMPASS_TRAY, this.compassTab.y, COMPASS_TRAY, COMPASS_TRAY);
        this.toolsTray = new Rect(this.toolsTab.x - TOOLS_W, this.toolsTab.bottom() - TOOLS_H, TOOLS_W, TOOLS_H);
        int armTop = this.sheet.bottom() - EDGE + 1; // the thumbs rest on the rim, never on the drawing area
        this.armScale = Math.max(ARM_SCALE_MIN, Math.min(ARM_SCALE_MAX, this.sheet.w / 40));
        int armW = 4 * this.armScale;
        int inset = Math.max(12, this.sheet.w / 6);
        this.leftArm = new Rect(this.sheet.x + inset, armTop, armW, height - armTop);
        this.rightArm = new Rect(this.sheet.right() - inset - armW, armTop, armW, height - armTop);
    }

    /** The point inside a desk object that draws: the pencil's tip or the eraser's front corner. */
    static int[] hotspot(DeskHand.Held held) {
        return held == DeskHand.Held.ERASER ? new int[]{ERASER_HOT_X, ERASER_HOT_Y} : new int[]{PENCIL_HOT_X, PENCIL_HOT_Y};
    }

    /** Whether a point is on the pencil lying in its place: a thick line from tip to end, not its whole box. */
    boolean overPencil(double px, double py) {
        double ax = this.pencil.x + PENCIL_HOT_X + 0.5, ay = this.pencil.y + PENCIL_HOT_Y + 0.5;
        double bx = this.pencil.x + 47.5, by = this.pencil.y + 4.5;
        double vx = bx - ax, vy = by - ay;
        double t = Math.max(0, Math.min(1, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy)));
        return Math.hypot(px - (ax + t * vx), py - (ay + t * vy)) <= 6.5;
    }

    boolean overEraser(double px, double py) {
        return new Rect(this.eraser.x + 2, this.eraser.y + 2, ERASER_W - 4, ERASER_H - 4).contains(px, py);
    }

    /** The tool drawer's controls, relative to the drawer. Names are for tests and tooltips. */
    static Map<String, Rect> toolControls() {
        Map<String, Rect> m = new LinkedHashMap<>();
        for (int i = 0; i < 10; ++i) {
            m.put("swatch" + i, swatch(i));
        }
        m.put("slider", new Rect(COL_A, SLIDER_Y - 4, SLIDER_W, 13));
        for (int i = 0; i < 9; ++i) {
            m.put("marker" + i, marker(i));
        }
        for (int i = 0; i < 5; ++i) {
            m.put("action" + i, action(i));
        }
        m.put("done", new Rect(COL_B, DONE_Y, COL_W, CELL));
        return m;
    }

    static Rect swatch(int i) {
        return new Rect(COL_A + i % 5 * (SWATCH + 2) + 2, SWATCHES_Y + i / 5 * (SWATCH + 2), SWATCH, SWATCH);
    }

    static Rect marker(int i) {
        return new Rect(COL_B + i % 5 * (CELL + 2), MARKERS_Y + i / 5 * (CELL + 2), CELL, CELL);
    }

    /** Eyedropper, undo, zoom out, zoom in, show all. */
    static Rect action(int i) {
        return new Rect(COL_B + i * (CELL + 2), ACTIONS_Y, CELL, CELL);
    }
}
