package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.browser.graphics.ScreenDevice;
import dev.jayanpatel.flagon.platform.graphics.AttributeType;
import dev.jayanpatel.flagon.platform.graphics.BlendEquation;
import dev.jayanpatel.flagon.platform.graphics.BlendFactor;
import dev.jayanpatel.flagon.platform.graphics.BufferTarget;
import dev.jayanpatel.flagon.platform.graphics.BufferUsage;
import dev.jayanpatel.flagon.platform.graphics.CompareFunc;
import dev.jayanpatel.flagon.platform.graphics.CullFace;
import dev.jayanpatel.flagon.platform.graphics.EsContext;
import dev.jayanpatel.flagon.platform.graphics.FramebufferAttachment;
import dev.jayanpatel.flagon.platform.graphics.FramebufferStatus;
import dev.jayanpatel.flagon.platform.graphics.GraphicsError;
import dev.jayanpatel.flagon.platform.graphics.GraphicsInfo;
import dev.jayanpatel.flagon.platform.graphics.GraphicsLimit;
import dev.jayanpatel.flagon.platform.graphics.IndexType;
import dev.jayanpatel.flagon.platform.graphics.Primitive;
import dev.jayanpatel.flagon.platform.graphics.RenderbufferFormat;
import dev.jayanpatel.flagon.platform.graphics.ShaderException;
import dev.jayanpatel.flagon.platform.graphics.ShaderStage;
import dev.jayanpatel.flagon.platform.graphics.StencilOp;
import dev.jayanpatel.flagon.platform.graphics.TextureFilter;
import dev.jayanpatel.flagon.platform.graphics.TextureWrap;
import dev.jayanpatel.flagon.platform.graphics.Winding;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.BitSet;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

// the graphics device api over the webgpu gl es context
final class WebGpuGraphicsDevice implements ScreenDevice {
    private final WebGpuEsContext es;
    private final JSObject canvas;
    private final JSObject context;
    private final String format;
    private final BitSet defaulted = new BitSet();
    private int boundFramebuffer = NO_FRAMEBUFFER;

    WebGpuGraphicsDevice(WebGpuEsContext es, JSObject canvas, JSObject context, String format) {
        this.es = es;
        this.canvas = canvas;
        this.context = context;
        this.format = format;
        es.blitter.warm(Blitter.SOURCE_FLOAT, format);
    }

    @JSBody(params = "canvas", script = "return canvas.width;")
    private static native int canvasWidth(JSObject canvas);

    @JSBody(params = "canvas", script = "return canvas.height;")
    private static native int canvasHeight(JSObject canvas);

    @Override
    public void resizeScreen() {
        es.resize(width(), height());
    }

    @Override
    public void presentScreen() {
        es.present(context, format);
    }

    @Override
    public EsContext es() {
        return es;
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        es.viewport(x, y, width, height);
    }

    @Override
    public void clearColor(float red, float green, float blue, float alpha) {
        es.clearColor(red, green, blue, alpha);
    }

    @Override
    public void clearDepth(double depth) {
        es.clearDepth((float) depth);
    }

    @Override
    public void clear(boolean color, boolean depth, boolean stencil) {
        es.clear((color ? Gl.COLOR_BUFFER_BIT : 0) | (depth ? Gl.DEPTH_BUFFER_BIT : 0)
                | (stencil ? Gl.STENCIL_BUFFER_BIT : 0));
    }

    private void toggle(int capability, boolean enabled) {
        if (enabled) {
            es.enable(capability);
        } else {
            es.disable(capability);
        }
    }

    @Override
    public void setDepthTest(boolean enabled) {
        toggle(Gl.DEPTH_TEST, enabled);
    }

    @Override
    public void setDepthWrite(boolean enabled) {
        es.depthMask(enabled);
    }

    private static int compare(CompareFunc func) {
        return Gl.NEVER + func.ordinal();
    }

    @Override
    public void setDepthFunc(CompareFunc func) {
        es.depthFunc(compare(func));
    }

    @Override
    public void setBlend(boolean enabled) {
        toggle(Gl.BLEND, enabled);
    }

    private static int factor(BlendFactor factor) {
        return switch (factor) {
            case ZERO -> Gl.ZERO;
            case ONE -> Gl.ONE;
            case SRC_COLOR -> Gl.SRC_COLOR;
            case ONE_MINUS_SRC_COLOR -> Gl.ONE_MINUS_SRC_COLOR;
            case DST_COLOR -> Gl.DST_COLOR;
            case ONE_MINUS_DST_COLOR -> Gl.ONE_MINUS_DST_COLOR;
            case SRC_ALPHA -> Gl.SRC_ALPHA;
            case ONE_MINUS_SRC_ALPHA -> Gl.ONE_MINUS_SRC_ALPHA;
            case DST_ALPHA -> Gl.DST_ALPHA;
            case ONE_MINUS_DST_ALPHA -> Gl.ONE_MINUS_DST_ALPHA;
            case CONSTANT_COLOR -> Gl.CONSTANT_COLOR;
            case ONE_MINUS_CONSTANT_COLOR -> Gl.ONE_MINUS_CONSTANT_COLOR;
            case CONSTANT_ALPHA -> Gl.CONSTANT_ALPHA;
            case ONE_MINUS_CONSTANT_ALPHA -> Gl.ONE_MINUS_CONSTANT_ALPHA;
            case SRC_ALPHA_SATURATE -> Gl.SRC_ALPHA_SATURATE;
        };
    }

    private static int equation(BlendEquation equation) {
        return switch (equation) {
            case ADD -> Gl.FUNC_ADD;
            case SUBTRACT -> Gl.FUNC_SUBTRACT;
            case REVERSE_SUBTRACT -> Gl.FUNC_REVERSE_SUBTRACT;
            case MIN -> Gl.MIN;
            case MAX -> Gl.MAX;
        };
    }

    @Override
    public void setBlendFunc(BlendFactor source, BlendFactor destination) {
        es.blendFunc(factor(source), factor(destination));
    }

    @Override
    public void setBlendFuncSeparate(BlendFactor sourceColor, BlendFactor destinationColor,
                                     BlendFactor sourceAlpha, BlendFactor destinationAlpha) {
        es.blendFuncSeparate(factor(sourceColor), factor(destinationColor), factor(sourceAlpha),
                factor(destinationAlpha));
    }

    @Override
    public void setBlendEquation(BlendEquation equation) {
        es.blendEquation(equation(equation));
    }

    @Override
    public void setBlendEquationSeparate(BlendEquation color, BlendEquation alpha) {
        es.blendEquationSeparate(equation(color), equation(alpha));
    }

    @Override
    public void setBlendColor(float red, float green, float blue, float alpha) {
        es.blendColor(red, green, blue, alpha);
    }

    @Override
    public void setCullFace(boolean enabled) {
        toggle(Gl.CULL_FACE, enabled);
    }

    @Override
    public void setCulledFaces(CullFace faces) {
        es.cullFace(switch (faces) {
            case FRONT -> Gl.FRONT;
            case BACK -> Gl.BACK;
            case FRONT_AND_BACK -> Gl.FRONT_AND_BACK;
        });
    }

    @Override
    public void setFrontFace(Winding winding) {
        es.frontFace(winding == Winding.CLOCKWISE ? Gl.CW : Gl.CCW);
    }

    @Override
    public void setScissorTest(boolean enabled) {
        toggle(Gl.SCISSOR_TEST, enabled);
    }

    @Override
    public void setScissor(int x, int y, int width, int height) {
        es.scissor(x, y, width, height);
    }

    @Override
    public void setColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        es.colorMask(red, green, blue, alpha);
    }

    @Override
    public void setStencilTest(boolean enabled) {
        toggle(Gl.STENCIL_TEST, enabled);
    }

    @Override
    public void setStencilFunc(CompareFunc func, int reference, int mask) {
        es.stencilFuncSeparate(Gl.FRONT_AND_BACK, compare(func), reference, mask);
    }

    private static int stencil(StencilOp operation) {
        return switch (operation) {
            case KEEP -> Gl.KEEP;
            case ZERO -> Gl.ZERO;
            case REPLACE -> Gl.REPLACE;
            case INCREMENT -> Gl.INCR;
            case INCREMENT_WRAP -> Gl.INCR_WRAP;
            case DECREMENT -> Gl.DECR;
            case DECREMENT_WRAP -> Gl.DECR_WRAP;
            case INVERT -> Gl.INVERT;
        };
    }

    @Override
    public void setStencilOp(StencilOp stencilFail, StencilOp depthFail, StencilOp pass) {
        es.stencilOpSeparate(Gl.FRONT_AND_BACK, stencil(stencilFail), stencil(depthFail),
                stencil(pass));
    }

    @Override
    public void setStencilMask(int mask) {
        es.stencilMaskSeparate(Gl.FRONT_AND_BACK, mask);
    }

    @Override
    public void clearStencil(int value) {
        es.clearStencil(value);
    }

    @Override
    public void setPolygonOffsetFill(boolean enabled) {
        toggle(Gl.POLYGON_OFFSET_FILL, enabled);
    }

    @Override
    public void setPolygonOffset(float factor, float units) {
        es.polygonOffset(factor, units);
    }

    @Override
    public void setLineWidth(float width) {
        es.lineWidth(width);
    }

    @Override
    public int createBuffer() {
        return es.createBuffer();
    }

    @Override
    public void deleteBuffer(int buffer) {
        es.deleteBuffer(buffer);
    }

    private static int target(BufferTarget target) {
        return target == BufferTarget.ARRAY ? Gl.ARRAY_BUFFER : Gl.ELEMENT_ARRAY_BUFFER;
    }

    private static int usage(BufferUsage usage) {
        return switch (usage) {
            case STATIC -> Gl.STATIC_DRAW;
            case DYNAMIC -> 0x88E8;
            case STREAM -> 0x88E0;
        };
    }

    @Override
    public void bindBuffer(BufferTarget target, int buffer) {
        es.bindBuffer(target(target), buffer);
    }

    @Override
    public void bufferData(BufferTarget target, int sizeInBytes, BufferUsage usage) {
        es.bufferData(target(target), sizeInBytes, usage(usage));
    }

    @Override
    public void bufferData(BufferTarget target, ByteBuffer data, BufferUsage usage) {
        es.bufferData(target(target), data, usage(usage));
    }

    @Override
    public void bufferData(BufferTarget target, float[] data, int length, BufferUsage usage) {
        es.bufferData(target(target), ByteBuffer.wrap(bytes(data, length)), usage(usage));
    }

    @Override
    public void bufferData(BufferTarget target, int[] data, int length, BufferUsage usage) {
        es.bufferData(target(target), ByteBuffer.wrap(bytes(data, length)), usage(usage));
    }

    @Override
    public void bufferSubData(BufferTarget target, int offsetInBytes, ByteBuffer data) {
        es.bufferSubData(target(target), offsetInBytes, data);
    }

    @Override
    public void bufferSubData(BufferTarget target, int offsetInBytes, float[] data, int length) {
        es.bufferSubData(target(target), offsetInBytes, ByteBuffer.wrap(bytes(data, length)));
    }

    private static byte[] bytes(float[] values, int count) {
        byte[] out = new byte[count * 4];
        for (int index = 0; index < count; index++) {
            Formats.putInt(out, index * 4, Float.floatToRawIntBits(values[index]));
        }
        return out;
    }

    private static byte[] bytes(int[] values, int count) {
        byte[] out = new byte[count * 4];
        for (int index = 0; index < count; index++) {
            Formats.putInt(out, index * 4, values[index]);
        }
        return out;
    }

    @Override
    public int createProgram(String vertexSource, String fragmentSource) {
        int vertex = compile(Gl.VERTEX_SHADER, vertexSource, "vertex");
        int fragment = compile(Gl.FRAGMENT_SHADER, fragmentSource, "fragment");
        int program = es.createProgram();
        es.attachShader(program, vertex);
        es.attachShader(program, fragment);
        es.linkProgram(program);
        es.deleteShader(vertex);
        es.deleteShader(fragment);
        if (es.getProgramParameter(program, Gl.LINK_STATUS) == 0) {
            String log = es.getProgramInfoLog(program);
            es.deleteProgram(program);
            throw new ShaderException("program failed to link: " + log);
        }
        return program;
    }

    private int compile(int type, String source, String stage) {
        int shader = es.createShader(type);
        es.shaderSource(shader, source);
        es.compileShader(shader);
        if (es.getShaderParameter(shader, Gl.COMPILE_STATUS) == 0) {
            String log = es.getShaderInfoLog(shader);
            es.deleteShader(shader);
            throw new ShaderException(stage + " shader failed to compile: " + log);
        }
        return shader;
    }

    @Override
    public int createShader(ShaderStage stage) {
        return es.createShader(stage == ShaderStage.VERTEX ? Gl.VERTEX_SHADER
                : Gl.FRAGMENT_SHADER);
    }

    @Override
    public void shaderSource(int shader, String source) {
        es.shaderSource(shader, source);
    }

    @Override
    public void compileShader(int shader) {
        es.compileShader(shader);
    }

    @Override
    public boolean isShaderCompiled(int shader) {
        return es.getShaderParameter(shader, Gl.COMPILE_STATUS) != 0;
    }

    @Override
    public String shaderInfoLog(int shader) {
        return es.getShaderInfoLog(shader);
    }

    @Override
    public void deleteShader(int shader) {
        es.deleteShader(shader);
    }

    @Override
    public boolean isShader(int shader) {
        return es.isShader(shader);
    }

    @Override
    public int createProgram() {
        return es.createProgram();
    }

    @Override
    public void attachShader(int program, int shader) {
        es.attachShader(program, shader);
    }

    @Override
    public void detachShader(int program, int shader) {
        es.detachShader(program, shader);
    }

    @Override
    public void bindAttributeLocation(int program, int location, String name) {
        es.bindAttribLocation(program, location, name);
    }

    @Override
    public void linkProgram(int program) {
        es.linkProgram(program);
    }

    @Override
    public boolean isProgramLinked(int program) {
        return es.getProgramParameter(program, Gl.LINK_STATUS) != 0;
    }

    @Override
    public void validateProgram(int program) {
        es.validateProgram(program);
    }

    @Override
    public boolean isProgramValid(int program) {
        return es.getProgramParameter(program, Gl.VALIDATE_STATUS) != 0;
    }

    @Override
    public String programInfoLog(int program) {
        return es.getProgramInfoLog(program);
    }

    @Override
    public boolean isProgram(int program) {
        return es.isProgram(program);
    }

    @Override
    public void deleteProgram(int program) {
        es.deleteProgram(program);
    }

    @Override
    public void useProgram(int program) {
        es.useProgram(program);
    }

    @Override
    public int uniformLocation(int program, String name) {
        return es.getUniformLocation(program, name);
    }

    @Override
    public void uniformMatrix4(int location, float[] matrix) {
        if (matrix.length < 16) {
            throw new IllegalArgumentException("a 4x4 matrix needs 16 floats, got "
                    + matrix.length);
        }
        uniformMatrices(location, 4, false, matrix, 1);
    }

    @Override
    public void uniform1i(int location, int value) {
        es.uniform1i(location, value);
    }

    @Override
    public void uniform1f(int location, float value) {
        es.uniform1f(location, value);
    }

    @Override
    public void uniform2f(int location, float x, float y) {
        es.uniform2f(location, x, y);
    }

    @Override
    public void uniform3f(int location, float x, float y, float z) {
        es.uniform3f(location, x, y, z);
    }

    @Override
    public void uniform4f(int location, float x, float y, float z, float w) {
        es.uniform4f(location, x, y, z, w);
    }

    @Override
    public void uniform2i(int location, int x, int y) {
        es.uniform2i(location, x, y);
    }

    @Override
    public void uniform3i(int location, int x, int y, int z) {
        es.uniform3i(location, x, y, z);
    }

    @Override
    public void uniform4i(int location, int x, int y, int z, int w) {
        es.uniform4i(location, x, y, z, w);
    }

    private static void requireComponents(int components) {
        if (components < 1 || components > 4) {
            throw new IllegalArgumentException(
                    "a uniform vector has 1 to 4 components, got " + components);
        }
    }

    @Override
    public void uniformFloats(int location, int components, float[] values, int count) {
        requireComponents(components);
        if (location != NO_UNIFORM) {
            es.uniformfv(location, components, Arrays.copyOf(values, components * count));
        }
    }

    @Override
    public void uniformInts(int location, int components, int[] values, int count) {
        requireComponents(components);
        if (location != NO_UNIFORM) {
            es.uniformiv(location, components, Arrays.copyOf(values, components * count));
        }
    }

    @Override
    public void uniformUnsignedInts(int location, int components, int[] values, int count) {
        requireComponents(components);
        if (location != NO_UNIFORM) {
            es.uniformuiv(location, components, Arrays.copyOf(values, components * count));
        }
    }

    @Override
    public void uniformMatrices(int location, int size, boolean transpose, float[] values,
                                int count) {
        if (size < 2 || size > 4) {
            throw new IllegalArgumentException(
                    "a uniform matrix is 2x2 to 4x4, got " + size + "x" + size);
        }
        uniformMatrices(location, size, size, transpose, values, count);
    }

    @Override
    public void uniformMatrices(int location, int columns, int rows, boolean transpose,
                                float[] values, int count) {
        if (location != NO_UNIFORM) {
            es.uniformMatrixfv(location, columns, rows, transpose,
                    Arrays.copyOf(values, columns * rows * count));
        }
    }

    @Override
    public int attributeLocation(int program, String name) {
        return es.getAttribLocation(program, name);
    }

    @Override
    public int maxAttributes() {
        return (int) es.getParameter(0x8869)[0];
    }

    @Override
    public int createVertexArray() {
        return es.createVertexArray();
    }

    @Override
    public void bindVertexArray(int array) {
        es.bindVertexArray(array);
    }

    @Override
    public void deleteVertexArray(int array) {
        if (array != NO_VERTEX_ARRAY) {
            es.deleteVertexArray(array);
        }
    }

    @Override
    public void enableAttribute(int location) {
        es.enableVertexAttribArray(location);
    }

    @Override
    public void disableAttribute(int location) {
        es.disableVertexAttribArray(location);
    }

    private static int attributeType(AttributeType type) {
        return switch (type) {
            case BYTE -> Gl.BYTE;
            case UNSIGNED_BYTE -> Gl.UNSIGNED_BYTE;
            case SHORT -> Gl.SHORT;
            case UNSIGNED_SHORT -> Gl.UNSIGNED_SHORT;
            case INT -> Gl.INT;
            case UNSIGNED_INT -> Gl.UNSIGNED_INT;
            case FLOAT -> Gl.FLOAT;
        };
    }

    @Override
    public void attributePointer(int location, int components, AttributeType type,
                                 boolean normalized, int strideInBytes, int offsetInBytes) {
        es.vertexAttribPointer(location, components, attributeType(type), normalized,
                strideInBytes, offsetInBytes);
    }

    @Override
    public void integerAttributePointer(int location, int components, AttributeType type,
                                        int strideInBytes, int offsetInBytes) {
        es.vertexAttribIPointer(location, components, attributeType(type), strideInBytes,
                offsetInBytes);
    }

    @Override
    public void constantAttribute(int location, float x, float y, float z, float w) {
        es.vertexAttrib4f(location, x, y, z, w);
    }

    @Override
    public int createTexture() {
        return es.createTexture();
    }

    @Override
    public void deleteTexture(int texture) {
        es.deleteTexture(texture);
        defaulted.clear(texture);
    }

    @Override
    public void activeTexture(int unit) {
        es.activeTexture(Gl.TEXTURE0 + unit);
    }

    @Override
    public void bindTexture(int unit, int texture) {
        es.activeTexture(Gl.TEXTURE0 + unit);
        es.bindTexture(Gl.TEXTURE_2D, texture);
        // device textures start clamped and nearest, as on webgl
        if (texture != NO_TEXTURE && !defaulted.get(texture)) {
            defaulted.set(texture);
            setTextureWrapS(TextureWrap.CLAMP_TO_EDGE);
            setTextureWrapT(TextureWrap.CLAMP_TO_EDGE);
            setTextureMinFilter(TextureFilter.NEAREST);
            setTextureMagFilter(TextureFilter.NEAREST);
        }
    }

    private static void requirePixels(int width, int height, ByteBuffer rgba) {
        int needed = width * height * 4;
        if (rgba.remaining() < needed) {
            throw new IllegalArgumentException("need " + needed + " bytes, got "
                    + rgba.remaining());
        }
    }

    @Override
    public void textureImage(int level, int width, int height, ByteBuffer rgba) {
        requirePixels(width, height, rgba);
        es.texImage2D(Gl.TEXTURE_2D, level, Gl.RGBA, width, height, 0, Gl.RGBA,
                Gl.UNSIGNED_BYTE, rgba);
    }

    @Override
    public void textureSubImage(int level, int x, int y, int width, int height, ByteBuffer rgba) {
        requirePixels(width, height, rgba);
        es.texSubImage2D(Gl.TEXTURE_2D, level, x, y, width, height, Gl.RGBA, Gl.UNSIGNED_BYTE,
                rgba);
    }

    @Override
    public void generateMipmap() {
        es.generateMipmap(Gl.TEXTURE_2D);
    }

    @Override
    public void setTextureBaseLevel(int level) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_BASE_LEVEL, level);
    }

    @Override
    public void setTextureMaxLevel(int level) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_MAX_LEVEL, level);
    }

    @Override
    public void setTextureMinLod(float lod) {
        es.texParameterf(Gl.TEXTURE_2D, Gl.TEXTURE_MIN_LOD, lod);
    }

    @Override
    public void setTextureMaxLod(float lod) {
        es.texParameterf(Gl.TEXTURE_2D, Gl.TEXTURE_MAX_LOD, lod);
    }

    @Override
    public void copyTextureSubImage(int x, int y, int framebufferX, int framebufferY,
                                    int width, int height) {
        es.copyTexSubImage2D(Gl.TEXTURE_2D, 0, x, y, framebufferX, framebufferY, width, height);
    }

    private static int filter(TextureFilter filter) {
        return switch (filter) {
            case NEAREST -> Gl.NEAREST;
            case LINEAR -> Gl.LINEAR;
            case NEAREST_MIPMAP_NEAREST -> Gl.NEAREST_MIPMAP_NEAREST;
            case LINEAR_MIPMAP_NEAREST -> Gl.LINEAR_MIPMAP_NEAREST;
            case NEAREST_MIPMAP_LINEAR -> Gl.NEAREST_MIPMAP_LINEAR;
            case LINEAR_MIPMAP_LINEAR -> Gl.LINEAR_MIPMAP_LINEAR;
        };
    }

    private static int wrap(TextureWrap wrap) {
        return switch (wrap) {
            case REPEAT -> Gl.REPEAT;
            case CLAMP_TO_EDGE -> Gl.CLAMP_TO_EDGE;
            case MIRRORED_REPEAT -> Gl.MIRRORED_REPEAT;
        };
    }

    @Override
    public void setTextureMinFilter(TextureFilter filter) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_MIN_FILTER, filter(filter));
    }

    @Override
    public void setTextureMagFilter(TextureFilter filter) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_MAG_FILTER, filter(filter));
    }

    @Override
    public void setTextureWrapS(TextureWrap wrap) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_WRAP_S, wrap(wrap));
    }

    @Override
    public void setTextureWrapT(TextureWrap wrap) {
        es.texParameteri(Gl.TEXTURE_2D, Gl.TEXTURE_WRAP_T, wrap(wrap));
    }

    private static int mode(Primitive primitive) {
        return switch (primitive) {
            case POINTS -> Gl.POINTS;
            case LINES -> Gl.LINES;
            case LINE_STRIP -> Gl.LINE_STRIP;
            case LINE_LOOP -> Gl.LINE_LOOP;
            case TRIANGLES -> Gl.TRIANGLES;
            case TRIANGLE_STRIP -> Gl.TRIANGLE_STRIP;
            case TRIANGLE_FAN -> Gl.TRIANGLE_FAN;
        };
    }

    private static int indexType(IndexType type) {
        return switch (type) {
            case UNSIGNED_BYTE -> Gl.UNSIGNED_BYTE;
            case UNSIGNED_SHORT -> Gl.UNSIGNED_SHORT;
            case UNSIGNED_INT -> Gl.UNSIGNED_INT;
        };
    }

    @Override
    public void drawArrays(Primitive primitive, int first, int count) {
        es.drawArrays(mode(primitive), first, count);
    }

    @Override
    public void drawElements(Primitive primitive, int count, IndexType type, int offsetInBytes) {
        es.drawElements(mode(primitive), count, indexType(type), offsetInBytes);
    }

    @Override
    public void drawArraysInstanced(Primitive primitive, int first, int count, int instances) {
        es.drawArraysInstanced(mode(primitive), first, count, instances);
    }

    @Override
    public void drawElementsInstanced(Primitive primitive, int count, IndexType type,
                                      int offsetInBytes, int instances) {
        es.drawElementsInstanced(mode(primitive), count, indexType(type), offsetInBytes,
                instances);
    }

    @Override
    public void attributeDivisor(int location, int divisor) {
        es.vertexAttribDivisor(location, divisor);
    }

    @Override
    public int createFramebuffer() {
        return es.createFramebuffer();
    }

    @Override
    public void bindFramebuffer(int framebuffer) {
        es.bindFramebuffer(Gl.FRAMEBUFFER, framebuffer);
        boundFramebuffer = framebuffer;
    }

    @Override
    public int boundFramebuffer() {
        return boundFramebuffer;
    }

    @Override
    public void deleteFramebuffer(int framebuffer) {
        if (framebuffer == NO_FRAMEBUFFER) {
            return;
        }
        if (boundFramebuffer == framebuffer) {
            bindFramebuffer(NO_FRAMEBUFFER);
        }
        es.deleteFramebuffer(framebuffer);
    }

    private static int attachment(FramebufferAttachment attachment) {
        return switch (attachment) {
            case COLOR -> Gl.COLOR_ATTACHMENT0;
            case DEPTH -> Gl.DEPTH_ATTACHMENT;
            case STENCIL -> Gl.STENCIL_ATTACHMENT;
            case DEPTH_STENCIL -> Gl.DEPTH_STENCIL_ATTACHMENT;
        };
    }

    @Override
    public void framebufferTexture(FramebufferAttachment attachment, int texture, int level) {
        es.framebufferTexture2D(Gl.FRAMEBUFFER, attachment(attachment), Gl.TEXTURE_2D, texture,
                level);
    }

    @Override
    public void framebufferRenderbuffer(FramebufferAttachment attachment, int renderbuffer) {
        es.framebufferRenderbuffer(Gl.FRAMEBUFFER, attachment(attachment), Gl.RENDERBUFFER,
                renderbuffer);
    }

    @Override
    public FramebufferStatus framebufferStatus() {
        return switch (es.checkFramebufferStatus(Gl.FRAMEBUFFER)) {
            case Gl.FRAMEBUFFER_COMPLETE -> FramebufferStatus.COMPLETE;
            case Gl.FRAMEBUFFER_INCOMPLETE_ATTACHMENT -> FramebufferStatus.INCOMPLETE_ATTACHMENT;
            case Gl.FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT ->
                    FramebufferStatus.INCOMPLETE_MISSING_ATTACHMENT;
            case Gl.FRAMEBUFFER_UNSUPPORTED -> FramebufferStatus.UNSUPPORTED;
            default -> FramebufferStatus.UNKNOWN;
        };
    }

    @Override
    public int createRenderbuffer() {
        return es.createRenderbuffer();
    }

    @Override
    public void bindRenderbuffer(int renderbuffer) {
        es.bindRenderbuffer(Gl.RENDERBUFFER, renderbuffer);
    }

    @Override
    public void deleteRenderbuffer(int renderbuffer) {
        if (renderbuffer != NO_RENDERBUFFER) {
            es.deleteRenderbuffer(renderbuffer);
        }
    }

    @Override
    public void renderbufferStorage(RenderbufferFormat format, int width, int height) {
        es.renderbufferStorage(Gl.RENDERBUFFER, switch (format) {
            case RGBA8 -> Gl.RGBA8;
            case DEPTH16 -> Gl.DEPTH_COMPONENT16;
            case DEPTH24 -> Gl.DEPTH_COMPONENT24;
            case DEPTH24_STENCIL8 -> Gl.DEPTH24_STENCIL8;
            case STENCIL8 -> Gl.STENCIL_INDEX8;
        }, width, height);
    }

    @Override
    public void textureStorage(int level, int width, int height) {
        es.texImage2D(Gl.TEXTURE_2D, level, Gl.RGBA, width, height, 0, Gl.RGBA,
                Gl.UNSIGNED_BYTE, (ByteBuffer) null);
    }

    @Override
    public byte[] readPixels(int x, int y, int width, int height) {
        byte[] pixels = new byte[width * height * 4];
        es.readPixels(x, y, width, height, Gl.RGBA, Gl.UNSIGNED_BYTE, pixels);
        return pixels;
    }

    @Override
    public void finish() {
        es.finish();
    }

    @Override
    public void flush() {
        es.flush();
    }

    @Override
    public int width() {
        return canvasWidth(canvas);
    }

    @Override
    public int height() {
        return canvasHeight(canvas);
    }

    @Override
    public GraphicsError takeError() {
        return switch (es.getError()) {
            case Gl.NO_ERROR -> GraphicsError.NONE;
            case Gl.INVALID_ENUM -> GraphicsError.INVALID_ENUM;
            case Gl.INVALID_VALUE -> GraphicsError.INVALID_VALUE;
            case Gl.INVALID_OPERATION -> GraphicsError.INVALID_OPERATION;
            case Gl.INVALID_FRAMEBUFFER_OPERATION -> GraphicsError.INVALID_FRAMEBUFFER_OPERATION;
            case Gl.OUT_OF_MEMORY -> GraphicsError.OUT_OF_MEMORY;
            default -> GraphicsError.CONTEXT_LOST;
        };
    }

    @Override
    public String information(GraphicsInfo information) {
        return es.getString(switch (information) {
            case VENDOR -> Gl.VENDOR;
            case RENDERER -> Gl.RENDERER;
            case VERSION -> Gl.VERSION;
            case SHADING_LANGUAGE_VERSION -> Gl.SHADING_LANGUAGE_VERSION;
            case EXTENSIONS -> Gl.EXTENSIONS;
        });
    }

    @Override
    public int limit(GraphicsLimit limit) {
        return (int) es.getParameter(switch (limit) {
            case MAX_TEXTURE_SIZE -> 0x0D33;
            case MAX_TEXTURE_UNITS -> 0x8872;
            case MAX_VERTEX_ATTRIBUTES -> 0x8869;
            case MAX_VERTEX_UNIFORM_COMPONENTS -> 0x8B4A;
            case MAX_FRAGMENT_UNIFORM_COMPONENTS -> 0x8B49;
            case MAX_VARYING_COMPONENTS -> 0x8B4B;
            case MAX_VERTEX_TEXTURE_UNITS -> 0x8B4C;
            case MAX_COMBINED_TEXTURE_UNITS -> 0x8B4D;
            case MAX_ARRAY_TEXTURE_LAYERS -> 0x88FF;
        })[0];
    }
}
