package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.ArrayList;
import java.util.List;

// glsl source to logical lines of tokens; comments become spaces, continuations join lines
final class Lexer {
    private static final String[] PUNCTUATION = {
        "<<=", ">>=", "++", "--", "<<", ">>", "<=", ">=", "==", "!=", "&&", "||", "^^", "+=",
        "-=", "*=", "/=", "%=", "&=", "|=", "^=", "##",
    };

    private Lexer() {
    }

    static final class Line {
        final int number;
        final List<Token> tokens;

        Line(int number, List<Token> tokens) {
            this.number = number;
            this.tokens = tokens;
        }

        boolean directive() {
            return !tokens.isEmpty() && tokens.get(0).is("#");
        }
    }

    static List<Line> lines(String source) {
        String text = withoutComments(source);
        List<Line> lines = new ArrayList<>();
        int number = 1;
        int at = 0;
        StringBuilder logical = new StringBuilder();
        int start = 1;
        while (at <= text.length()) {
            int end = text.indexOf('\n', at);
            if (end < 0) {
                end = text.length();
            }
            String piece = text.substring(at, end);
            if (piece.endsWith("\r")) {
                piece = piece.substring(0, piece.length() - 1);
            }
            if (piece.endsWith("\\")) {
                logical.append(piece, 0, piece.length() - 1);
                at = end + 1;
                number++;
                continue;
            }
            logical.append(piece);
            lines.add(new Line(start, tokens(logical.toString(), start)));
            logical.setLength(0);
            at = end + 1;
            number++;
            start = number;
        }
        return lines;
    }

    // comments become one space each; newlines inside block comments stay
    static String withoutComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int at = 0;
        while (at < source.length()) {
            char c = source.charAt(at);
            if (c == '/' && at + 1 < source.length() && source.charAt(at + 1) == '/') {
                while (at < source.length() && source.charAt(at) != '\n') {
                    // a continued line comment goes on
                    if (source.charAt(at) == '\\' && at + 1 < source.length()
                            && source.charAt(at + 1) == '\n') {
                        out.append('\n');
                        at += 2;
                        continue;
                    }
                    at++;
                }
                out.append(' ');
            } else if (c == '/' && at + 1 < source.length() && source.charAt(at + 1) == '*') {
                int end = source.indexOf("*/", at + 2);
                if (end < 0) {
                    throw new ShaderError(1 + count(source, at), "unterminated comment");
                }
                for (int index = at; index < end; index++) {
                    if (source.charAt(index) == '\n') {
                        out.append('\n');
                    }
                }
                out.append(' ');
                at = end + 2;
            } else {
                out.append(c);
                at++;
            }
        }
        return out.toString();
    }

    private static int count(String source, int until) {
        int lines = 0;
        for (int index = 0; index < until; index++) {
            if (source.charAt(index) == '\n') {
                lines++;
            }
        }
        return lines;
    }

    static List<Token> tokens(String text, int line) {
        List<Token> out = new ArrayList<>();
        int at = 0;
        boolean spaced = true;
        while (at < text.length()) {
            char c = text.charAt(at);
            if (c == ' ' || c == '\t' || c == '\f' || c == '\u000B' || c == '\r') {
                at++;
                spaced = true;
                continue;
            }
            int start = at;
            if (Character.isLetter(c) || c == '_') {
                while (at < text.length() && (Character.isLetterOrDigit(text.charAt(at))
                        || text.charAt(at) == '_')) {
                    at++;
                }
                out.add(new Token(Token.IDENTIFIER, text.substring(start, at), line, spaced));
            } else if (Character.isDigit(c) || c == '.' && at + 1 < text.length()
                    && Character.isDigit(text.charAt(at + 1))) {
                at = number(text, at);
                String literal = text.substring(start, at);
                out.add(new Token(kind(literal), literal, line, spaced));
            } else {
                String punct = String.valueOf(c);
                for (String candidate : PUNCTUATION) {
                    if (text.startsWith(candidate, at)) {
                        punct = candidate;
                        break;
                    }
                }
                at += punct.length();
                out.add(new Token(Token.PUNCT, punct, line, spaced));
            }
            spaced = false;
        }
        return out;
    }

    private static int number(String text, int at) {
        if (text.startsWith("0x", at) || text.startsWith("0X", at)) {
            at += 2;
            while (at < text.length() && Character.digit(text.charAt(at), 16) >= 0) {
                at++;
            }
        } else {
            while (at < text.length() && Character.isDigit(text.charAt(at))) {
                at++;
            }
            if (at < text.length() && text.charAt(at) == '.') {
                at++;
                while (at < text.length() && Character.isDigit(text.charAt(at))) {
                    at++;
                }
            }
            if (at < text.length() && (text.charAt(at) == 'e' || text.charAt(at) == 'E')) {
                int exponent = at + 1;
                if (exponent < text.length()
                        && (text.charAt(exponent) == '+' || text.charAt(exponent) == '-')) {
                    exponent++;
                }
                if (exponent < text.length() && Character.isDigit(text.charAt(exponent))) {
                    at = exponent;
                    while (at < text.length() && Character.isDigit(text.charAt(at))) {
                        at++;
                    }
                }
            }
        }
        if (at < text.length() && "uUfF".indexOf(text.charAt(at)) >= 0) {
            at++;
        }
        return at;
    }

    private static int kind(String literal) {
        char last = literal.charAt(literal.length() - 1);
        boolean hex = literal.startsWith("0x") || literal.startsWith("0X");
        if (last == 'u' || last == 'U') {
            return Token.UINT;
        }
        if (!hex && (literal.indexOf('.') >= 0 || literal.indexOf('e') >= 0
                || literal.indexOf('E') >= 0 || last == 'f' || last == 'F')) {
            return Token.FLOAT;
        }
        return Token.INT;
    }
}
