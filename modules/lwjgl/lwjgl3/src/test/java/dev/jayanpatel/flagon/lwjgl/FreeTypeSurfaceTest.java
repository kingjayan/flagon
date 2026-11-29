package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.util.freetype.BDF_Property;
import org.lwjgl.util.freetype.FT_BBox;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Bitmap_Size;
import org.lwjgl.util.freetype.FT_CharMap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Glyph_Metrics;
import org.lwjgl.util.freetype.FT_Outline;
import org.lwjgl.util.freetype.FT_Size;
import org.lwjgl.util.freetype.FT_Size_Metrics;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;

class FreeTypeSurfaceTest {

    @Test
    void matchesRealFreeType() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : List.of(FreeType.class, BDF_Property.class, FT_BBox.class,
                FT_Bitmap.class, FT_Bitmap_Size.class, FT_Bitmap_Size.Buffer.class,
                FT_CharMap.class, FT_Face.class, FT_GlyphSlot.class, FT_Glyph_Metrics.class,
                FT_Outline.class, FT_Size.class, FT_Size_Metrics.class, FT_Vector.class,
                FT_Vector.Buffer.class)) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.freetype", ours), ours));
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryConstant() throws Exception {
        assertEquals(List.of(), RealSurface.missingConstants(
                RealSurface.parse("flagon.freetype", FreeType.class), FreeType.class));
    }
}
