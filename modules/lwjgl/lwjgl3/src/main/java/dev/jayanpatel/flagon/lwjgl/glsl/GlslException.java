package dev.jayanpatel.flagon.lwjgl.glsl;

public final class GlslException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    GlslException(String file, int line, String message) {
        super(file + ":" + line + ": error: " + message);
    }

    GlslException(Token at, String message) {
        this(at.file(), at.line(), message);
    }
}
