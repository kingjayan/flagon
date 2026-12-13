package dev.jayanpatel.flagon.lwjgl.internal;

// glsl es indexes an output array by constants only, so the shader writes a copy instead.
// no regex: it would add 100 kb to every bundle
final class FragmentOutputs {
    private static final String HELD = "flagonHeld";
    private static final String MAIN = "flagon_main";

    private FragmentOutputs() {
    }

    static String rewrite(String source, String bare) {
        String rewritten = source;
        StringBuilder copies = new StringBuilder();
        int at = 0;
        while ((at = GlslTranslator.indexOfWord(bare, "out", at)) >= 0) {
            int end = bare.indexOf(';', at);
            if (end < 0) {
                break;
            }
            String declared = source.substring(at, end + 1);
            int open = bare.indexOf('[', at);
            int close = bare.indexOf(']', at);
            at += "out".length();
            if (open < 0 || close < open || close > end
                    || !isNumber(bare.substring(open + 1, close))) {
                continue;
            }
            String before = bare.substring(at, open).trim();
            int space = lastSpace(before);
            String name = before.substring(space + 1);
            if (space < 0 || !indexedByVariable(bare, name, end)) {
                continue;
            }
            String held = HELD + name;
            String size = bare.substring(open + 1, close).trim();
            rewritten = GlslTranslator.replaceWord(rewritten, name, held)
                    .replace(GlslTranslator.replaceWord(declared, name, held), declared + " "
                            + before.substring(0, space).trim() + " " + held + "[" + size + "];");
            for (int element = 0; element < Integer.parseInt(size); element++) {
                copies.append("    ").append(name).append('[').append(element).append("] = ")
                        .append(held).append('[').append(element).append("];\n");
            }
        }
        if (copies.length() == 0) {
            return source;
        }
        return GlslTranslator.replaceWord(rewritten, "main", MAIN)
                + "\nvoid main() {\n    " + MAIN + "();\n" + copies + "}\n";
    }

    private static boolean indexedByVariable(String bare, String name, int from) {
        int at = from;
        while ((at = GlslTranslator.indexOfWord(bare, name, at)) >= 0) {
            at += name.length();
            int open = at;
            while (open < bare.length() && Character.isWhitespace(bare.charAt(open))) {
                open++;
            }
            int close = bare.indexOf(']', open);
            if (open < bare.length() && bare.charAt(open) == '[' && close > 0
                    && !isNumber(bare.substring(open + 1, close))) {
                return true;
            }
        }
        return false;
    }

    private static int lastSpace(String text) {
        int at = text.length() - 1;
        while (at >= 0 && !Character.isWhitespace(text.charAt(at))) {
            at--;
        }
        return at;
    }

    private static boolean isNumber(String text) {
        String digits = text.trim();
        for (int at = 0; at < digits.length(); at++) {
            if (digits.charAt(at) < '0' || digits.charAt(at) > '9') {
                return false;
            }
        }
        return !digits.isEmpty();
    }
}
