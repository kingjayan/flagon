package org.lwjgl.opengl;

import java.nio.FloatBuffer;

/**
 * gl 2.1: matrices that are not square, pixel buffer and srgb names
 */
public class GL21C extends GL20 {

    protected GL21C() {
    }

    public static final int GL_FLOAT_MAT2x3 = 0x8B65;
    public static final int GL_FLOAT_MAT2x4 = 0x8B66;
    public static final int GL_FLOAT_MAT3x2 = 0x8B67;
    public static final int GL_FLOAT_MAT3x4 = 0x8B68;
    public static final int GL_FLOAT_MAT4x2 = 0x8B69;
    public static final int GL_FLOAT_MAT4x3 = 0x8B6A;
    public static final int GL_PIXEL_PACK_BUFFER = 0x88EB;
    public static final int GL_PIXEL_UNPACK_BUFFER = 0x88EC;
    public static final int GL_PIXEL_PACK_BUFFER_BINDING = 0x88ED;
    public static final int GL_PIXEL_UNPACK_BUFFER_BINDING = 0x88EF;
    public static final int GL_SRGB = 0x8C40;
    public static final int GL_SRGB8 = 0x8C41;
    public static final int GL_SRGB_ALPHA = 0x8C42;
    public static final int GL_SRGB8_ALPHA8 = 0x8C43;
    public static final int GL_COMPRESSED_SRGB = 0x8C48;
    public static final int GL_COMPRESSED_SRGB_ALPHA = 0x8C49;

    public static void glUniformMatrix2x3fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 2, 3, transpose, value);
    }

    public static void glUniformMatrix2x3fv(int location, boolean transpose, float[] value) {
        matrices(location, 2, 3, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix2x3(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 2, 3, transpose, matrices);
    }

    public static void glUniformMatrix3x2fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 3, 2, transpose, value);
    }

    public static void glUniformMatrix3x2fv(int location, boolean transpose, float[] value) {
        matrices(location, 3, 2, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix3x2(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 3, 2, transpose, matrices);
    }

    public static void glUniformMatrix2x4fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 2, 4, transpose, value);
    }

    public static void glUniformMatrix2x4fv(int location, boolean transpose, float[] value) {
        matrices(location, 2, 4, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix2x4(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 2, 4, transpose, matrices);
    }

    public static void glUniformMatrix4x2fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 4, 2, transpose, value);
    }

    public static void glUniformMatrix4x2fv(int location, boolean transpose, float[] value) {
        matrices(location, 4, 2, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix4x2(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 4, 2, transpose, matrices);
    }

    public static void glUniformMatrix3x4fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 3, 4, transpose, value);
    }

    public static void glUniformMatrix3x4fv(int location, boolean transpose, float[] value) {
        matrices(location, 3, 4, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix3x4(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 3, 4, transpose, matrices);
    }

    public static void glUniformMatrix4x3fv(int location, boolean transpose,
                                          FloatBuffer value) {
        matrices(location, 4, 3, transpose, value);
    }

    public static void glUniformMatrix4x3fv(int location, boolean transpose, float[] value) {
        matrices(location, 4, 3, transpose, FloatBuffer.wrap(value));
    }

    public static void glUniformMatrix4x3(int location, boolean transpose,
                                        FloatBuffer matrices) {
        matrices(location, 4, 3, transpose, matrices);
    }

    static void matrices(int location, int columns, int rows, boolean transpose,
                         FloatBuffer values) {
        float[] data = read(values);
        device().uniformMatrices(location, columns, rows, transpose, data,
                data.length / (columns * rows));
    }
}
