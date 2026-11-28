package dev.jayanpatel.flagon.lwjgl.internal;

/** how many bytes gl pixels take, tightly packed */
public final class PixelSizes {

    private PixelSizes() {
    }

    public static int bytes(int format, int type, int width, int height, int depth) {
        int pixel = switch (type) {
            case 0x8363, 0x8033, 0x8034 -> 2;
            case 0x8368, 0x8C3B, 0x8C3E, 0x84FA, 0x8367 -> 4;
            case 0x8DAD -> 8;
            default -> component(type) * components(format);
        };
        return pixel * width * height * depth;
    }

    /** the bytes one component of a gl type takes */
    public static int component(int type) {
        return switch (type) {
            case 0x1400, 0x1401 -> 1;
            case 0x1402, 0x1403, 0x140B, 0x8D61 -> 2;
            case 0x140A -> 8;
            default -> 4;
        };
    }

    private static int components(int format) {
        return switch (format) {
            case 0x8227, 0x8228, 0x190A, 0x84F9 -> 2;
            case 0x1907, 0x8D98, 0x80E0 -> 3;
            case 0x1908, 0x8D99, 0x80E1 -> 4;
            default -> 1;
        };
    }
}
