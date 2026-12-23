package com.starnav.client.screen;

import java.util.ArrayDeque;
import java.util.BitSet;

/** Pure rasterising for the map pencil: brush tips, lines, rectangles, ellipses and a bounded fill. */
final class MapShapes {
    enum Shape {
        FREEHAND("freehand"), LINE("line"), RECT("rect"), RECT_FILLED("rect_filled"), ELLIPSE("ellipse"), ELLIPSE_FILLED("ellipse_filled"), FILL("fill");

        final String id;

        Shape(String id) {
            this.id = id;
        }

        /** Shapes drawn by dragging from a start point to an end point. */
        boolean dragged() {
            return this != FREEHAND && this != FILL;
        }
    }

    enum Tip {
        HARD_SQUARE("hard_square"), SOFT_ROUND("soft_round"), CALLIGRAPHY("calligraphy"), TEXTURED("textured");

        final String id;

        Tip(String id) {
            this.id = id;
        }
    }

    /** Largest number of pixels one fill may change. */
    static final int FILL_LIMIT = 400_000;

    interface Sink {
        void set(int x, int y);
    }

    interface Reader {
        int get(int x, int y);
    }

    private MapShapes() {
    }

    /** One brush stamp centred on (cx, cy); same footprint as the old brush: size 1 = 1 px, size 2..3 = 3 px. */
    static void stamp(Tip tip, int size, int cx, int cy, Sink sink) {
        int half = Math.max(0, size / 2);
        for (int y = -half; y <= half; ++y) {
            for (int x = -half; x <= half; ++x) {
                double distance = Math.hypot(x, y);
                boolean inside = switch (tip) {
                    case HARD_SQUARE -> true;
                    case SOFT_ROUND -> distance <= half + 0.5;
                    case CALLIGRAPHY -> Math.abs(x + y) <= Math.max(1, half / 2) && distance <= half + 1;
                    case TEXTURED -> distance <= half + 0.5 && grain(cx + x, cy + y) > 0.28f;
                };
                if (inside) {
                    sink.set(cx + x, cy + y);
                }
            }
        }
    }

    /** Fixed per-pixel noise so the dry brush looks the same in the preview and on the map. */
    static float grain(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65536.0f;
    }

    static void line(int x0, int y0, int x1, int y1, Sink sink) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            sink.set(x0, y0);
            if (x0 == x1 && y0 == y1) {
                return;
            }
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    static void rectOutline(int x0, int y0, int x1, int y1, Sink sink) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1);
        for (int x = ax; x <= bx; ++x) {
            sink.set(x, ay);
            if (by != ay) sink.set(x, by);
        }
        for (int y = ay + 1; y < by; ++y) {
            sink.set(ax, y);
            if (bx != ax) sink.set(bx, y);
        }
    }

    static void rectFilled(int x0, int y0, int x1, int y1, Sink sink) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); ++y) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); ++x) {
                sink.set(x, y);
            }
        }
    }

    /** Row spans {lo, hi} of the ellipse inscribed in the box, one per row from the top. */
    static int[][] ellipseSpans(int x0, int y0, int x1, int y1) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1);
        double cx = (ax + bx) / 2.0, cy = (ay + by) / 2.0;
        double rx = (bx - ax) / 2.0 + 0.5, ry = (by - ay) / 2.0 + 0.5;
        int[][] spans = new int[by - ay + 1][];
        for (int y = ay; y <= by; ++y) {
            double ny = (y - cy) / ry;
            double hw = rx * Math.sqrt(Math.max(0.0, 1.0 - ny * ny));
            int lo = (int) Math.max(ax, Math.ceil(cx - hw - 0.0001));
            int hi = (int) Math.min(bx, Math.floor(cx + hw + 0.0001));
            if (lo > hi) {
                lo = hi = (int) Math.round(cx);
            }
            spans[y - ay] = new int[]{lo, hi};
        }
        return spans;
    }

    static void ellipseFilled(int x0, int y0, int x1, int y1, Sink sink) {
        int ay = Math.min(y0, y1);
        int[][] spans = ellipseSpans(x0, y0, x1, y1);
        for (int r = 0; r < spans.length; ++r) {
            for (int x = spans[r][0]; x <= spans[r][1]; ++x) {
                sink.set(x, ay + r);
            }
        }
    }

    /** The one-pixel rim of the filled ellipse: every pixel with a side neighbour outside it. */
    static void ellipseOutline(int x0, int y0, int x1, int y1, Sink sink) {
        int ay = Math.min(y0, y1);
        int[][] s = ellipseSpans(x0, y0, x1, y1);
        for (int r = 0; r < s.length; ++r) {
            for (int x = s[r][0]; x <= s[r][1]; ++x) {
                boolean rim = x == s[r][0] || x == s[r][1] || r == 0 || r == s.length - 1
                        || x < s[r - 1][0] || x > s[r - 1][1] || x < s[r + 1][0] || x > s[r + 1][1];
                if (rim) {
                    sink.set(x, ay + r);
                }
            }
        }
    }

    /** A dragged shape from (x0, y0) to (x1, y1). Outlines are stamped with the tip; filled shapes get a stamped rim too. */
    static void shape(Shape shape, Tip tip, int size, int x0, int y0, int x1, int y1, Sink sink) {
        Sink stamped = (x, y) -> stamp(tip, size, x, y, sink);
        switch (shape) {
            case LINE -> line(x0, y0, x1, y1, stamped);
            case RECT -> rectOutline(x0, y0, x1, y1, stamped);
            case RECT_FILLED -> {
                rectFilled(x0, y0, x1, y1, sink);
                rectOutline(x0, y0, x1, y1, stamped);
            }
            case ELLIPSE -> ellipseOutline(x0, y0, x1, y1, stamped);
            case ELLIPSE_FILLED -> {
                ellipseFilled(x0, y0, x1, y1, sink);
                ellipseOutline(x0, y0, x1, y1, stamped);
            }
            default -> stamp(tip, size, x1, y1, sink);
        }
    }

    /**
     * Fills the 4-connected area of the start pixel's colour, never leaving the box [minX..maxX] x [minY..maxY]
     * and never changing more than {@code limit} pixels. Returns how many pixels it set.
     */
    static int floodFill(Reader reader, int sx, int sy, int minX, int minY, int maxX, int maxY, int limit, Sink sink) {
        if (sx < minX || sx > maxX || sy < minY || sy > maxY || maxX < minX || maxY < minY) {
            return 0;
        }
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int target = reader.get(sx, sy);
        BitSet seen = new BitSet(w * h);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{sx, sy});
        seen.set((sy - minY) * w + (sx - minX));
        int count = 0;
        while (!queue.isEmpty() && count < limit) {
            int[] p = queue.poll();
            sink.set(p[0], p[1]);
            ++count;
            int[][] next = {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}};
            for (int[] n : next) {
                if (n[0] < minX || n[0] > maxX || n[1] < minY || n[1] > maxY) continue;
                int idx = (n[1] - minY) * w + (n[0] - minX);
                if (seen.get(idx) || reader.get(n[0], n[1]) != target) continue;
                seen.set(idx);
                queue.add(n);
            }
        }
        return count;
    }

    /** A set of pixels inside a fixed box, kept as row-major bits; points outside the box are dropped. */
    static final class Mask implements Sink {
        final int minX, minY, w, h;
        final BitSet bits;

        Mask(int minX, int minY, int maxX, int maxY) {
            this.minX = minX;
            this.minY = minY;
            this.w = Math.max(0, maxX - minX + 1);
            this.h = Math.max(0, maxY - minY + 1);
            this.bits = new BitSet(this.w * this.h);
        }

        @Override
        public void set(int x, int y) {
            int dx = x - this.minX, dy = y - this.minY;
            if (dx >= 0 && dy >= 0 && dx < this.w && dy < this.h) {
                this.bits.set(dy * this.w + dx);
            }
        }

        boolean get(int x, int y) {
            int dx = x - this.minX, dy = y - this.minY;
            return dx >= 0 && dy >= 0 && dx < this.w && dy < this.h && this.bits.get(dy * this.w + dx);
        }

        int count() {
            return this.bits.cardinality();
        }

        void forEach(Sink sink) {
            for (int i = this.bits.nextSetBit(0); i >= 0; i = this.bits.nextSetBit(i + 1)) {
                sink.set(this.minX + i % this.w, this.minY + i / this.w);
            }
        }

        interface Span {
            void run(int x0, int x1, int y);
        }

        /** Horizontal runs, for drawing with few fills. */
        void forEachSpan(Span span) {
            for (int row = 0; row < this.h; ++row) {
                int base = row * this.w;
                int i = this.bits.nextSetBit(base);
                while (i >= 0 && i < base + this.w) {
                    int end = Math.min(this.bits.nextClearBit(i), base + this.w);
                    span.run(this.minX + i - base, this.minX + end - base, this.minY + row);
                    i = this.bits.nextSetBit(end);
                }
            }
        }
    }
}
