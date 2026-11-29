package dev.jayanpatel.flagon.lwjgl.internal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FixedTest {
    @Test
    void roundsLikeFreeType() {
        assertEquals(-1, Fixed.mulFix(-1, 0x8000));
        assertEquals(0x18000, Fixed.divFix(3, 2));
        assertEquals(0x7FFFFFFFL, Fixed.divFix(5, 0));
        assertEquals(-2, Fixed.mulDiv(-3, 2, 3));
    }

    @Test
    void measuresVectors() {
        assertEquals(5 << 16, Fixed.length(3 << 16, 4 << 16), 1);
        assertEquals(7, Fixed.length(0, -7));
        long[] vector = {3 << 16, -4 << 16};
        assertEquals(5 << 16, Fixed.normalize(vector), 1);
        assertEquals(39322, vector[0], 2);
        assertEquals(-52429, vector[1], 2);
        long[] axis = {0, -9};
        assertEquals(9, Fixed.normalize(axis));
        assertArrayEquals(new long[] {0, -65536}, axis);
        assertEquals(3 << 16, Fixed.squareRoot(9 << 16));
    }
}
