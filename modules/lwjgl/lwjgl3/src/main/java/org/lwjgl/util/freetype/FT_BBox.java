package org.lwjgl.util.freetype;

public class FT_BBox {
    private final long xMin;
    private final long yMin;
    private final long xMax;
    private final long yMax;

    FT_BBox(long xMin, long yMin, long xMax, long yMax) {
        this.xMin = xMin;
        this.yMin = yMin;
        this.xMax = xMax;
        this.yMax = yMax;
    }

    public long xMin() {
        return xMin;
    }

    public long yMin() {
        return yMin;
    }

    public long xMax() {
        return xMax;
    }

    public long yMax() {
        return yMax;
    }
}
