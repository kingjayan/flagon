package dev.jayanpatel.flagon.lwjgl.internal;

// freetype 2.14's monochrome rasterizer (ftraster.c), with its 2048-long render pool
public final class BlackRaster {
    public static final int OK = 0;
    public static final int INVALID_OUTLINE = 0x14;
    public static final int RASTER_OVERFLOW = 0x62;
    public static final int NEGATIVE_HEIGHT = 0x63;

    // FT_OUTLINE_* flags the rasterizer reads
    private static final int IGNORE_DROPOUTS = 0x8;
    private static final int SMART_DROPOUTS = 0x10;
    private static final int INCLUDE_STUBS = 0x20;
    private static final int HIGH_PRECISION = 0x100;
    private static final int SINGLE_PASS = 0x200;
    private static final int HAS_SCANMODE = 4;

    private static final int POOL = 2048;
    private static final int HEADER = 5;
    private static final int MAX_BEZIER = 32;
    private static final int FLOW_UP = 0x08;
    private static final int OVERSHOOT_TOP = 0x10;
    private static final int OVERSHOOT_BOTTOM = 0x20;
    private static final int DROPOUT = 0x40;
    private static final int UNKNOWN = 0;
    private static final int ASCENDING = 1;
    private static final int DESCENDING = 2;
    private static final int NONE = -1;

    private int precisionBits;
    private int precision;
    private int precisionHalf;
    private int precisionScale;
    private int precisionStep;
    private final long[] pool = new long[POOL];
    private int top;
    private int maxBuff;
    private int error;
    private int dropOutControl;
    private long lastX;
    private long lastY;
    private long minY;
    private long maxY;
    private int numProfiles;
    private int numTurns;
    private int current = NONE;
    private int first = NONE;
    private int contourFirst = NONE;
    private int state;

    // profile fields by the pool index of the profile header
    private final int[] link = new int[POOL];
    private final int[] next = new int[POOL];
    private final int[] offset = new int[POOL];
    private final int[] height = new int[POOL];
    private final int[] start = new int[POOL];
    private final int[] flags = new int[POOL];
    private final long[] profileX = new long[POOL];

    private long[] pointX;
    private long[] pointY;
    private byte[] tags;
    private int[] ends;
    private int contourCount;
    private int bTop;
    private int bRight;
    private int bPitch;
    private byte[] target;
    private int bOrigin;
    private int bLine;
    private boolean horizontal;

    private final long[] arcX = new long[4 * MAX_BEZIER + 4];
    private final long[] arcY = new long[4 * MAX_BEZIER + 4];

    // ft_black_render into a 1-bit bitmap with a positive pitch, rows top first
    public static int render(long[] x, long[] y, byte[] tags, int[] ends, int contours,
                             int points, int outlineFlags, byte[] bitmap, int width, int rows,
                             int pitch) {
        if (points == 0 || contours == 0) {
            return OK;
        }
        if (points != ends[contours - 1] + 1) {
            return INVALID_OUTLINE;
        }
        if (width == 0 || rows == 0) {
            return OK;
        }
        BlackRaster raster = new BlackRaster();
        raster.pointX = x;
        raster.pointY = y;
        raster.tags = tags;
        raster.ends = ends;
        raster.contourCount = contours;
        raster.bTop = rows - 1;
        raster.bRight = width - 1;
        raster.bPitch = pitch;
        raster.target = bitmap;
        raster.bOrigin = raster.bTop * pitch;
        return raster.renderGlyph(outlineFlags);
    }

    private long floor(long x) {
        return x & -precision;
    }

    private long ceiling(long x) {
        return (x + precision - 1) & -precision;
    }

    private long trunc(long x) {
        return x >> precisionBits;
    }

    private long frac(long x) {
        return x & (precision - 1);
    }

    private long scaled(long x) {
        return x * precisionScale - precisionHalf;
    }

    private boolean bottomOvershoot(long x) {
        return ceiling(x) - x >= precisionHalf;
    }

    private boolean topOvershoot(long x) {
        return x - floor(x) >= precisionHalf;
    }

    private long smart(long p, long q) {
        return floor((p + q + precision * 63L / 64) >> 1);
    }

    private void setHighPrecision(boolean high) {
        if (high && bTop + bRight < 256) {
            precisionBits = 12;
            precisionStep = 256;
        } else {
            precisionBits = 6;
            precisionStep = 32;
        }
        precision = 1 << precisionBits;
        precisionHalf = precision >> 1;
        precisionScale = precision >> 6;
    }

    private boolean insertTurns(int y, int topY) {
        int n = numTurns;
        int turns = maxBuff;
        if (n == 0 || topY > pool[turns + n]) {
            pool[turns + n] = topY;
        }
        while (n-- != 0 && y < pool[turns + n]) {
            // find where y belongs
        }
        if (n < 0 || y > pool[turns + n]) {
            maxBuff--;
            if (maxBuff <= top) {
                error = RASTER_OVERFLOW;
                return true;
            }
            do {
                int swap = (int) pool[turns + n];
                pool[turns + n] = y;
                y = swap;
            } while (n-- >= 0);
            numTurns++;
        }
        return false;
    }

    private boolean newProfile(int direction) {
        if (current == NONE || height[current] != 0) {
            current = top;
            top = current + HEADER;
            if (top >= maxBuff) {
                error = RASTER_OVERFLOW;
                return true;
            }
            height[current] = 0;
        }
        flags[current] = dropOutControl;
        long edge;
        if (direction == ASCENDING) {
            flags[current] |= FLOW_UP;
            if (bottomOvershoot(lastY)) {
                flags[current] |= OVERSHOOT_BOTTOM;
            }
            edge = ceiling(lastY);
        } else if (direction == DESCENDING) {
            if (topOvershoot(lastY)) {
                flags[current] |= OVERSHOOT_TOP;
            }
            edge = floor(lastY);
        } else {
            error = INVALID_OUTLINE;
            return true;
        }
        if (edge > maxY) {
            edge = maxY;
        }
        if (edge < minY) {
            edge = minY;
        }
        start[current] = (int) trunc(edge);
        if (lastY == edge) {
            pool[top++] = lastX;
        }
        state = direction;
        return false;
    }

    private boolean endProfile() {
        int p = current;
        int h = top - (p + HEADER);
        if (h < 0) {
            error = NEGATIVE_HEIGHT;
            return true;
        }
        if (h > 0) {
            height[p] = h;
            int bottom;
            int topY;
            if ((flags[p] & FLOW_UP) != 0) {
                if (topOvershoot(lastY)) {
                    flags[p] |= OVERSHOOT_TOP;
                }
                bottom = start[p];
                topY = bottom + h;
                offset[p] = 0;
                profileX[p] = pool[p + HEADER];
            } else {
                if (bottomOvershoot(lastY)) {
                    flags[p] |= OVERSHOOT_BOTTOM;
                }
                topY = start[p] + 1;
                bottom = topY - h;
                start[p] = bottom;
                offset[p] = h - 1;
                profileX[p] = pool[p + HEADER + h - 1];
            }
            if (insertTurns(bottom, topY)) {
                return true;
            }
            if (contourFirst == NONE) {
                contourFirst = p;
            }
            next[p] = contourFirst;
            link[p] = top;
            numProfiles++;
        }
        return false;
    }

    private void finalizeProfiles() {
        int n = numProfiles;
        int p = first;
        while (--n != 0) {
            int q = link[p];
            if (next[q] == next[p]) {
                next[p] = q;
            }
            p = q;
        }
        link[p] = NONE;
    }

    private void splitConic(int base) {
        arcX[base + 4] = arcX[base + 2];
        long a = arcX[base] + arcX[base + 1];
        long b = arcX[base + 1] + arcX[base + 2];
        arcX[base + 3] = b >> 1;
        arcX[base + 2] = (a + b) >> 2;
        arcX[base + 1] = a >> 1;
        arcY[base + 4] = arcY[base + 2];
        a = arcY[base] + arcY[base + 1];
        b = arcY[base + 1] + arcY[base + 2];
        arcY[base + 3] = b >> 1;
        arcY[base + 2] = (a + b) >> 2;
        arcY[base + 1] = a >> 1;
    }

    private void splitCubic(int base) {
        splitCubic(arcX, base);
        splitCubic(arcY, base);
    }

    private static void splitCubic(long[] v, int base) {
        v[base + 6] = v[base + 3];
        long a = v[base] + v[base + 1];
        long b = v[base + 1] + v[base + 2];
        long c = v[base + 2] + v[base + 3];
        v[base + 5] = c >> 1;
        c += b;
        v[base + 4] = c >> 2;
        v[base + 1] = a >> 1;
        a += b;
        v[base + 2] = a >> 2;
        v[base + 3] = (a + c) >> 3;
    }

    private boolean lineUp(long x1, long y1, long x2, long y2, long low, long high) {
        if (y2 < low || y1 > high) {
            return false;
        }
        long e2 = y2 > high ? high : floor(y2);
        long e = y1 < low ? low : ceiling(y1);
        if (y1 == e) {
            e += precision;
        }
        if (e2 < e) {
            return false;
        }
        int size = (int) trunc(e2 - e) + 1;
        int at = top;
        if (at + size >= maxBuff) {
            error = RASTER_OVERFLOW;
            return true;
        }
        long dx = x2 - x1;
        long dy = y2 - y1;
        if (dx == 0) {
            do {
                pool[at++] = x1;
            } while (--size != 0);
            top = at;
            return false;
        }
        long ix = dx * (e - y1) / dy;
        x1 += ix;
        pool[at++] = x1;
        if (--size != 0) {
            long ax = dx * (e - y1) - dy * ix;
            ix = precision * dx / dy;
            long rx = dx * precision - dy * ix;
            dx = 1;
            if (x2 < x1) {
                ax = -ax;
                rx = -rx;
                dx = -dx;
            }
            do {
                x1 += ix;
                ax += rx;
                if (ax >= dy) {
                    ax -= dy;
                    x1 += dx;
                }
                pool[at++] = x1;
            } while (--size != 0);
        }
        top = at;
        return false;
    }

    private boolean bezierUp(int degree, int arc, boolean cubic, long low, long high) {
        long y1 = arcY[arc + degree];
        long y2 = arcY[arc];
        if (y2 < low || y1 > high) {
            return false;
        }
        long e2 = y2 > high ? high : floor(y2);
        long e = y1 < low ? low : ceiling(y1);
        if (y1 == e) {
            e += precision;
        }
        if (e2 < e) {
            return false;
        }
        int at = top;
        if (at + trunc(e2 - e) + 1 >= maxBuff) {
            error = RASTER_OVERFLOW;
            return true;
        }
        do {
            y2 = arcY[arc];
            long x2 = arcX[arc];
            if (y2 > e) {
                long dy = y2 - arcY[arc + degree];
                long dx = x2 - arcX[arc + degree];
                if (dy > precisionStep || dx > precisionStep || -dx > precisionStep) {
                    if (cubic) {
                        splitCubic(arc);
                    } else {
                        splitConic(arc);
                    }
                    arc += degree;
                } else {
                    pool[at++] = x2 - (y2 - e) * dx / dy;
                    e += precision;
                    arc -= degree;
                }
            } else {
                if (y2 == e) {
                    pool[at++] = x2;
                    e += precision;
                }
                arc -= degree;
            }
        } while (e <= e2);
        top = at;
        return false;
    }

    private boolean bezierDown(int degree, int arc, boolean cubic, long low, long high) {
        arcY[arc] = -arcY[arc];
        arcY[arc + 1] = -arcY[arc + 1];
        arcY[arc + 2] = -arcY[arc + 2];
        if (degree > 2) {
            arcY[arc + 3] = -arcY[arc + 3];
        }
        boolean result = bezierUp(degree, arc, cubic, -high, -low);
        arcY[arc] = -arcY[arc];
        return result;
    }

    private boolean lineTo(long x, long y) {
        if (y != lastY) {
            int direction = lastY < y ? ASCENDING : DESCENDING;
            if (state != direction) {
                if (state != UNKNOWN && endProfile()) {
                    return true;
                }
                if (newProfile(direction)) {
                    return true;
                }
            }
            if (direction == ASCENDING) {
                if (lineUp(lastX, lastY, x, y, minY, maxY)) {
                    return true;
                }
            } else if (lineUp(lastX, -lastY, x, -y, -maxY, -minY)) {
                return true;
            }
        }
        lastX = x;
        lastY = y;
        return false;
    }

    private boolean curveTo(int degree, long[] xs, long[] ys) {
        int arc = 0;
        arcX[degree] = lastX;
        arcY[degree] = lastY;
        for (int index = 0; index < degree; index++) {
            arcX[degree - 1 - index] = xs[index];
            arcY[degree - 1 - index] = ys[index];
        }
        boolean cubic = degree == 3;
        do {
            long y1 = arcY[arc + degree];
            long y4 = arcY[arc];
            long x4 = arcX[arc];
            long low = Math.min(y1, y4);
            long high = Math.max(y1, y4);
            long innerLow;
            long innerHigh;
            if (cubic) {
                innerLow = Math.min(arcY[arc + 2], arcY[arc + 1]);
                innerHigh = Math.max(arcY[arc + 2], arcY[arc + 1]);
            } else {
                innerLow = arcY[arc + 1];
                innerHigh = arcY[arc + 1];
            }
            if (innerLow < floor(low) || innerHigh > ceiling(high)) {
                if (cubic) {
                    splitCubic(arc);
                } else {
                    splitConic(arc);
                }
                arc += degree;
                continue;
            } else if (y1 != y4) {
                int direction = y1 < y4 ? ASCENDING : DESCENDING;
                if (state != direction) {
                    if (state != UNKNOWN && endProfile()) {
                        return true;
                    }
                    if (newProfile(direction)) {
                        return true;
                    }
                }
                boolean failed = direction == ASCENDING
                        ? bezierUp(degree, arc, cubic, minY, maxY)
                        : bezierDown(degree, arc, cubic, minY, maxY);
                if (failed) {
                    return true;
                }
            }
            lastX = x4;
            lastY = y4;
            if (arc == 0) {
                break;
            }
            arc -= degree;
        } while (true);
        return false;
    }

    private long px(int point, boolean flipped) {
        return scaled(flipped ? pointY[point] : pointX[point]);
    }

    private long py(int point, boolean flipped) {
        return scaled(flipped ? pointX[point] : pointY[point]);
    }

    // Decompose_Curve; true on failure
    private boolean decompose(int firstPoint, int lastPoint, boolean flipped) {
        int limit = lastPoint;
        long startX = px(firstPoint, flipped);
        long startY = py(firstPoint, flipped);
        long lastPointX = px(lastPoint, flipped);
        long lastPointY = py(lastPoint, flipped);
        long controlX = startX;
        long controlY = startY;
        int point = firstPoint;
        if ((tags[firstPoint] & HAS_SCANMODE) != 0) {
            dropOutControl = (tags[firstPoint] & 0xFF) >> 5;
        }
        int tag = tags[firstPoint] & 3;
        if (tag == TrueType.CUBIC) {
            error = INVALID_OUTLINE;
            return true;
        }
        if (tag == TrueType.CONIC) {
            if ((tags[lastPoint] & 3) == TrueType.ON) {
                startX = lastPointX;
                startY = lastPointY;
                limit--;
            } else {
                startX = (startX + lastPointX) / 2;
                startY = (startY + lastPointY) / 2;
            }
            point--;
        }
        lastX = startX;
        lastY = startY;
        while (point < limit) {
            point++;
            tag = tags[point] & 3;
            if (tag == TrueType.ON) {
                if (lineTo(px(point, flipped), py(point, flipped))) {
                    return true;
                }
                continue;
            }
            if (tag == TrueType.CONIC) {
                controlX = px(point, flipped);
                controlY = py(point, flipped);
                while (true) {
                    if (point < limit) {
                        point++;
                        tag = tags[point] & 3;
                        long x = px(point, flipped);
                        long y = py(point, flipped);
                        if (tag == TrueType.ON) {
                            if (curveTo(2, new long[] {controlX, x}, new long[] {controlY, y})) {
                                return true;
                            }
                            break;
                        }
                        if (tag != TrueType.CONIC) {
                            error = INVALID_OUTLINE;
                            return true;
                        }
                        long middleX = (controlX + x) / 2;
                        long middleY = (controlY + y) / 2;
                        if (curveTo(2, new long[] {controlX, middleX},
                                new long[] {controlY, middleY})) {
                            return true;
                        }
                        controlX = x;
                        controlY = y;
                        continue;
                    }
                    return curveTo(2, new long[] {controlX, startX},
                            new long[] {controlY, startY});
                }
                continue;
            }
            if (point + 1 > limit || (tags[point + 1] & 3) != TrueType.CUBIC) {
                error = INVALID_OUTLINE;
                return true;
            }
            point += 2;
            long x1 = px(point - 2, flipped);
            long y1 = py(point - 2, flipped);
            long x2 = px(point - 1, flipped);
            long y2 = py(point - 1, flipped);
            if (point <= limit) {
                if (curveTo(3, new long[] {x1, x2, px(point, flipped)},
                        new long[] {y1, y2, py(point, flipped)})) {
                    return true;
                }
                continue;
            }
            return curveTo(3, new long[] {x1, x2, startX}, new long[] {y1, y2, startY});
        }
        return lineTo(startX, startY);
    }

    // Convert_Glyph; true on failure
    private boolean convert(boolean flipped) {
        first = NONE;
        current = NONE;
        top = 0;
        maxBuff = POOL - 1;
        numTurns = 0;
        numProfiles = 0;
        int last = -1;
        for (int contour = 0; contour < contourCount; contour++) {
            state = UNKNOWN;
            contourFirst = NONE;
            int begin = last + 1;
            last = ends[contour];
            if (decompose(begin, last, flipped)) {
                return true;
            }
            if (contourFirst == NONE) {
                continue;
            }
            if (frac(lastY) == 0 && lastY >= minY && lastY <= maxY
                    && (flags[contourFirst] & FLOW_UP) == (flags[current] & FLOW_UP)) {
                top--;
            }
            if (endProfile()) {
                return true;
            }
            if (first == NONE) {
                first = contourFirst;
            }
        }
        if (first != NONE) {
            finalizeProfiles();
        }
        return false;
    }

    // InsNew: a list head is the returned profile
    private int insert(int head, int profile) {
        int previous = NONE;
        int at = head;
        long x = profileX[profile];
        while (at != NONE && profileX[at] < x) {
            previous = at;
            at = link[at];
        }
        link[profile] = at;
        if (previous == NONE) {
            return profile;
        }
        link[previous] = profile;
        return head;
    }

    // Increment: advances each profile a line and keeps the list sorted by x
    private int increment(int head, int flow) {
        int previous = NONE;
        int at = head;
        while (at != NONE) {
            if (--height[at] != 0) {
                offset[at] += flow;
                profileX[at] = pool[at + HEADER + offset[at]];
                previous = at;
                at = link[at];
            } else {
                int after = link[at];
                if (previous == NONE) {
                    head = after;
                } else {
                    link[previous] = after;
                }
                at = after;
            }
        }
        if (head == NONE) {
            return head;
        }
        previous = NONE;
        at = head;
        while (link[at] != NONE) {
            int following = link[at];
            if (profileX[at] <= profileX[following]) {
                previous = at;
                at = following;
            } else {
                if (previous == NONE) {
                    head = following;
                } else {
                    link[previous] = following;
                }
                link[at] = link[following];
                link[following] = at;
                previous = NONE;
                at = head;
            }
        }
        return head;
    }

    private void sweepInit(int min) {
        if (!horizontal) {
            bLine = bOrigin - min * bPitch;
        }
    }

    private void sweepSpan(int y, long x1, long x2) {
        if (horizontal) {
            long e1 = ceiling(x1);
            long e2 = floor(x2);
            if (x1 == e1) {
                plot(y, trunc(e1));
            }
            if (x2 == e2) {
                plot(y, trunc(e2));
            }
            return;
        }
        int e1 = (int) trunc(ceiling(x1));
        int e2 = (int) trunc(floor(x2));
        if (e2 >= 0 && e1 <= bRight) {
            if (e1 < 0) {
                e1 = 0;
            }
            if (e2 > bRight) {
                e2 = bRight;
            }
            int c1 = e1 >> 3;
            int c2 = e2 >> 3;
            int f1 = 0xFF >> (e1 & 7);
            int f2 = ~0x7F >> (e2 & 7);
            int at = bLine + c1;
            c2 -= c1;
            if (c2 > 0) {
                target[at] |= (byte) f1;
                while (--c2 > 0) {
                    target[++at] = (byte) 0xFF;
                }
                target[at + 1] |= (byte) f2;
            } else {
                target[at] |= (byte) (f1 & f2);
            }
        }
    }

    // a horizontal-pass pixel, column y of row e
    private void plot(int y, long e) {
        if (e >= 0 && e <= bTop) {
            int at = (int) (bOrigin + (y >> 3) - e * bPitch);
            target[at] |= (byte) (0x80 >> (y & 7));
        }
    }

    private boolean lit(int y, long e) {
        int at = (int) (bOrigin + (y >> 3) - e * bPitch);
        return (target[at] & (0x80 >> (y & 7))) != 0;
    }

    private void sweepDrop(int y, long x1, long x2) {
        int e1 = (int) trunc(x1);
        int e2 = (int) trunc(x2);
        int limit = horizontal ? bTop : bRight;
        if (e1 < 0 || e1 > limit) {
            e1 = e2;
        } else if (e2 >= 0 && e2 <= limit) {
            if (horizontal ? lit(y, e2) : (target[bLine + (e2 >> 3)] & (0x80 >> (e2 & 7))) != 0) {
                return;
            }
        }
        if (e1 >= 0 && e1 <= limit) {
            if (horizontal) {
                plot(y, e1);
            } else {
                target[bLine + (e1 >> 3)] |= (byte) (0x80 >> (e1 & 7));
            }
        }
    }

    private void drawSweep() {
        int minimum = (int) pool[maxBuff];
        int maximum = (int) pool[maxBuff + numTurns] - 1;
        int waiting = first;
        int left = NONE;
        int right = NONE;
        sweepInit(minimum);
        for (int y = minimum; y <= maximum; ) {
            int previous = NONE;
            int at = waiting;
            while (at != NONE) {
                int after = link[at];
                if (start[at] == y) {
                    if (previous == NONE) {
                        waiting = after;
                    } else {
                        link[previous] = after;
                    }
                    if ((flags[at] & FLOW_UP) != 0) {
                        left = insert(left, at);
                    } else {
                        right = insert(right, at);
                    }
                } else {
                    previous = at;
                }
                at = after;
            }
            int turn = (int) pool[++maxBuff];
            do {
                int dropouts = 0;
                int pl = left;
                int pr = right;
                while (pl != NONE && pr != NONE) {
                    long x1 = profileX[pl];
                    long x2 = profileX[pr];
                    if (x1 > x2) {
                        long swap = x1;
                        x1 = x2;
                        x2 = swap;
                    }
                    if (ceiling(x1) <= floor(x2)) {
                        sweepSpan(y, x1, x2);
                    } else {
                        int control = flags[pl] & 7;
                        boolean skip = (control & 2) != 0;
                        if (!skip && (control & 1) != 0) {
                            skip = height[pl] == 1 && next[pl] == pr
                                    && !((flags[pl] & OVERSHOOT_TOP) != 0
                                    && x2 - x1 >= precisionHalf)
                                    || offset[pl] == 0 && next[pr] == pl
                                    && !((flags[pl] & OVERSHOOT_BOTTOM) != 0
                                    && x2 - x1 >= precisionHalf);
                        }
                        if (!skip) {
                            if ((control & 4) != 0) {
                                x2 = smart(x1, x2);
                                x1 = x1 > x2 ? x2 + precision : x2 - precision;
                            } else {
                                x2 = floor(x2);
                                x1 = ceiling(x1);
                            }
                            profileX[pl] = x2;
                            profileX[pr] = x1;
                            flags[pl] |= DROPOUT;
                            dropouts++;
                        }
                    }
                    pl = link[pl];
                    pr = link[pr];
                }
                pl = left;
                pr = right;
                while (dropouts != 0) {
                    if ((flags[pl] & DROPOUT) != 0) {
                        sweepDrop(y, profileX[pl], profileX[pr]);
                        flags[pl] &= ~DROPOUT;
                        dropouts--;
                    }
                    pl = link[pl];
                    pr = link[pr];
                }
                if (!horizontal) {
                    bLine -= bPitch;
                }
                left = increment(left, 1);
                right = increment(right, -1);
            } while (++y < turn);
        }
    }

    private int renderPass(boolean flipped, int yMin, int yMax) {
        int[] bands = new int[32];
        int bandTop = 0;
        while (true) {
            minY = (long) yMin * precision;
            maxY = (long) yMax * precision;
            error = OK;
            if (convert(flipped)) {
                if (error != RASTER_OVERFLOW || yMin == yMax) {
                    return error;
                }
                int middle = (yMin + yMax) >> 1;
                bands[bandTop++] = yMin;
                yMin = middle + 1;
            } else {
                if (first != NONE) {
                    drawSweep();
                }
                if (--bandTop < 0) {
                    break;
                }
                yMax = yMin - 1;
                yMin = bands[bandTop];
            }
        }
        return OK;
    }

    private int renderGlyph(int outlineFlags) {
        setHighPrecision((outlineFlags & HIGH_PRECISION) != 0);
        dropOutControl = 0;
        if ((outlineFlags & IGNORE_DROPOUTS) != 0) {
            dropOutControl |= 2;
        }
        if ((outlineFlags & SMART_DROPOUTS) != 0) {
            dropOutControl |= 4;
        }
        if ((outlineFlags & INCLUDE_STUBS) == 0) {
            dropOutControl |= 1;
        }
        horizontal = false;
        int result = renderPass(false, 0, bTop);
        if (result != OK) {
            return result;
        }
        if ((outlineFlags & SINGLE_PASS) == 0) {
            horizontal = true;
            result = renderPass(true, 0, bRight);
        }
        return result;
    }
}
