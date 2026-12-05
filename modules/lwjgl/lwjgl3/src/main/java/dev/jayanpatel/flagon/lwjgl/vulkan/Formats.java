package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import org.lwjgl.vulkan.VK10;

// vulkan formats as webgpu texture and vertex formats
final class Formats {
    static final int SAMPLED = 0x1;
    static final int STORAGE = 0x2;
    static final int VERTEX = 0x40;
    static final int COLOR = 0x80;
    static final int BLEND = 0x100;
    static final int DEPTH = 0x200;
    static final int BLIT_SOURCE = 0x400;
    static final int BLIT_TARGET = 0x800;
    static final int LINEAR = 0x1000;
    static final int TRANSFER = 0x4000 | 0x8000;

    private static final int R = COLOR;
    private static final int RB = COLOR | BLEND;
    private static final int F = LINEAR;
    private static final int S = STORAGE;

    private static final String[] TEXTURE = new String[185];
    private static final int[] BYTES = new int[185];
    private static final int[] CAPS = new int[185];
    private static final String[] VERTICES = new String[185];

    static {
        texture(9, "r8unorm", 1, RB | F);
        texture(10, "r8snorm", 1, F);
        texture(13, "r8uint", 1, R);
        texture(14, "r8sint", 1, R);
        texture(16, "rg8unorm", 2, RB | F);
        texture(17, "rg8snorm", 2, F);
        texture(20, "rg8uint", 2, R);
        texture(21, "rg8sint", 2, R);
        texture(37, "rgba8unorm", 4, RB | F | S);
        texture(38, "rgba8snorm", 4, F | S);
        texture(41, "rgba8uint", 4, R | S);
        texture(42, "rgba8sint", 4, R | S);
        texture(43, "rgba8unorm-srgb", 4, RB | F);
        texture(44, "bgra8unorm", 4, RB | F);
        texture(50, "bgra8unorm-srgb", 4, RB | F);
        texture(51, "rgba8unorm", 4, RB | F | S);
        texture(52, "rgba8snorm", 4, F | S);
        texture(55, "rgba8uint", 4, R | S);
        texture(56, "rgba8sint", 4, R | S);
        texture(57, "rgba8unorm-srgb", 4, RB | F);
        texture(64, "rgb10a2unorm", 4, RB | F);
        texture(68, "rgb10a2uint", 4, R);
        texture(74, "r16uint", 2, R);
        texture(75, "r16sint", 2, R);
        texture(76, "r16float", 2, RB | F);
        texture(81, "rg16uint", 4, R);
        texture(82, "rg16sint", 4, R);
        texture(83, "rg16float", 4, RB | F);
        texture(95, "rgba16uint", 8, R | S);
        texture(96, "rgba16sint", 8, R | S);
        texture(97, "rgba16float", 8, RB | F | S);
        texture(98, "r32uint", 4, R | S);
        texture(99, "r32sint", 4, R | S);
        texture(100, "r32float", 4, R | S);
        texture(101, "rg32uint", 8, R | S);
        texture(102, "rg32sint", 8, R | S);
        texture(103, "rg32float", 8, R | S);
        texture(107, "rgba32uint", 16, R | S);
        texture(108, "rgba32sint", 16, R | S);
        texture(109, "rgba32float", 16, R | S);
        texture(122, "rg11b10ufloat", 4, F);
        texture(123, "rgb9e5ufloat", 4, F);
        texture(124, "depth16unorm", 2, DEPTH);
        texture(125, "depth24plus", 4, DEPTH);
        texture(126, "depth32float", 4, DEPTH);
        texture(127, "stencil8", 1, DEPTH);
        texture(129, "depth24plus-stencil8", 4, DEPTH);
        texture(130, "depth32float-stencil8", 5, DEPTH);
        String[] bc = {"bc1-rgba-unorm", "bc1-rgba-unorm-srgb", "bc1-rgba-unorm",
            "bc1-rgba-unorm-srgb", "bc2-rgba-unorm", "bc2-rgba-unorm-srgb", "bc3-rgba-unorm",
            "bc3-rgba-unorm-srgb", "bc4-r-unorm", "bc4-r-snorm", "bc5-rg-unorm", "bc5-rg-snorm",
            "bc6h-rgb-ufloat", "bc6h-rgb-float", "bc7-rgba-unorm", "bc7-rgba-unorm-srgb"};
        for (int at = 0; at < bc.length; at++) {
            boolean small = at < 4 || at == 8 || at == 9;
            texture(131 + at, bc[at], small ? 8 : 16, F);
        }
        String[] etc = {"etc2-rgb8unorm", "etc2-rgb8unorm-srgb", "etc2-rgb8a1unorm",
            "etc2-rgb8a1unorm-srgb", "etc2-rgba8unorm", "etc2-rgba8unorm-srgb", "eac-r11unorm",
            "eac-r11snorm", "eac-rg11unorm", "eac-rg11snorm"};
        for (int at = 0; at < etc.length; at++) {
            boolean small = at < 4 || at == 6 || at == 7;
            texture(147 + at, etc[at], small ? 8 : 16, F);
        }
        String[] astc = {"4x4", "5x4", "5x5", "6x5", "6x6", "8x5", "8x6", "8x8", "10x5", "10x6",
            "10x8", "10x10", "12x10", "12x12"};
        for (int at = 0; at < astc.length; at++) {
            texture(157 + at * 2, "astc-" + astc[at] + "-unorm", 16, F);
            texture(158 + at * 2, "astc-" + astc[at] + "-unorm-srgb", 16, F);
        }
        vertex(9, "unorm8");
        vertex(10, "snorm8");
        vertex(13, "uint8");
        vertex(14, "sint8");
        vertex(16, "unorm8x2");
        vertex(17, "snorm8x2");
        vertex(20, "uint8x2");
        vertex(21, "sint8x2");
        vertex(37, "unorm8x4");
        vertex(38, "snorm8x4");
        vertex(41, "uint8x4");
        vertex(42, "sint8x4");
        vertex(44, "unorm8x4-bgra");
        vertex(51, "unorm8x4");
        vertex(64, "unorm10-10-10-2");
        vertex(70, "unorm16");
        vertex(71, "snorm16");
        vertex(74, "uint16");
        vertex(75, "sint16");
        vertex(76, "float16");
        vertex(77, "unorm16x2");
        vertex(78, "snorm16x2");
        vertex(81, "uint16x2");
        vertex(82, "sint16x2");
        vertex(83, "float16x2");
        vertex(91, "unorm16x4");
        vertex(92, "snorm16x4");
        vertex(95, "uint16x4");
        vertex(96, "sint16x4");
        vertex(97, "float16x4");
        vertex(98, "uint32");
        vertex(99, "sint32");
        vertex(100, "float32");
        vertex(101, "uint32x2");
        vertex(102, "sint32x2");
        vertex(103, "float32x2");
        vertex(104, "uint32x3");
        vertex(105, "sint32x3");
        vertex(106, "float32x3");
        vertex(107, "uint32x4");
        vertex(108, "sint32x4");
        vertex(109, "float32x4");
    }

    private Formats() {
    }

    private static void texture(int format, String name, int bytes, int caps) {
        TEXTURE[format] = name;
        BYTES[format] = bytes;
        CAPS[format] = caps;
    }

    private static void vertex(int format, String name) {
        VERTICES[format] = name;
    }

    static String texture(int format) {
        String name = format >= 0 && format < TEXTURE.length ? TEXTURE[format] : null;
        if (name == null) {
            throw new VulkanException(VK10.VK_ERROR_FORMAT_NOT_SUPPORTED,
                    "webgpu has no texture format for vulkan format " + format);
        }
        return name;
    }

    static boolean known(int format) {
        return format >= 0 && format < TEXTURE.length && TEXTURE[format] != null;
    }

    static String vertex(int format) {
        String name = format >= 0 && format < VERTICES.length ? VERTICES[format] : null;
        if (name == null) {
            throw new VulkanException(VK10.VK_ERROR_FORMAT_NOT_SUPPORTED,
                    "webgpu has no vertex format for vulkan format " + format);
        }
        return name;
    }

    // bytes per texel, or per 4x4 block for compressed formats
    static int bytes(int format) {
        return BYTES[format];
    }

    static boolean compressed(int format) {
        return format >= 131 && format <= 184;
    }

    static int blockWidth(int format) {
        if (format >= 157) {
            String size = TEXTURE[format].split("-")[1];
            return Integer.parseInt(size.split("x")[0]);
        }
        return compressed(format) ? 4 : 1;
    }

    static int blockHeight(int format) {
        if (format >= 157) {
            String size = TEXTURE[format].split("-")[1];
            return Integer.parseInt(size.split("x")[1]);
        }
        return compressed(format) ? 4 : 1;
    }

    static boolean depth(int format) {
        return format >= 124 && format <= 130 && format != 127;
    }

    static boolean stencil(int format) {
        return format >= 127 && format <= 130;
    }

    static boolean integer(int format) {
        String name = TEXTURE[format];
        return name != null && (name.endsWith("uint") || name.endsWith("sint"));
    }

    // the same texels read the other way round, srgb against unorm
    static String sibling(String name) {
        if (name.endsWith("-srgb")) {
            return name.substring(0, name.length() - 5);
        }
        if (name.equals("rgba8unorm") || name.equals("bgra8unorm") || name.startsWith("bc")
                && name.endsWith("unorm") && !name.startsWith("bc4") && !name.startsWith("bc5")
                || name.startsWith("etc2") || name.startsWith("astc")) {
            return name + "-srgb";
        }
        return null;
    }

    // vulkan format feature bits on this device
    static int features(WebGpu gpu, int format) {
        if (!known(format)) {
            return VERTICES[Math.max(0, Math.min(format, 184))] != null ? VERTEX : 0;
        }
        int caps = CAPS[format];
        String name = TEXTURE[format];
        if (name.startsWith("bc") && !gpu.hasFeature("texture-compression-bc")
                || (name.startsWith("etc2") || name.startsWith("eac"))
                && !gpu.hasFeature("texture-compression-etc2")
                || name.startsWith("astc") && !gpu.hasFeature("texture-compression-astc")
                || name.equals("depth32float-stencil8")
                && !gpu.hasFeature("depth32float-stencil8")) {
            return 0;
        }
        if (name.endsWith("32float") && gpu.hasFeature("float32-filterable")) {
            caps |= LINEAR;
        }
        if (name.endsWith("32float") && gpu.hasFeature("float32-blendable")) {
            caps |= BLEND;
        }
        if (name.equals("rg11b10ufloat") && gpu.hasFeature("rg11b10ufloat-renderable")) {
            caps |= COLOR | BLEND;
        }
        int bits = SAMPLED;
        if ((caps & LINEAR) != 0) {
            bits |= LINEAR | BLIT_SOURCE;
        }
        if ((caps & COLOR) != 0) {
            bits |= COLOR | BLIT_TARGET;
        }
        if ((caps & BLEND) != 0) {
            bits |= BLEND;
        }
        if ((caps & DEPTH) != 0) {
            bits |= DEPTH | BLIT_SOURCE;
        }
        if ((caps & STORAGE) != 0) {
            bits |= STORAGE;
        }
        if (!name.startsWith("depth24plus")) {
            bits |= TRANSFER;
        }
        if (VERTICES[format] != null) {
            bits |= VERTEX;
        }
        return bits;
    }
}
