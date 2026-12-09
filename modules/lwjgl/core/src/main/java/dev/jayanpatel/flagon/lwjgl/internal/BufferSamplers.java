package dev.jayanpatel.flagon.lwjgl.internal;

import java.util.ArrayList;
import java.util.List;

// glTexBuffer fills a 2d texture row by row, so buffer samplers read it as one
final class BufferSamplers {
    private static final String[][] TYPES = {
            {"samplerBuffer", "sampler2D", "vec4"},
            {"isamplerBuffer", "isampler2D", "ivec4"},
            {"usamplerBuffer", "usampler2D", "uvec4"},
    };
    private static final String FETCH = "flagon_texelFetch";

    private BufferSamplers() {
    }

    static String helpers(String bare) {
        StringBuilder helpers = new StringBuilder();
        for (String[] type : TYPES) {
            if (GlslTranslator.indexOfWord(bare, type[0], 0) >= 0) {
                helpers.append("precision highp ").append(type[1]).append(";\n")
                        .append("highp ").append(type[2]).append(' ').append(FETCH).append('(')
                        .append(type[1]).append(" s, int i) {\n")
                        .append("    int w = textureSize(s, 0).x;\n")
                        .append("    return texelFetch(s, ivec2(i % w, i / w), 0);\n")
                        .append("}\n");
            }
        }
        return helpers.toString();
    }

    static String rewrite(String source, String bare) {
        List<String> names = new ArrayList<>();
        String rewritten = source;
        for (String[] type : TYPES) {
            int at = 0;
            while ((at = GlslTranslator.indexOfWord(bare, type[0], at)) >= 0) {
                at += type[0].length();
                names.add(identifierAfter(bare, at));
            }
            rewritten = GlslTranslator.replaceWord(rewritten, type[0], type[1]);
        }
        for (String name : names) {
            rewritten = rewritten.replaceAll("\\btexelFetch(\\s*\\(\\s*" + name + "\\s*,)",
                    FETCH + "$1");
        }
        return rewritten;
    }

    private static String identifierAfter(String code, int from) {
        int start = from;
        while (start < code.length() && Character.isWhitespace(code.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < code.length()
                && (code.charAt(end) == '_' || Character.isLetterOrDigit(code.charAt(end)))) {
            end++;
        }
        return code.substring(start, end);
    }
}
