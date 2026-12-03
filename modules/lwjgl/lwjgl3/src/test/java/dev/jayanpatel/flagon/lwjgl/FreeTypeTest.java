package dev.jayanpatel.flagon.lwjgl;

import static dev.jayanpatel.flagon.lwjgl.FontBuilder.RING;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SQUARE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.system.MemoryUtil.NULL;
import static org.lwjgl.util.freetype.FreeType.*;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Size_Metrics;
import org.lwjgl.util.freetype.FT_Vector;

class FreeTypeTest {
    private long library;
    private FT_Face face;

    @BeforeEach
    void setUp() {
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_Init_FreeType(handle));
        library = handle.get(0);
        ByteBuffer font = bytes(FontBuilder.sample());
        assertEquals(FT_Err_Ok, FT_New_Memory_Face(library, font, 0, handle));
        face = FT_Face.create(handle.get(0));
    }

    @AfterEach
    void tearDown() {
        FT_Done_Face(face);
        FT_Done_FreeType(library);
    }

    @Test
    void describesFace() {
        assertEquals(1, face.num_faces());
        assertEquals(5, face.num_glyphs());
        assertEquals("Flagon Test", face.family_nameString());
        assertEquals("Bold", face.style_nameString());
        assertEquals(FT_STYLE_FLAG_BOLD, face.style_flags());
        assertTrue(FT_IS_SCALABLE(face));
        assertTrue(FT_HAS_KERNING(face));
        assertEquals(1000, face.units_per_EM());
        assertEquals(800, face.ascender());
        assertEquals(-200, face.descender());
        assertEquals(1100, face.height());
        assertEquals(-125, face.underline_position());
        assertEquals(2, face.num_charmaps());
        assertEquals(FT_ENCODING_UNICODE, face.charmap().encoding());
        assertEquals(10, face.charmap().encoding_id());
        assertEquals(face.address(), FT_Face.create(face.address()).address());
    }

    @Test
    void scalesSize() {
        assertEquals(FT_Err_Ok, FT_Set_Pixel_Sizes(face, 0, 10));
        FT_Size_Metrics metrics = face.size().metrics();

        assertEquals(10, metrics.x_ppem());
        assertEquals(41943, metrics.y_scale());
        assertEquals(8 * 64, metrics.ascender());
        assertEquals(-2 * 64, metrics.descender());
        assertEquals(11 * 64, metrics.height());

        assertEquals(FT_Err_Ok, FT_Set_Char_Size(face, 0, 12 * 64, 96, 96));
        assertEquals(16, metrics.y_ppem());
    }

    @Test
    void rendersGlyph() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(face, 'H', FT_LOAD_RENDER));
        FT_GlyphSlot slot = face.glyph();
        FT_Bitmap bitmap = slot.bitmap();

        assertEquals(SQUARE, slot.glyph_index());
        assertEquals(FT_GLYPH_FORMAT_BITMAP, slot.format());
        assertEquals(5, bitmap.width());
        assertEquals(7, bitmap.rows());
        assertEquals(5, bitmap.pitch());
        assertEquals(FT_PIXEL_MODE_GRAY, bitmap.pixel_mode());
        assertEquals(1, slot.bitmap_left());
        assertEquals(7, slot.bitmap_top());
        assertEquals(7 * 64, slot.advance().x());
        assertEquals(5 * 64, slot.metrics().width());
        ByteBuffer pixels = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        for (int at = 0; at < pixels.capacity(); at++) {
            assertEquals(255, pixels.get(at) & 0xFF);
        }
    }

    @Test
    void rendersMono() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(face, 'H', FT_LOAD_RENDER | FT_LOAD_MONOCHROME));
        FT_Bitmap bitmap = face.glyph().bitmap();

        assertEquals(FT_PIXEL_MODE_MONO, bitmap.pixel_mode());
        assertEquals(2, bitmap.pitch());
        assertEquals(0b11111000, bitmap.buffer(14).get(0) & 0xFF);
    }

    @Test
    void loadsOutline() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(face, 'O', FT_LOAD_NO_HINTING));
        FT_GlyphSlot slot = face.glyph();

        assertEquals(FT_GLYPH_FORMAT_OUTLINE, slot.format());
        assertEquals(12, slot.outline().n_points());
        assertEquals(2, slot.outline().n_contours());
        assertEquals(7 * 64, slot.outline().points().get(2).x());
        assertEquals(FT_CURVE_TAG_CONIC, slot.outline().tags().get(1));
        assertEquals(480, slot.advance().x());
        assertEquals(15 << 15, slot.linearHoriAdvance());
        assertEquals(7, slot.bitmap().width());
        assertNull(slot.bitmap().buffer(0));

        assertEquals(FT_Err_Ok, FT_Render_Glyph(slot, FT_RENDER_MODE_NORMAL));
        assertEquals(7, slot.bitmap().width());
    }

    @Test
    void loadsCff() {
        FontBuilder font = new FontBuilder(1000, 800, -200, 0).cff("CFF ", new CffBuilder()
                .glyph("endchar")
                .glyph("100 0 rmoveto 500 hlineto 0 300 -200 400 -300 0 rrcurveto endchar")
                .build());
        font.glyph(700);
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok,
                FT_New_Memory_Face(library, bytes(font.map('A', 1).build()), 0, handle));
        FT_Face cff = FT_Face.create(handle.get(0));
        FT_Set_Pixel_Sizes(cff, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(cff, 'A', FT_LOAD_NO_HINTING));
        FT_GlyphSlot slot = cff.glyph();

        assertEquals(5, slot.outline().n_points());
        assertEquals(FT_CURVE_TAG_CUBIC, slot.outline().tags().get(2));
        assertEquals(6 * 64, slot.outline().points().get(1).x());
        assertEquals(448, slot.advance().x());
        assertEquals(FT_Err_Ok, FT_Render_Glyph(slot, FT_RENDER_MODE_NORMAL));
        assertEquals(5, slot.bitmap().width());
        assertEquals(7, slot.bitmap().rows());
        FT_Done_Face(cff);
    }

    @Test
    void namesGlyphs() {
        ByteBuffer name = MemoryUtil.memCalloc(16);
        assertFalse(FT_HAS_GLYPH_NAMES(face));
        assertEquals(FT_Err_Invalid_Argument, FT_Get_Glyph_Name(face, 1, name));

        ByteBuffer post = ByteBuffer.allocate(48);
        post.putInt(0x00020000).position(32);
        post.putShort((short) 3).putShort((short) 0).putShort((short) 36).putShort((short) 258);
        post.put((byte) 6).put("flagon".getBytes(StandardCharsets.US_ASCII));
        FontBuilder named = new FontBuilder(1000, 800, -200, 0);
        named.glyph(500);
        named.glyph(500);
        FT_Face truetype = open(named.table("post", post.array()).build());
        assertTrue(FT_HAS_GLYPH_NAMES(truetype));
        assertEquals(FT_Err_Ok, FT_Get_Glyph_Name(truetype, 1, name));
        assertEquals("A", MemoryUtil.memASCII(MemoryUtil.memAddress(name)));
        assertEquals(2, FT_Get_Name_Index(truetype, "flagon"));
        assertEquals(0, FT_Has_PS_Glyph_Names(truetype));
        ByteBuffer small = MemoryUtil.memCalloc(4);
        assertEquals(FT_Err_Ok, FT_Get_Glyph_Name(truetype, 2, small));
        assertEquals("fla", MemoryUtil.memASCII(MemoryUtil.memAddress(small)));
        assertEquals(FT_Err_Invalid_Glyph_Index, FT_Get_Glyph_Name(truetype, 3, name));
        FT_Done_Face(truetype);

        FontBuilder compact = new FontBuilder(1000, 800, -200, 0).cff("CFF ",
                new CffBuilder().glyph("endchar").glyph("endchar", 34).build());
        compact.glyph(500);
        FT_Face cff = open(compact.build());
        assertEquals(FT_Err_Ok, FT_Get_Glyph_Name(cff, 1, name));
        assertEquals("A", MemoryUtil.memASCII(MemoryUtil.memAddress(name)));
        assertEquals(1, FT_Get_Name_Index(cff, "A"));
        assertEquals(1, FT_Has_PS_Glyph_Names(cff));
        FT_Done_Face(cff);
    }

    @Test
    void rendersDistanceField() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(face, 'H', FT_LOAD_DEFAULT));
        FT_GlyphSlot slot = face.glyph();
        assertEquals(FT_Err_Ok, FT_Render_Glyph(slot, FT_RENDER_MODE_SDF));
        FT_Bitmap bitmap = slot.bitmap();

        assertEquals(21, bitmap.width());
        assertEquals(23, bitmap.rows());
        assertEquals(255, bitmap.num_grays());
        assertEquals(-7, slot.bitmap_left());
        assertEquals(15, slot.bitmap_top());
        ByteBuffer middle = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        int row = 11 * bitmap.pitch();
        assertEquals(0x08, middle.get(row) & 0xFF);
        assertEquals(0x78, middle.get(row + 7) & 0xFF);
        assertEquals(0x88, middle.get(row + 8) & 0xFF);
        assertEquals(0xA8, middle.get(row + 10) & 0xFF);
    }

    @Test
    void setsDistanceProperties() {
        ByteBuffer value = MemoryUtil.memAlloc(4).order(java.nio.ByteOrder.nativeOrder());
        value.putInt(0, 4);
        assertEquals(FT_Err_Ok, FT_Property_Set(library, "sdf", "spread", value));
        value.putInt(0, 1);
        assertEquals(FT_Err_Ok, FT_Property_Set(library, "sdf", "flip_sign", value));
        FT_Set_Pixel_Sizes(face, 0, 10);
        FT_Load_Char(face, 'H', FT_LOAD_RENDER | FT_RENDER_MODE_SDF << 16);
        FT_Bitmap bitmap = face.glyph().bitmap();

        assertEquals(13, bitmap.width());
        assertEquals(0x70, bitmap.buffer(bitmap.pitch() * bitmap.rows())
                .get(7 * bitmap.pitch() + 4) & 0xFF);
        value.putInt(0, 0);
        assertEquals(FT_Err_Ok, FT_Property_Get(library, "sdf", "spread", value));
        assertEquals(4, value.getInt(0));
        assertEquals(FT_Err_Invalid_Argument, FT_Property_Set(library, "sdf", "spread",
                value.putInt(0, 1)));
        assertEquals(FT_Err_Missing_Property, FT_Property_Set(library, "sdf", "size", value));
        assertEquals(FT_Err_Missing_Module, FT_Property_Set(library, "lcd", "spread", value));
    }

    @Test
    void rendersBitmapDistanceField() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        FT_Load_Char(face, 'H', FT_LOAD_RENDER);
        FT_GlyphSlot slot = face.glyph();
        assertEquals(FT_Err_Ok, FT_Render_Glyph(slot, FT_RENDER_MODE_SDF));
        FT_Bitmap bitmap = slot.bitmap();

        assertEquals(21, bitmap.width());
        assertEquals(-7, slot.bitmap_left());
        ByteBuffer pixels = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        int row = 11 * bitmap.pitch();
        assertTrue((pixels.get(row + 2) & 0xFF) < (pixels.get(row + 6) & 0xFF));
        assertTrue((pixels.get(row + 7) & 0xFF) < 128);
        assertTrue((pixels.get(row + 10) & 0xFF) > 128);
    }

    @Test
    void separatesOverlappingContours() {
        ByteBuffer value = MemoryUtil.memAlloc(1);
        value.put(0, (byte) 1);
        assertEquals(FT_Err_Ok, FT_Property_Set(library, "sdf", "overlaps", value));
        FT_Set_Pixel_Sizes(face, 0, 10);
        FT_Load_Char(face, 'O', FT_LOAD_DEFAULT);
        FT_Render_Glyph(face.glyph(), FT_RENDER_MODE_SDF);
        FT_Bitmap bitmap = face.glyph().bitmap();
        ByteBuffer pixels = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        int middle = (bitmap.rows() / 2) * bitmap.pitch();

        assertTrue((pixels.get(middle + bitmap.width() / 2) & 0xFF) < 128);
        assertTrue((pixels.get(middle + 9) & 0xFF) > 128);
        assertTrue((pixels.get(middle) & 0xFF) < 128);
    }

    @Test
    void leavesSpaceEmpty() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Ok, FT_Load_Char(face, ' ', FT_LOAD_RENDER));

        assertEquals(0, face.glyph().bitmap().width());
        assertNull(face.glyph().bitmap().buffer(0));
        assertEquals(3 * 64, face.glyph().advance().x());
    }

    @Test
    void kernsPair() {
        FT_Set_Pixel_Sizes(face, 0, 10);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FT_Vector kerning = FT_Vector.malloc(stack);
            FT_Get_Kerning(face, SQUARE, RING, FT_KERNING_UNSCALED, kerning);
            assertEquals(-50, kerning.x());
            FT_Get_Kerning(face, SQUARE, RING, FT_KERNING_UNFITTED, kerning);
            assertEquals(-32, kerning.x());
            FT_Get_Kerning(face, SQUARE, RING, FT_KERNING_DEFAULT, kerning);
            assertEquals(0, kerning.x());
            FT_Set_Pixel_Sizes(face, 0, 100);
            FT_Get_Kerning(face, SQUARE, RING, FT_KERNING_DEFAULT, kerning);
            assertEquals(-5 * 64, kerning.x());
        }
    }

    @Test
    void walksCharmap() {
        IntBuffer glyph = MemoryUtil.memAllocInt(1);

        assertEquals(' ', FT_Get_First_Char(face, glyph));
        assertEquals('H', FT_Get_Next_Char(face, ' ', glyph));
        assertEquals(SQUARE, glyph.get(0));
        assertEquals(0x1F600, FT_Get_Next_Char(face, 'i', glyph));
        assertEquals(0, FT_Get_Next_Char(face, 0x1F600, glyph));
        assertEquals(0, glyph.get(0));
        assertEquals(RING, FT_Get_Char_Index(face, 'O'));

        assertEquals(FT_Err_Invalid_Argument, FT_Select_Charmap(face, FT_ENCODING_MS_SYMBOL));
        assertEquals(FT_Err_Ok, FT_Set_Charmap(face, face.charmap()));
    }

    @Test
    void reportsErrors() {
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        byte[] cff = FontBuilder.sample();
        System.arraycopy(new byte[] {'O', 'T', 'T', 'O'}, 0, cff, 0, 4);

        assertEquals(FT_Err_Table_Missing, FT_New_Memory_Face(library, bytes(cff), 0, handle));
        assertEquals(NULL, handle.get(0));
        assertEquals(FT_Err_Unknown_File_Format,
                FT_New_Memory_Face(library, bytes(new byte[64]), 0, handle));
        assertEquals(FT_Err_Invalid_Argument,
                FT_New_Memory_Face(library, bytes(FontBuilder.sample()), 3, handle));
        assertEquals(FT_Err_Cannot_Open_Resource,
                FT_New_Face(library, "/no/such/font.ttf", 0, handle));
        FT_Set_Pixel_Sizes(face, 0, 10);
        assertEquals(FT_Err_Invalid_Argument, FT_Load_Glyph(face, 99, FT_LOAD_DEFAULT));
        assertEquals(FT_Err_Cannot_Render_Glyph, FT_Render_Glyph(face.glyph(), FT_RENDER_MODE_LCD));
    }

    @Test
    void reportsVersion() {
        IntBuffer major = MemoryUtil.memAllocInt(1);
        IntBuffer minor = MemoryUtil.memAllocInt(1);
        FT_Library_Version(library, major, minor, null);

        assertEquals(2, major.get(0));
        assertEquals(14, minor.get(0));
    }

    private FT_Face open(byte[] font) {
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_New_Memory_Face(library, bytes(font), 0, handle));
        return FT_Face.create(handle.get(0));
    }

    private static ByteBuffer bytes(byte[] font) {
        ByteBuffer buffer = MemoryUtil.memAlloc(font.length);
        buffer.put(font).flip();
        return buffer;
    }
}
