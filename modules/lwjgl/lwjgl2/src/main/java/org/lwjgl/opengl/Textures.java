package org.lwjgl.opengl;

import dev.jayanpatel.flagon.lwjgl.internal.GLState;
import dev.jayanpatel.flagon.lwjgl.internal.PixelSizes;
import dev.jayanpatel.flagon.platform.graphics.EsContext;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

// cube maps, and the formats a graphics device cannot hold, go to the es context
final class Textures {
    static final int COMPARE_MODE = 0x884C;
    static final int COMPARE_FUNC = 0x884D;
    private static final int CUBE_MAP = 0x8513;
    private static final int CUBE_MAP_POSITIVE_X = 0x8515;
    private static final int CUBE_MAP_NEGATIVE_Z = 0x851A;
    private static final int WRAP_R = 0x8072;
    private static final int RGBA8 = 0x8058;
    private static final int RED = 0x1903;
    private static final int R8 = 0x8229;
    private static final int DEPTH_COMPONENT = 0x1902;
    private static final int DEPTH_COMPONENT24 = 0x81A6;
    private static final int DEPTH_COMPONENT32 = 0x81A7;
    private static final int DEPTH_COMPONENT32F = 0x8CAC;
    private static final int DEPTH_STENCIL = 0x84F9;
    private static final int DEPTH24_STENCIL8 = 0x88F0;
    private static final int[] UNPACK = {GL11C.GL_UNPACK_ROW_LENGTH, GL11C.GL_UNPACK_SKIP_ROWS,
            GL11C.GL_UNPACK_SKIP_PIXELS, GL11C.GL_UNPACK_ALIGNMENT};

    private Textures() {
    }

    static boolean isCube(int target) {
        return target == CUBE_MAP
                || target >= CUBE_MAP_POSITIVE_X && target <= CUBE_MAP_NEGATIVE_Z;
    }

    static boolean isDirect(int target, int format, int type) {
        return isCube(target) || target == GL11C.GL_TEXTURE_2D && !isPlain(format, type);
    }

    private static boolean isPlain(int format, int type) {
        return GL11C.isColor(format) && (type == GL11C.GL_UNSIGNED_BYTE
                || type == GL12.GL_UNSIGNED_INT_8_8_8_8_REV);
    }

    static boolean isDirectParameter(int target, int name) {
        return isCube(target) || target == GL11C.GL_TEXTURE_2D
                && (name == COMPARE_MODE || name == COMPARE_FUNC || name == WRAP_R);
    }

    static void parameter(int target, int name, float value) {
        switch (name) {
            // webgl has no lod bias
            case GL11C.GL_TEXTURE_LOD_BIAS -> { }
            case GL11C.GL_TEXTURE_MIN_LOD, GL11C.GL_TEXTURE_MAX_LOD ->
                    es().texParameterf(target, name, value);
            case GL11C.GL_TEXTURE_WRAP_S, GL11C.GL_TEXTURE_WRAP_T, WRAP_R ->
                    es().texParameteri(target, name, value == GL11C.GL_CLAMP
                            ? GL12.GL_CLAMP_TO_EDGE : (int) value);
            case GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_TEXTURE_MAG_FILTER,
                 GL11C.GL_TEXTURE_BASE_LEVEL, GL11C.GL_TEXTURE_MAX_LEVEL,
                 COMPARE_MODE, COMPARE_FUNC ->
                    es().texParameteri(target, name, (int) value);
            default -> throw new UnsupportedOperationException(
                    "glTexParameteri does not emulate parameter 0x" + Integer.toHexString(name)
                            + " of target 0x" + Integer.toHexString(target));
        }
    }

    static void image(int target, int level, int internalFormat, int width, int height,
                      int format, int type, ByteBuffer pixels) {
        begin(target, level, width, height, "glTexImage2D");
        if (isPlain(format, type)) {
            es().texImage2D(target, level, RGBA8, width, height, 0, GL11C.GL_RGBA,
                    GL11C.GL_UNSIGNED_BYTE, pixels == null ? null
                            : GL11C.readRgba(pixels, width, height, format, "glTexImage2D"));
            return;
        }
        byte[] data = pixels == null ? null : remaining(pixels);
        setUnpack(true);
        es().texImage2D(target, level, sized(internalFormat, type), width, height, 0, format,
                pixelType(internalFormat, type), data);
        setUnpack(false);
    }

    static void image(int target, int level, int internalFormat, int width, int height,
                      int format, int type, long offset) {
        requireUnpackable(format, type, "glTexImage2D");
        begin(target, level, width, height, "glTexImage2D");
        setUnpack(true);
        es().texImage2D(target, level, sized(internalFormat, type), width, height, 0, format,
                pixelType(internalFormat, type), offset);
        setUnpack(false);
    }

    static void subImage(int target, int level, int x, int y, int width, int height,
                         int format, int type, ByteBuffer pixels) {
        GLState.get().refuseWhileRecording("glTexSubImage2D");
        if (isPlain(format, type)) {
            es().texSubImage2D(target, level, x, y, width, height, GL11C.GL_RGBA,
                    GL11C.GL_UNSIGNED_BYTE,
                    GL11C.readRgba(pixels, width, height, format, "glTexSubImage2D"));
            return;
        }
        byte[] data = remaining(pixels);
        setUnpack(true);
        es().texSubImage2D(target, level, x, y, width, height, format, type, data);
        setUnpack(false);
    }

    static void subImage(int target, int level, int x, int y, int width, int height,
                         int format, int type, long offset) {
        requireUnpackable(format, type, "glTexSubImage2D");
        GLState.get().refuseWhileRecording("glTexSubImage2D");
        setUnpack(true);
        es().texSubImage2D(target, level, x, y, width, height, format, type, offset);
        setUnpack(false);
    }

    static ByteBuffer bytes(IntBuffer pixels) {
        if (pixels == null) {
            return null;
        }
        ByteBuffer bytes = ByteBuffer.allocate(pixels.remaining() * Integer.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        bytes.asIntBuffer().put(pixels.duplicate());
        return bytes;
    }

    // bytes from the first one given to the last one read
    static int span(int format, int type, int width, int height) {
        if (width == 0 || height == 0) {
            return 0;
        }
        int pixel = PixelSizes.bytes(format, type, 1, 1, 1);
        return (unpack(GL11C.GL_UNPACK_SKIP_ROWS) + height - 1) * rowBytes(pixel, width)
                + (unpack(GL11C.GL_UNPACK_SKIP_PIXELS) + width) * pixel;
    }

    static int rowBytes(int pixel, int width) {
        int length = unpack(GL11C.GL_UNPACK_ROW_LENGTH);
        int alignment = unpack(GL11C.GL_UNPACK_ALIGNMENT);
        return ((length == 0 ? width : length) * pixel + alignment - 1) / alignment * alignment;
    }

    static int unpack(int name) {
        return GLState.get().pixelStore(name, fallback(name));
    }

    private static int fallback(int name) {
        return name == GL11C.GL_UNPACK_ALIGNMENT ? 4 : 0;
    }

    // the device uploads with the defaults, so they come back after each call
    private static void setUnpack(boolean given) {
        for (int name : UNPACK) {
            int value = unpack(name);
            if (value != fallback(name)) {
                es().pixelStorei(name, given ? value : fallback(name));
            }
        }
    }

    private static void begin(int target, int level, int width, int height, String call) {
        GLState.get().refuseWhileRecording(call);
        GL11C.requireLevel(level);
        GLState.get().recordLevelSize(isCube(target), level, width, height);
    }

    private static void requireUnpackable(int format, int type, String call) {
        if (isPlain(format, type) && (format != GL11C.GL_RGBA
                || type != GL11C.GL_UNSIGNED_BYTE)) {
            throw new UnsupportedOperationException(call + " does not convert format 0x"
                    + Integer.toHexString(format) + " from a pixel unpack buffer; use "
                    + "GL_RGBA and GL_UNSIGNED_BYTE");
        }
    }

    // webgl takes fewer internal formats than desktop gl
    private static int sized(int internalFormat, int type) {
        return switch (internalFormat) {
            case RED -> R8;
            case GL11C.GL_RGBA -> type == GL11C.GL_UNSIGNED_BYTE ? RGBA8 : internalFormat;
            case DEPTH_COMPONENT, DEPTH_COMPONENT32 -> type == GL11C.GL_FLOAT
                    ? DEPTH_COMPONENT32F : DEPTH_COMPONENT24;
            case DEPTH_STENCIL -> DEPTH24_STENCIL8;
            default -> internalFormat;
        };
    }

    private static int pixelType(int internalFormat, int type) {
        boolean depth = internalFormat == DEPTH_COMPONENT || internalFormat == DEPTH_COMPONENT32
                || internalFormat == DEPTH_COMPONENT24;
        return depth && type == GL11C.GL_UNSIGNED_BYTE ? GL11C.GL_UNSIGNED_INT : type;
    }

    private static byte[] remaining(ByteBuffer pixels) {
        byte[] bytes = new byte[pixels.remaining()];
        pixels.duplicate().get(bytes);
        return bytes;
    }

    private static EsContext es() {
        return GLState.get().device().es();
    }
}
