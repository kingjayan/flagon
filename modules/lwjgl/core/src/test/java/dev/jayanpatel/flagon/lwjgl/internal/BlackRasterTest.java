package dev.jayanpatel.flagon.lwjgl.internal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BlackRasterTest {
    // a bar from 0.16 to 0.47 px, between pixel centers, four pixels tall
    private static final long[] X = {10, 10, 30, 30};
    private static final long[] Y = {0, 256, 256, 0};
    private static final byte[] TAGS = {1, 1, 1, 1};
    private static final int[] ENDS = {3};

    // the end rows are stubs, left out unless the outline includes them
    @Test
    void fillsDropouts() {
        byte[] bits = new byte[4];
        assertEquals(BlackRaster.OK, BlackRaster.render(X, Y, TAGS, ENDS, 1, 4, 0, bits, 4, 4, 1));
        assertArrayEquals(new byte[] {0, (byte) 0x80, (byte) 0x80, 0}, bits);
        bits = new byte[4];
        assertEquals(BlackRaster.OK,
                BlackRaster.render(X, Y, TAGS, ENDS, 1, 4, 0x20, bits, 4, 4, 1));
        assertArrayEquals(new byte[] {(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80}, bits);
    }

    @Test
    void ignoresDropouts() {
        byte[] bits = new byte[4];
        assertEquals(BlackRaster.OK,
                BlackRaster.render(X, Y, TAGS, ENDS, 1, 4, 0x8, bits, 4, 4, 1));
        assertArrayEquals(new byte[4], bits);
    }

    @Test
    void fillsCoveredPixels() {
        long[] x = {0, 0, 192, 192};
        long[] y = {0, 128, 128, 0};
        byte[] bits = new byte[4];
        assertEquals(BlackRaster.OK, BlackRaster.render(x, y, TAGS, ENDS, 1, 4, 0, bits, 4, 4, 1));
        assertArrayEquals(new byte[] {0, 0, (byte) 0xE0, (byte) 0xE0}, bits);
    }

    @Test
    void rejectsOpenContours() {
        assertEquals(BlackRaster.INVALID_OUTLINE,
                BlackRaster.render(X, Y, TAGS, new int[] {2}, 1, 4, 0, new byte[4], 4, 4, 1));
    }
}
