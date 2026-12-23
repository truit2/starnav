package com.starnav.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starnav.menu.MapTransferMenu;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The workbench must fit the smallest GUI Minecraft allows (854x480 at scale 2 = 427x240) without overlaps. */
class MapTransferLayoutTest {
    private static final int SMALLEST_GUI_W = 427;
    private static final int SMALLEST_GUI_H = 240;

    private static int constant(String name) throws Exception {
        Field f = MapTransferScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(null);
    }

    private static int[] rect(String name) throws Exception {
        Field f = MapTransferScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return (int[]) f.get(null);
    }

    private static Map<String, int[]> areas() throws Exception {
        Map<String, int[]> areas = new LinkedHashMap<>();
        for (String name : List.of("RECT", "CIRCLE", "LASSO", "SRC_OUT", "SRC_FIT", "SRC_IN", "DST_OUT", "DST_FIT", "DST_IN", "APPLY", "SWAP")) {
            areas.put(name, rect(name));
        }
        int canvasY = constant("CANVAS_Y");
        int w = constant("CANVAS_W");
        int h = constant("CANVAS_H");
        // canvases with their 3 px wooden frame
        areas.put("source canvas", new int[]{constant("LEFT_X") - 3, canvasY - 3, w + 6, h + 6});
        areas.put("target canvas", new int[]{constant("RIGHT_X") - 3, canvasY - 3, w + 6, h + 6});
        // slots with their 3 px brass frame, inventory with its 1 px inset
        areas.put("source slot", new int[]{MapTransferMenu.SOURCE_X - 3, MapTransferMenu.MAP_SLOT_Y - 3, 22, 22});
        areas.put("target slot", new int[]{MapTransferMenu.TARGET_X - 3, MapTransferMenu.MAP_SLOT_Y - 3, 22, 22});
        areas.put("inventory", new int[]{MapTransferMenu.INVENTORY_X - 1, MapTransferMenu.INVENTORY_Y - 1, 9 * 18, MapTransferMenu.HOTBAR_Y + 17 - MapTransferMenu.INVENTORY_Y + 1});
        return areas;
    }

    @Test
    void screenFitsTheSmallestGui() throws Exception {
        int w = constant("IMAGE_W");
        int h = constant("IMAGE_H");
        System.out.println("workbench " + w + "x" + h + " in a " + SMALLEST_GUI_W + "x" + SMALLEST_GUI_H + " GUI");
        assertTrue(w <= SMALLEST_GUI_W && h <= SMALLEST_GUI_H, "workbench " + w + "x" + h + " is larger than " + SMALLEST_GUI_W + "x" + SMALLEST_GUI_H);
    }

    @Test
    void everyAreaIsInsideTheScreen() throws Exception {
        int w = constant("IMAGE_W");
        int h = constant("IMAGE_H");
        for (Map.Entry<String, int[]> e : areas().entrySet()) {
            int[] r = e.getValue();
            assertTrue(r[0] >= 4 && r[1] >= 4 && r[0] + r[2] <= w - 4 && r[1] + r[3] <= h - 4, e.getKey() + " leaves the casing");
        }
    }

    @Test
    void noAreasOverlap() throws Exception {
        List<Map.Entry<String, int[]>> list = new ArrayList<>(areas().entrySet());
        for (int i = 0; i < list.size(); ++i) {
            for (int j = i + 1; j < list.size(); ++j) {
                int[] a = list.get(i).getValue();
                int[] b = list.get(j).getValue();
                boolean overlap = a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
                assertFalse(overlap, list.get(i).getKey() + " overlaps " + list.get(j).getKey());
            }
        }
    }
}
