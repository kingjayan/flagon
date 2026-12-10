package org.lwjgl.util.freetype;

import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.lwjgl.system.Handles;

public class FT_GlyphSlot {
    final Face face;
    private final FT_Glyph_Metrics metrics;
    private final FT_Bitmap bitmap;
    private final FT_Outline outline;

    FT_GlyphSlot(Face face) {
        this.face = face;
        metrics = new FT_Glyph_Metrics(face);
        bitmap = new FT_Bitmap(face);
        outline = new FT_Outline(face);
    }

    public static FT_GlyphSlot create(long address) {
        FT_GlyphSlot slot = Handles.get(address, FT_GlyphSlot.class);
        if (slot == null) {
            throw new IllegalArgumentException("no glyph slot at " + Long.toHexString(address));
        }
        return slot;
    }

    public static FT_GlyphSlot createSafe(long address) {
        return address == NULL ? null : create(address);
    }

    public long address() {
        return face.slotHandle;
    }

    public long library() {
        return face.library;
    }

    public FT_Face face() {
        return face.view;
    }

    public FT_GlyphSlot next() {
        return null;
    }

    public int glyph_index() {
        return face.glyphIndex;
    }

    public FT_Glyph_Metrics metrics() {
        return metrics;
    }

    public long linearHoriAdvance() {
        return face.linearHoriAdvance;
    }

    public long linearVertAdvance() {
        return face.linearVertAdvance;
    }

    public FT_Vector advance() {
        return face.advance;
    }

    public int format() {
        return face.format;
    }

    public FT_Bitmap bitmap() {
        return bitmap;
    }

    public int bitmap_left() {
        return face.left;
    }

    public int bitmap_top() {
        return face.top;
    }

    public FT_Outline outline() {
        return outline;
    }

    public long lsb_delta() {
        return 0;
    }

    public long rsb_delta() {
        return 0;
    }
}
