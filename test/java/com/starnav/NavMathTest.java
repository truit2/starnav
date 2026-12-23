package com.starnav;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NavMathTest {
    private static final double EPSILON = 1.0e-9;

    // World navigation rule: spawn is 45 degrees; north (-Z) gains 1 degree / 100 blocks.
    @ParameterizedTest
    @CsvSource({"0,45", "-100,46", "100,44", "-390,48.9", "4500,0",
            "10000,-55", "-10000,145"})
    void latitudeTracksNorthAndSouth(double z, double expected) {
        assertEquals(expected, NavMath.latitudeDeg(z), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"0,45", "-390,48.9", "100,44", "4299,2.01", "4300,2",
            "4301,2", "10000,2", "-4299,87.99", "-4300,88", "-4301,88", "-10000,88"})
    void polarisAltitudeRespectsBothClamps(double z, double expected) {
        assertEquals(expected, NavMath.polarisAltitudeDeg(z), EPSILON);
    }

    // 0 = sunrise (06:00), 6000 = overhead, 12000 = sunset, 18000 = midnight.
    @ParameterizedTest
    @CsvSource({"0,0", "3000,45", "6000,90", "9000,45", "12000,0",
            "15000,-45", "18000,-90", "21000,-45", "24000,0",
            "30000,90", "-6000,-90", "-24000,0"})
    void sunAltitudeFollowsDailySkyArc(long ticks, double expected) {
        assertEquals(expected, NavMath.sunAltitudeDeg(ticks), EPSILON);
    }

    // Azimuth is east (90) during the morning and west (270) during the afternoon.
    // At the zenith azimuth is undefined, so deliberately do not specify tick 6000.
    @ParameterizedTest
    @CsvSource({"0,90", "3000,90", "5999,90", "6001,270",
            "9000,270", "12000,270", "27000,90", "-15000,270"})
    void sunAzimuthRisesEastAndSetsWest(long ticks, double expected) {
        assertEquals(expected, NavMath.sunAzimuthDeg(ticks), EPSILON);
    }

    // Instrument night excludes the twilight endpoints.
    @ParameterizedTest
    @CsvSource({"0,false", "12800,false", "12801,true", "18000,true",
            "23199,true", "23200,false", "24000,false",
            "36800,false", "36801,true", "-800,false", "-801,true"})
    void nightHasExclusiveTwilightBoundaries(long ticks, boolean expected) {
        assertEquals(expected, NavMath.isNight(ticks));
    }

    // Minecraft yaw: 0 south, 90 west, 180 north, -90 east.
    @ParameterizedTest
    @CsvSource({"0,180", "90,270", "180,0", "-180,0", "-90,90",
            "270,90", "360,180", "-360,180", "540,0", "-540,0", "22.5,202.5"})
    void compassConvertsMinecraftYaw(float yaw, double expected) {
        assertEquals(expected, NavMath.compassHeading(yaw), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"350,10,20", "10,350,20", "359,1,2", "0,360,0",
            "0,180,180", "90,270,180", "725,355,10", "-10,10,20",
            "45,45,0", "12.5,347.5,25"})
    void headingDifferenceTakesShortestArc(double first, double second, double expected) {
        assertEquals(expected, NavMath.headingDiff(first, second), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"0,n", "45,ne", "90,e", "135,se", "180,s", "225,sw", "270,w", "315,nw",
            "22.499,n", "22.5,ne", "67.5,e", "112.5,se", "157.5,s",
            "202.5,sw", "247.5,w", "292.5,nw", "337.499,nw", "337.5,n",
            "359.999,n", "360,n"})
    void cardinalKeysCoverEightDirectionsAndSectorEdges(double heading, String direction) {
        assertEquals("starnav.dir." + direction, NavMath.cardinalKey(heading));
    }

    @ParameterizedTest
    @CsvSource({"0,06:00", "1,06:00", "16,06:00", "17,06:01",
            "1000,07:00", "6000,12:00", "12000,18:00", "17999,23:59",
            "18000,00:00", "23000,05:00", "23999,05:59", "24000,06:00",
            "30000,12:00", "-1,05:59", "-6000,00:00"})
    void approximateClockUsesSixAmOriginAndWraps(long ticks, String expected) {
        assertEquals(expected, NavMath.approxTime(ticks));
    }

    // 360 degrees (36000 blocks) east or west returns to the reference meridian.
    // Partial-longitude direction is intentionally not specified here: see PR bug report.
    @ParameterizedTest
    @CsvSource({"6000,0,6000", "30000,0,6000", "-18000,0,6000",
            "6000,36000,6000", "6000,-36000,6000", "0,72000,0", "-1,-72000,23999"})
    void localTimeWrapsAtReferenceMeridianAndFullEastWestCircuits(
            long worldTicks, double x, long expected) {
        assertEquals(expected, NavMath.localApparentDayTime(worldTicks, x));
    }

    @ParameterizedTest
    @CsvSource({"6000,0,0,true", "5999,0,0,false", "6001,0,0,false",
            "5899,0,100,false", "5900,0,100,true", "6000,0,100,true",
            "6100,0,100,true", "6101,0,100,false", "30000,0,100,true",
            "-18000,0,100,true", "6000,36000,100,true", "6000,-36000,100,true",
            "23999,0,6000,false", "0,0,6000,true", "18000,0,11999,false",
            "18000,0,12000,true"})
    void localNoonWindowIsInclusiveAndUsesCircularTime(
            long ticks, double x, long window, boolean expected) {
        assertEquals(expected, NavMath.isLocalApparentNoon(ticks, x, window));
    }

}
