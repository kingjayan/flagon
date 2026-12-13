package dev.jayanpatel.flagon.platform.webgpu;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

// gl texture formats, the webgpu formats that hold them, and pixel conversion both ways
final class Formats {
    static final int NORMALIZED = 0;
    static final int FLOAT = 1;
    static final int SINT = 2;
    static final int UINT = 3;
    static final int DEPTH = 4;
    static final int STENCIL = 5;
    static final int DEPTH_STENCIL = 6;

    static final class Format {
        final int id = GlObjects.nextId();
        final int internal;
        final String gpu;
        final boolean wideFloat;
        // bytes per texel of the gpu format; 0 for compressed formats
        final int bytes;
        final int kind;
        final int base;
        // red, green, blue, alpha, depth and stencil bits
        final int[] bits;
        final boolean srgb;
        final boolean signed;
        // compressed block size and bytes, or 0
        final int blockWidth;
        final int blockHeight;
        final int blockBytes;
        final String feature;

        Format(int internal, String gpu, int bytes, int kind, int base, int[] bits, boolean srgb,
               boolean signed, int blockWidth, int blockHeight, int blockBytes, String feature) {
            this.internal = internal;
            this.gpu = gpu;
            wideFloat = gpu.contains("32float");
            this.bytes = bytes;
            this.kind = kind;
            this.base = base;
            this.bits = bits;
            this.srgb = srgb;
            this.signed = signed;
            this.blockWidth = blockWidth;
            this.blockHeight = blockHeight;
            this.blockBytes = blockBytes;
            this.feature = feature;
        }

        boolean compressed() {
            return blockBytes != 0;
        }

        boolean depth() {
            return kind == DEPTH || kind == DEPTH_STENCIL;
        }

        boolean stencil() {
            return kind == STENCIL || kind == DEPTH_STENCIL;
        }

        boolean integer() {
            return kind == SINT || kind == UINT;
        }

        // components the gpu format stores
        int components() {
            if (gpu.startsWith("rgba") || gpu.startsWith("rgb10") || gpu.startsWith("rgb9")
                    || gpu.startsWith("rg11")) {
                return 4;
            }
            return gpu.startsWith("rg") ? 2 : 1;
        }
    }

    private static final Map<Integer, Format> BY_INTERNAL = new HashMap<>();

    static {
        color(Gl.R8, "r8unorm", 1, NORMALIZED, Gl.RED, 8, 0, 0, 0);
        color(Gl.R8_SNORM, "r8snorm", 1, NORMALIZED, Gl.RED, 8, 0, 0, 0);
        color(Gl.RG8, "rg8unorm", 2, NORMALIZED, Gl.RG, 8, 8, 0, 0);
        color(Gl.RG8_SNORM, "rg8snorm", 2, NORMALIZED, Gl.RG, 8, 8, 0, 0);
        color(Gl.RGB8, "rgba8unorm", 4, NORMALIZED, Gl.RGB, 8, 8, 8, 0);
        color(Gl.RGB8_SNORM, "rgba8snorm", 4, NORMALIZED, Gl.RGB, 8, 8, 8, 0);
        color(Gl.RGB565, "rgba8unorm", 4, NORMALIZED, Gl.RGB, 5, 6, 5, 0);
        color(Gl.RGBA4, "rgba8unorm", 4, NORMALIZED, Gl.RGBA, 4, 4, 4, 4);
        color(Gl.RGB5_A1, "rgba8unorm", 4, NORMALIZED, Gl.RGBA, 5, 5, 5, 1);
        color(Gl.RGBA8, "rgba8unorm", 4, NORMALIZED, Gl.RGBA, 8, 8, 8, 8);
        color(Gl.RGBA8_SNORM, "rgba8snorm", 4, NORMALIZED, Gl.RGBA, 8, 8, 8, 8);
        color(Gl.RGB10_A2, "rgb10a2unorm", 4, NORMALIZED, Gl.RGBA, 10, 10, 10, 2);
        color(Gl.RGB10_A2UI, "rgb10a2uint", 4, UINT, Gl.RGBA_INTEGER, 10, 10, 10, 2);
        color(Gl.SRGB8, "rgba8unorm-srgb", 4, NORMALIZED, Gl.RGB, 8, 8, 8, 0);
        color(Gl.SRGB8_ALPHA8, "rgba8unorm-srgb", 4, NORMALIZED, Gl.RGBA, 8, 8, 8, 8);
        color(Gl.R16F, "r16float", 2, FLOAT, Gl.RED, 16, 0, 0, 0);
        color(Gl.RG16F, "rg16float", 4, FLOAT, Gl.RG, 16, 16, 0, 0);
        color(Gl.RGB16F, "rgba16float", 8, FLOAT, Gl.RGB, 16, 16, 16, 0);
        color(Gl.RGBA16F, "rgba16float", 8, FLOAT, Gl.RGBA, 16, 16, 16, 16);
        color(Gl.R32F, "r32float", 4, FLOAT, Gl.RED, 32, 0, 0, 0);
        color(Gl.RG32F, "rg32float", 8, FLOAT, Gl.RG, 32, 32, 0, 0);
        color(Gl.RGB32F, "rgba32float", 16, FLOAT, Gl.RGB, 32, 32, 32, 0);
        color(Gl.RGBA32F, "rgba32float", 16, FLOAT, Gl.RGBA, 32, 32, 32, 32);
        color(Gl.R11F_G11F_B10F, "rg11b10ufloat", 4, FLOAT, Gl.RGB, 11, 11, 10, 0);
        color(Gl.RGB9_E5, "rgb9e5ufloat", 4, FLOAT, Gl.RGB, 9, 9, 9, 0);
        integer(Gl.R8I, "r8sint", 1, SINT, Gl.RED_INTEGER, 8, 1);
        integer(Gl.R8UI, "r8uint", 1, UINT, Gl.RED_INTEGER, 8, 1);
        integer(Gl.R16I, "r16sint", 2, SINT, Gl.RED_INTEGER, 16, 1);
        integer(Gl.R16UI, "r16uint", 2, UINT, Gl.RED_INTEGER, 16, 1);
        integer(Gl.R32I, "r32sint", 4, SINT, Gl.RED_INTEGER, 32, 1);
        integer(Gl.R32UI, "r32uint", 4, UINT, Gl.RED_INTEGER, 32, 1);
        integer(Gl.RG8I, "rg8sint", 2, SINT, Gl.RG_INTEGER, 8, 2);
        integer(Gl.RG8UI, "rg8uint", 2, UINT, Gl.RG_INTEGER, 8, 2);
        integer(Gl.RG16I, "rg16sint", 4, SINT, Gl.RG_INTEGER, 16, 2);
        integer(Gl.RG16UI, "rg16uint", 4, UINT, Gl.RG_INTEGER, 16, 2);
        integer(Gl.RG32I, "rg32sint", 8, SINT, Gl.RG_INTEGER, 32, 2);
        integer(Gl.RG32UI, "rg32uint", 8, UINT, Gl.RG_INTEGER, 32, 2);
        integer(Gl.RGB8I, "rgba8sint", 4, SINT, Gl.RGB_INTEGER, 8, 3);
        integer(Gl.RGB8UI, "rgba8uint", 4, UINT, Gl.RGB_INTEGER, 8, 3);
        integer(Gl.RGB16I, "rgba16sint", 8, SINT, Gl.RGB_INTEGER, 16, 3);
        integer(Gl.RGB16UI, "rgba16uint", 8, UINT, Gl.RGB_INTEGER, 16, 3);
        integer(Gl.RGB32I, "rgba32sint", 16, SINT, Gl.RGB_INTEGER, 32, 3);
        integer(Gl.RGB32UI, "rgba32uint", 16, UINT, Gl.RGB_INTEGER, 32, 3);
        integer(Gl.RGBA8I, "rgba8sint", 4, SINT, Gl.RGBA_INTEGER, 8, 4);
        integer(Gl.RGBA8UI, "rgba8uint", 4, UINT, Gl.RGBA_INTEGER, 8, 4);
        integer(Gl.RGBA16I, "rgba16sint", 8, SINT, Gl.RGBA_INTEGER, 16, 4);
        integer(Gl.RGBA16UI, "rgba16uint", 8, UINT, Gl.RGBA_INTEGER, 16, 4);
        integer(Gl.RGBA32I, "rgba32sint", 16, SINT, Gl.RGBA_INTEGER, 32, 4);
        integer(Gl.RGBA32UI, "rgba32uint", 16, UINT, Gl.RGBA_INTEGER, 32, 4);
        put(new Format(Gl.DEPTH_COMPONENT16, "depth16unorm", 2, DEPTH, Gl.DEPTH_COMPONENT,
                new int[] {0, 0, 0, 0, 16, 0}, false, false, 0, 0, 0, null));
        put(new Format(Gl.DEPTH_COMPONENT24, "depth24plus", 4, DEPTH, Gl.DEPTH_COMPONENT,
                new int[] {0, 0, 0, 0, 24, 0}, false, false, 0, 0, 0, null));
        put(new Format(Gl.DEPTH_COMPONENT32F, "depth32float", 4, DEPTH, Gl.DEPTH_COMPONENT,
                new int[] {0, 0, 0, 0, 32, 0}, false, false, 0, 0, 0, null));
        put(new Format(Gl.DEPTH24_STENCIL8, "depth24plus-stencil8", 4, DEPTH_STENCIL,
                Gl.DEPTH_STENCIL, new int[] {0, 0, 0, 0, 24, 8}, false, false, 0, 0, 0, null));
        put(new Format(Gl.DEPTH32F_STENCIL8, "depth32float-stencil8", 8, DEPTH_STENCIL,
                Gl.DEPTH_STENCIL, new int[] {0, 0, 0, 0, 32, 8}, false, false, 0, 0, 0,
                "depth32float-stencil8"));
        put(new Format(Gl.STENCIL_INDEX8, "stencil8", 1, STENCIL, Gl.STENCIL_INDEX8,
                new int[] {0, 0, 0, 0, 0, 8}, false, false, 0, 0, 0, null));
        // unsized formats of es 1 style uploads
        color(Gl.LUMINANCE, "rgba8unorm", 4, NORMALIZED, Gl.LUMINANCE, 8, 8, 8, 0);
        color(Gl.ALPHA, "rgba8unorm", 4, NORMALIZED, Gl.ALPHA, 0, 0, 0, 8);
        color(Gl.LUMINANCE_ALPHA, "rgba8unorm", 4, NORMALIZED, Gl.LUMINANCE_ALPHA, 8, 8, 8, 8);
        compressed(0x83F0, "bc1-rgba-unorm", 4, 4, 8, "texture-compression-bc");
        compressed(0x83F1, "bc1-rgba-unorm", 4, 4, 8, "texture-compression-bc");
        compressed(0x83F2, "bc2-rgba-unorm", 4, 4, 16, "texture-compression-bc");
        compressed(0x83F3, "bc3-rgba-unorm", 4, 4, 16, "texture-compression-bc");
        compressed(0x8C4C, "bc1-rgba-unorm-srgb", 4, 4, 8, "texture-compression-bc");
        compressed(0x8C4D, "bc1-rgba-unorm-srgb", 4, 4, 8, "texture-compression-bc");
        compressed(0x8C4E, "bc2-rgba-unorm-srgb", 4, 4, 16, "texture-compression-bc");
        compressed(0x8C4F, "bc3-rgba-unorm-srgb", 4, 4, 16, "texture-compression-bc");
        compressed(0x8DBB, "bc4-r-unorm", 4, 4, 8, "texture-compression-bc");
        compressed(0x8DBC, "bc4-r-snorm", 4, 4, 8, "texture-compression-bc");
        compressed(0x8DBD, "bc5-rg-unorm", 4, 4, 16, "texture-compression-bc");
        compressed(0x8DBE, "bc5-rg-snorm", 4, 4, 16, "texture-compression-bc");
        compressed(0x8E8C, "bc7-rgba-unorm", 4, 4, 16, "texture-compression-bc");
        compressed(0x8E8D, "bc7-rgba-unorm-srgb", 4, 4, 16, "texture-compression-bc");
        compressed(0x8E8E, "bc6h-rgb-float", 4, 4, 16, "texture-compression-bc");
        compressed(0x8E8F, "bc6h-rgb-ufloat", 4, 4, 16, "texture-compression-bc");
        compressed(0x9274, "etc2-rgb8unorm", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9275, "etc2-rgb8unorm-srgb", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9276, "etc2-rgb8a1unorm", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9277, "etc2-rgb8a1unorm-srgb", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9278, "etc2-rgba8unorm", 4, 4, 16, "texture-compression-etc2");
        compressed(0x9279, "etc2-rgba8unorm-srgb", 4, 4, 16, "texture-compression-etc2");
        compressed(0x9270, "eac-r11unorm", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9271, "eac-r11snorm", 4, 4, 8, "texture-compression-etc2");
        compressed(0x9272, "eac-rg11unorm", 4, 4, 16, "texture-compression-etc2");
        compressed(0x9273, "eac-rg11snorm", 4, 4, 16, "texture-compression-etc2");
        int[][] astc = {{4, 4}, {5, 4}, {5, 5}, {6, 5}, {6, 6}, {8, 5}, {8, 6}, {8, 8},
            {10, 5}, {10, 6}, {10, 8}, {10, 10}, {12, 10}, {12, 12}};
        for (int index = 0; index < astc.length; index++) {
            String block = astc[index][0] + "x" + astc[index][1];
            compressed(0x93B0 + index, "astc-" + block + "-unorm", astc[index][0], astc[index][1],
                    16, "texture-compression-astc");
            compressed(0x93D0 + index, "astc-" + block + "-unorm-srgb", astc[index][0],
                    astc[index][1], 16, "texture-compression-astc");
        }
    }

    private Formats() {
    }

    private static void put(Format format) {
        BY_INTERNAL.put(format.internal, format);
    }

    private static void color(int internal, String gpu, int bytes, int kind, int base, int r,
                              int g, int b, int a) {
        put(new Format(internal, gpu, bytes, kind, base, new int[] {r, g, b, a, 0, 0},
                gpu.endsWith("srgb"), gpu.contains("snorm"), 0, 0, 0, null));
    }

    private static void integer(int internal, String gpu, int bytes, int kind, int base, int bits,
                                int components) {
        int[] sizes = new int[6];
        for (int index = 0; index < components; index++) {
            sizes[index] = bits;
        }
        put(new Format(internal, gpu, bytes, kind, base, sizes, false, kind == SINT, 0, 0, 0,
                null));
    }

    private static void compressed(int internal, String gpu, int width, int height, int bytes,
                                   String feature) {
        put(new Format(internal, gpu, 0, gpu.contains("float") ? FLOAT : NORMALIZED, Gl.RGBA,
                new int[] {8, 8, 8, 8, 0, 0}, gpu.endsWith("srgb"), gpu.contains("snorm"),
                width, height, bytes, feature));
    }

    static Format of(int internal) {
        return BY_INTERNAL.get(internal);
    }

    // the sized format an unsized es 2 style upload gets
    static Format sized(int internal, int format, int type) {
        Format known = BY_INTERNAL.get(internal);
        if (known != null && internal != Gl.LUMINANCE && internal != Gl.ALPHA
                && internal != Gl.LUMINANCE_ALPHA) {
            return known;
        }
        boolean half = type == Gl.HALF_FLOAT || type == Gl.HALF_FLOAT_OES;
        boolean single = type == Gl.FLOAT;
        int sized = switch (internal) {
            case Gl.RGBA -> switch (type) {
                case Gl.UNSIGNED_SHORT_4_4_4_4 -> Gl.RGBA4;
                case Gl.UNSIGNED_SHORT_5_5_5_1 -> Gl.RGB5_A1;
                case Gl.UNSIGNED_INT_2_10_10_10_REV -> Gl.RGB10_A2;
                default -> half ? Gl.RGBA16F : single ? Gl.RGBA32F : Gl.RGBA8;
            };
            case Gl.RGB -> switch (type) {
                case Gl.UNSIGNED_SHORT_5_6_5 -> Gl.RGB565;
                case Gl.UNSIGNED_INT_10F_11F_11F_REV -> Gl.R11F_G11F_B10F;
                case Gl.UNSIGNED_INT_5_9_9_9_REV -> Gl.RGB9_E5;
                default -> half ? Gl.RGB16F : single ? Gl.RGB32F : Gl.RGB8;
            };
            case Gl.RG -> half ? Gl.RG16F : single ? Gl.RG32F : Gl.RG8;
            case Gl.RED -> half ? Gl.R16F : single ? Gl.R32F : Gl.R8;
            case Gl.LUMINANCE, Gl.ALPHA, Gl.LUMINANCE_ALPHA -> half || single ? -internal
                    : internal;
            case Gl.DEPTH_COMPONENT -> single ? Gl.DEPTH_COMPONENT32F
                    : type == Gl.UNSIGNED_SHORT ? Gl.DEPTH_COMPONENT16 : Gl.DEPTH_COMPONENT24;
            case Gl.DEPTH_STENCIL -> type == Gl.FLOAT_32_UNSIGNED_INT_24_8_REV
                    ? Gl.DEPTH32F_STENCIL8 : Gl.DEPTH24_STENCIL8;
            default -> 0;
        };
        if (sized < 0) {
            // float luminance and alpha keep full range in a float texture
            int base = -sized;
            return new Format(base, half ? "rgba16float" : "rgba32float", half ? 8 : 16, FLOAT,
                    base, new int[] {16, 16, 16, 16, 0, 0}, false, false, 0, 0, 0, null);
        }
        return BY_INTERNAL.get(sized);
    }

    // ---- client data layouts

    static int components(int format) {
        return switch (format) {
            case Gl.RED, Gl.RED_INTEGER, Gl.ALPHA, Gl.LUMINANCE, Gl.DEPTH_COMPONENT,
                 Gl.STENCIL_INDEX8 -> 1;
            case Gl.RG, Gl.RG_INTEGER, Gl.LUMINANCE_ALPHA, Gl.DEPTH_STENCIL -> 2;
            case Gl.RGB, Gl.RGB_INTEGER -> 3;
            default -> 4;
        };
    }

    // bytes of one client pixel
    static int pixelBytes(int format, int type) {
        return switch (type) {
            case Gl.UNSIGNED_SHORT_4_4_4_4, Gl.UNSIGNED_SHORT_5_5_5_1, Gl.UNSIGNED_SHORT_5_6_5 -> 2;
            case Gl.UNSIGNED_INT_2_10_10_10_REV, Gl.UNSIGNED_INT_10F_11F_11F_REV,
                 Gl.UNSIGNED_INT_5_9_9_9_REV, Gl.UNSIGNED_INT_24_8 -> 4;
            case Gl.FLOAT_32_UNSIGNED_INT_24_8_REV -> 8;
            default -> components(format) * typeBytes(type);
        };
    }

    static int typeBytes(int type) {
        return switch (type) {
            case Gl.BYTE, Gl.UNSIGNED_BYTE -> 1;
            case Gl.SHORT, Gl.UNSIGNED_SHORT, Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> 2;
            default -> 4;
        };
    }

    // pixel store state for one direction
    static final class Store {
        int alignment = 4;
        int rowLength;
        int skipPixels;
        int skipRows;
        int imageHeight;
        int skipImages;
    }

    static int rowStride(Store store, int width, int format, int type) {
        int pixels = store.rowLength > 0 ? store.rowLength : width;
        int bytes = pixels * pixelBytes(format, type);
        return (bytes + store.alignment - 1) / store.alignment * store.alignment;
    }

    // bytes a client image of this size covers, from its first pixel
    static int imageBytes(Store store, int width, int height, int depth, int format, int type) {
        if (width == 0 || height == 0 || depth == 0) {
            return 0;
        }
        int row = rowStride(store, width, format, type);
        int rows = store.imageHeight > 0 ? store.imageHeight : height;
        return store.skipImages * rows * row + store.skipRows * row
                + store.skipPixels * pixelBytes(format, type)
                + (depth - 1) * rows * row + (height - 1) * row
                + width * pixelBytes(format, type);
    }

    // ---- upload

    // client pixels to tightly packed texels of the target format
    static ByteBuffer upload(Format target, int format, int type, ByteBuffer data, Store store,
                             int width, int height, int depth) {
        int texel = target.bytes;
        int row = rowStride(store, width, format, type);
        int rows = store.imageHeight > 0 ? store.imageHeight : height;
        int pixel = pixelBytes(format, type);
        int start = store.skipImages * rows * row + store.skipRows * row
                + store.skipPixels * pixel;
        boolean direct = natural(target, format, type);
        if (direct && row == width * texel && (rows == height || depth == 1)) {
            ByteBuffer packed = data.duplicate();
            int from = data.position() + start;
            packed.limit(from + row * height * depth).position(from);
            return packed;
        }
        byte[] out = new byte[width * height * depth * texel];
        ByteBuffer client = data.duplicate();
        byte[] read = new byte[direct ? 0 : width * pixel];
        double[] values = new double[4];
        int at = 0;
        for (int z = 0; z < depth; z++) {
            for (int y = 0; y < height; y++) {
                client.position(data.position() + start + z * rows * row + y * row);
                if (direct) {
                    client.get(out, at, width * texel);
                    at += width * texel;
                    continue;
                }
                client.get(read);
                for (int x = 0; x < width; x++) {
                    decode(read, x * pixel, format, type, values);
                    encode(target, values, out, at);
                    at += texel;
                }
            }
        }
        return ByteBuffer.wrap(out);
    }

    // whether client pixels already match the gpu texel layout
    private static boolean natural(Format target, int format, int type) {
        if (components(format) != target.components() || target.base == Gl.LUMINANCE
                || target.base == Gl.ALPHA || target.base == Gl.LUMINANCE_ALPHA) {
            return false;
        }
        String gpu = target.gpu;
        return switch (type) {
            case Gl.UNSIGNED_BYTE -> gpu.contains("8unorm") || gpu.contains("8uint");
            case Gl.BYTE -> gpu.contains("8snorm") || gpu.contains("8sint");
            case Gl.UNSIGNED_SHORT -> gpu.contains("16uint") || gpu.equals("depth16unorm");
            case Gl.SHORT -> gpu.contains("16sint");
            case Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> gpu.contains("16float");
            case Gl.FLOAT -> gpu.contains("32float") && !target.depth();
            case Gl.INT -> gpu.contains("32sint");
            case Gl.UNSIGNED_INT -> gpu.contains("32uint");
            case Gl.UNSIGNED_INT_2_10_10_10_REV -> gpu.startsWith("rgb10a2");
            case Gl.UNSIGNED_INT_10F_11F_11F_REV -> gpu.equals("rg11b10ufloat");
            case Gl.UNSIGNED_INT_5_9_9_9_REV -> gpu.equals("rgb9e5ufloat");
            default -> false;
        };
    }

    private static int u8(byte[] data, int at) {
        return data[at] & 0xFF;
    }

    private static int u16(byte[] data, int at) {
        return (data[at] & 0xFF) | (data[at + 1] & 0xFF) << 8;
    }

    private static int s32(byte[] data, int at) {
        return (data[at] & 0xFF) | (data[at + 1] & 0xFF) << 8 | (data[at + 2] & 0xFF) << 16
                | data[at + 3] << 24;
    }

    // one client pixel as rgba; integer types keep their integer values unless normalized
    static void decode(byte[] data, int at, int format, int type, double[] out) {
        boolean integerFormat = format == Gl.RED_INTEGER || format == Gl.RG_INTEGER
                || format == Gl.RGB_INTEGER || format == Gl.RGBA_INTEGER;
        double[] raw = new double[4];
        int count = components(format);
        switch (type) {
            case Gl.UNSIGNED_SHORT_5_6_5 -> {
                int v = u16(data, at);
                raw[0] = (v >> 11) / 31.0;
                raw[1] = (v >> 5 & 63) / 63.0;
                raw[2] = (v & 31) / 31.0;
                raw[3] = 1;
                count = 4;
            }
            case Gl.UNSIGNED_SHORT_4_4_4_4 -> {
                int v = u16(data, at);
                raw[0] = (v >> 12) / 15.0;
                raw[1] = (v >> 8 & 15) / 15.0;
                raw[2] = (v >> 4 & 15) / 15.0;
                raw[3] = (v & 15) / 15.0;
                count = 4;
            }
            case Gl.UNSIGNED_SHORT_5_5_5_1 -> {
                int v = u16(data, at);
                raw[0] = (v >> 11) / 31.0;
                raw[1] = (v >> 6 & 31) / 31.0;
                raw[2] = (v >> 1 & 31) / 31.0;
                raw[3] = v & 1;
                count = 4;
            }
            case Gl.UNSIGNED_INT_2_10_10_10_REV -> {
                long v = s32(data, at) & 0xFFFFFFFFL;
                double scale = integerFormat ? 1 : 1023.0;
                raw[0] = (v & 1023) / scale;
                raw[1] = (v >> 10 & 1023) / scale;
                raw[2] = (v >> 20 & 1023) / scale;
                raw[3] = (v >> 30) / (integerFormat ? 1 : 3.0);
                count = 4;
            }
            case Gl.UNSIGNED_INT_10F_11F_11F_REV -> {
                int v = s32(data, at);
                raw[0] = smallFloat(v & 0x7FF, 6);
                raw[1] = smallFloat(v >> 11 & 0x7FF, 6);
                raw[2] = smallFloat(v >>> 22 & 0x3FF, 5);
                raw[3] = 1;
                count = 4;
            }
            case Gl.UNSIGNED_INT_5_9_9_9_REV -> {
                int v = s32(data, at);
                double scale = Math.pow(2, (v >>> 27) - 15 - 9);
                raw[0] = (v & 511) * scale;
                raw[1] = (v >> 9 & 511) * scale;
                raw[2] = (v >> 18 & 511) * scale;
                raw[3] = 1;
                count = 4;
            }
            case Gl.UNSIGNED_INT_24_8 -> {
                long v = s32(data, at) & 0xFFFFFFFFL;
                raw[0] = (v >>> 8) / 16777215.0;
                raw[1] = v & 255;
                count = 2;
            }
            case Gl.FLOAT_32_UNSIGNED_INT_24_8_REV -> {
                raw[0] = Float.intBitsToFloat(s32(data, at));
                raw[1] = s32(data, at + 4) & 255;
                count = 2;
            }
            default -> {
                int size = typeBytes(type);
                for (int c = 0; c < count; c++) {
                    int p = at + c * size;
                    raw[c] = switch (type) {
                        case Gl.UNSIGNED_BYTE -> integerFormat ? u8(data, p) : u8(data, p) / 255.0;
                        case Gl.BYTE -> integerFormat ? data[p]
                                : Math.max(data[p] / 127.0, -1);
                        case Gl.UNSIGNED_SHORT -> integerFormat ? u16(data, p)
                                : u16(data, p) / 65535.0;
                        case Gl.SHORT -> integerFormat ? (short) u16(data, p)
                                : Math.max((short) u16(data, p) / 32767.0, -1);
                        case Gl.UNSIGNED_INT -> integerFormat ? s32(data, p) & 0xFFFFFFFFL
                                : (s32(data, p) & 0xFFFFFFFFL) / 4294967295.0;
                        case Gl.INT -> integerFormat ? s32(data, p)
                                : Math.max(s32(data, p) / 2147483647.0, -1);
                        case Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> half(u16(data, p));
                        default -> Float.intBitsToFloat(s32(data, p));
                    };
                }
            }
        }
        double one = 1;
        switch (format) {
            case Gl.LUMINANCE -> {
                out[0] = raw[0];
                out[1] = raw[0];
                out[2] = raw[0];
                out[3] = one;
            }
            case Gl.ALPHA -> {
                out[0] = 0;
                out[1] = 0;
                out[2] = 0;
                out[3] = raw[0];
            }
            case Gl.LUMINANCE_ALPHA -> {
                out[0] = raw[0];
                out[1] = raw[0];
                out[2] = raw[0];
                out[3] = raw[1];
            }
            default -> {
                for (int c = 0; c < 4; c++) {
                    out[c] = c < count ? raw[c] : c == 3 ? one : 0;
                }
            }
        }
    }

    // rgba values into one texel of a gpu format
    static void encode(Format target, double[] values, byte[] out, int at) {
        String gpu = target.gpu;
        int components = target.components();
        if (gpu.equals("rgb10a2unorm") || gpu.equals("rgb10a2uint")) {
            boolean normalized = gpu.endsWith("unorm");
            long r = unsigned(values[0], 1023, normalized);
            long g = unsigned(values[1], 1023, normalized);
            long b = unsigned(values[2], 1023, normalized);
            long a = unsigned(values[3], 3, normalized);
            putInt(out, at, (int) (r | g << 10 | b << 20 | a << 30));
            return;
        }
        if (gpu.equals("rg11b10ufloat")) {
            putInt(out, at, toSmallFloat(values[0], 6) | toSmallFloat(values[1], 6) << 11
                    | toSmallFloat(values[2], 5) << 22);
            return;
        }
        if (gpu.equals("rgb9e5ufloat")) {
            putInt(out, at, sharedExponent(values));
            return;
        }
        if (target.depth()) {
            switch (gpu) {
                case "depth16unorm" -> putShort(out, at, (int) unsigned(values[0], 65535, true));
                case "depth32float-stencil8" -> {
                    putInt(out, at, Float.floatToRawIntBits((float) values[0]));
                    out[at + 4] = (byte) values[1];
                }
                case "depth24plus-stencil8" -> putInt(out, at,
                        (int) unsigned(values[0], 16777215, true) << 8 | (int) values[1] & 255);
                default -> putInt(out, at, Float.floatToRawIntBits((float) values[0]));
            }
            return;
        }
        if (gpu.equals("stencil8")) {
            out[at] = (byte) values[0];
            return;
        }
        int size = target.bytes / components;
        for (int c = 0; c < components; c++) {
            double value = values[c];
            int p = at + c * size;
            if (gpu.contains("float")) {
                if (size == 2) {
                    putShort(out, p, toHalf((float) value));
                } else {
                    putInt(out, p, Float.floatToRawIntBits((float) value));
                }
            } else if (gpu.contains("unorm")) {
                out[p] = (byte) unsigned(value, 255, true);
            } else if (gpu.contains("snorm")) {
                out[p] = (byte) Math.round(Math.max(-1, Math.min(1, value)) * 127);
            } else {
                long integer = (long) value;
                switch (size) {
                    case 1 -> out[p] = (byte) integer;
                    case 2 -> putShort(out, p, (int) integer);
                    default -> putInt(out, p, (int) integer);
                }
            }
        }
    }

    private static long unsigned(double value, int max, boolean normalized) {
        if (!normalized) {
            return Math.max(0, Math.min(max, (long) value));
        }
        return Math.round(Math.max(0, Math.min(1, value)) * max);
    }

    static void putInt(byte[] out, int at, int value) {
        out[at] = (byte) value;
        out[at + 1] = (byte) (value >> 8);
        out[at + 2] = (byte) (value >> 16);
        out[at + 3] = (byte) (value >> 24);
    }

    static void putShort(byte[] out, int at, int value) {
        out[at] = (byte) value;
        out[at + 1] = (byte) (value >> 8);
    }

    // ---- small floats

    static double half(int bits) {
        int exponent = bits >> 10 & 31;
        int mantissa = bits & 1023;
        double sign = (bits & 0x8000) != 0 ? -1 : 1;
        if (exponent == 0) {
            return sign * mantissa * Math.pow(2, -24);
        }
        if (exponent == 31) {
            return mantissa == 0 ? sign * Double.POSITIVE_INFINITY : Double.NaN;
        }
        return sign * (1 + mantissa / 1024.0) * Math.pow(2, exponent - 15);
    }

    static int toHalf(float value) {
        int bits = Float.floatToRawIntBits(value);
        int sign = bits >>> 16 & 0x8000;
        int exponent = (bits >>> 23 & 255) - 127 + 15;
        int mantissa = bits & 0x7FFFFF;
        if ((bits & 0x7FFFFFFF) > 0x7F800000) {
            return sign | 0x7E00;
        }
        if (exponent >= 31) {
            return sign | 0x7C00;
        }
        if (exponent <= 0) {
            if (exponent < -10) {
                return sign;
            }
            mantissa |= 0x800000;
            int shift = 14 - exponent;
            int rounded = mantissa >> shift;
            if ((mantissa >> (shift - 1) & 1) != 0) {
                rounded++;
            }
            return sign | rounded;
        }
        int rounded = sign | exponent << 10 | mantissa >> 13;
        if ((mantissa & 0x1000) != 0) {
            rounded++;
        }
        return rounded;
    }

    // unsigned floats with 5 exponent bits and the given mantissa bits
    private static double smallFloat(int bits, int mantissaBits) {
        int exponent = bits >> mantissaBits;
        int mantissa = bits & (1 << mantissaBits) - 1;
        double scale = 1 << mantissaBits;
        if (exponent == 0) {
            return mantissa / scale * Math.pow(2, -14);
        }
        if (exponent == 31) {
            return mantissa == 0 ? Double.POSITIVE_INFINITY : Double.NaN;
        }
        return (1 + mantissa / scale) * Math.pow(2, exponent - 15);
    }

    private static int toSmallFloat(double value, int mantissaBits) {
        if (Double.isNaN(value)) {
            return 31 << mantissaBits | 1;
        }
        if (value <= 0) {
            return 0;
        }
        int half = toHalf((float) value);
        if ((half & 0x7C00) == 0x7C00) {
            return 31 << mantissaBits;
        }
        return (half & 0x7FFF) >> (10 - mantissaBits);
    }

    private static int sharedExponent(double[] values) {
        double max = 65408;
        double r = Math.max(0, Math.min(max, values[0]));
        double g = Math.max(0, Math.min(max, values[1]));
        double b = Math.max(0, Math.min(max, values[2]));
        double largest = Math.max(r, Math.max(g, b));
        int exponent = Math.max(-16, (int) Math.floor(Math.log(Math.max(largest, 1e-30))
                / Math.log(2))) + 1 + 15;
        double scale = Math.pow(2, exponent - 15 - 9);
        if (Math.round(largest / scale) == 512) {
            exponent++;
            scale *= 2;
        }
        long red = Math.round(r / scale);
        long green = Math.round(g / scale);
        long blue = Math.round(b / scale);
        return (int) (red | green << 9 | blue << 18 | (long) exponent << 27);
    }

    // ---- readback

    // texels of a gpu format to client pixels in the requested layout
    static void readback(Format source, byte[] texels, int texelOffset, int texelRow,
                         int format, int type, Store store, int width, int height, byte[] out,
                         int offset) {
        int row = rowStride(store, width, format, type);
        int pixel = pixelBytes(format, type);
        int start = offset + store.skipRows * row + store.skipPixels * pixel;
        double[] values = new double[4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                texel(source, texels, texelOffset + y * texelRow + x * source.bytes, values);
                put(values, format, type, out, start + y * row + x * pixel);
            }
        }
    }

    // one gpu texel as rgba
    static void texel(Format source, byte[] data, int at, double[] out) {
        String gpu = source.gpu;
        if (gpu.equals("bgra8unorm")) {
            out[0] = u8(data, at + 2) / 255.0;
            out[1] = u8(data, at + 1) / 255.0;
            out[2] = u8(data, at) / 255.0;
            out[3] = u8(data, at + 3) / 255.0;
            return;
        }
        if (gpu.startsWith("rgb10a2")) {
            long v = s32(data, at) & 0xFFFFFFFFL;
            boolean normalized = gpu.endsWith("unorm");
            out[0] = (v & 1023) / (normalized ? 1023.0 : 1);
            out[1] = (v >> 10 & 1023) / (normalized ? 1023.0 : 1);
            out[2] = (v >> 20 & 1023) / (normalized ? 1023.0 : 1);
            out[3] = (v >> 30) / (normalized ? 3.0 : 1);
            return;
        }
        if (gpu.equals("rg11b10ufloat")) {
            int v = s32(data, at);
            out[0] = smallFloat(v & 0x7FF, 6);
            out[1] = smallFloat(v >> 11 & 0x7FF, 6);
            out[2] = smallFloat(v >>> 22, 5);
            out[3] = 1;
            return;
        }
        int components = source.components();
        int size = source.bytes / components;
        for (int c = 0; c < 4; c++) {
            if (c >= components) {
                out[c] = c == 3 ? 1 : 0;
                continue;
            }
            int p = at + c * size;
            if (gpu.contains("float")) {
                out[c] = size == 2 ? half(u16(data, p)) : Float.intBitsToFloat(s32(data, p));
            } else if (gpu.contains("unorm")) {
                out[c] = u8(data, p) / 255.0;
            } else if (gpu.contains("snorm")) {
                out[c] = Math.max(data[p] / 127.0, -1);
            } else if (gpu.contains("sint")) {
                out[c] = size == 1 ? data[p] : size == 2 ? (short) u16(data, p) : s32(data, p);
            } else {
                out[c] = size == 1 ? u8(data, p) : size == 2 ? u16(data, p)
                        : s32(data, p) & 0xFFFFFFFFL;
            }
        }
    }

    // rgba into one client pixel
    private static void put(double[] values, int format, int type, byte[] out, int at) {
        int count = components(format);
        if (type == Gl.UNSIGNED_INT_2_10_10_10_REV) {
            boolean normalized = format != Gl.RGBA_INTEGER;
            putInt(out, at, (int) (unsigned(values[0], 1023, normalized)
                    | unsigned(values[1], 1023, normalized) << 10
                    | unsigned(values[2], 1023, normalized) << 20
                    | unsigned(values[3], 3, normalized) << 30));
            return;
        }
        if (type == Gl.UNSIGNED_INT_10F_11F_11F_REV) {
            putInt(out, at, toSmallFloat(values[0], 6) | toSmallFloat(values[1], 6) << 11
                    | toSmallFloat(values[2], 5) << 22);
            return;
        }
        if (type == Gl.UNSIGNED_SHORT_5_6_5) {
            putShort(out, at, (int) (unsigned(values[0], 31, true) << 11
                    | unsigned(values[1], 63, true) << 5 | unsigned(values[2], 31, true)));
            return;
        }
        if (type == Gl.UNSIGNED_SHORT_4_4_4_4) {
            putShort(out, at, (int) (unsigned(values[0], 15, true) << 12
                    | unsigned(values[1], 15, true) << 8 | unsigned(values[2], 15, true) << 4
                    | unsigned(values[3], 15, true)));
            return;
        }
        if (type == Gl.UNSIGNED_SHORT_5_5_5_1) {
            putShort(out, at, (int) (unsigned(values[0], 31, true) << 11
                    | unsigned(values[1], 31, true) << 6 | unsigned(values[2], 31, true) << 1
                    | unsigned(values[3], 1, true)));
            return;
        }
        boolean integer = format == Gl.RED_INTEGER || format == Gl.RG_INTEGER
                || format == Gl.RGB_INTEGER || format == Gl.RGBA_INTEGER;
        int size = typeBytes(type);
        for (int c = 0; c < count; c++) {
            double value = format == Gl.ALPHA ? values[3] : format == Gl.LUMINANCE_ALPHA
                    && c == 1 ? values[3] : values[c];
            int p = at + c * size;
            switch (type) {
                case Gl.UNSIGNED_BYTE -> out[p] = (byte) (integer ? (long) value
                        : unsigned(value, 255, true));
                case Gl.BYTE -> out[p] = (byte) (integer ? (long) value
                        : Math.round(Math.max(-1, Math.min(1, value)) * 127));
                case Gl.UNSIGNED_SHORT -> putShort(out, p, (int) (integer ? (long) value
                        : unsigned(value, 65535, true)));
                case Gl.SHORT -> putShort(out, p, (int) (integer ? (long) value
                        : Math.round(Math.max(-1, Math.min(1, value)) * 32767)));
                case Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> putShort(out, p, toHalf((float) value));
                case Gl.FLOAT -> putInt(out, p, Float.floatToRawIntBits((float) value));
                default -> putInt(out, p, (int) (long) value);
            }
        }
    }
}
