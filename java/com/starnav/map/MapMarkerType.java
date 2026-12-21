/*
 * Decompiled with CFR 0.152.
 */
package com.starnav.map;

public enum MapMarkerType {
    BIRCH("birch", -6896540),
    SPRUCE("spruce", -13870040),
    OAK("oak", -10578890),
    DARK_OAK("dark_oak", -13349334),
    ROCK("rock", -9409440),
    HOUSE("house", -5488088),
    DANGER("danger", -4904929),
    CAMP("camp", -3704274),
    WATER_SOURCE("water_source", -14130532);

    private final String id;
    public final int swatchColor;

    private MapMarkerType(String id, int swatchColor) {
        this.id = id;
        this.swatchColor = swatchColor;
    }

    public String id() {
        return this.id;
    }

    public String labelKey() {
        return "starnav.marker." + this.id;
    }

    public boolean isTree() {
        return this == BIRCH || this == SPRUCE || this == OAK || this == DARK_OAK;
    }

    public static MapMarkerType byId(String id) {
        for (MapMarkerType t : MapMarkerType.values()) {
            if (!t.id.equals(id)) continue;
            return t;
        }
        return SPRUCE;
    }
}

