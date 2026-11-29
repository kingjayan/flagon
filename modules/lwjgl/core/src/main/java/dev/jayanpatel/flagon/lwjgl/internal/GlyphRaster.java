package dev.jayanpatel.flagon.lwjgl.internal;

// antialiased coverage by signed area, nonzero fill, y down
public final class GlyphRaster {
    private static final float FLAT_ENOUGH = 0.333f;
    private static final float TOLERANCE = 3f;

    private final int width;
    private final int height;
    private final float[] area;

    private float startX;
    private float startY;
    private float penX;
    private float penY;

    public GlyphRaster(int width, int height) {
        this.width = width;
        this.height = height;
        area = new float[width * height + 2];
    }

    // points in pixels; quadratic outlines with on and off curve points
    public static byte[] fill(float[] x, float[] y, boolean[] on, int[] ends, int contours,
                              int width, int height) {
        GlyphRaster raster = new GlyphRaster(width, height);
        int first = 0;
        for (int contour = 0; contour < contours; contour++) {
            raster.contour(x, y, on, first, ends[contour]);
            first = ends[contour] + 1;
        }
        return raster.coverage();
    }

    private void contour(float[] x, float[] y, boolean[] on, int first, int last) {
        if (last < first) {
            return;
        }
        float beginX;
        float beginY;
        int from = first;
        int to = last;
        if (on[first]) {
            beginX = x[first];
            beginY = y[first];
            from++;
        } else if (on[last]) {
            beginX = x[last];
            beginY = y[last];
            to--;
        } else {
            beginX = (x[first] + x[last]) / 2;
            beginY = (y[first] + y[last]) / 2;
        }
        moveTo(beginX, beginY);

        boolean pending = false;
        float controlX = 0;
        float controlY = 0;
        for (int point = from; point <= to; point++) {
            if (on[point]) {
                if (pending) {
                    quadTo(controlX, controlY, x[point], y[point]);
                    pending = false;
                } else {
                    lineTo(x[point], y[point]);
                }
                continue;
            }
            if (pending) {
                quadTo(controlX, controlY, (controlX + x[point]) / 2, (controlY + y[point]) / 2);
            }
            controlX = x[point];
            controlY = y[point];
            pending = true;
        }
        if (pending) {
            quadTo(controlX, controlY, beginX, beginY);
        } else {
            close();
        }
    }

    public void moveTo(float x, float y) {
        startX = x;
        startY = y;
        penX = x;
        penY = y;
    }

    public void lineTo(float x, float y) {
        line(penX, penY, x, y);
        penX = x;
        penY = y;
    }

    public void quadTo(float controlX, float controlY, float x, float y) {
        float ddx = penX - 2 * controlX + x;
        float ddy = penY - 2 * controlY + y;
        float deviation = ddx * ddx + ddy * ddy;
        if (deviation < FLAT_ENOUGH) {
            lineTo(x, y);
            return;
        }
        int steps = 1 + (int) Math.floor(Math.sqrt(Math.sqrt(TOLERANCE * deviation)));
        float fromX = penX;
        float fromY = penY;
        for (int step = 1; step <= steps; step++) {
            float t = step / (float) steps;
            float u = 1 - t;
            lineTo(u * u * fromX + 2 * u * t * controlX + t * t * x,
                    u * u * fromY + 2 * u * t * controlY + t * t * y);
        }
    }

    public void close() {
        lineTo(startX, startY);
    }

    private void line(float x0, float y0, float x1, float y1) {
        if (y0 == y1) {
            return;
        }
        float direction = 1;
        if (y0 > y1) {
            direction = -1;
            float swap = x0;
            x0 = x1;
            x1 = swap;
            swap = y0;
            y0 = y1;
            y1 = swap;
        }
        float slope = (x1 - x0) / (y1 - y0);
        float x = x0;
        if (y0 < 0) {
            x -= y0 * slope;
        }
        int last = Math.min(height, (int) Math.ceil(y1));
        for (int row = Math.max(0, (int) y0); row < last; row++) {
            int line = row * width;
            float dy = Math.min(row + 1, y1) - Math.max(row, y0);
            float next = x + slope * dy;
            float d = dy * direction;
            float left = Math.min(x, next);
            float right = Math.max(x, next);
            float leftFloor = (float) Math.floor(left);
            int leftCell = (int) leftFloor;
            float rightCeil = (float) Math.ceil(right);
            int rightCell = (int) rightCeil;
            if (leftCell < 0) {
                leftCell = 0;
                leftFloor = 0;
            }
            if (rightCell <= leftCell + 1) {
                float middle = 0.5f * (x + next) - leftFloor;
                add(line + leftCell, d - d * middle);
                add(line + leftCell + 1, d * middle);
            } else {
                float inverse = 1 / (right - left);
                float leftPart = left - leftFloor;
                float firstArea = 0.5f * inverse * (1 - leftPart) * (1 - leftPart);
                float rightPart = right - rightCeil + 1;
                float lastArea = 0.5f * inverse * rightPart * rightPart;
                add(line + leftCell, d * firstArea);
                if (rightCell == leftCell + 2) {
                    add(line + leftCell + 1, d * (1 - firstArea - lastArea));
                } else {
                    float secondArea = inverse * (1.5f - leftPart);
                    add(line + leftCell + 1, d * (secondArea - firstArea));
                    for (int cell = leftCell + 2; cell < rightCell - 1; cell++) {
                        add(line + cell, d * inverse);
                    }
                    float beforeLast = secondArea + (rightCell - leftCell - 3) * inverse;
                    add(line + rightCell - 1, d * (1 - beforeLast - lastArea));
                }
                add(line + rightCell, d * lastArea);
            }
            x = next;
        }
    }

    private void add(int cell, float value) {
        if (cell >= 0 && cell < area.length) {
            area[cell] += value;
        }
    }

    public byte[] coverage() {
        byte[] pixels = new byte[width * height];
        float sum = 0;
        for (int cell = 0; cell < pixels.length; cell++) {
            sum += area[cell];
            float covered = Math.min(1f, Math.abs(sum));
            pixels[cell] = (byte) (int) (covered * 255 + 0.5f);
        }
        return pixels;
    }
}
