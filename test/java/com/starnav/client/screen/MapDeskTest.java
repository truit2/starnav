package com.starnav.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Pure logic of the map table: what the hand holds, layout, radial menu, shapes, fill and undo. */
class MapDeskTest {
    private static final int[][] GUI_SIZES = {{427, 240}, {480, 270}, {640, 360}, {960, 540}};

    // ---------------------------------------------------------------- hand

    @Test
    void takeAndPutBack() {
        DeskHand hand = new DeskHand();
        assertEquals(DeskHand.Held.EMPTY, hand.held());
        assertEquals(DeskHand.Change.TOOK, hand.clickPlace(DeskHand.Held.PENCIL));
        assertTrue(hand.holding(DeskHand.Held.PENCIL));
        assertFalse(hand.onDesk(DeskHand.Held.PENCIL));
        assertTrue(hand.onDesk(DeskHand.Held.ERASER));
        assertEquals(DeskHand.Change.PUT_BACK, hand.clickPlace(DeskHand.Held.PENCIL), "clicking the dashed outline puts it back");
        assertEquals(DeskHand.Held.EMPTY, hand.held());
        assertEquals(DeskHand.Change.NONE, hand.putBack());
    }

    @Test
    void takingTheOtherToolReturnsTheFirst() {
        DeskHand hand = new DeskHand();
        hand.clickPlace(DeskHand.Held.PENCIL);
        assertEquals(DeskHand.Change.SWAPPED, hand.clickPlace(DeskHand.Held.ERASER));
        assertTrue(hand.onDesk(DeskHand.Held.PENCIL), "pencil is back in its place");
        assertTrue(hand.holding(DeskHand.Held.ERASER));
        assertEquals(DeskHand.Change.SWAPPED, hand.take(DeskHand.Held.MARKER));
        assertTrue(hand.onDesk(DeskHand.Held.ERASER) && hand.onDesk(DeskHand.Held.PENCIL));
        assertEquals(DeskHand.Change.NONE, hand.take(DeskHand.Held.MARKER));
    }

    // ---------------------------------------------------------------- layout

    @Test
    void layoutFitsWithoutOverlaps() {
        for (int[] size : GUI_SIZES) {
            MapDeskLayout l = new MapDeskLayout(size[0], size[1]);
            MapDeskLayout.Rect screen = new MapDeskLayout.Rect(0, 0, size[0], size[1]);
            String at = " at " + size[0] + "x" + size[1];
            Map<String, MapDeskLayout.Rect> fixed = new HashMap<>();
            fixed.put("sheet", l.sheet);
            fixed.put("compass tab", l.compassTab);
            fixed.put("tools tab", l.toolsTab);
            fixed.put("pencil", l.pencil);
            fixed.put("eraser", l.eraser);
            for (Map.Entry<String, MapDeskLayout.Rect> e : fixed.entrySet()) {
                assertTrue(e.getValue().inside(screen), e.getKey() + " is off screen" + at);
                for (Map.Entry<String, MapDeskLayout.Rect> o : fixed.entrySet()) {
                    if (e.getKey().compareTo(o.getKey()) < 0) {
                        assertFalse(e.getValue().overlaps(o.getValue()), e.getKey() + " overlaps " + o.getKey() + at);
                    }
                }
            }
            assertTrue(l.canvas.inside(l.sheet));
            assertTrue(l.canvas.w() >= 300 && l.canvas.h() >= 190, "drawing area too small" + at);
            assertTrue(l.compassTray.inside(screen) && l.toolsTray.inside(screen), "drawer off screen" + at);
            assertFalse(l.compassTray.overlaps(l.toolsTray), "the two drawers overlap" + at);
            for (MapDeskLayout.Rect arm : List.of(l.leftArm, l.rightArm)) {
                assertFalse(arm.overlaps(l.canvas), "a hand covers the drawing area" + at);
                assertFalse(arm.overlaps(l.pencil) || arm.overlaps(l.eraser) || arm.overlaps(l.toolsTab), "a hand covers a tool" + at);
                assertTrue(arm.overlaps(l.sheet), "a hand does not hold the sheet" + at);
            }
        }
    }

    @Test
    void toolDrawerControlsFitAndDoNotOverlap() {
        MapDeskLayout.Rect inner = new MapDeskLayout.Rect(4, 4, MapDeskLayout.TOOLS_W - 8, MapDeskLayout.TOOLS_H - 8);
        Map<String, MapDeskLayout.Rect> c = MapDeskLayout.toolControls();
        for (Map.Entry<String, MapDeskLayout.Rect> e : c.entrySet()) {
            assertTrue(e.getValue().inside(inner), e.getKey() + " sticks out of the drawer");
            for (Map.Entry<String, MapDeskLayout.Rect> o : c.entrySet()) {
                if (e.getKey().compareTo(o.getKey()) < 0) {
                    assertFalse(e.getValue().overlaps(o.getValue()), e.getKey() + " overlaps " + o.getKey());
                }
            }
        }
    }

    @Test
    void deskObjectHitShapes() {
        MapDeskLayout l = new MapDeskLayout(427, 240);
        MapDeskLayout.Rect p = l.pencil;
        assertTrue(l.overPencil(p.x() + MapDeskLayout.PENCIL_HOT_X, p.y() + MapDeskLayout.PENCIL_HOT_Y), "the tip");
        assertTrue(l.overPencil(p.x() + 26, p.y() + 26), "the middle");
        assertFalse(l.overPencil(p.x() + 2, p.y() + 2), "empty corner of the box");
        assertTrue(l.overEraser(l.eraser.x() + 10, l.eraser.y() + 15));
        assertFalse(l.overEraser(l.pencil.x() + 26, l.pencil.y() + 26));
    }

    // ---------------------------------------------------------------- radial

    @Test
    void radialPicksSectors() {
        assertNull(MapRadial.pick(0, 0), "centre cancels");
        assertNull(MapRadial.pick(5, -5), "still the centre");
        for (int ring = 0; ring < 2; ++ring) {
            int n = ring == 0 ? MapRadial.SHAPES.length : MapRadial.TIPS.length;
            for (int i = 0; i < n; ++i) {
                int[] s = MapRadial.slot(ring, i);
                MapRadial.Pick p = MapRadial.pick(s[0], s[1]);
                assertEquals(ring, p.ring());
                assertEquals(i, p.index(), "slot " + ring + "/" + i);
            }
        }
        assertEquals(new MapRadial.Pick(0, 0), MapRadial.pick(0, -25), "straight up is freehand");
        assertEquals(1, MapRadial.pick(200, 0).ring(), "far out still picks a tip");
    }

    @Test
    void radialStaysOnScreen() {
        int[][] points = {{0, 0}, {427, 240}, {5, 235}, {420, 3}, {200, 120}};
        for (int[] p : points) {
            int[] c = MapRadial.clampCentre(p[0], p[1], 427, 240);
            assertTrue(c[0] - MapRadial.REACH >= 0 && c[0] + MapRadial.REACH <= 427);
            assertTrue(c[1] - MapRadial.REACH >= 0 && c[1] + MapRadial.REACH + MapRadial.LABEL_GAP <= 240);
        }
        assertEquals(200, MapRadial.clampCentre(200, 100, 427, 240)[0]);
    }

    // ---------------------------------------------------------------- shapes

    private static Set<Long> collect(java.util.function.Consumer<MapShapes.Sink> f) {
        Set<Long> out = new HashSet<>();
        f.accept((x, y) -> out.add(((long) x << 32) | (y & 0xFFFFFFFFL)));
        return out;
    }

    private static long k(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    @Test
    void lineIsContinuousAndEndsOnBothPoints() {
        Set<Long> line = collect(s -> MapShapes.line(0, 0, 10, 4, s));
        assertTrue(line.contains(k(0, 0)) && line.contains(k(10, 4)));
        assertEquals(11, line.size(), "one pixel per column for a flat line");
        assertEquals(collect(s -> MapShapes.line(10, 4, 0, 0, s)).size(), line.size());
    }

    @Test
    void rectangles() {
        Set<Long> outline = collect(s -> MapShapes.rectOutline(5, 5, 0, 0, s));
        assertEquals(20, outline.size(), "6x6 frame has 20 pixels");
        assertFalse(outline.contains(k(2, 2)));
        Set<Long> filled = collect(s -> MapShapes.rectFilled(0, 0, 5, 5, s));
        assertEquals(36, filled.size());
        assertEquals(1, collect(s -> MapShapes.rectOutline(3, 3, 3, 3, s)).size());
    }

    @Test
    void ellipsesStayInTheirBoxAndAreSymmetric() {
        Set<Long> filled = collect(s -> MapShapes.ellipseFilled(0, 0, 20, 10, s));
        Set<Long> rim = collect(s -> MapShapes.ellipseOutline(0, 0, 20, 10, s));
        for (long p : filled) {
            int x = (int) (p >> 32), y = (int) p;
            assertTrue(x >= 0 && x <= 20 && y >= 0 && y <= 10);
            assertTrue(filled.contains(k(20 - x, y)) && filled.contains(k(x, 10 - y)), "symmetric");
        }
        assertTrue(filled.containsAll(rim));
        assertTrue(rim.size() < filled.size());
        assertTrue(filled.contains(k(10, 5)) && !rim.contains(k(10, 5)), "hollow outline");
        assertTrue(rim.contains(k(0, 5)) && rim.contains(k(20, 5)) && rim.contains(k(10, 0)) && rim.contains(k(10, 10)), "touches the box");
        assertFalse(filled.contains(k(0, 0)), "corners stay empty");
        assertEquals(1, collect(s -> MapShapes.ellipseFilled(4, 4, 4, 4, s)).size());
    }

    @Test
    void stampKeepsTheOldBrushFootprint() {
        assertEquals(1, collect(s -> MapShapes.stamp(MapShapes.Tip.HARD_SQUARE, 1, 0, 0, s)).size());
        assertEquals(9, collect(s -> MapShapes.stamp(MapShapes.Tip.HARD_SQUARE, 2, 0, 0, s)).size());
        assertEquals(25, collect(s -> MapShapes.stamp(MapShapes.Tip.HARD_SQUARE, 5, 0, 0, s)).size());
        assertEquals(collect(s -> MapShapes.stamp(MapShapes.Tip.TEXTURED, 9, 3, 3, s)), collect(s -> MapShapes.stamp(MapShapes.Tip.TEXTURED, 9, 3, 3, s)), "textured tip repeats exactly (preview = result)");
    }

    @Test
    void fillIsBoundedByBoxWallsAndLimit() {
        // an empty, endless canvas: the fill may only cover the box
        Set<Long> open = collect(s -> MapShapes.floodFill((x, y) -> 0, 5, 5, 0, 0, 99, 49, MapShapes.FILL_LIMIT, s));
        assertEquals(100 * 50, open.size());
        // a closed square wall: only its inside is filled
        Set<Long> wall = collect(s -> MapShapes.rectOutline(10, 10, 20, 20, s));
        MapShapes.Reader reader = (x, y) -> wall.contains(k(x, y)) ? 1 : 0;
        Set<Long> inside = collect(s -> MapShapes.floodFill(reader, 15, 15, 0, 0, 99, 99, MapShapes.FILL_LIMIT, s));
        assertEquals(9 * 9, inside.size());
        // the hard limit stops a huge fill
        Set<Long> limited = collect(s -> MapShapes.floodFill((x, y) -> 0, 0, 0, 0, 0, 999, 999, 1000, s));
        assertEquals(1000, limited.size());
        // a start outside the box does nothing
        assertEquals(0, MapShapes.floodFill((x, y) -> 0, -1, 0, 0, 0, 9, 9, 100, (x, y) -> {
        }));
    }

    @Test
    void maskSpansMatchPixels() {
        MapShapes.Mask m = new MapShapes.Mask(-5, -5, 5, 5);
        MapShapes.ellipseFilled(-4, -3, 4, 3, m);
        m.set(100, 100); // outside: dropped
        int[] total = {0};
        m.forEachSpan((x0, x1, y) -> total[0] += x1 - x0);
        assertEquals(m.count(), total[0]);
        assertFalse(m.get(100, 100));
    }

    // ---------------------------------------------------------------- undo

    @Test
    void undoRestoresOneStepAtATime() {
        Map<Long, Integer> canvas = new HashMap<>();
        MapUndo undo = new MapUndo();
        MapUndo.Canvas c = (x, y, color) -> canvas.put(k(x, y), color);
        // step 1: two pixels
        undo.begin();
        undo.pixel(1, 1, 0);
        canvas.put(k(1, 1), 7);
        undo.pixel(2, 1, 0);
        canvas.put(k(2, 1), 7);
        undo.end();
        // step 2: overwrite one of them twice
        undo.begin();
        undo.pixel(1, 1, 7);
        canvas.put(k(1, 1), 9);
        undo.pixel(1, 1, 9);
        canvas.put(k(1, 1), 3);
        undo.end();
        // an empty step is not kept
        undo.begin();
        undo.end();
        assertEquals(2, undo.size());
        assertTrue(undo.undo(c));
        assertEquals(7, canvas.get(k(1, 1)), "first old colour of the step is restored");
        assertTrue(undo.undo(c));
        assertEquals(0, canvas.get(k(1, 1)));
        assertEquals(0, canvas.get(k(2, 1)));
        assertFalse(undo.undo(c));
    }

    @Test
    void undoRunsMarkerActionsAndDropsOldSteps() {
        MapUndo undo = new MapUndo();
        int[] counter = {0};
        undo.begin();
        undo.action(() -> counter[0]++);
        undo.end();
        undo.undo((x, y, color) -> {
        });
        assertEquals(1, counter[0]);
        for (int i = 0; i < MapUndo.MAX_STEPS + 10; ++i) {
            undo.begin();
            undo.pixel(i, 0, 0);
            undo.end();
        }
        assertEquals(MapUndo.MAX_STEPS, undo.size());
    }
}
