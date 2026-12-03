package dev.jayanpatel.flagon.platform.webgpu.glsl;

final class Literals {
    private Literals() {
    }

    // decimal, octal with a leading 0, or hex; a u suffix is dropped
    static long integer(String text) {
        String digits = text;
        if (digits.endsWith("u") || digits.endsWith("U")) {
            digits = digits.substring(0, digits.length() - 1);
        }
        if (digits.startsWith("0x") || digits.startsWith("0X")) {
            return Long.parseLong(digits.substring(2), 16);
        }
        if (digits.length() > 1 && digits.charAt(0) == '0') {
            return Long.parseLong(digits.substring(1), 8);
        }
        return Long.parseLong(digits);
    }

    static double floating(String text) {
        String digits = text;
        if (digits.endsWith("f") || digits.endsWith("F")) {
            digits = digits.substring(0, digits.length() - 1);
        }
        return Double.parseDouble(digits);
    }

    // a wgsl f32 literal that reads back as the same float
    static String f32(double value) {
        float rounded = (float) value;
        if (Float.isNaN(rounded) || Float.isInfinite(rounded)) {
            // wgsl has no such literals; bitcast keeps them
            return "bitcast<f32>(" + Integer.toUnsignedString(Float.floatToRawIntBits(rounded))
                    + "u)";
        }
        String text = Float.toString(rounded);
        if (text.contains("E")) {
            text = text.replace("E", "e");
        }
        if (rounded == Math.rint(rounded) && Math.abs(rounded) < 1e7 && !text.contains("e")) {
            text = Long.toString((long) rounded) + ".0";
            if (rounded == 0 && 1 / rounded < 0) {
                text = "-0.0";
            }
        }
        return text + "f";
    }
}
