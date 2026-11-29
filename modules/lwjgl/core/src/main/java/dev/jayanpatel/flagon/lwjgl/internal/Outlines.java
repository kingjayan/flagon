package dev.jayanpatel.flagon.lwjgl.internal;

// walks contours as FT_Outline_Decompose does, implied points and all
public final class Outlines {
    public interface Path {
        void moveTo(long x, long y);

        void lineTo(long x, long y);

        void conicTo(long controlX, long controlY, long x, long y);

        void cubicTo(long firstX, long firstY, long secondX, long secondY, long x, long y);
    }

    private Outlines() {
    }

    // false for a malformed outline, which stops the walk
    public static boolean decompose(long[] x, long[] y, byte[] tags, int[] ends, int contours,
                                    Path path) {
        int last = -1;
        for (int contour = 0; contour < contours; contour++) {
            int first = last + 1;
            last = ends[contour];
            if (last < first || (tags[first] & 3) == TrueType.CUBIC) {
                return false;
            }
            long startX = x[first];
            long startY = y[first];
            int limit = last;
            int point = first;
            if ((tags[first] & 3) == TrueType.CONIC) {
                if ((tags[last] & 3) == TrueType.ON) {
                    startX = x[last];
                    startY = y[last];
                    limit--;
                } else {
                    startX = (startX + x[last]) / 2;
                    startY = (startY + y[last]) / 2;
                }
                point--;
            }
            path.moveTo(startX, startY);
            boolean closed = false;
            while (point < limit && !closed) {
                point++;
                int tag = (tags[point] & 3);
                if (tag == TrueType.ON) {
                    path.lineTo(x[point], y[point]);
                } else if (tag == TrueType.CONIC) {
                    long controlX = x[point];
                    long controlY = y[point];
                    while (true) {
                        if (point >= limit) {
                            path.conicTo(controlX, controlY, startX, startY);
                            closed = true;
                            break;
                        }
                        point++;
                        if ((tags[point] & 3) == TrueType.ON) {
                            path.conicTo(controlX, controlY, x[point], y[point]);
                            break;
                        }
                        if ((tags[point] & 3) != TrueType.CONIC) {
                            return false;
                        }
                        path.conicTo(controlX, controlY, (controlX + x[point]) / 2,
                                (controlY + y[point]) / 2);
                        controlX = x[point];
                        controlY = y[point];
                    }
                } else {
                    if (point + 1 > limit || (tags[point + 1] & 3) != TrueType.CUBIC) {
                        return false;
                    }
                    point += 2;
                    if (point <= limit) {
                        path.cubicTo(x[point - 2], y[point - 2], x[point - 1], y[point - 1],
                                x[point], y[point]);
                    } else {
                        path.cubicTo(x[point - 2], y[point - 2], x[point - 1], y[point - 1],
                                startX, startY);
                        closed = true;
                    }
                }
            }
            if (!closed) {
                path.lineTo(startX, startY);
            }
        }
        return true;
    }
}
