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
        return names.isEmpty() ? rewritten : fetches(rewritten, names);
    }

    // a regex here would pull the whole engine into every bundle
    private static String fetches(String source, List<String> names) {
        StringBuilder rewritten = new StringBuilder(source.length());
        int copied = 0;
        int at = 0;
        while ((at = GlslTranslator.indexOfWord(source, "texelFetch", at)) >= 0) {
            int after = skipSpace(source, at + "texelFetch".length());
            if (after < source.length() && source.charAt(after) == '(') {
                int start = skipSpace(source, after + 1);
                String name = identifierAfter(source, start);
                int comma = skipSpace(source, start + name.length());
                if (names.contains(name) && comma < source.length()
                        && source.charAt(comma) == ',') {
                    rewritten.append(source, copied, at).append(FETCH);
                    copied = at + "texelFetch".length();
                }
            }
            at += "texelFetch".length();
        }
        return rewritten.append(source, copied, source.length()).toString();
    }

    private static int skipSpace(String code, int from) {
        int at = from;
        while (at < code.length() && Character.isWhitespace(code.charAt(at))) {
            at++;
        }
        return at;
    }

    private static String identifierAfter(String code, int from) {
        int start = skipSpace(code, from);
        int end = start;
        while (end < code.length()
                && (code.charAt(end) == '_' || Character.isLetterOrDigit(code.charAt(end)))) {
            end++;
        }
        return code.substring(start, end);
    }
}
