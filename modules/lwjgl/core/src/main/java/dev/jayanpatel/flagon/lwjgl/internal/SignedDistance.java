package dev.jayanpatel.flagon.lwjgl.internal;

import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.ONE;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.divFix;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.length;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulFix;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.normalize;

import java.util.ArrayList;
import java.util.List;

// freetype's sdf and bsdf renderers: 8-bit distances with 128 on the edge
public final class SignedDistance {
    public static final int DEFAULT_SPREAD = 8;
    public static final int MIN_SPREAD = 2;
    public static final int MAX_SPREAD = 32;

    private static final int CORNER_EPSILON = 32;
    private static final int FILL_RIGHT = 0;
    private static final int FILL_LEFT = 1;
    private static final int NO_ORIENTATION = 2;
    private static final int CLOCKWISE = 1;
    private static final int COUNTER_CLOCKWISE = 2;
    private static final int LINE = 0;
    private static final int CONIC = 1;
    private static final int CUBIC = 2;

    private SignedDistance() {
    }

    // 26.6 points, y up from the bottom left of a bitmap that already has the spread padding
    public static byte[] outline(long[] x, long[] y, byte[] tags, int[] ends, int contours,
                                 int width, int rows, int spread, boolean flipSign,
                                 boolean flipY, boolean overlaps) {
        byte[] out = new byte[width * rows];
        if (x.length == 0 || contours == 0) {
            return out;
        }
        Shape shape = new Shape();
        Outlines.decompose(x, y, tags, ends, contours, shape);
        int orientation = orientation(x, y, ends, contours);
        if (!overlaps) {
            List<List<long[]>> split = new ArrayList<>();
            for (List<long[]> contour : shape.contours) {
                split.add(0, split(contour));
            }
            boundingBox(split, orientation, 0, flipSign, flipY, spread, width, rows, out);
            return out;
        }
        int count = shape.contours.size();
        byte[][] layers = new byte[count][];
        int[] orientations = new int[count];
        for (int at = 0; at < count; at++) {
            List<long[]> contour = shape.contours.get(at);
            int winding = winding(contour);
            int overload = winding == COUNTER_CLOCKWISE && orientation == FILL_RIGHT
                    || winding == CLOCKWISE && orientation == FILL_LEFT ? 1 : 0;
            layers[at] = new byte[width * rows];
            boundingBox(List.of(split(contour)), orientation, overload, false, flipY, spread,
                    width, rows, layers[at]);
            if (orientation == FILL_LEFT && winding != 0) {
                winding = winding == CLOCKWISE ? COUNTER_CLOCKWISE : CLOCKWISE;
            }
            orientations[at] = winding;
        }
        for (int at = 0; at < out.length; at++) {
            int clockwise = 0;
            int counter = 255;
            for (int layer = 0; layer < count; layer++) {
                int value = layers[layer][at] & 0xFF;
                if (orientations[layer] == CLOCKWISE) {
                    clockwise = Math.max(clockwise, value);
                } else {
                    counter = Math.min(counter, value);
                }
            }
            int value = Math.min(clockwise, counter);
            out[at] = (byte) (flipSign ? 255 - value : value);
        }
        return out;
    }

    // contours newest first and edges newest first, as freetype links them
    private static final class Shape implements Outlines.Path {
        final List<List<long[]>> contours = new ArrayList<>();
        private long lastX;
        private long lastY;

        @Override
        public void moveTo(long x, long y) {
            contours.add(0, new ArrayList<>());
            lastX = x;
            lastY = y;
        }

        @Override
        public void lineTo(long x, long y) {
            if (lastX == x && lastY == y) {
                return;
            }
            edge(new long[] {LINE, lastX, lastY, 0, 0, 0, 0, x, y});
        }

        @Override
        public void conicTo(long controlX, long controlY, long x, long y) {
            if (lastX == controlX && lastY == controlY || controlX == x && controlY == y) {
                lineTo(x, y);
                return;
            }
            edge(new long[] {CONIC, lastX, lastY, controlX, controlY, 0, 0, x, y});
        }

        @Override
        public void cubicTo(long firstX, long firstY, long secondX, long secondY, long x,
                            long y) {
            edge(new long[] {CUBIC, lastX, lastY, firstX, firstY, secondX, secondY, x, y});
        }

        private void edge(long[] edge) {
            contours.get(0).add(0, edge);
            lastX = edge[7];
            lastY = edge[8];
        }
    }

    // curves become lines; split_sdf_shape reverses the edge order
    private static List<long[]> split(List<long[]> edges) {
        List<long[]> lines = new ArrayList<>();
        for (long[] edge : edges) {
            if (edge[0] == LINE) {
                lines.add(0, edge);
            } else if (edge[0] == CONIC) {
                long dx = Math.abs(edge[7] + edge[1] - 2 * edge[3]);
                long dy = Math.abs(edge[8] + edge[2] - 2 * edge[4]);
                dx = Math.max(dx, dy);
                int splits = 1;
                while (dx > 64 / 8) {
                    dx >>= 2;
                    splits <<= 1;
                }
                splitConic(new long[] {edge[1], edge[3], edge[7], 0, 0},
                        new long[] {edge[2], edge[4], edge[8], 0, 0}, splits, lines);
            } else {
                splitCubic(new long[] {edge[1], edge[3], edge[5], edge[7], 0, 0, 0},
                        new long[] {edge[2], edge[4], edge[6], edge[8], 0, 0, 0}, 32, lines);
            }
        }
        return lines;
    }

    private static void splitConic(long[] x, long[] y, int splits, List<long[]> lines) {
        halveConic(x);
        halveConic(y);
        if (splits <= 2) {
            prependPair(x, y, 2, lines);
            return;
        }
        splitConic(new long[] {x[0], x[1], x[2], 0, 0}, new long[] {y[0], y[1], y[2], 0, 0},
                splits / 2, lines);
        splitConic(new long[] {x[2], x[3], x[4], 0, 0}, new long[] {y[2], y[3], y[4], 0, 0},
                splits / 2, lines);
    }

    private static void splitCubic(long[] x, long[] y, int splits, List<long[]> lines) {
        int threshold = 64 / 4;
        boolean flat = Math.abs(2 * x[0] - 3 * x[1] + x[3]) < threshold
                && Math.abs(2 * y[0] - 3 * y[1] + y[3]) < threshold
                && Math.abs(x[0] - 3 * x[2] + 2 * x[3]) < threshold
                && Math.abs(y[0] - 3 * y[2] + 2 * y[3]) < threshold;
        halveCubic(x);
        halveCubic(y);
        if (flat || splits <= 2) {
            prependPair(x, y, 3, lines);
            return;
        }
        splitCubic(new long[] {x[0], x[1], x[2], x[3], 0, 0, 0},
                new long[] {y[0], y[1], y[2], y[3], 0, 0, 0}, splits / 2, lines);
        splitCubic(new long[] {x[3], x[4], x[5], x[6], 0, 0, 0},
                new long[] {y[3], y[4], y[5], y[6], 0, 0, 0}, splits / 2, lines);
    }

    private static void prependPair(long[] x, long[] y, int middle, List<long[]> lines) {
        lines.add(0, new long[] {LINE, x[middle], y[middle], 0, 0, 0, 0, x[2 * middle],
            y[2 * middle]});
        lines.add(0, new long[] {LINE, x[0], y[0], 0, 0, 0, 0, x[middle], y[middle]});
    }

    private static void halveConic(long[] base) {
        base[4] = base[2];
        long a = base[0] + base[1];
        long b = base[1] + base[2];
        base[3] = b / 2;
        base[2] = (a + b) / 4;
        base[1] = a / 2;
    }

    private static void halveCubic(long[] base) {
        base[6] = base[3];
        long a = base[0] + base[1];
        long b = base[1] + base[2];
        long c = base[2] + base[3];
        base[5] = c / 2;
        c += b;
        base[4] = c / 4;
        base[1] = a / 2;
        a += b;
        base[2] = a / 4;
        base[3] = (a + c) / 8;
    }

    // FT_Outline_Get_Orientation: 0 fills right, 1 fills left, 2 has no area
    private static int orientation(long[] x, long[] y, int[] ends, int contours) {
        long xMin = Long.MAX_VALUE;
        long yMin = Long.MAX_VALUE;
        long xMax = Long.MIN_VALUE;
        long yMax = Long.MIN_VALUE;
        for (int point = 0; point < x.length; point++) {
            xMin = Math.min(xMin, x[point]);
            yMin = Math.min(yMin, y[point]);
            xMax = Math.max(xMax, x[point]);
            yMax = Math.max(yMax, y[point]);
        }
        if (xMin == xMax || yMin == yMax || xMin < -0x1000000L || yMin < -0x1000000L
                || xMax > 0x1000000L || yMax > 0x1000000L) {
            return NO_ORIENTATION;
        }
        int xShift = Math.max(Fixed.msb((int) (Math.abs(xMax) | Math.abs(xMin))) - 14, 0);
        int yShift = Math.max(Fixed.msb((int) (yMax - yMin)) - 14, 0);
        long area = 0;
        int last = -1;
        for (int contour = 0; contour < contours; contour++) {
            int first = last + 1;
            last = ends[contour];
            long previousX = x[last] >> xShift;
            long previousY = y[last] >> yShift;
            for (int point = first; point <= last; point++) {
                long currentX = x[point] >> xShift;
                long currentY = y[point] >> yShift;
                area += (currentY - previousY) * (currentX + previousX);
                previousX = currentX;
                previousY = currentY;
            }
        }
        return area > 0 ? FILL_LEFT : area < 0 ? FILL_RIGHT : NO_ORIENTATION;
    }

    // get_contour_orientation on the unsplit edges
    private static int winding(List<long[]> edges) {
        if (edges.isEmpty()) {
            return 0;
        }
        long area = 0;
        for (long[] edge : edges) {
            long[] points = edge[0] == LINE ? new long[] {edge[1], edge[2], edge[7], edge[8]}
                    : edge[0] == CONIC
                    ? new long[] {edge[1], edge[2], edge[3], edge[4], edge[7], edge[8]}
                    : new long[] {edge[1], edge[2], edge[3], edge[4], edge[5], edge[6], edge[7],
                        edge[8]};
            for (int at = 0; at + 3 < points.length; at += 2) {
                area += (int) ((points[at + 2] - points[at]) * (points[at + 3] + points[at + 1])
                        / 64);
            }
        }
        return area > 0 ? CLOCKWISE : COUNTER_CLOCKWISE;
    }

    private static void boundingBox(List<List<long[]>> contours, int orientation, int overload,
                                    boolean flipSign, boolean flipY, int spread, int width,
                                    int rows, byte[] out) {
        long fixedSpread = spread * ONE;
        long[] distances = new long[width * rows];
        long[] crosses = new long[width * rows];
        int[] signs = new int[width * rows];
        long[] found = new long[3];
        for (List<long[]> edges : contours) {
            for (long[] edge : edges) {
                long xMin = (Math.min(edge[1], edge[7]) - 63) / 64 - spread;
                long xMax = (Math.max(edge[1], edge[7]) + 63) / 64 + spread;
                long yMin = (Math.min(edge[2], edge[8]) - 63) / 64 - spread;
                long yMax = (Math.max(edge[2], edge[8]) + 63) / 64 + spread;
                for (long gridY = yMin; gridY < yMax; gridY++) {
                    for (long gridX = xMin; gridX < xMax; gridX++) {
                        if (gridX < 0 || gridX >= width || gridY < 0 || gridY >= rows) {
                            continue;
                        }
                        lineDistance(edge, gridX * 64 + 32, gridY * 64 + 32, found);
                        int sign = (int) found[1];
                        if (orientation == FILL_LEFT) {
                            sign = -sign;
                        }
                        if (found[0] > fixedSpread) {
                            continue;
                        }
                        int index = (int) (flipY ? gridY * width + gridX
                                : (rows - gridY - 1) * width + gridX);
                        boolean replace;
                        if (signs[index] == 0) {
                            replace = true;
                        } else if (Math.abs(distances[index] - found[0]) <= CORNER_EPSILON) {
                            replace = Math.abs(crosses[index]) <= Math.abs(found[2]);
                        } else {
                            replace = distances[index] > found[0];
                        }
                        if (replace) {
                            distances[index] = found[0];
                            signs[index] = sign;
                            crosses[index] = found[2];
                        }
                    }
                }
            }
        }
        for (int row = 0; row < rows; row++) {
            int current = overload != 0 ? (overload < 0 ? -1 : 1) : -1;
            for (int column = 0; column < width; column++) {
                int index = row * width + column;
                long distance = distances[index];
                if (signs[index] == 0) {
                    distance = fixedSpread;
                } else {
                    current = signs[index];
                }
                distance = Math.min(distance, fixedSpread) * (flipSign ? -current : current);
                out[index] = map(distance, fixedSpread);
            }
        }
    }

    // distance, sign and cross product from a grid point to a line, in 16.16
    private static void lineDistance(long[] line, long px, long py, long[] out) {
        long ax = line[1];
        long ay = line[2];
        long sx = line[7] - ax;
        long sy = line[8] - ay;
        long qx = px - ax;
        long qy = py - ay;
        long squared = (int) ((sx * sx) / 64 + (sy * sy) / 64);
        long factor = (int) ((qx * sx) / 64 + (qy * sy) / 64);
        factor = (int) divFix(factor, squared);
        factor = Math.max(0, Math.min(ONE, factor));
        long nearX = mulFix(sx * 1024, factor) + ax * 1024;
        long nearY = mulFix(sy * 1024, factor) + ay * 1024;
        long vx = nearX - px * 1024;
        long vy = nearY - py * 1024;
        long cross = mulFix(vx, sy) - mulFix(vy, sx);
        out[1] = cross < 0 ? 1 : -1;
        out[0] = (int) length(vx, vy);
        if (factor != 0 && factor != ONE) {
            out[2] = ONE;
        } else {
            long[] segment = {sx, sy};
            long[] toward = {vx, vy};
            normalize(segment);
            normalize(toward);
            out[2] = mulFix(segment[0], toward[1]) - mulFix(segment[1], toward[0]);
        }
    }

    private static byte map(long distance, long limit) {
        long scaled = (int) divFix(distance, limit);
        long magnitude = Math.abs(scaled) >> 9;
        if (scaled > 0 && magnitude > 127) {
            magnitude = 127;
        }
        if (scaled < 0 && magnitude > 128) {
            magnitude = 128;
        }
        return (byte) (scaled < 0 ? 128 - magnitude : magnitude + 128);
    }

    // bitmap rows top first; target is the source padded by spread on each side
    public static byte[] bitmap(byte[] source, int sourceWidth, int sourceRows, int pitch,
                                boolean mono, int spread, boolean flipSign, boolean flipY) {
        int width = sourceWidth + 2 * spread;
        int rows = sourceRows + 2 * spread;
        int size = width * rows;
        int[] alpha = new int[size];
        long[] distance = new long[size];
        long[] proxX = new long[size];
        long[] proxY = new long[size];
        int xDiff = (width - sourceWidth) / 2;
        int yDiff = (rows - sourceRows) / 2;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < width; column++) {
                int sourceX = column - xDiff;
                int sourceY = row - yDiff;
                if (sourceX < 0 || sourceX >= sourceWidth || sourceY < 0
                        || sourceY >= sourceRows) {
                    continue;
                }
                int line = flipY ? sourceRows - sourceY - 1 : sourceY;
                int value;
                if (mono) {
                    int pixel = source[line * pitch + sourceX / 8] & 0xFF;
                    value = (pixel & (1 << (7 - sourceX % 8))) != 0 ? 255 : 0;
                } else {
                    value = source[line * sourceWidth + sourceX] & 0xFF;
                }
                alpha[row * width + column] = value;
            }
        }
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < width; column++) {
                int index = row * width + column;
                if (isEdge(alpha, column, row, width, rows)) {
                    long[] gradient = edgeDistance(alpha, index, column, row, width, rows);
                    proxX[index] = gradient[0];
                    proxY[index] = gradient[1];
                    distance[index] = (int) length(gradient[0], gradient[1]);
                } else {
                    distance[index] = 400 * ONE;
                    proxX[index] = 200 * ONE;
                    proxY[index] = 200 * ONE;
                }
            }
        }
        for (int row = 1; row < rows; row++) {
            for (int column = 1; column < width - 1; column++) {
                int index = row * width + column;
                compare(distance, proxX, proxY, index, -1, -1, width);
                compare(distance, proxX, proxY, index, 0, -1, width);
                compare(distance, proxX, proxY, index, 1, -1, width);
                compare(distance, proxX, proxY, index, -1, 0, width);
            }
            for (int column = width - 2; column >= 0; column--) {
                compare(distance, proxX, proxY, row * width + column, 1, 0, width);
            }
        }
        for (int row = rows - 2; row >= 0; row--) {
            for (int column = 1; column < width - 1; column++) {
                int index = row * width + column;
                compare(distance, proxX, proxY, index, -1, 1, width);
                compare(distance, proxX, proxY, index, 0, 1, width);
                compare(distance, proxX, proxY, index, 1, 1, width);
                compare(distance, proxX, proxY, index, -1, 0, width);
            }
            for (int column = width - 2; column >= 0; column--) {
                compare(distance, proxX, proxY, row * width + column, 1, 0, width);
            }
        }
        long fixedSpread = spread * ONE;
        byte[] out = new byte[size];
        for (int index = 0; index < size; index++) {
            long value = distance[index];
            if (value < 0 || value > fixedSpread) {
                value = fixedSpread;
            }
            int sign = alpha[index] < 127 ? -1 : 1;
            if (flipSign) {
                sign = -sign;
            }
            out[index] = map(value * sign, fixedSpread);
        }
        return out;
    }

    private static boolean isEdge(int[] alpha, int x, int y, int width, int rows) {
        int value = alpha[y * width + x];
        if (value == 0) {
            return false;
        }
        if (value < 255) {
            return true;
        }
        int neighbors = 0;
        int[][] offsets = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        for (int[] offset : offsets) {
            int nx = x + offset[0];
            int ny = y + offset[1];
            if (nx >= 0 && nx < width && ny >= 0 && ny < rows) {
                neighbors++;
                if (alpha[ny * width + nx] == 0) {
                    return true;
                }
            }
        }
        return neighbors != 8;
    }

    // the vector to the edge from a gradient of the 3x3 alphas
    private static long[] edgeDistance(int[] alpha, int index, int x, int y, int width,
                                       int rows) {
        long[] g = {0, 0};
        if (x <= 0 || x >= width - 1 || y <= 0 || y >= rows - 1) {
            return g;
        }
        long[] a = new long[9];
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                a[(dy + 1) * 3 + dx + 1] = 256L * alpha[index + dy * width + dx];
            }
        }
        long current = a[4];
        g[0] = (int) (-a[0] - mulFix(a[3], 92681) - a[6] + a[2] + mulFix(a[5], 92681) + a[8]);
        g[1] = (int) (-a[0] - mulFix(a[1], 92681) - a[2] + a[6] + mulFix(a[7], 92681) + a[8]);
        normalize(g);
        long distance;
        if (g[0] == 0 || g[1] == 0) {
            distance = ONE / 2 - a[4];
        } else {
            long gx = Math.abs(g[0]);
            long gy = Math.abs(g[1]);
            if (gx < gy) {
                long swap = gx;
                gx = gy;
                gy = swap;
            }
            long a1 = (int) divFix(gy, gx) / 2;
            if (current < a1) {
                distance = (gx + gy) / 2
                        - Fixed.squareRoot(2 * mulFix(gx, mulFix(gy, current)));
            } else if (current < ONE - a1) {
                distance = mulFix(ONE / 2 - current, gx);
            } else {
                distance = -(gx + gy) / 2
                        + Fixed.squareRoot(2 * mulFix(gx, mulFix(gy, ONE - current)));
            }
        }
        g[0] = mulFix(g[0], distance);
        g[1] = mulFix(g[1], distance);
        return g;
    }

    private static void compare(long[] distance, long[] proxX, long[] proxY, int index,
                                int dx, int dy, int width) {
        int other = index + dy * width + dx;
        long candidate = distance[other] - ONE;
        if (candidate < distance[index]) {
            long vx = proxX[other] + dx * ONE;
            long vy = proxY[other] + dy * ONE;
            candidate = (int) length(vx, vy);
            if (candidate < distance[index]) {
                distance[index] = candidate;
                proxX[index] = vx;
                proxY[index] = vy;
            }
        }
    }
}
