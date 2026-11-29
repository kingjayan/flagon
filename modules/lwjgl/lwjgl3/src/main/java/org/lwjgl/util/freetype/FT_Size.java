package org.lwjgl.util.freetype;

public class FT_Size {
    private final Face face;
    private final FT_Size_Metrics metrics;

    FT_Size(Face face) {
        this.face = face;
        metrics = new FT_Size_Metrics(face);
    }

    public FT_Face face() {
        return face.view;
    }

    public FT_Size_Metrics metrics() {
        return metrics;
    }
}
