package dev.jayanpatel.flagon.lwjgl.internal;

import static dev.jayanpatel.flagon.lwjgl.FontBuilder.RING;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SHIFTED;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SPACE;
import static dev.jayanpatel.flagon.lwjgl.FontBuilder.SQUARE;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals(false, ring.on[1]);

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
        byte[] cff = FontBuilder.sample();
        cff[0] = 'O';
        cff[1] = 'T';
        cff[2] = 'T';
        cff[3] = 'O';

        assertThrows(UnsupportedOperationException.class, () -> TrueType.parse(cff, 0));
        assertThrows(UnsupportedOperationException.class,
                () -> TrueType.parse(new byte[64], 0));
        assertThrows(UnsupportedOperationException.class, () -> TrueType.parse(new byte[3], 0));
        assertThrows(IllegalArgumentException.class, () -> TrueType.parse(FontBuilder.sample(), 1));
    }

    @Test
    void fillsSquare() {
        float[] x = {1, 1, 6, 6};
        float[] y = {0, 7, 7, 0};
        byte[] pixels = GlyphRaster.fill(x, y, new boolean[] {true, true, true, true},
                new int[] {3}, 1, 8, 8);

        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                int expected = row < 7 && column >= 1 && column < 6 ? 255 : 0;
                assertEquals(expected, pixels[row * 8 + column] & 0xFF, row + "," + column);
            }
        }
    }

    @Test
    void coversHalfPixel() {
        float[] x = {0.5f, 0.5f, 2, 2};
        float[] y = {0, 1, 1, 0};
        byte[] pixels = GlyphRaster.fill(x, y, new boolean[] {true, true, true, true},
                new int[] {3}, 1, 2, 1);

        assertEquals(128, pixels[0] & 0xFF);
        assertEquals(255, pixels[1] & 0xFF);
    }

    @Test
    void leavesHole() {
        TrueType.Outline ring = TrueType.parse(FontBuilder.sample(), 0).outline(RING);
        float[] x = new float[ring.size];
        float[] y = new float[ring.size];
        for (int point = 0; point < ring.size; point++) {
            x[point] = ring.x[point] / 100;
            y[point] = 7 - ring.y[point] / 100;
        }
        byte[] pixels = GlyphRaster.fill(x, y, ring.on, ring.ends, ring.contours, 7, 7);

        assertEquals(0, pixels[3 * 7 + 3] & 0xFF);
        assertEquals(255, pixels[3 * 7 + 1] & 0xFF);
        assertTrue((pixels[0] & 0xFF) < 64);
    }
}
