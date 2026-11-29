package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.util.freetype.FreeType.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.BDF_Property;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Bitmap_Size;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;

class BitmapFontTest {
    private static final String BDF = """
            STARTFONT 2.1
            FONT -misc-test-medium-r-normal--8-80-75-75-c-50-iso10646-1
            SIZE 8 75 75
            FONTBOUNDINGBOX 5 8 0 -1
            STARTPROPERTIES 6
            FAMILY_NAME "Test"
            WEIGHT_NAME "Medium"
            FONT_ASCENT 7
            FONT_DESCENT 1
            CHARSET_REGISTRY "ISO10646"
            CHARSET_ENCODING "1"
            ENDPROPERTIES
            CHARS 2
            STARTCHAR B
            ENCODING 66
            SWIDTH 500 0
            DWIDTH 5 0
            BBX 4 7 0 0
            BITMAP
            E0
            90
            E0
            90
            90
            90
            E0
            ENDCHAR
            STARTCHAR A
            ENCODING 65
            SWIDTH 500 0
            DWIDTH 5 0
            BBX 5 7 0 0
            BITMAP
            20
            50
            88
            F8
            88
            88
            88
            ENDCHAR
            ENDFONT
            """;
    private static final byte[] LETTER_A = {0x20, 0x50, (byte) 0x88, (byte) 0xF8, (byte) 0x88,
        (byte) 0x88, (byte) 0x88};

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
    void loadsEmbeddedStrike() {
        FontBuilder font = new FontBuilder(1000, 800, -200, 100);
        font.glyph(700, new int[] {100, 0, 1, 100, 700, 1, 600, 700, 1, 600, 0, 1});
        font.glyph(700, new int[] {100, 0, 1, 100, 700, 1, 600, 700, 1});
        FT_Face face = open(font.table("EBLC", eblc()).table("EBDT", ebdt()).build());
        assertTrue(FT_HAS_FIXED_SIZES(face));
        assertTrue(FT_IS_SCALABLE(face));
        FT_Bitmap_Size.Buffer sizes = face.available_sizes();
        assertEquals(1, face.num_fixed_sizes());
        assertEquals(10, sizes.get(0).height());
        assertEquals(10 * 64, sizes.get(0).y_ppem());

        assertEquals(FT_Err_Ok, FT_Set_Pixel_Sizes(face, 0, 10));
        FT_GlyphSlot slot = face.glyph();
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_DEFAULT));
        assertEquals(FT_GLYPH_FORMAT_BITMAP, slot.format());
        FT_Bitmap bitmap = slot.bitmap();
        assertEquals(FT_PIXEL_MODE_MONO, bitmap.pixel_mode());
        assertEquals(6, bitmap.width());
        assertEquals(7, bitmap.rows());
        assertEquals(1, slot.bitmap_left());
        assertEquals(7, slot.bitmap_top());
        assertEquals(7 * 64, slot.advance().x());
        assertEquals((byte) 0xFC, bitmap.buffer(7).get(3));

        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_NO_BITMAP));
        assertEquals(FT_GLYPH_FORMAT_OUTLINE, slot.format());
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 2, FT_LOAD_DEFAULT));
        assertEquals(FT_GLYPH_FORMAT_OUTLINE, slot.format());
        assertEquals(FT_Err_Ok, FT_Set_Pixel_Sizes(face, 0, 12));
        assertEquals(FT_Err_Ok, FT_Load_Glyph(face, 1, FT_LOAD_DEFAULT));
        assertEquals(FT_GLYPH_FORMAT_OUTLINE, slot.format());
        assertEquals(FT_Err_Ok, FT_Select_Size(face, 0));
        assertEquals(10, face.size().metrics().y_ppem());
        FT_Done_Face(face);
    }

    @Test
    void loadsBdf() {
        FT_Face face = open(BDF.getBytes(StandardCharsets.US_ASCII));
        assertFalse(FT_IS_SCALABLE(face));
        assertTrue(FT_HAS_FIXED_SIZES(face));
        assertEquals(3, face.num_glyphs());
        assertEquals("Test", face.family_nameString());
        assertEquals("Regular", face.style_nameString());
        assertEquals(8, face.available_sizes().get(0).height());
        assertEquals(FT_ENCODING_UNICODE, face.charmap().encoding());

        PointerBuffer encoding = PointerBuffer.allocateDirect(1);
        PointerBuffer registry = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_Get_BDF_Charset_ID(face, encoding, registry));
        assertEquals("ISO10646", MemoryUtil.memASCII(registry.get(0)));
        assertEquals("1", MemoryUtil.memASCII(encoding.get(0)));
        BDF_Property property = BDF_Property.create();
        assertEquals(FT_Err_Ok, FT_Get_BDF_Property(face, "FAMILY_NAME", property));
        assertEquals(BDF_PROPERTY_TYPE_ATOM, property.type());
        assertEquals("Test", property.u_atomString());
        assertEquals(FT_Err_Ok, FT_Get_BDF_Property(face, "FONT_ASCENT", property));
        assertEquals(7, property.u_integer());
        assertEquals(FT_Err_Invalid_Argument, FT_Get_BDF_Property(face, "NOPE", property));

        assertLetterA(face);
        FT_Done_Face(face);
    }

    @Test
    void loadsPcf() throws IOException {
        byte[] pcf = pcf();
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
            gzip.write(pcf);
        }
        for (byte[] bytes : new byte[][] {pcf, packed.toByteArray()}) {
            FT_Face face = open(bytes);
            assertEquals(3, face.num_glyphs());
            assertEquals("Test", face.family_nameString());
            assertEquals("Bold", face.style_nameString());
            assertEquals(FT_STYLE_FLAG_BOLD, face.style_flags());
            assertTrue(FT_IS_FIXED_WIDTH(face));
            assertEquals(8, face.available_sizes().get(0).height());
            assertLetterA(face);
            FT_Done_Face(face);
        }
    }

    @Test
    void rejectsMissingSize() {
        FT_Face face = open(BDF.getBytes(StandardCharsets.US_ASCII));
        assertEquals(FT_Err_Invalid_Pixel_Size, FT_Set_Pixel_Sizes(face, 0, 30));
        FT_Done_Face(face);
        assertEquals(FT_Err_Unknown_File_Format, FT_New_Memory_Face(library,
                bytes("STARTFOO".getBytes(StandardCharsets.US_ASCII)), 0,
                PointerBuffer.allocateDirect(1)));
    }

    private void assertLetterA(FT_Face face) {
        assertEquals(FT_Err_Ok, FT_Select_Size(face, 0));
        assertEquals(FT_Err_Ok, FT_Load_Char(face, 'A', FT_LOAD_RENDER));
        FT_GlyphSlot slot = face.glyph();
        FT_Bitmap bitmap = slot.bitmap();
        assertEquals(FT_PIXEL_MODE_MONO, bitmap.pixel_mode());
        assertEquals(5, bitmap.width());
        assertEquals(7, bitmap.rows());
        assertEquals(1, bitmap.pitch());
        assertEquals(7, slot.bitmap_top());
        assertEquals(5 * 64, slot.advance().x());
        byte[] pixels = new byte[7];
        bitmap.buffer(7).get(pixels);
        assertArrayEquals(LETTER_A, pixels);
        assertEquals(1, FT_Get_Char_Index(face, 'A'));
    }

    private FT_Face open(byte[] font) {
        PointerBuffer handle = PointerBuffer.allocateDirect(1);
        assertEquals(FT_Err_Ok, FT_New_Memory_Face(library, bytes(font), 0, handle));
        return FT_Face.create(handle.get(0));
    }

    // one 10 ppem strike holding a 6x7 square for glyph 1
    private static byte[] eblc() {
        ByteBuffer out = ByteBuffer.allocate(80);
        out.putInt(0x00020000).putInt(1);
        out.putInt(56).putInt(24).putInt(1).putInt(0);
        for (int line = 0; line < 2; line++) {
            out.put((byte) 8).put((byte) -2).put((byte) 7).put((byte) 1).put(new byte[8]);
        }
        out.putShort((short) 1).putShort((short) 1).put((byte) 10).put((byte) 10).put((byte) 1)
                .put((byte) 1);
        out.putShort((short) 1).putShort((short) 1).putInt(8);
        out.putShort((short) 1).putShort((short) 1).putInt(4).putInt(0).putInt(12);
        return out.array();
    }

    private static byte[] ebdt() {
        ByteBuffer out = ByteBuffer.allocate(16);
        out.putInt(0x00020000).put(new byte[] {7, 6, 1, 7, 7});
        for (int row = 0; row < 7; row++) {
            out.put((byte) 0xFC);
        }
        return out.array();
    }

    // the bdf font as pcf, msb first with big-endian table bodies
    private static byte[] pcf() {
        String[][] atoms = {{"FAMILY_NAME", "Test"}, {"WEIGHT_NAME", "Bold"},
            {"CHARSET_REGISTRY", "ISO10646"}, {"CHARSET_ENCODING", "1"}};
        ByteArrayOutputStream strings = new ByteArrayOutputStream();
        ByteBuffer properties = table(256);
        properties.putInt(atoms.length + 2);
        int[] offsets = new int[2 * atoms.length + 2];
        String[] texts = new String[offsets.length];
        for (int atom = 0; atom < atoms.length; atom++) {
            texts[2 * atom] = atoms[atom][0];
            texts[2 * atom + 1] = atoms[atom][1];
        }
        texts[2 * atoms.length] = "FONT_ASCENT";
        texts[2 * atoms.length + 1] = "FONT_DESCENT";
        for (int text = 0; text < texts.length; text++) {
            offsets[text] = strings.size();
            strings.writeBytes(texts[text].getBytes(StandardCharsets.US_ASCII));
            strings.write(0);
        }
        for (int atom = 0; atom < atoms.length; atom++) {
            properties.putInt(offsets[2 * atom]).put((byte) 1).putInt(offsets[2 * atom + 1]);
        }
        properties.putInt(offsets[2 * atoms.length]).put((byte) 0).putInt(7);
        properties.putInt(offsets[2 * atoms.length + 1]).put((byte) 0).putInt(1);
        while (properties.position() % 4 != 0) {
            properties.put((byte) 0);
        }
        properties.putInt(strings.size()).put(strings.toByteArray());

        ByteBuffer accelerators = table(64);
        accelerators.put(new byte[] {1, 1, 0, 1, 0, 0, 0, 0}).putInt(7).putInt(1).putInt(0);
        accelerators.putShort((short) 0).putShort((short) 4).putShort((short) 5)
                .putShort((short) 7).putShort((short) 0).putShort((short) 0);
        accelerators.putShort((short) 0).putShort((short) 5).putShort((short) 5)
                .putShort((short) 7).putShort((short) 0).putShort((short) 0);

        ByteBuffer metrics = table(32);
        metrics.putInt(2);
        metrics.putShort((short) 0).putShort((short) 5).putShort((short) 5).putShort((short) 7)
                .putShort((short) 0).putShort((short) 0);
        metrics.putShort((short) 0).putShort((short) 4).putShort((short) 5).putShort((short) 7)
                .putShort((short) 0).putShort((short) 0);

        byte[] letterB = {(byte) 0xE0, (byte) 0x90, (byte) 0xE0, (byte) 0x90, (byte) 0x90,
            (byte) 0x90, (byte) 0xE0};
        ByteBuffer bitmaps = table(64);
        bitmaps.putInt(2).putInt(0).putInt(7).putInt(14).putInt(0).putInt(0).putInt(0);
        bitmaps.put(LETTER_A).put(letterB);

        ByteBuffer encodings = table(32);
        encodings.putShort((short) 65).putShort((short) 66).putShort((short) 0)
                .putShort((short) 0).putShort((short) 65).putShort((short) 0)
                .putShort((short) 1);

        ByteBuffer[] bodies = {properties, accelerators, metrics, bitmaps, encodings};
        int[] types = {1, 256, 4, 8, 32};
        ByteBuffer out = ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN);
        out.put(new byte[] {1, 'f', 'c', 'p'}).putInt(bodies.length);
        int at = 8 + 16 * bodies.length;
        for (int index = 0; index < bodies.length; index++) {
            int size = (bodies[index].position() + 3) & ~3;
            out.putInt(types[index]).putInt(0x0C).putInt(size).putInt(at);
            at += size;
        }
        for (ByteBuffer body : bodies) {
            int size = (body.position() + 3) & ~3;
            out.put(body.array(), 0, size);
        }
        byte[] font = new byte[out.position()];
        out.flip().get(font);
        return font;
    }

    // a table body after its little-endian format word
    private static ByteBuffer table(int capacity) {
        ByteBuffer body = ByteBuffer.allocate(capacity);
        body.order(ByteOrder.LITTLE_ENDIAN).putInt(0x0C).order(ByteOrder.BIG_ENDIAN);
        return body;
    }

    private static ByteBuffer bytes(byte[] font) {
        ByteBuffer buffer = MemoryUtil.memAlloc(font.length);
        buffer.put(font).flip();
        return buffer;
    }
}
