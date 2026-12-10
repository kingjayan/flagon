package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Token.Kind;
import java.util.ArrayList;
import java.util.List;

final class Lexer {
    private static final String[] PUNCTUATION = {
        "<<=", ">>=", "++", "--", "&&", "||", "^^", "==", "!=", "<=", ">=", "+=", "-=", "*=", "/=",
        "%=", "&=", "|=", "^=", "<<", ">>", "##",
    };
    private static final String SINGLE = "()[]{}.,;:?+-*/%<>=!~&|^#";

    private final String text;
    private final String file;
    private int at;
    private int line = 1;
    private boolean spaced;
    private boolean lineStart = true;

    private Lexer(String text, String file) {
        this.text = text;
        this.file = file;
    }

    static List<Token> tokens(String text, String file) {
        Lexer lexer = new Lexer(text, file);
        List<Token> tokens = new ArrayList<>();
        Token token;
        while ((token = lexer.next()).kind() != Kind.END) {
            tokens.add(token);
        }
        return tokens;
    }

    // one token from a pasted or stringless source, or null when the text is not one token
    static Token single(String text, Token like) {
        List<Token> tokens = tokens(text, like.file());
        return tokens.size() == 1
                ? new Token(tokens.getFirst().kind(), text, like.file(), like.line(), like.spaced(),
                        false, false)
                : null;
    }

    private char peek(int ahead) {
        int index = at;
        for (int skipped = 0; index < text.length(); index++) {
            char c = text.charAt(index);
            if (c == '\\' && continuation(index)) {
                index += text.startsWith("\r\n", index + 1) ? 2 : 1;
                continue;
            }
            if (skipped++ == ahead) {
                return c;
            }
        }
        return 0;
    }

    private boolean continuation(int index) {
        return index + 1 < text.length()
                && (text.charAt(index + 1) == '\n' || text.startsWith("\r\n", index + 1));
    }

    private char take() {
        while (at < text.length() && text.charAt(at) == '\\' && continuation(at)) {
            at += text.startsWith("\r\n", at + 1) ? 3 : 2;
            line++;
        }
        if (at >= text.length()) {
            return 0;
        }
        char c = text.charAt(at++);
        if (c == '\n') {
            line++;
        }
        return c;
    }

    private Token next() {
        skipSpace();
        boolean first = lineStart;
        lineStart = false;
        int startLine = line;
        char c = peek(0);
        if (c == 0) {
            return new Token(Kind.END, "", file, line, spaced, first, false);
        }
        StringBuilder out = new StringBuilder();
        Kind kind;
        if (Character.isLetter(c) || c == '_') {
            while (Character.isLetterOrDigit(peek(0)) || peek(0) == '_') {
                out.append(take());
            }
            kind = Kind.IDENT;
        } else if (Character.isDigit(c) || c == '.' && Character.isDigit(peek(1))) {
            number(out);
            kind = Kind.NUMBER;
        } else if (c == '"') {
            out.append(take());
            while (peek(0) != '"') {
                if (peek(0) == '\n' || peek(0) == 0) {
                    throw new GlslException(file, line, "string does not end");
                }
                out.append(take());
            }
            out.append(take());
            kind = Kind.STRING;
        } else {
            kind = Kind.PUNCT;
            String match = null;
            for (String candidate : PUNCTUATION) {
                if (matches(candidate)) {
                    match = candidate;
                    break;
                }
            }
            if (match != null) {
                for (int i = 0; i < match.length(); i++) {
                    out.append(take());
                }
            } else if (SINGLE.indexOf(c) >= 0) {
                out.append(take());
            } else {
                throw new GlslException(file, line, "'" + c + "' : unexpected character");
            }
        }
        Token token = new Token(kind, out.toString(), file, startLine, spaced, first, false);
        spaced = false;
        return token;
    }

    private boolean matches(String candidate) {
        for (int i = 0; i < candidate.length(); i++) {
            if (peek(i) != candidate.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    private void number(StringBuilder out) {
        boolean hex = peek(0) == '0' && (peek(1) == 'x' || peek(1) == 'X');
        while (true) {
            char c = peek(0);
            if (Character.isLetterOrDigit(c) || c == '.' || c == '_') {
                out.append(take());
            } else if ((c == '+' || c == '-') && !hex && out.length() > 0
                    && Character.toLowerCase(out.charAt(out.length() - 1)) == 'e') {
                out.append(take());
            } else {
                return;
            }
        }
    }

    private void skipSpace() {
        while (true) {
            char c = peek(0);
            if (c == '\n') {
                take();
                lineStart = true;
                spaced = true;
            } else if (c == ' ' || c == '\t' || c == '\r' || c == '\f' || c == 0x0B) {
                take();
                spaced = true;
            } else if (c == '/' && peek(1) == '/') {
                while (peek(0) != '\n' && peek(0) != 0) {
                    take();
                }
                spaced = true;
            } else if (c == '/' && peek(1) == '*') {
                int startLine = line;
                take();
                take();
                while (!(peek(0) == '*' && peek(1) == '/')) {
                    if (peek(0) == 0) {
                        throw new GlslException(file, startLine, "comment does not end");
                    }
                    take();
                }
                take();
                take();
                spaced = true;
            } else {
                return;
            }
        }
    }
}
