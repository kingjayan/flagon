package dev.jayanpatel.flagon.platform.webgpu.glsl;

// a compile or link error, worded like a gl info log line
public final class ShaderError extends RuntimeException {
    public ShaderError(int line, String message) {
        super("ERROR: 0:" + line + ": " + message);
    }

    public ShaderError(String message) {
        super("ERROR: " + message);
    }
}
