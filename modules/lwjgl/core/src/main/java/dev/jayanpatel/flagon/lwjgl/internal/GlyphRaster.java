package dev.jayanpatel.flagon.lwjgl.internal;

// freetype's smooth rasterizer in integers: cells of cover and area at 1/256 pixel
public final class GlyphRaster {
    private static final int PIXEL_BITS = 8;
    private static final int ONE_PIXEL = 1 << PIXEL_BITS;
    private static final int OVERLAP_SCALE = 4;

    private final int width;
    private final int height;
    private final int stride;
    private final int[] cover;
    private final long[] area;
    private int cell = -1;
    private long penX;
    private long penY;

    private GlyphRaster(int width, int height) {
        this.width = width;
        this.height = height;
        stride = width + 1;
        cover = new int[stride * height];
        area = new long[stride * height];
    }

    // 26.6 points, y up from the bottom left of the bitmap; rows come back top first
    public static byte[] fill(long[] x, long[] y, byte[] tags, int[] ends, int contours,
                              int width, int height, boolean overlap) {
        if (!overlap) {
            GlyphRaster raster = new GlyphRaster(width, height);
            raster.decompose(x, y, tags, ends, contours);
            return raster.sweep();
        }
        long[] wideX = new long[x.length];
        long[] wideY = new long[y.length];
        for (int point = 0; point < x.length; point++) {
            wideX[point] = x[point] * OVERLAP_SCALE;
            wideY[point] = y[point] * OVERLAP_SCALE;
        }
        GlyphRaster raster = new GlyphRaster(width * OVERLAP_SCALE, height * OVERLAP_SCALE);
        raster.decompose(wideX, wideY, tags, ends, contours);
        byte[] fine = raster.sweep();
        int scaled = width * OVERLAP_SCALE;
        int rows = height * OVERLAP_SCALE;
        int[] sums = new int[width * height];
        for (int row = 0; row < rows; row++) {
            int target = (row / OVERLAP_SCALE) * width;
            for (int column = 0; column < scaled; column++) {
                int sample = fine[row * scaled + column] & 0xFF;
                if (sample != 0) {
                    int at = target + column / OVERLAP_SCALE;
                    int sum = sums[at] + (sample + 8) / 16;
                    sums[at] = sum - (sum >> 8);
                }
            }
        }
        byte[] pixels = new byte[width * height];
        for (int at = 0; at < pixels.length; at++) {
            pixels[at] = (byte) sums[at];
        }
        return pixels;
    }

    private void decompose(long[] x, long[] y, byte[] tags, int[] ends, int contours) {
        int last = -1;
        for (int contour = 0; contour < contours; contour++) {
            int first = last + 1;
            last = ends[contour];
            if (last < first || tags[first] == TrueType.CUBIC) {
                return;
            }
            long startX = x[first];
            long startY = y[first];
            int limit = last;
            int point = first;
            if (tags[first] == TrueType.CONIC) {
                if (tags[last] == TrueType.ON) {
                    startX = x[last];
                    startY = y[last];
                    limit--;
                } else {
                    startX = (startX + x[last]) / 2;
                    startY = (startY + y[last]) / 2;
                }
                point--;
            }
            moveTo(startX, startY);
            boolean closed = false;
            while (point < limit && !closed) {
                point++;
                int tag = tags[point];
                if (tag == TrueType.ON) {
                    lineTo(x[point], y[point]);
                } else if (tag == TrueType.CONIC) {
                    long controlX = x[point];
                    long controlY = y[point];
                    while (true) {
                        if (point >= limit) {
                            conicTo(controlX, controlY, startX, startY);
                            closed = true;
                            break;
                        }
                        point++;
                        if (tags[point] == TrueType.ON) {
                            conicTo(controlX, controlY, x[point], y[point]);
                            break;
                        }
                        if (tags[point] != TrueType.CONIC) {
                            return;
                        }
                        conicTo(controlX, controlY, (controlX + x[point]) / 2,
                                (controlY + y[point]) / 2);
                        controlX = x[point];
                        controlY = y[point];
                    }
                } else {
                    if (point + 1 > limit || tags[point + 1] != TrueType.CUBIC) {
                        return;
                    }
                    point += 2;
                    if (point <= limit) {
                        cubicTo(x[point - 2], y[point - 2], x[point - 1], y[point - 1], x[point],
                                y[point]);
                    } else {
                        cubicTo(x[point - 2], y[point - 2], x[point - 1], y[point - 1], startX,
                                startY);
                        closed = true;
                    }
                }
            }
            if (!closed) {
                lineTo(startX, startY);
            }
        }
    }

    private void moveTo(long x, long y) {
        long toX = x * (ONE_PIXEL >> 6);
        long toY = y * (ONE_PIXEL >> 6);
        setCell((int) (toX >> PIXEL_BITS), (int) (toY >> PIXEL_BITS));
        penX = toX;
        penY = toY;
    }

    private void lineTo(long x, long y) {
        renderLine(x * (ONE_PIXEL >> 6), y * (ONE_PIXEL >> 6));
    }

    private void setCell(int ex, int ey) {
        if (ey < 0 || ey >= height || ex >= width) {
            cell = -1;
        } else {
            cell = ey * stride + Math.max(ex, -1) + 1;
        }
    }

    private void integrate(int delta, long weight) {
        if (cell >= 0) {
            cover[cell] += delta;
            area[cell] += delta * weight;
        }
    }

    private void renderLine(long toX, long toY) {
        int ey1 = (int) (penY >> PIXEL_BITS);
        int ey2 = (int) (toY >> PIXEL_BITS);
        if (ey1 >= height && ey2 >= height || ey1 < 0 && ey2 < 0) {
            penX = toX;
            penY = toY;
            return;
        }
        int ex1 = (int) (penX >> PIXEL_BITS);
        int ex2 = (int) (toX >> PIXEL_BITS);
        int fx1 = (int) (penX & (ONE_PIXEL - 1));
        int fy1 = (int) (penY & (ONE_PIXEL - 1));
        long dx = toX - penX;
        long dy = toY - penY;
        int fx2;
        int fy2;
        boolean crosses = ex1 != ex2 || ey1 != ey2;
        if (crosses && dy == 0) {
            setCell(ex2, ey2);
            penX = toX;
            penY = toY;
            return;
        }
        if (!crosses) {
            fy2 = fy1;
        } else if (dx == 0) {
            if (dy > 0) {
                do {
                    fy2 = ONE_PIXEL;
                    integrate(fy2 - fy1, fx1 * 2L);
                    fy1 = 0;
                    ey1++;
                    setCell(ex1, ey1);
                } while (ey1 != ey2);
            } else {
                do {
                    fy2 = 0;
                    integrate(fy2 - fy1, fx1 * 2L);
                    fy1 = ONE_PIXEL;
                    ey1--;
                    setCell(ex1, ey1);
                } while (ey1 != ey2);
            }
        } else {
            long prod = dx * fy1 - dy * fx1;
            long dxR = ex1 != ex2 ? 0xFFFFFFFFL / dx : 0;
            long dyR = ey1 != ey2 ? 0xFFFFFFFFL / dy : 0;
            do {
                if (prod - dx * ONE_PIXEL > 0 && prod <= 0) {
                    fx2 = 0;
                    fy2 = divide(-prod, -dxR);
                    prod -= dy * ONE_PIXEL;
                    integrate(fy2 - fy1, fx1 + fx2);
                    fx1 = ONE_PIXEL;
                    fy1 = fy2;
                    ex1--;
                } else if (prod - dx * ONE_PIXEL + dy * ONE_PIXEL > 0
                        && prod - dx * ONE_PIXEL <= 0) {
                    prod -= dx * ONE_PIXEL;
                    fx2 = divide(-prod, dyR);
                    fy2 = ONE_PIXEL;
                    integrate(fy2 - fy1, fx1 + fx2);
                    fx1 = fx2;
                    fy1 = 0;
                    ey1++;
                } else if (prod + dy * ONE_PIXEL >= 0
                        && prod - dx * ONE_PIXEL + dy * ONE_PIXEL <= 0) {
                    prod += dy * ONE_PIXEL;
                    fx2 = ONE_PIXEL;
                    fy2 = divide(prod, dxR);
                    integrate(fy2 - fy1, fx1 + fx2);
                    fx1 = 0;
                    fy1 = fy2;
                    ex1++;
                } else {
                    fx2 = divide(prod, -dyR);
                    fy2 = 0;
                    prod += dx * ONE_PIXEL;
                    integrate(fy2 - fy1, fx1 + fx2);
                    fx1 = fx2;
                    fy1 = ONE_PIXEL;
                    ey1--;
                }
                setCell(ex1, ey1);
            } while (ex1 != ex2 || ey1 != ey2);
        }
        fx2 = (int) (toX & (ONE_PIXEL - 1));
        fy2 = (int) (toY & (ONE_PIXEL - 1));
        integrate(fy2 - fy1, fx1 + fx2);
        penX = toX;
        penY = toY;
    }

    // a multiply and shift that stands in for a division within one pixel
    private static int divide(long value, long reciprocal) {
        return (int) ((value * reciprocal) >>> 32);
    }

    private void conicTo(long controlX, long controlY, long x, long y) {
        long p0x = penX;
        long p0y = penY;
        long p1x = controlX * (ONE_PIXEL >> 6);
        long p1y = controlY * (ONE_PIXEL >> 6);
        long p2x = x * (ONE_PIXEL >> 6);
        long p2y = y * (ONE_PIXEL >> 6);
        if (p0y >> PIXEL_BITS >= height && p1y >> PIXEL_BITS >= height
                && p2y >> PIXEL_BITS >= height
                || p0y >> PIXEL_BITS < 0 && p1y >> PIXEL_BITS < 0 && p2y >> PIXEL_BITS < 0) {
            penX = p2x;
            penY = p2y;
            return;
        }
        long bx = p1x - p0x;
        long by = p1y - p0y;
        long ax = p2x - p1x - bx;
        long ay = p2y - p1y - by;
        long deviation = Math.max(Math.abs(ax), Math.abs(ay));
        if (deviation <= ONE_PIXEL / 4) {
            renderLine(p2x, p2y);
            return;
        }
        int shift = 0;
        do {
            deviation >>= 2;
            shift++;
        } while (deviation > ONE_PIXEL / 4);
        long rx = ax << (33 - 2 * shift);
        long ry = ay << (33 - 2 * shift);
        long qx = (bx << (33 - shift)) + (ax << (32 - 2 * shift));
        long qy = (by << (33 - shift)) + (ay << (32 - 2 * shift));
        long px = p0x << 32;
        long py = p0y << 32;
        for (int count = 1 << shift; count > 0; count--) {
            px += qx;
            py += qy;
            qx += rx;
            qy += ry;
            renderLine(px >> 32, py >> 32);
        }
    }

    private void cubicTo(long firstX, long firstY, long secondX, long secondY, long x, long y) {
        long[] arcX = new long[16 * 3 + 1];
        long[] arcY = new long[16 * 3 + 1];
        int arc = 0;
        arcX[0] = x * (ONE_PIXEL >> 6);
        arcY[0] = y * (ONE_PIXEL >> 6);
        arcX[1] = secondX * (ONE_PIXEL >> 6);
        arcY[1] = secondY * (ONE_PIXEL >> 6);
        arcX[2] = firstX * (ONE_PIXEL >> 6);
        arcY[2] = firstY * (ONE_PIXEL >> 6);
        arcX[3] = penX;
        arcY[3] = penY;
        boolean above = true;
        boolean below = true;
        for (int point = 0; point < 4; point++) {
            above &= arcY[point] >> PIXEL_BITS >= height;
            below &= arcY[point] >> PIXEL_BITS < 0;
        }
        if (above || below) {
            penX = arcX[0];
            penY = arcY[0];
            return;
        }
        while (true) {
            if (Math.abs(2 * arcX[arc] - 3 * arcX[arc + 1] + arcX[arc + 3]) > ONE_PIXEL / 2
                    || Math.abs(2 * arcY[arc] - 3 * arcY[arc + 1] + arcY[arc + 3]) > ONE_PIXEL / 2
                    || Math.abs(arcX[arc] - 3 * arcX[arc + 2] + 2 * arcX[arc + 3]) > ONE_PIXEL / 2
                    || Math.abs(arcY[arc] - 3 * arcY[arc + 2] + 2 * arcY[arc + 3])
                    > ONE_PIXEL / 2) {
                split(arcX, arc);
                split(arcY, arc);
                arc += 3;
                continue;
            }
            renderLine(arcX[arc], arcY[arc]);
            if (arc == 0) {
                return;
            }
            arc -= 3;
        }
    }

    private static void split(long[] base, int at) {
        base[at + 6] = base[at + 3];
        long a = base[at] + base[at + 1];
        long b = base[at + 1] + base[at + 2];
        long c = base[at + 2] + base[at + 3];
        base[at + 5] = c >> 1;
        c += b;
        base[at + 4] = c >> 2;
        base[at + 1] = a >> 1;
        a += b;
        base[at + 2] = a >> 2;
        base[at + 3] = (a + c) >> 3;
    }

    private byte[] sweep() {
        byte[] pixels = new byte[width * height];
        for (int ey = 0; ey < height; ey++) {
            int row = (height - 1 - ey) * width;
            long covered = 0;
            for (int ex = -1; ex < width; ex++) {
                int at = ey * stride + ex + 1;
                covered += (long) cover[at] * (ONE_PIXEL * 2);
                long value = covered - area[at];
                if (value != 0 && ex >= 0) {
                    pixels[row + ex] = (byte) coverage(value);
                }
            }
        }
        return pixels;
    }

    // nonzero winding
    private static int coverage(long value) {
        int coverage = (int) (value >> (PIXEL_BITS * 2 + 1 - 8));
        if (coverage < 0) {
            coverage = ~coverage;
        }
        return Math.min(coverage, 255);
    }
}
