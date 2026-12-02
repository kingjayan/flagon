package dev.jayanpatel.flagon.platform.webgpu.glsl;

// device limits that shaders see as gl_Max* constants
public final class Limits {
    public int vertexAttributes = 16;
    public int vertexUniformVectors = 256;
    public int fragmentUniformVectors = 224;
    // inter-stage vectors left after the point coordinate
    public int varyingVectors = 15;
    public int textureUnits = 16;
    public int drawBuffers = 8;
}
