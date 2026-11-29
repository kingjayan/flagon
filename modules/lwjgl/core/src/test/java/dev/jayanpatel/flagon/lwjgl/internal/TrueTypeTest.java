package dev.jayanpatel.flagon.lwjgl.internal;

import static dev.jayanpatel.flagon.lwjgl.FontBuilder.RING;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SHIFTED;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SPACE;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SQUARE;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jayanpatel.flagon.lwjgl.CffBuilder;
import dev.jayanpatel.flagon.lwjgl.FontBuilder;
import java.nio.ByteBuffer;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class TrueTypeTest {
    @Test
    void readsHeader() {
        TrueType face = TrueType.parse(FontBuilder.sample(), 0);

        assertEquals(1, face.faceCount);
        assertEquals(5, face.glyphCount);
        assertEquals(1000, face.unitsPerEm);
        assertEquals(800, face.ascender);
        assertEquals(-200, face.descender);
        assertEquals(100, face.lineGap);
        assertEquals(800, face.advanceWidthMax);
        assertEquals("Flagon Test", face.family);
        assertEquals("Bold", face.style);
        assertEquals(1, face.macStyle);
        assertEquals(-100, face.underlinePosition);
        assertEquals(50, face.underlineThickness);
        assertEquals(700, face.xMax);
    }

    @Test
    void mapsCodes() {
        TrueType face = TrueType.parse(FontBuilder.sample(), 0);
        TrueType.Charmap basic = face.charmaps.get(0);
        TrueType.Charmap wide = face.charmaps.get(1);

        assertEquals(4, basic.format);
        assertEquals(SQUARE, basic.glyph('H'));
        assertEquals(RING, basic.glyph('O'));
        assertEquals(0, basic.glyph('Z'));
        assertEquals(0, basic.glyph(0x1F600));
        assertEquals(12, wide.format);
        assertEquals(SQUARE, wide.glyph(0x1F600));
        assertEquals(' ', wide.next(-1));
        assertEquals('O', wide.next('H'));
        assertEquals(0x1F600, wide.next('i'));
        assertEquals(-1, wide.next(0x1F600));
    }

    @Test
    void readsMetrics() {
        TrueType face = TrueType.parse(FontBuilder.sample(), 0);

        assertEquals(700, face.advance(SQUARE));
        assertEquals(100, face.leftBearing(SQUARE));
        assertEquals(250, face.advance(SPACE));
        assertTrue(face.hasKerning());
        assertEquals(-50, face.kerning(SQUARE, RING));
        assertEquals(0, face.kerning(RING, SQUARE));
    }

    @Test
    void readsOutlines() {
        TrueType face = TrueType.parse(FontBuilder.sample(), 0);

        TrueType.Outline square = face.outline(SQUARE);
        assertEquals(4, square.size);
        assertEquals(1, square.contours);
        assertArrayEquals(new float[] {100, 100, 600, 600}, Arrays.copyOf(square.x, 4));

        TrueType.Outline ring = face.outline(RING);
        assertEquals(12, ring.size);
        assertArrayEquals(new int[] {7, 11}, Arrays.copyOf(ring.ends, 2));
        assertEquals(TrueType.CONIC, ring.tags[1]);

        TrueType.Outline shifted = face.outline(SHIFTED);
        assertArrayEquals(new float[] {200, 200, 700, 700}, Arrays.copyOf(shifted.x, 4));
        assertEquals(0, face.outline(SPACE).size);
    }

    @Test
    void readsCollection() {
        byte[] single = FontBuilder.sample();
        int header = 20;
        ByteBuffer collection = ByteBuffer.allocate(header + single.length);
        collection.putInt(0x74746366).putInt(0x00010000).putInt(2).putInt(header).putInt(header)
                .put(single);
        int tables = collection.getShort(header + 4);
        for (int table = 0; table < tables; table++) {
            int record = header + 12 + 16 * table + 8;
            collection.putInt(record, collection.getInt(record) + header);
        }

        TrueType second = TrueType.parse(collection.array(), 1);
        assertEquals(2, second.faceCount);
        assertEquals("Flagon Test", second.family);
        assertEquals(4, second.outline(SQUARE).size);
        assertThrows(IllegalArgumentException.class, () -> TrueType.parse(collection.array(), 2));
    }

    @Test
    void refusesOtherFormats() {
        byte[] noLocations = FontBuilder.sample();
        int tables = ByteBuffer.wrap(noLocations).getShort(4);
        for (int table = 0; table < tables; table++) {
            if (noLocations[12 + 16 * table] == 'l') {
                noLocations[12 + 16 * table] = 'x';
            }
        }

        assertEquals("loca", assertThrows(TrueType.MissingTable.class,
                () -> TrueType.parse(noLocations, 0)).tag);
        assertThrows(UnsupportedOperationException.class,
                () -> TrueType.parse(new byte[64], 0));
        assertThrows(UnsupportedOperationException.class, () -> TrueType.parse(new byte[3], 0));
        assertThrows(IllegalArgumentException.class, () -> TrueType.parse(FontBuilder.sample(), 1));
    }

    @Test
    void readsCffOutlines() {
        TrueType face = cffFace(new CffBuilder()
                .glyph("endchar")
                .glyph("700 0 50 hstem hintmask:80 100 0 rmoveto 500 hlineto 700 vlineto"
                        + " -500 hlineto endchar", 34)
                .glyph("0 0 rmoveto 100 100 100 100 hvcurveto -200 -200 rlineto endchar", 125)
                .localSubr("500 hlineto return")
                .globalSubr("700 vlineto return")
                .glyph("100 0 rmoveto -107 callsubr -107 callgsubr -500 hlineto endchar")
                .glyph("50 300 65 194 endchar")
                .glyph("0 0 rmoveto 100 0 100 0 100 0 100 0 100 0 100 0 50 flex endchar")
                .build(), "CFF ");

        assertTrue(face.isCff());
        TrueType.Outline square = face.outline(1);
        assertEquals(4, square.size);
        assertArrayEquals(new float[] {100, 600, 600, 100}, Arrays.copyOf(square.x, 4));
        assertArrayEquals(new float[] {0, 0, 700, 700}, Arrays.copyOf(square.y, 4));

        TrueType.Outline curve = face.outline(2);
        assertArrayEquals(new byte[] {TrueType.ON, TrueType.CUBIC, TrueType.CUBIC, TrueType.ON},
                Arrays.copyOf(curve.tags, 4));
        assertArrayEquals(new float[] {0, 100, 200, 200}, Arrays.copyOf(curve.x, 4));
        assertEquals(4, curve.size);

        TrueType.Outline called = face.outline(3);
        assertArrayEquals(Arrays.copyOf(square.x, 4), Arrays.copyOf(called.x, 4));
        assertArrayEquals(Arrays.copyOf(square.y, 4), Arrays.copyOf(called.y, 4));

        TrueType.Outline accented = face.outline(4);
        assertEquals(2, accented.contours);
        assertEquals(50, accented.x[0]);
        assertEquals(300, accented.y[0]);
        assertEquals(100, accented.x[4]);

        TrueType.Outline flexed = face.outline(5);
        assertEquals(7, flexed.size);
        assertEquals(600, flexed.x[6]);
    }

    @Test
    void readsCff2Blend() {
        TrueType face = cffFace(new CffBuilder()
                .glyph("")
                .glyph("100 0 rmoveto 500 50 1 blend hlineto 700 vlineto -500 hlineto")
                .buildCff2(), "CFF2");

        TrueType.Outline square = face.outline(1);
        assertEquals(4, square.size);
        assertArrayEquals(new float[] {100, 600, 600, 100}, Arrays.copyOf(square.x, 4));
    }

    private static TrueType cffFace(byte[] table, String tag) {
        FontBuilder font = new FontBuilder(1000, 800, -200, 0).cff(tag, table);
        for (int glyph = 1; glyph < 6; glyph++) {
            font.glyph(700);
        }
        return TrueType.parse(font.map('H', 1).build(), 0);
    }

    @Test
    void fillsSquare() {
        long[] x = {64, 64, 6 * 64, 6 * 64};
        long[] y = {64, 8 * 64, 8 * 64, 64};
        byte[] pixels = GlyphRaster.fill(x, y, new byte[] {1, 1, 1, 1}, new int[] {3}, 1, 8, 8,
                false);

        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                int expected = row < 7 && column >= 1 && column < 6 ? 255 : 0;
                assertEquals(expected, pixels[row * 8 + column] & 0xFF, row + "," + column);
            }
        }
    }

    @Test
    void coversHalfPixel() {
        long[] x = {32, 32, 128, 128};
        long[] y = {0, 64, 64, 0};
        byte[] pixels = GlyphRaster.fill(x, y, new byte[] {1, 1, 1, 1}, new int[] {3}, 1, 2, 1,
                false);

        assertEquals(128, pixels[0] & 0xFF);
        assertEquals(255, pixels[1] & 0xFF);
    }

    @Test
    void leavesHole() {
        TrueType.Outline ring = TrueType.parse(FontBuilder.sample(), 0).outline(RING);
        long[] x = new long[ring.size];
        long[] y = new long[ring.size];
        for (int point = 0; point < ring.size; point++) {
            x[point] = (long) (ring.x[point] * 64 / 100);
            y[point] = (long) (ring.y[point] * 64 / 100);
        }
        byte[] pixels = GlyphRaster.fill(x, y, ring.tags, ring.ends, ring.contours, 7, 7, false);
        byte[] overlapped = GlyphRaster.fill(x, y, ring.tags, ring.ends, ring.contours, 7, 7,
                true);

        assertEquals(0, pixels[3 * 7 + 3] & 0xFF);
        assertEquals(255, pixels[3 * 7 + 1] & 0xFF);
        assertTrue((pixels[0] & 0xFF) < 64);
        assertEquals(0, overlapped[3 * 7 + 3] & 0xFF);
        assertEquals(255, overlapped[3 * 7 + 1] & 0xFF);
    }
}
