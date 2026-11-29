package org.lwjgl.util.freetype;

public class FT_Size_Metrics {
    private final Face face;

    FT_Size_Metrics(Face face) {
        this.face = face;
    }

    public short x_ppem() {
        return (short) face.xPpem;
    }

    public short y_ppem() {
        return (short) face.yPpem;
    }

    public long x_scale() {
        return face.xScale;
    }

    public long y_scale() {
        return face.yScale;
    }

    public long ascender() {
        return face.ascender;
    }

    public long descender() {
        return face.descender;
    }

    public long height() {
        return face.lineHeight;
    }

    public long max_advance() {
        return face.maxAdvance;
    }
}
