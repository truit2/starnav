package com.starnav.client.screen;

/**
 * What the player holds on the map table. Pencil and eraser are objects with a fixed place beside the
 * parchment; taking one puts the other back, clicking its empty place puts it back. Marker and eyedropper
 * come from the tool drawer. Pure logic, no Minecraft classes.
 */
final class DeskHand {
    enum Held {
        EMPTY, PENCIL, ERASER, MARKER, EYEDROPPER;

        boolean isDeskObject() {
            return this == PENCIL || this == ERASER;
        }
    }

    /** What happened, so the screen can play the matching sound. */
    enum Change { NONE, TOOK, SWAPPED, PUT_BACK }

    private Held held = Held.EMPTY;

    Held held() {
        return this.held;
    }

    boolean holding(Held tool) {
        return this.held == tool;
    }

    /** Whether the object lies in its place (false while it is in the hand). */
    boolean onDesk(Held object) {
        return this.held != object;
    }

    /** A click on an object's place: takes it, or puts it back when it is already in the hand. */
    Change clickPlace(Held object) {
        return this.held == object ? this.putBack() : this.take(object);
    }

    Change take(Held tool) {
        if (tool == Held.EMPTY) {
            return this.putBack();
        }
        if (this.held == tool) {
            return Change.NONE;
        }
        Held before = this.held;
        this.held = tool;
        return before == Held.EMPTY ? Change.TOOK : Change.SWAPPED;
    }

    Change putBack() {
        if (this.held == Held.EMPTY) {
            return Change.NONE;
        }
        this.held = Held.EMPTY;
        return Change.PUT_BACK;
    }
}
