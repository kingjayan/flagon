package dev.jayanpatel.flagon.sandbox;

import static org.lwjgl.util.freetype.FreeType.*;

import dev.jayanpatel.flagon.lwjgl.CffBuilder;
import dev.jayanpatel.flagon.lwjgl.FontBuilder;
import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Vector;

public final class FreeTypeDemoProgram implements Program {
    private static final String BDF = """
            STARTFONT 2.1
            FONT -misc-demo-medium-r-normal--8-80-75-75-c-50-iso10646-1
            SIZE 8 75 75
            FONTBOUNDINGBOX 5 8 0 -1
            STARTPROPERTIES 2
            FONT_ASCENT 7
            FONT_DESCENT 1
            ENDPROPERTIES
            CHARS 1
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

    @Override
    public String id() {
        return "freetype";
    }

    @Override
    public String description() {
        return "renders and hints glyphs from truetype, cff and bdf fonts with lwjgl 3 freetype";
    }

    @Override
    public void run(String[] arguments) {
        ConsoleSink console = Platforms.get().console();
        byte[] bytes = FontBuilder.sample();
        ByteBuffer font = MemoryUtil.memAlloc(bytes.length);
        font.put(bytes).flip();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer handle = stack.mallocPointer(1);
            FT_Init_FreeType(handle);
            long library = handle.get(0);
            int opened = FT_New_Memory_Face(library, font, 0, handle);
            FT_Face face = FT_Face.create(handle.get(0));
            console.info("freetype: opened " + (opened == FT_Err_Ok) + ", "
                    + face.family_nameString() + " " + face.style_nameString() + " with "
                    + face.num_glyphs() + " glyphs");

            FT_Set_Pixel_Sizes(face, 0, 10);
            FT_GlyphSlot slot = face.glyph();
            FT_Load_Char(face, 'H', FT_LOAD_RENDER);
            FT_Bitmap bitmap = slot.bitmap();
            console.info("freetype: H is " + bitmap.width() + "x" + bitmap.rows() + " at "
                    + slot.bitmap_left() + "," + slot.bitmap_top() + ", covered "
                    + coverage(bitmap) + "%, advance " + (slot.advance().x() >> 6));

            FT_Load_Char(face, 'O', FT_LOAD_RENDER);
            ByteBuffer ring = bitmap.buffer(bitmap.rows() * bitmap.pitch());
            int middle = (bitmap.rows() / 2) * bitmap.pitch() + bitmap.width() / 2;
            console.info("freetype: O has a hole " + (ring.get(middle) == 0)
                    + " and a solid edge " + ((ring.get(middle - 2) & 0xFF) == 255));

            FT_Vector kerning = FT_Vector.malloc(stack);
            FT_Get_Kerning(face, FT_Get_Char_Index(face, 'H'), FT_Get_Char_Index(face, 'O'),
                    FT_KERNING_UNSCALED, kerning);
            console.info("freetype: H to O kerns " + kerning.x() + " units");

            FT_Load_Char(face, 'H', FT_LOAD_RENDER | FT_LOAD_MONOCHROME);
            console.info("freetype: mono H row reads "
                    + Integer.toBinaryString(bitmap.buffer(bitmap.pitch()).get(0) & 0xFF));

            FT_Load_Char(face, 'H', FT_LOAD_DEFAULT);
            FT_Render_Glyph(slot, FT_RENDER_MODE_SDF);
            ByteBuffer field = bitmap.buffer(bitmap.rows() * bitmap.pitch());
            int edge = 11 * bitmap.pitch() + 7;
            console.info("freetype: sdf H is " + bitmap.width() + "x" + bitmap.rows()
                    + " with " + Integer.toHexString(field.get(edge) & 0xFF) + " and "
                    + Integer.toHexString(field.get(edge + 1) & 0xFF) + " at its edge");

            FontBuilder compact = new FontBuilder(1000, 800, -200, 0).cff("CFF ",
                    new CffBuilder().glyph("endchar")
                            .glyph("100 0 rmoveto 500 hlineto 0 300 -200 400 -300 0 rrcurveto"
                                    + " endchar")
                            .build());
            compact.glyph(700);
            byte[] cffBytes = compact.map('A', 1).build();
            ByteBuffer cffFont = MemoryUtil.memAlloc(cffBytes.length);
            cffFont.put(cffBytes).flip();
            FT_New_Memory_Face(library, cffFont, 0, handle);
            FT_Face cff = FT_Face.create(handle.get(0));
            FT_Set_Pixel_Sizes(cff, 0, 10);
            FT_Load_Char(cff, 'A', FT_LOAD_NO_HINTING);
            FT_GlyphSlot cffSlot = cff.glyph();
            console.info("freetype: cff A has " + cffSlot.outline().n_points()
                    + " points, cubic "
                    + (cffSlot.outline().tags().get(2) == FT_CURVE_TAG_CUBIC) + ", advance "
                    + (cffSlot.advance().x() >> 6));
            FT_Done_Face(cff);

            FontBuilder hinted = new FontBuilder(1000, 800, -200, 0);
            hinted.glyph(700, new byte[] {(byte) 0xB0, 0, 0x2B},
                    new int[] {110, 0, 1, 110, 710, 1, 600, 710, 1, 600, 0, 1});
            byte[] hintedBytes = hinted.table("fpgm", new byte[] {(byte) 0xB0, 0, 0x2C, 0x00,
                (byte) 0xB0, 1, 0x2F, 0x30, 0x2D}).build();
            ByteBuffer hintedFont = MemoryUtil.memAlloc(hintedBytes.length);
            hintedFont.put(hintedBytes).flip();
            FT_New_Memory_Face(library, hintedFont, 0, handle);
            FT_Face bytecode = FT_Face.create(handle.get(0));
            FT_Set_Pixel_Sizes(bytecode, 0, 10);
            FT_Load_Glyph(bytecode, 1, FT_LOAD_NO_HINTING);
            long soft = bytecode.glyph().outline().points().get(1).y();
            FT_Load_Glyph(bytecode, 1, FT_LOAD_DEFAULT);
            console.info("freetype: hinting moves a " + soft + " edge to "
                    + bytecode.glyph().outline().points().get(1).y());
            FT_Done_Face(bytecode);

            byte[] bdfBytes = BDF.getBytes(StandardCharsets.US_ASCII);
            ByteBuffer bdfFont = MemoryUtil.memAlloc(bdfBytes.length);
            bdfFont.put(bdfBytes).flip();
            FT_New_Memory_Face(library, bdfFont, 0, handle);
            FT_Face bdf = FT_Face.create(handle.get(0));
            FT_Select_Size(bdf, 0);
            FT_Load_Char(bdf, 'A', FT_LOAD_RENDER);
            FT_Bitmap letter = bdf.glyph().bitmap();
            console.info("freetype: bdf A is " + letter.width() + "x" + letter.rows()
                    + ", mono " + (letter.pixel_mode() == FT_PIXEL_MODE_MONO) + ", advance "
                    + (bdf.glyph().advance().x() >> 6));
            FT_Done_Face(bdf);

            FT_Done_Face(face);
            FT_Done_FreeType(library);
        }
    }

    private static int coverage(FT_Bitmap bitmap) {
        ByteBuffer pixels = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        long sum = 0;
        for (int at = 0; at < pixels.capacity(); at++) {
            sum += pixels.get(at) & 0xFF;
        }
        return (int) (sum * 100 / (255L * pixels.capacity()));
    }
}
