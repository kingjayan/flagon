package org.lwjgl.util.freetype;

import static org.lwjgl.system.MemoryUtil.NULL;

import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;

public class FT_Face {
    final Face face;

    FT_Face(Face face) {
        this.face = face;
    }

    public static FT_Face create(long address) {
        Face face = Handles.get(address, Face.class);
        if (face == null) {
            throw new IllegalArgumentException("no face at " + Long.toHexString(address));
        }
        return face.view;
    }

    public static FT_Face createSafe(long address) {
        return address == NULL ? null : create(address);
    }

    public long address() {
        return face.handle;
    }

    public long num_faces() {
        return face.font.faceCount;
    }

    public long face_index() {
        return face.index;
    }

    public long face_flags() {
        return face.faceFlags;
    }

    public long style_flags() {
        return face.styleFlags;
    }

    public long num_glyphs() {
        return face.font.glyphCount;
    }

    public ByteBuffer family_name() {
        return face.familyName;
    }

    public String family_nameString() {
        return face.font.family;
    }

    public ByteBuffer style_name() {
        return face.styleName;
    }

    public String style_nameString() {
        return face.font.style;
    }

    public int num_fixed_sizes() {
        return 0;
    }

    public int num_charmaps() {
        return face.charmaps.length;
    }

    public PointerBuffer charmaps() {
        if (face.charmaps.length == 0) {
            return null;
        }
        PointerBuffer maps = PointerBuffer.allocateDirect(face.charmaps.length);
        for (long map : face.charmaps) {
            maps.put(map);
        }
        return maps.flip();
    }

    public FT_BBox bbox() {
        return new FT_BBox(face.font.xMin, face.font.yMin, face.font.xMax, face.font.yMax);
    }

    public short units_per_EM() {
        return (short) face.font.unitsPerEm;
    }

    public short ascender() {
        return (short) face.font.ascender;
    }

    public short descender() {
        return (short) face.font.descender;
    }

    public short height() {
        return face.height;
    }

    public short max_advance_width() {
        return (short) face.font.advanceWidthMax;
    }

    public short max_advance_height() {
        return (short) face.font.advanceHeightMax;
    }

    public short underline_position() {
        return (short) (face.font.underlinePosition - face.font.underlineThickness / 2);
    }

    public short underline_thickness() {
        return (short) face.font.underlineThickness;
    }

    public FT_GlyphSlot glyph() {
        return face.slot;
    }

    public FT_Size size() {
        return face.size;
    }

    public FT_CharMap charmap() {
        return face.charmap < 0 ? null : face.charmapView(face.charmap);
    }
}
