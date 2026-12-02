package dev.jayanpatel.flagon.platform.webgpu.glsl;

public final class Token {
    public static final int IDENTIFIER = 0;
    public static final int INT = 1;
    public static final int UINT = 2;
    public static final int FLOAT = 3;
    public static final int PUNCT = 4;
    public static final int END = 5;

    public final int kind;
    public final String text;
    public final int line;
    // a preprocessor flag: whitespace came before this token
    public final boolean spaced;

    public Token(int kind, String text, int line, boolean spaced) {
        this.kind = kind;
        this.text = text;
        this.line = line;
        this.spaced = spaced;
    }

    public boolean is(String value) {
        return text.equals(value) && (kind == PUNCT || kind == IDENTIFIER);
    }

    Token at(int newLine) {
        return new Token(kind, text, newLine, spaced);
    }

    @Override
    public String toString() {
        return text;
    }
}
