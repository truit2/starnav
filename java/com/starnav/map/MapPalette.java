/*
 * Decompiled with CFR 0.152.
 */
package com.starnav.map;

public final class MapPalette {
    public static final byte BLANK = 0;
    public static final byte CHARCOAL = 1;
    public static final byte PATH = 2;
    public static final byte WATER = 3;
    public static final byte FOREST = 5;
    public static final byte GRASS = 6;
    public static final byte MOUNTAIN = 7;
    public static final byte SAND = 9;
    public static final byte MARKER = 10;
    public static final int[] COLORS = new int[]{-1385548, -13948382, -9745877, -12882267, -8408359, -13738700, -9530544, -9474202, -5658212, -2506633, -6079958, -791077};

    private MapPalette() {
    }

    public static int argb(int index) {
        if (index < 0 || index >= COLORS.length) {
            return COLORS[0];
        }
        return COLORS[index];
    }
}

