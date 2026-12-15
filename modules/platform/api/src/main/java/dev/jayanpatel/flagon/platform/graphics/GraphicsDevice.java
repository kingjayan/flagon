package dev.jayanpatel.flagon.platform.graphics;

import java.nio.ByteBuffer;

public interface GraphicsDevice {
    int NO_BUFFER = 0;
    int NO_VERTEX_ARRAY = 0;
    int NO_TEXTURE = 0;
    int NO_PROGRAM = 0;
    int NO_FRAMEBUFFER = 0;
    int NO_RENDERBUFFER = 0;
    int NO_SHADER = 0;

    int NO_UNIFORM = -1;

    void viewport(int x, int y, int width, int height);

    void clearColor(float red, float green, float blue, float alpha);

    void clearDepth(double depth);

    void clear(boolean color, boolean depth, boolean stencil);

    void setDepthTest(boolean enabled);

    void setDepthWrite(boolean enabled);

    void setDepthFunc(CompareFunc func);

    void setBlend(boolean enabled);

    void setBlendFunc(BlendFactor source, BlendFactor destination);

    void setBlendFuncSeparate(BlendFactor sourceColor, BlendFactor destinationColor,
                              BlendFactor sourceAlpha, BlendFactor destinationAlpha);

    void setBlendEquation(BlendEquation equation);

    void setBlendEquationSeparate(BlendEquation color, BlendEquation alpha);

    void setBlendColor(float red, float green, float blue, float alpha);

    void setCullFace(boolean enabled);

    void setCulledFaces(CullFace faces);

    void setFrontFace(Winding winding);

    void setScissorTest(boolean enabled);

    void setScissor(int x, int y, int width, int height);

    void setColorMask(boolean red, boolean green, boolean blue, boolean alpha);

    void setStencilTest(boolean enabled);

    void setStencilFunc(CompareFunc func, int reference, int mask);

    void setStencilOp(StencilOp stencilFail, StencilOp depthFail, StencilOp pass);

    void setStencilMask(int mask);

    void clearStencil(int value);

    void setPolygonOffsetFill(boolean enabled);

    void setPolygonOffset(float factor, float units);

    void setLineWidth(float width);

    int createBuffer();

    void deleteBuffer(int buffer);

    void bindBuffer(BufferTarget target, int buffer);

    void bufferData(BufferTarget target, int sizeInBytes, BufferUsage usage);

    void bufferData(BufferTarget target, ByteBuffer data, BufferUsage usage);

    void bufferData(BufferTarget target, float[] data, int length, BufferUsage usage);

    void bufferData(BufferTarget target, int[] data, int length, BufferUsage usage);

    void bufferSubData(BufferTarget target, int offsetInBytes, ByteBuffer data);

    void bufferSubData(BufferTarget target, int offsetInBytes, float[] data, int length);

    int createProgram(String vertexSource, String fragmentSource);

    // compiles in the background where the host can; finishProgram before first use
    default int startProgram(String vertexSource, String fragmentSource) {
        return createProgram(vertexSource, fragmentSource);
    }

    // throws ShaderException if the program failed
    default void finishProgram(int program) {
    }

    int createShader(ShaderStage stage);

    void shaderSource(int shader, String source);

    void compileShader(int shader);

    boolean isShaderCompiled(int shader);

    String shaderInfoLog(int shader);

    void deleteShader(int shader);

    boolean isShader(int shader);

    int createProgram();

    void attachShader(int program, int shader);

    void detachShader(int program, int shader);

    void bindAttributeLocation(int program, int location, String name);

    void linkProgram(int program);

    boolean isProgramLinked(int program);

    void validateProgram(int program);

    boolean isProgramValid(int program);

    String programInfoLog(int program);

    boolean isProgram(int program);

    void deleteProgram(int program);

    void useProgram(int program);

    int uniformLocation(int program, String name);

    void uniformMatrix4(int location, float[] matrix);

    void uniform1i(int location, int value);

    void uniform1f(int location, float value);

    void uniform2f(int location, float x, float y);

    void uniform3f(int location, float x, float y, float z);

    void uniform4f(int location, float x, float y, float z, float w);

    void uniform2i(int location, int x, int y);

    void uniform3i(int location, int x, int y, int z);

    void uniform4i(int location, int x, int y, int z, int w);

    void uniformFloats(int location, int components, float[] values, int count);

    void uniformInts(int location, int components, int[] values, int count);

    void uniformUnsignedInts(int location, int components, int[] values, int count);

    void uniformMatrices(int location, int size, boolean transpose, float[] values, int count);

    void uniformMatrices(int location, int columns, int rows, boolean transpose, float[] values,
                         int count);

    int attributeLocation(int program, String name);

    int maxAttributes();

    int createVertexArray();

    void bindVertexArray(int array);

    void deleteVertexArray(int array);

    void enableAttribute(int location);

    void disableAttribute(int location);

    void attributePointer(int location, int components, AttributeType type, boolean normalized,
                          int strideInBytes, int offsetInBytes);

    void integerAttributePointer(int location, int components, AttributeType type,
                                 int strideInBytes, int offsetInBytes);

    void constantAttribute(int location, float x, float y, float z, float w);

    int createTexture();

    void deleteTexture(int texture);

    void activeTexture(int unit);

    void bindTexture(int unit, int texture);

    void textureImage(int level, int width, int height, ByteBuffer rgba);

    void textureSubImage(int level, int x, int y, int width, int height, ByteBuffer rgba);

    default void textureImageArgb(int level, int width, int height, int[] argb, int count) {
        textureImage(level, width, height, ByteBuffer.wrap(Argb.spread(argb, count)));
    }

    default void textureSubImageArgb(int level, int x, int y, int width, int height,
                                     int[] argb, int count) {
        textureSubImage(level, x, y, width, height, ByteBuffer.wrap(Argb.spread(argb, count)));
    }

    void generateMipmap();

    void setTextureBaseLevel(int level);

    void setTextureMaxLevel(int level);

    void setTextureMinLod(float lod);

    void setTextureMaxLod(float lod);

    void copyTextureSubImage(int x, int y, int framebufferX, int framebufferY,
                             int width, int height);

    void setTextureMinFilter(TextureFilter filter);

    void setTextureMagFilter(TextureFilter filter);

    void setTextureWrapS(TextureWrap wrap);

    void setTextureWrapT(TextureWrap wrap);

    void drawArrays(Primitive primitive, int first, int count);

    void drawElements(Primitive primitive, int count, IndexType type, int offsetInBytes);

    void drawArraysInstanced(Primitive primitive, int first, int count, int instances);

    void drawElementsInstanced(Primitive primitive, int count, IndexType type, int offsetInBytes,
                               int instances);

    void attributeDivisor(int location, int divisor);

    int createFramebuffer();

    void bindFramebuffer(int framebuffer);

    void deleteFramebuffer(int framebuffer);

    void framebufferTexture(FramebufferAttachment attachment, int texture, int level);

    void framebufferRenderbuffer(FramebufferAttachment attachment, int renderbuffer);

    FramebufferStatus framebufferStatus();

    int boundFramebuffer();

    int createRenderbuffer();

    void bindRenderbuffer(int renderbuffer);

    void deleteRenderbuffer(int renderbuffer);

    void renderbufferStorage(RenderbufferFormat format, int width, int height);

    void textureStorage(int level, int width, int height);

    byte[] readPixels(int x, int y, int width, int height);

    void finish();

    void flush();

    int width();

    int height();

    GraphicsError takeError();

    String information(GraphicsInfo information);

    int limit(GraphicsLimit limit);

    default EsContext es() {
        throw new UnsupportedOperationException("this graphics device has no gl es context");
    }
}
