/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 */
package com.starnav;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class NavMath {
    public static final double BLOCKS_PER_DEGREE = 100.0;
    public static final double BASE_LATITUDE = 45.0;
    public static final double BLOCKS_PER_DEGREE_LONGITUDE = 100.0;
    public static final double TICKS_PER_DEGREE_LONGITUDE = 66.66666666666667;

    private NavMath() {
    }

    public static double latitudeDeg(double z) {
        return 45.0 - z / 100.0;
    }

    public static double polarisAltitudeDeg(double z) {
        return Mth.clamp((double)NavMath.latitudeDeg(z), (double)2.0, (double)88.0);
    }

    public static double sunAltitudeDeg(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        double angle = (double)t * 0.015;
        if (angle <= 90.0) {
            return angle;
        }
        if (angle <= 270.0) {
            return 180.0 - angle;
        }
        return angle - 360.0;
    }

    public static double sunAzimuthDeg(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t <= 6000L ? 90.0 : 270.0;
    }

    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t > 12800L && t < 23200L;
    }

    public static double sunAltitudeDeg(Level level) {
        return NavMath.sunAltitudeDeg(level.getDayTime());
    }

    public static double sunAzimuthDeg(Level level) {
        return NavMath.sunAzimuthDeg(level.getDayTime());
    }

    public static boolean isNight(Level level) {
        return NavMath.isNight(level.getDayTime());
    }

    public static boolean canSeeSky(Level level, Player player) {
        return level.canSeeSky(player.blockPosition().above());
    }

    public static double compassHeading(float yaw) {
        return ((double)yaw % 360.0 + 360.0 + 180.0) % 360.0;
    }

    public static double headingDiff(double a, double b) {
        double d = Math.abs(a - b) % 360.0;
        return d > 180.0 ? 360.0 - d : d;
    }

    public static String cardinalKey(double heading) {
        String[] keys = new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        int idx = (int)Math.floor((heading + 22.5) % 360.0 / 45.0);
        return "starnav.dir." + keys[idx];
    }

    public static String approxTime(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        int totalMinutes = (int)((double)t / 24000.0 * 1440.0) + 360;
        return String.format("%02d:%02d", (totalMinutes %= 1440) / 60, totalMinutes % 60);
    }

    public static long localApparentDayTime(long worldDayTime, double x) {
        long offset = Math.round(x / 100.0 * 66.66666666666667);
        return Math.floorMod(worldDayTime - offset, 24000L);
    }

    public static boolean isLocalApparentNoon(long worldDayTime, double x, long windowTicks) {
        long local = NavMath.localApparentDayTime(worldDayTime, x);
        long diff = Math.min(Math.abs(local - 6000L), 24000L - Math.abs(local - 6000L));
        return diff <= windowTicks;
    }

    public static String referenceTime(long worldDayTime) {
        return NavMath.approxTime(worldDayTime);
    }
}

