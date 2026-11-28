package org.lwjgl.opengl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/**
 * gl 1.2, all of which is core profile
 */
public class GL12C extends GL11 {

    protected GL12C() {
    }

    public static final int GL_ALIASED_LINE_WIDTH_RANGE = 0x846E;
    public static final int GL_SMOOTH_POINT_SIZE_RANGE = 0xB12;
    public static final int GL_SMOOTH_POINT_SIZE_GRANULARITY = 0xB13;
    public static final int GL_SMOOTH_LINE_WIDTH_RANGE = 0xB22;
    public static final int GL_SMOOTH_LINE_WIDTH_GRANULARITY = 0xB23;
    public static final int GL_TEXTURE_BINDING_3D = 0x806A;
    public static final int GL_PACK_SKIP_IMAGES = 0x806B;
    public static final int GL_PACK_IMAGE_HEIGHT = 0x806C;
    public static final int GL_UNPACK_SKIP_IMAGES = 0x806D;
    public static final int GL_UNPACK_IMAGE_HEIGHT = 0x806E;
    public static final int GL_TEXTURE_3D = 0x806F;
    public static final int GL_PROXY_TEXTURE_3D = 0x8070;
    public static final int GL_TEXTURE_DEPTH = 0x8071;
    public static final int GL_TEXTURE_WRAP_R = 0x8072;
    public static final int GL_MAX_3D_TEXTURE_SIZE = 0x8073;
    public static final int GL_UNSIGNED_BYTE_3_3_2 = 0x8032;
    public static final int GL_UNSIGNED_BYTE_2_3_3_REV = 0x8362;
    public static final int GL_UNSIGNED_SHORT_5_6_5 = 0x8363;
    public static final int GL_UNSIGNED_SHORT_5_6_5_REV = 0x8364;
    public static final int GL_UNSIGNED_SHORT_4_4_4_4 = 0x8033;
    public static final int GL_UNSIGNED_SHORT_4_4_4_4_REV = 0x8365;
    public static final int GL_UNSIGNED_SHORT_5_5_5_1 = 0x8034;
    public static final int GL_UNSIGNED_SHORT_1_5_5_5_REV = 0x8366;
    public static final int GL_UNSIGNED_INT_8_8_8_8 = 0x8035;
    public static final int GL_UNSIGNED_INT_10_10_10_2 = 0x8036;
    public static final int GL_UNSIGNED_INT_2_10_10_10_REV = 0x8368;

    public static final int GL_TEXTURE_BASE_LEVEL = 0x813C;
    public static final int GL_TEXTURE_MAX_LEVEL = 0x813D;
    public static final int GL_TEXTURE_MIN_LOD = 0x813A;
    public static final int GL_TEXTURE_MAX_LOD = 0x813B;
    public static final int GL_CLAMP_TO_EDGE = 0x812F;
    public static final int GL_MAX_ELEMENTS_VERTICES = 0x80E8;
    public static final int GL_MAX_ELEMENTS_INDICES = 0x80E9;
    public static final int GL_UNSIGNED_INT_8_8_8_8_REV = 0x8367;
    public static final int GL_BGR = 0x80E0;
    public static final int GL_BGRA = 0x80E1;
    public static final int GL_RESCALE_NORMAL = 0x803A;

    public static void glDrawRangeElements(int mode, int start, int end, int count, int type,
                                           long offset) {
        if (end < start) {
            throw new IllegalArgumentException(
                    "glDrawRangeElements: end " + end + " is below start " + start);
        }
        GL11.glDrawElements(mode, count, type, offset);
    }

    public static void glDrawRangeElements(int mode, int start, int end, int type,
                                           ByteBuffer indices) {
        drawIndices(mode, type, indices, 0, -1);
    }

    public static void glDrawRangeElements(int mode, int start, int end, ByteBuffer indices) {
        drawIndices(mode, GL_UNSIGNED_BYTE, indices, 0, -1);
    }

    public static void glDrawRangeElements(int mode, int start, int end, ShortBuffer indices) {
        drawIndices(mode, GL_UNSIGNED_SHORT, indices, 0, -1);
    }

    public static void glDrawRangeElements(int mode, int start, int end, IntBuffer indices) {
        drawIndices(mode, GL_UNSIGNED_INT, indices, 0, -1);
    }
}
