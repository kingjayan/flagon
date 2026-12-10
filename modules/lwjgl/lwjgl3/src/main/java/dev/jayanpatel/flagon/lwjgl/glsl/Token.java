package dev.jayanpatel.flagon.lwjgl.glsl;

record Token(Kind kind, String text, String file, int line, boolean spaced, boolean lineStart,
        boolean painted) {
    enum Kind { IDENT, NUMBER, STRING, PUNCT, END }

    boolean is(String punctuation) {
        return kind != Kind.IDENT && kind != Kind.END && text.equals(punctuation);
    }

    boolean ident(String name) {
        return kind == Kind.IDENT && text.equals(name);
    }

    Token at(String file, int line) {
        return new Token(kind, text, file, line, spaced, false, painted);
    }

    Token paint() {
        return new Token(kind, text, file, line, spaced, lineStart, true);
    }

    Token spaced(boolean value) {
        return new Token(kind, text, file, line, value, lineStart, painted);
    }

    @Override
    public String toString() {
        return text;
    }
}
