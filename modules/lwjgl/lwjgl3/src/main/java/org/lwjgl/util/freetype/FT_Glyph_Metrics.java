package org.lwjgl.util.freetype;

public class FT_Glyph_Metrics {
    private final Face face;

    FT_Glyph_Metrics(Face face) {
        this.face = face;
    }

    public long width() {
        return face.glyphWidth;
    }

    public long height() {
        return face.glyphHeight;
    }

    public long horiBearingX() {
        return face.bearingX;
    }

    public long horiBearingY() {
        return face.bearingY;
    }

    public long horiAdvance() {
        return face.horiAdvance;
    }

    public long vertBearingX() {
        return face.vertBearingX;
    }

    public long vertBearingY() {
        return face.vertBearingY;
    }

    public long vertAdvance() {
        return face.vertAdvance;
    }
}
