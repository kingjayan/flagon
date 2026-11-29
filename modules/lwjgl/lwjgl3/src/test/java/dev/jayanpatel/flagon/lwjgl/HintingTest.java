package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.util.freetype.FreeType.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_Outline;

class HintingTest {
    // function 0 rounds point 1 in x, then in y, and interpolates the rest
    private static final byte[] FONT_PROGRAM = {
        (byte) 0xB0, 0, 0x2C, 0x01, (byte) 0xB0, 1, 0x2F, 0x00, (byte) 0xB0, 1, 0x2F, 0x30, 0x31,
        0x2D,
    };
    private static final byte[] CALL_ZERO = {(byte) 0xB0, 0, 0x2B};
    // INSTCTRL selector 1 turns glyph programs off
    private static final byte[] NO_GLYPH_PROGRAMS = {(byte) 0xB1, 1, 1, (byte) 0x8E};

    private long library;

    @BeforeEach
    void setUp() {
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_Init_FreeType(handle));
        library = handle.get(0);
    }

    @AfterEach
    void tearDown() {
        FT_Done_FreeType(library);
    }

    @Test
    void runsGlyphPrograms() {
        FT_Face face = open(new byte[0]);
        assertTrue((face.face_flags() & FT_FACE_FLAG_HINTER) != 0);
        FT_Set_Pixel_Sizes(face, 0, 10);

        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_NO_HINTING));
        assertEquals(454, y(face, 1));
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_DEFAULT));
        assertEquals(448, y(face, 1));
        assertEquals(448, y(face, 2));
        // v40 keeps x outside mono, as subpixel hinting does
        assertEquals(70, x(face, 1));
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_FT_LOAD_TARGET_MONO));
        assertEquals(64, x(face, 1));
        FT_Done_Face(face);
    }

    @Test
    void switchesInterpreter() {
        ByteBuffer value = MemoryUtil.memAlloc(4).order(ByteOrder.nativeOrder());
        assertEquals(FT_Err_Ok, FT_Property_Get(library, "truetype", "interpreter-version", value));
        assertEquals(40, value.getInt(0));
        value.putInt(0, 39);
        assertEquals(FT_Err_Unimplemented_Feature,
                FT_Property_Set(library, "truetype", "interpreter-version", value));
        assertEquals(FT_Err_Missing_Property,
                FT_Property_Set(library, "truetype", "hinting", value));
        value.putInt(0, 35);
        assertEquals(FT_Err_Ok, FT_Property_Set(library, "truetype", "interpreter-version", value));

        FT_Face face = open(new byte[0]);
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_DEFAULT));
        assertEquals(64, x(face, 1));
        assertEquals(448, y(face, 1));
        FT_Done_Face(face);
    }

    @Test
    void obeysInstructControl() {
        FT_Face face = open(NO_GLYPH_PROGRAMS);
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_DEFAULT));
        assertEquals(454, y(face, 1));
        FT_Done_Face(face);
    }

    private FT_Face open(byte[] prep) {
        FontBuilder font = new FontBuilder(1000, 800, -200, 0);
        font.glyph(700, CALL_ZERO, new int[] {110, 0, 1, 110, 710, 1, 600, 710, 1, 600, 0, 1});
        font.table("fpgm", FONT_PROGRAM);
        if (prep.length > 0) {
            font.table("prep", prep);
        }
        byte[] bytes = font.build();
        ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
        buffer.put(bytes).flip();
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_New_Memory_Face(library, buffer, 0, handle));
        return FT_Face.create(handle.get(0));
    }

    private static long x(FT_Face face, int point) {
        FT_Outline outline = face.glyph().outline();
        return outline.points().get(point).x();
    }

    private static long y(FT_Face face, int point) {
        FT_Outline outline = face.glyph().outline();
        return outline.points().get(point).y();
    }
}
