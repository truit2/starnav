package com.starnav.client.screen;

/**
 * Geometry of the pencil's radial menu: an inner ring of shapes and an outer ring of brush tips around the
 * point where the right button went down. Pure logic, no Minecraft classes.
 */
final class MapRadial {
    static final MapShapes.Shape[] SHAPES = MapShapes.Shape.values();
    static final MapShapes.Tip[] TIPS = MapShapes.Tip.values();
    /** Release closer than this to the centre cancels. */
    static final int DEAD = 11;
    /** Inner ring of shapes ends here; farther out is the ring of tips. */
    static final int SPLIT = 42;
    static final int INNER_R = 29;
    static final int OUTER_R = 55;
    static final int BUTTON = 20;
    /** Room the whole menu needs around its centre, label below included. */
    static final int REACH = OUTER_R + BUTTON / 2 + 2;
    static final int LABEL_GAP = 14;

    /** A picked entry: ring 0 = shapes, 1 = tips; null means cancel. */
    record Pick(int ring, int index) {
    }

    private MapRadial() {
    }

    /** Angle in degrees, 0 at the top, clockwise. */
    static double angle(double dx, double dy) {
        double a = Math.toDegrees(Math.atan2(dx, -dy));
        return a < 0 ? a + 360 : a;
    }

    static Pick pick(double dx, double dy) {
        double r = Math.hypot(dx, dy);
        if (r < DEAD) {
            return null;
        }
        int ring = r < SPLIT ? 0 : 1;
        int n = ring == 0 ? SHAPES.length : TIPS.length;
        double offset = ring == 0 ? 0 : 45;
        double step = 360.0 / n;
        int index = (int) Math.floor(((angle(dx, dy) - offset + step / 2 + 720) % 360) / step) % n;
        return new Pick(ring, index);
    }

    /** Centre of entry {@code index} on ring {@code ring}, relative to the menu centre. */
    static int[] slot(int ring, int index) {
        int n = ring == 0 ? SHAPES.length : TIPS.length;
        double offset = ring == 0 ? 0 : 45;
        double a = Math.toRadians(offset + index * 360.0 / n);
        int r = ring == 0 ? INNER_R : OUTER_R;
        return new int[]{(int) Math.round(Math.sin(a) * r), (int) Math.round(-Math.cos(a) * r)};
    }

    /** Keeps the whole menu and its label on screen. */
    static int[] clampCentre(int x, int y, int screenW, int screenH) {
        int cx = Math.max(REACH, Math.min(screenW - REACH, x));
        int cy = Math.max(REACH, Math.min(screenH - REACH - LABEL_GAP, y));
        return new int[]{cx, cy};
    }
}
