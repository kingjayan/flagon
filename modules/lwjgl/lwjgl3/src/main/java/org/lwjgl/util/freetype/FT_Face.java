package org.lwjgl.util.freetype;

import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.lwjgl.system.Handles;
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
        return face.numFaces;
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
        return face.numGlyphs;
    }

    public ByteBuffer family_name() {
        return face.familyName;
    }

    public String family_nameString() {
        return face.family;
    }

    public ByteBuffer style_name() {
        return face.styleName;
    }

    public String style_nameString() {
        return face.style;
    }

    public int num_fixed_sizes() {
        return face.sizes.length;
    }

    public FT_Bitmap_Size.Buffer available_sizes() {
        return face.sizes.length == 0 ? null : new FT_Bitmap_Size.Buffer(face.sizes);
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
        return new FT_BBox(face.box[0], face.box[1], face.box[2], face.box[3]);
    }

    public short units_per_EM() {
        return face.unitsPerEm;
    }

    public short ascender() {
        return face.unitsAscender;
    }

    public short descender() {
        return face.unitsDescender;
    }

    public short height() {
        return face.height;
    }

    public short max_advance_width() {
        return face.maxAdvanceWidth;
    }

    public short max_advance_height() {
        return face.maxAdvanceHeight;
    }

    public short underline_position() {
        return face.underlinePosition;
    }

    public short underline_thickness() {
        return face.underlineThickness;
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
