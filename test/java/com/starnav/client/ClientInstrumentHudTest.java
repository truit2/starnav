package com.starnav.client;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClientInstrumentHudTest {
    private void caption(double z, String expected) {
        String actual = ClientInstrumentHud.astrolabeCaption(z);
        System.out.println("Z=" + z + ": " + actual + " (expected " + expected + ")");
        assertEquals(expected, actual);
    }

    @Test void origin() { caption(0, "45° N"); }
    @Test void northOfOrigin() { caption(-600, "51° N"); }
    @Test void positiveZCanStillBeNorth() { caption(1000, "35° N"); }
    @Test void equator() { caption(4500, "0° N"); }
    @Test void southernHemisphere() { caption(4600, "1° S"); }
    @Test void justNorthOfEquator() { caption(4499, "0° N"); }
    @Test void justSouthOfEquator() { caption(4501, "0° S"); }

    // Source-level contracts: these deliberately do not bootstrap a game client.
    @Test void chronometerDoesNotSendAnotherReading() throws Exception {
        String source = Files.readString(Path.of("java/com/starnav/item/ChronometerItem.java"));
        assertFalse(source.contains("displayClientMessage"));
    }

    @Test void astrolabeDoesNotRepeatHudNightHint() throws Exception {
        String source = Files.readString(Path.of("java/com/starnav/item/AstrolabeItem.java"));
        assertFalse(source.contains("starnav.astrolabe.need_night"));
        assertTrue(source.contains("if (!NavMath.isNight(level))"));
    }

    @Test void astrolabeKeepsNonHudDiagnostics() throws Exception {
        String source = Files.readString(Path.of("java/com/starnav/item/AstrolabeItem.java"));
        for (String key : new String[]{"no_sky", "blocked", "stand_still"}) {
            assertTrue(source.contains("starnav.astrolabe." + key), key);
        }
    }
}
