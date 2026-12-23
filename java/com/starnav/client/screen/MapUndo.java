package com.starnav.client.screen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Undo steps for the map editor, kept only while the screen is open. One step = one stroke, shape, fill or
 * marker change. Each step remembers the old colour of every pixel it touched. Pure logic.
 */
final class MapUndo {
    static final int MAX_STEPS = 40;
    /** Total remembered pixels over all steps; the oldest steps are dropped beyond this. */
    static final int MAX_PIXELS = 1_500_000;

    interface Canvas {
        void set(int x, int y, int color);
    }

    private static final class Step {
        long[] keys = new long[0];
        int[] colors = new int[0];
        final List<Runnable> undoActions = new ArrayList<>();
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private Map<Long, Integer> building;
    private List<Runnable> buildingActions;
    private int pixels;

    void begin() {
        if (this.building == null) {
            this.building = new HashMap<>();
            this.buildingActions = new ArrayList<>();
        }
    }

    boolean recording() {
        return this.building != null;
    }

    /** Call before a pixel changes; only its first old colour in a step is kept. */
    void pixel(int x, int y, int oldColor) {
        if (this.building != null) {
            this.building.putIfAbsent(((long) x << 32) | (y & 0xFFFFFFFFL), oldColor);
        }
    }

    /** A non-pixel change (a marker) and how to take it back. */
    void action(Runnable undo) {
        if (this.building != null) {
            this.buildingActions.add(undo);
        }
    }

    void end() {
        if (this.building == null) {
            return;
        }
        if (!this.building.isEmpty() || !this.buildingActions.isEmpty()) {
            Step step = new Step();
            step.keys = new long[this.building.size()];
            step.colors = new int[this.building.size()];
            int i = 0;
            for (Map.Entry<Long, Integer> e : this.building.entrySet()) {
                step.keys[i] = e.getKey();
                step.colors[i++] = e.getValue();
            }
            step.undoActions.addAll(this.buildingActions);
            this.steps.push(step);
            this.pixels += step.keys.length;
            while (this.steps.size() > MAX_STEPS || (this.pixels > MAX_PIXELS && this.steps.size() > 1)) {
                this.pixels -= this.steps.removeLast().keys.length;
            }
        }
        this.building = null;
        this.buildingActions = null;
    }

    int size() {
        return this.steps.size();
    }

    boolean undo(Canvas canvas) {
        Step step = this.steps.poll();
        if (step == null) {
            return false;
        }
        this.pixels -= step.keys.length;
        for (int i = 0; i < step.keys.length; ++i) {
            canvas.set((int) (step.keys[i] >> 32), (int) step.keys[i], step.colors[i]);
        }
        for (int i = step.undoActions.size() - 1; i >= 0; --i) {
            step.undoActions.get(i).run();
        }
        return true;
    }
}
