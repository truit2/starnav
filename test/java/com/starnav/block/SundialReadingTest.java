package com.starnav.block;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SundialReadingTest {
    @Test
    void morning() {
        assertEquals(new SundialBlock.Reading("starnav.sundial.reading", "starnav.dir.w", "09:00"),
            SundialBlock.Reading.at(3000, 0, true, true));
    }

    @Test
    void exactNoon() {
        assertEquals("starnav.sundial.local_noon", SundialBlock.Reading.at(6000, 0, true, true).key());
    }

    @Test
    void afternoon() {
        assertEquals(new SundialBlock.Reading("starnav.sundial.reading", "starnav.dir.e", "15:00"),
            SundialBlock.Reading.at(9000, 0, true, true));
    }

    @Test
    void nightIncludesSunsetButNotSunrise() {
        assertEquals("starnav.sundial.night", SundialBlock.Reading.at(12000, 0, true, true).key());
        assertEquals("starnav.sundial.night", SundialBlock.Reading.at(18000, 0, true, true).key());
        assertEquals("starnav.sundial.night", SundialBlock.Reading.at(23999, 0, true, true).key());
        assertEquals("starnav.dir.w", SundialBlock.Reading.at(24000, 0, true, true).shadowKey());
    }

    @Test
    void xOffsetUsesDialPositionAndWrapsDays() {
        assertEquals(SundialBlock.Reading.at(6000, 0, true, true),
            SundialBlock.Reading.at(7000, 1500, true, true));
        assertEquals(SundialBlock.Reading.at(6000, 0, true, true),
            SundialBlock.Reading.at(5000, -1500, true, true));
        assertEquals("starnav.sundial.night", SundialBlock.Reading.at(0, 1500, true, true).key());
        assertEquals(SundialBlock.Reading.at(3000, 0, true, true),
            SundialBlock.Reading.at(27000, 0, true, true));
    }

    @Test
    void noSkyWinsEvenAtNoonOrNight() {
        assertEquals("starnav.sundial.no_sun", SundialBlock.Reading.at(6000, 0, true, false).key());
        assertEquals("starnav.sundial.no_sun", SundialBlock.Reading.at(18000, 0, true, false).key());
        assertEquals("starnav.sundial.no_sun", SundialBlock.Reading.at(6000, 0, false, true).key());
    }

    @Test
    void noonKeepsExistingInclusiveHundredTickWindow() {
        assertEquals("starnav.dir.w", SundialBlock.Reading.at(5899, 0, true, true).shadowKey());
        assertEquals("starnav.sundial.local_noon", SundialBlock.Reading.at(5900, 0, true, true).key());
        assertEquals("starnav.sundial.local_noon", SundialBlock.Reading.at(6100, 0, true, true).key());
        assertEquals("starnav.dir.e", SundialBlock.Reading.at(6101, 0, true, true).shadowKey());
    }

    @Test
    void clickDoesNotSendASecondReading() throws Exception {
        String source = Files.readString(Path.of("java/com/starnav/block/SundialBlock.java"));
        assertFalse(source.contains("displayClientMessage"), "A plain block click must not send an action-bar reading");
        assertFalse(source.contains("useWithoutItem"), "Inherit the plain block PASS interaction");
    }

    @Test
    void lookReadingHasAClientOnlyLayer() throws Exception {
        Path hud = Path.of("java/com/starnav/client/ClientSundialHud.java");
        assertTrue(Files.exists(hud), "Looking at a sundial needs a HUD layer");
        String source = Files.readString(hud);
        assertTrue(source.contains("Dist.CLIENT"));
        assertTrue(source.contains("RegisterGuiLayersEvent"));
        assertTrue(source.contains("mc.screen != null"));
        assertTrue(source.contains("mc.options.hideGui"));
        assertTrue(source.contains("isSpectator()"));
        assertTrue(source.contains("blockInteractionRange()"));
    }
}
