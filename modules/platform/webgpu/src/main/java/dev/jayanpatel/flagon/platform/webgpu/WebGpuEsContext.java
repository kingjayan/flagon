package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.Names;
import dev.jayanpatel.flagon.platform.browser.js.JsArrays;
import dev.jayanpatel.flagon.platform.graphics.EsContext;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Attachment;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Buffer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Feedback;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Framebuffer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Handle;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Level;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Location;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.ProgramObject;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Query;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Renderbuffer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Sampler;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.SamplerState;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Shader;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Sync;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Texture;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.VertexArray;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Limits;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Parser;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Program;
import dev.jayanpatel.flagon.platform.webgpu.glsl.ShaderError;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Type;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

// gl es 3.0 on webgpu
public final class WebGpuEsContext implements EsContext {
    static final int UNITS = 32;
    static final int UNIFORM_BINDINGS = 24;
    private static final int INVALID_INDEX = -1;

    final JSObject device;
    final Commands commands;
    final Blitter blitter;
    final Limits limits = new Limits();
    final Renderer renderer;
    final Names<Object> objects = new Names<>();
    private int error;
    private final String[] extensions;
    final boolean floatFilterable;
    final boolean floatBlendable;
    final boolean depth32Stencil;
    final boolean rg11b10Renderable;
    final int maxTextureSize;
    final int maxLayers;
    final int max3d;

    // the default framebuffer: rgb color without alpha, and depth with stencil
    final Framebuffer screen = new Framebuffer();
    final Renderbuffer screenColor = new Renderbuffer();
    final Renderbuffer screenDepth = new Renderbuffer();

    Framebuffer drawFramebuffer = screen;
    Framebuffer readFramebuffer = screen;
    Renderbuffer renderbuffer;
    Buffer arrayBuffer;
    Buffer copyReadBuffer;
    Buffer copyWriteBuffer;
    Buffer pixelPackBuffer;
    Buffer pixelUnpackBuffer;
    Buffer uniformBuffer;
    Buffer feedbackBuffer;
    final Buffer[] uniformBindings = new Buffer[UNIFORM_BINDINGS];
    final long[] uniformOffsets = new long[UNIFORM_BINDINGS];
    final long[] uniformSizes = new long[UNIFORM_BINDINGS];
    final VertexArray defaultArray = new VertexArray();
    VertexArray vertexArray = defaultArray;
    ProgramObject program;
    int activeUnit;
    final Texture[][] textures = new Texture[UNITS][4];
    final Sampler[] samplers = new Sampler[UNITS];
    final Feedback defaultFeedback = new Feedback();
    Feedback feedback = defaultFeedback;
    final Query[] queries = new Query[2];
    // constant attribute bits, and whether each is float, int or uint
    final int[][] constants = new int[16][4];
    final int[] constantKinds = new int[16];

    boolean blend;
    boolean cull;
    boolean depthTest;
    boolean stencilTest;
    boolean scissorTest;
    boolean polygonOffsetFill;
    boolean alphaToCoverage;
    boolean sampleCoverage;
    boolean rasterizerDiscard;
    boolean primitiveRestart;
    boolean dither = true;
    final float[] blendColor = new float[4];
    int blendEquationRgb = Gl.FUNC_ADD;
    int blendEquationAlpha = Gl.FUNC_ADD;
    int blendSourceRgb = Gl.ONE;
    int blendDestinationRgb = Gl.ZERO;
    int blendSourceAlpha = Gl.ONE;
    int blendDestinationAlpha = Gl.ZERO;
    final float[] clearColor = new float[4];
    float clearDepth = 1;
    int clearStencil;
    final boolean[] colorMask = {true, true, true, true};
    int cullMode = Gl.BACK;
    int frontFace = Gl.CCW;
    int depthFunc = Gl.LESS;
    boolean depthMask = true;
    float depthNear;
    float depthFar = 1;
    float lineWidth = 1;
    float polygonFactor;
    float polygonUnits;
    float coverageValue = 1;
    boolean coverageInvert;
    final int[] scissor = new int[4];
    final int[] viewport = new int[4];
    // per face: front, back
    final int[] stencilFunc = {Gl.ALWAYS, Gl.ALWAYS};
    final int[] stencilReference = new int[2];
    final int[] stencilValueMask = {-1, -1};
    final int[] stencilWriteMask = {-1, -1};
    final int[] stencilFail = {Gl.KEEP, Gl.KEEP};
    final int[] stencilDepthFail = {Gl.KEEP, Gl.KEEP};
    final int[] stencilPass = {Gl.KEEP, Gl.KEEP};
    final Formats.Store pack = new Formats.Store();
    final Formats.Store unpack = new Formats.Store();
    private int mipmapHint = 0x1100;
    private int derivativeHint = 0x1100;
    private int programSerial;

    WebGpuEsContext(JSObject device, int width, int height) {
        this.device = device;
        this.commands = new Commands(device);
        this.blitter = new Blitter(commands);
        floatFilterable = Gpu.feature(device, "float32-filterable");
        floatBlendable = Gpu.feature(device, "float32-blendable");
        depth32Stencil = Gpu.feature(device, "depth32float-stencil8");
        rg11b10Renderable = Gpu.feature(device, "rg11b10ufloat-renderable");
        maxTextureSize = (int) Gpu.limit(device, "maxTextureDimension2D");
        maxLayers = (int) Gpu.limit(device, "maxTextureArrayLayers");
        max3d = (int) Gpu.limit(device, "maxTextureDimension3D");
        int interStage = (int) Gpu.limit(device, "maxInterStageShaderVariables");
        limits.varyingVectors = Math.max(8, Math.min(interStage, 31) - 1);
        limits.drawBuffers = Math.min(8, (int) Gpu.limit(device, "maxColorAttachments"));
        limits.textureUnits = Math.min(16,
                (int) Gpu.limit(device, "maxSampledTexturesPerShaderStage"));
        List<String> supported = new ArrayList<>(List.of("EXT_color_buffer_float",
                "EXT_color_buffer_half_float", "EXT_texture_filter_anisotropic",
                "OES_texture_float", "OES_texture_half_float", "OES_texture_half_float_linear",
                "EXT_float_blend"));
        if (!floatBlendable) {
            supported.remove("EXT_float_blend");
        }
        if (floatFilterable) {
            supported.add("OES_texture_float_linear");
        }
        if (Gpu.feature(device, "texture-compression-bc")) {
            supported.addAll(List.of("WEBGL_compressed_texture_s3tc",
                    "WEBGL_compressed_texture_s3tc_srgb", "EXT_texture_compression_rgtc",
                    "EXT_texture_compression_bptc"));
        }
        if (Gpu.feature(device, "texture-compression-etc2")) {
            supported.add("WEBGL_compressed_texture_etc");
        }
        if (Gpu.feature(device, "texture-compression-astc")) {
            supported.add("WEBGL_compressed_texture_astc");
        }
        extensions = supported.toArray(new String[0]);
        for (int[] constant : constants) {
            constant[3] = Float.floatToRawIntBits(1);
        }
        screen.bound = true;
        screenColor.format = Formats.of(Gl.RGB8);
        screenColor.internal = Gl.RGB8;
        screenDepth.format = Formats.of(Gl.DEPTH24_STENCIL8);
        screenDepth.internal = Gl.DEPTH24_STENCIL8;
        screen.colors[0] = new Attachment(null, screenColor, 0, 0, 0);
        screen.depth = new Attachment(null, screenDepth, 0, 0, 0);
        screen.stencil = screen.depth;
        screen.drawBuffers[0] = Gl.BACK_BUFFER;
        screen.readBuffer = Gl.BACK_BUFFER;
        renderer = new Renderer(this);
        resize(width, height);
        viewport[2] = width;
        viewport[3] = height;
        scissor[2] = width;
        scissor[3] = height;
    }

    // ---- default framebuffer

    void resize(int width, int height) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        if (screenColor.gpu != null && screenColor.width == width
                && screenColor.height == height) {
            return;
        }
        commands.endPass();
        allocateRenderbuffer(screenColor, width, height, 1);
        allocateRenderbuffer(screenDepth, width, height, 1);
        screen.version++;
        // a new back buffer starts cleared, as webgl's does
        renderer.clearAttachments(screen, Gl.COLOR_BUFFER_BIT | Gl.DEPTH_BUFFER_BIT
                | Gl.STENCIL_BUFFER_BIT, new float[] {0, 0, 0, 1}, 1, 0, true);
    }

    int width() {
        return screenColor.width;
    }

    int height() {
        return screenColor.height;
    }

    // draws the back buffer onto the canvas texture
    void present(JSObject canvas, String format) {
        commands.endPass();
        JSObject target = Gpu.createView(Gpu.currentTexture(canvas), null, "2d", 0, 1, 0, 1,
                "all");
        // canvas rows run top down, back buffer rows bottom up
        blitter.blit(Blitter.SOURCE_FLOAT, screenColor.view, format, target, -1,
                new double[] {-1, 1, 1, -1}, new double[] {0, 1, 1, 0}, 0, false, true,
                Blitter.SPREAD_NONE, null);
        if (Gpu.wantsFrame()) {
            captureFrame();
        }
        commands.flush();
    }

    // a vulkan swapchain image, top row first, drawn over the back buffer
    void show(JSObject view) {
        commands.endPass();
        blitter.blit(Blitter.SOURCE_FLOAT, view, screenColor.format.gpu, screenColor.view, -1,
                new double[] {-1, 1, 1, -1}, new double[] {0, 1, 1, 0}, 0, true, true,
                Blitter.SPREAD_NONE, null);
    }

    // a copy of the back buffer for the browser tests, delivered when the map completes
    private void captureFrame() {
        int width = screenColor.width;
        int height = screenColor.height;
        int row = (width * 4 + 255) & ~255;
        JSObject staging = Gpu.createBuffer(device, (long) row * height, Gpu.BUFFER_MAP_READ
                | Gpu.BUFFER_COPY_DST);
        commands.endPass();
        Gpu.copyTextureToBuffer(commands.encoder(), screenColor.gpu, 0, 0, 0, 0, "all", staging,
                0, row, width, height);
        commands.afterSubmit(() -> Gpu.readLater(staging, row * height, data -> {
            if (data != null) {
                Gpu.frame(width, height, row, data);
            }
            Gpu.destroy(staging);
        }));
    }

    // ---- errors and objects

    void error(int code) {
        if (error == Gl.NO_ERROR) {
            error = code;
        }
    }

    private int add(Object object) {
        return objects.add(object);
    }

    @SuppressWarnings("unchecked")
    private <T> T object(int name, Class<T> kind) {
        if (name == 0) {
            return null;
        }
        Object found = objects.get(name);
        return kind.isInstance(found) ? (T) found : null;
    }

    // ---- capabilities

    @Override
    public void enable(int capability) {
        capability(capability, true);
    }

    @Override
    public void disable(int capability) {
        capability(capability, false);
    }

    private void capability(int capability, boolean on) {
        switch (capability) {
            case Gl.BLEND -> blend = on;
            case Gl.CULL_FACE -> cull = on;
            case Gl.DEPTH_TEST -> depthTest = on;
            case Gl.STENCIL_TEST -> stencilTest = on;
            case Gl.SCISSOR_TEST -> scissorTest = on;
            case Gl.POLYGON_OFFSET_FILL -> polygonOffsetFill = on;
            case Gl.SAMPLE_ALPHA_TO_COVERAGE -> alphaToCoverage = on;
            case Gl.SAMPLE_COVERAGE -> sampleCoverage = on;
            case Gl.RASTERIZER_DISCARD -> rasterizerDiscard = on;
            case Gl.PRIMITIVE_RESTART_FIXED_INDEX -> primitiveRestart = on;
            case Gl.DITHER -> dither = on;
            default -> error(Gl.INVALID_ENUM);
        }
    }

    @Override
    public boolean isEnabled(int capability) {
        return switch (capability) {
            case Gl.BLEND -> blend;
            case Gl.CULL_FACE -> cull;
            case Gl.DEPTH_TEST -> depthTest;
            case Gl.STENCIL_TEST -> stencilTest;
            case Gl.SCISSOR_TEST -> scissorTest;
            case Gl.POLYGON_OFFSET_FILL -> polygonOffsetFill;
            case Gl.SAMPLE_ALPHA_TO_COVERAGE -> alphaToCoverage;
            case Gl.SAMPLE_COVERAGE -> sampleCoverage;
            case Gl.RASTERIZER_DISCARD -> rasterizerDiscard;
            case Gl.PRIMITIVE_RESTART_FIXED_INDEX -> primitiveRestart;
            case Gl.DITHER -> dither;
            default -> {
                error(Gl.INVALID_ENUM);
                yield false;
            }
        };
    }

    // ---- fixed state

    @Override
    public void activeTexture(int unit) {
        int index = unit - Gl.TEXTURE0;
        if (index < 0 || index >= UNITS) {
            error(Gl.INVALID_ENUM);
            return;
        }
        activeUnit = index;
    }

    @Override
    public void blendColor(float red, float green, float blue, float alpha) {
        blendColor[0] = clamp(red);
        blendColor[1] = clamp(green);
        blendColor[2] = clamp(blue);
        blendColor[3] = clamp(alpha);
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    @Override
    public void blendEquation(int mode) {
        blendEquationSeparate(mode, mode);
    }

    @Override
    public void blendEquationSeparate(int rgb, int alpha) {
        if (!equation(rgb) || !equation(alpha)) {
            error(Gl.INVALID_ENUM);
            return;
        }
        blendEquationRgb = rgb;
        blendEquationAlpha = alpha;
    }

    private static boolean equation(int mode) {
        return mode == Gl.FUNC_ADD || mode == Gl.FUNC_SUBTRACT || mode == Gl.FUNC_REVERSE_SUBTRACT
                || mode == Gl.MIN || mode == Gl.MAX;
    }

    @Override
    public void blendFunc(int source, int destination) {
        blendFuncSeparate(source, destination, source, destination);
    }

    @Override
    public void blendFuncSeparate(int sourceRgb, int destinationRgb, int sourceAlpha,
                                  int destinationAlpha) {
        blendSourceRgb = sourceRgb;
        blendDestinationRgb = destinationRgb;
        blendSourceAlpha = sourceAlpha;
        blendDestinationAlpha = destinationAlpha;
    }

    @Override
    public void clear(int mask) {
        if ((mask & ~(Gl.COLOR_BUFFER_BIT | Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT)) != 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (checkFramebufferStatus(Gl.DRAW_FRAMEBUFFER) != Gl.FRAMEBUFFER_COMPLETE) {
            error(Gl.INVALID_FRAMEBUFFER_OPERATION);
            return;
        }
        if (rasterizerDiscard || mask == 0) {
            return;
        }
        renderer.clearAttachments(drawFramebuffer, mask, clearColor, clearDepth, clearStencil,
                false);
    }

    @Override
    public void clearColor(float red, float green, float blue, float alpha) {
        clearColor[0] = red;
        clearColor[1] = green;
        clearColor[2] = blue;
        clearColor[3] = alpha;
    }

    @Override
    public void clearDepth(float depth) {
        clearDepth = clamp(depth);
    }

    @Override
    public void clearStencil(int stencil) {
        clearStencil = stencil;
    }

    @Override
    public void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        colorMask[0] = red;
        colorMask[1] = green;
        colorMask[2] = blue;
        colorMask[3] = alpha;
    }

    @Override
    public void cullFace(int mode) {
        if (mode != Gl.FRONT && mode != Gl.BACK && mode != Gl.FRONT_AND_BACK) {
            error(Gl.INVALID_ENUM);
            return;
        }
        cullMode = mode;
    }

    @Override
    public void frontFace(int mode) {
        if (mode != Gl.CW && mode != Gl.CCW) {
            error(Gl.INVALID_ENUM);
            return;
        }
        frontFace = mode;
    }

    @Override
    public void depthFunc(int function) {
        if (function < Gl.NEVER || function > Gl.ALWAYS) {
            error(Gl.INVALID_ENUM);
            return;
        }
        depthFunc = function;
    }

    @Override
    public void depthMask(boolean flag) {
        depthMask = flag;
    }

    @Override
    public void depthRange(float near, float far) {
        depthNear = clamp(near);
        depthFar = clamp(far);
    }

    @Override
    public void hint(int target, int mode) {
        if (target == 0x8192) {
            mipmapHint = mode;
        } else if (target == 0x8B8B) {
            derivativeHint = mode;
        } else {
            error(Gl.INVALID_ENUM);
        }
    }

    @Override
    public void lineWidth(float width) {
        if (width <= 0 || Float.isNaN(width)) {
            error(Gl.INVALID_VALUE);
            return;
        }
        lineWidth = width;
    }

    @Override
    public void pixelStorei(int name, int value) {
        if (value < 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        switch (name) {
            case Gl.PACK_ALIGNMENT, Gl.UNPACK_ALIGNMENT -> {
                if (value != 1 && value != 2 && value != 4 && value != 8) {
                    error(Gl.INVALID_VALUE);
                    return;
                }
                (name == Gl.PACK_ALIGNMENT ? pack : unpack).alignment = value;
            }
            case Gl.PACK_ROW_LENGTH -> pack.rowLength = value;
            case Gl.PACK_SKIP_PIXELS -> pack.skipPixels = value;
            case Gl.PACK_SKIP_ROWS -> pack.skipRows = value;
            case Gl.UNPACK_ROW_LENGTH -> unpack.rowLength = value;
            case Gl.UNPACK_SKIP_PIXELS -> unpack.skipPixels = value;
            case Gl.UNPACK_SKIP_ROWS -> unpack.skipRows = value;
            case Gl.UNPACK_IMAGE_HEIGHT -> unpack.imageHeight = value;
            case Gl.UNPACK_SKIP_IMAGES -> unpack.skipImages = value;
            // webgl's own unpack flags do not apply here
            case 0x9240, 0x9241, 0x9243 -> {
            }
            default -> error(Gl.INVALID_ENUM);
        }
    }

    @Override
    public void polygonOffset(float factor, float units) {
        polygonFactor = factor;
        polygonUnits = units;
    }

    @Override
    public void sampleCoverage(float value, boolean invert) {
        coverageValue = clamp(value);
        coverageInvert = invert;
    }

    @Override
    public void scissor(int x, int y, int width, int height) {
        if (width < 0 || height < 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        scissor[0] = x;
        scissor[1] = y;
        scissor[2] = width;
        scissor[3] = height;
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        if (width < 0 || height < 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        viewport[0] = x;
        viewport[1] = y;
        viewport[2] = Math.min(width, maxTextureSize);
        viewport[3] = Math.min(height, maxTextureSize);
    }

    private boolean face(int face, int index) {
        return face == Gl.FRONT_AND_BACK || face == (index == 0 ? Gl.FRONT : Gl.BACK);
    }

    @Override
    public void stencilFuncSeparate(int face, int function, int reference, int mask) {
        if (function < Gl.NEVER || function > Gl.ALWAYS) {
            error(Gl.INVALID_ENUM);
            return;
        }
        for (int index = 0; index < 2; index++) {
            if (face(face, index)) {
                stencilFunc[index] = function;
                stencilReference[index] = reference;
                stencilValueMask[index] = mask;
            }
        }
    }

    @Override
    public void stencilMaskSeparate(int face, int mask) {
        for (int index = 0; index < 2; index++) {
            if (face(face, index)) {
                stencilWriteMask[index] = mask;
            }
        }
    }

    @Override
    public void stencilOpSeparate(int face, int fail, int depthFail, int pass) {
        for (int index = 0; index < 2; index++) {
            if (face(face, index)) {
                stencilFail[index] = fail;
                stencilDepthFail[index] = depthFail;
                stencilPass[index] = pass;
            }
        }
    }

    @Override
    public int getError() {
        if (Gpu.lost(device)) {
            return 0x0507;
        }
        int found = error;
        error = Gl.NO_ERROR;
        return found;
    }

    @Override
    public void finish() {
        commands.flush();
        Gpu.settle(commands.queue);
    }

    @Override
    public void flush() {
        commands.flush();
    }

    // ---- queries of state

    @Override
    public double[] getParameter(int name) {
        return switch (name) {
            case 0x821B -> new double[] {3};
            case 0x821C -> new double[] {0};
            case 0x821D -> new double[] {extensions.length};
            case 0x0D33, 0x84E8 -> new double[] {maxTextureSize};
            case 0x851C -> new double[] {maxTextureSize};
            case 0x8073 -> new double[] {max3d};
            case 0x88FF -> new double[] {maxLayers};
            case 0x0D3A -> new double[] {maxTextureSize, maxTextureSize};
            case 0x8869 -> new double[] {limits.vertexAttributes};
            case 0x8DFB -> new double[] {limits.vertexUniformVectors};
            case 0x8DFD -> new double[] {limits.fragmentUniformVectors};
            case 0x8B4A -> new double[] {limits.vertexUniformVectors * 4};
            case 0x8B49 -> new double[] {limits.fragmentUniformVectors * 4};
            case 0x8DFC -> new double[] {limits.varyingVectors};
            case 0x8B4B -> new double[] {limits.varyingVectors * 4};
            case 0x9122, 0x9125 -> new double[] {limits.varyingVectors * 4};
            case 0x8872, 0x8B4C -> new double[] {limits.textureUnits};
            case 0x8B4D -> new double[] {limits.textureUnits * 2};
            case 0x8824, 0x8CDF -> new double[] {limits.drawBuffers};
            case 0x8A2B, 0x8A2D -> new double[] {Program.MAX_BLOCK_BINDINGS - 2};
            case 0x8A2E -> new double[] {(Program.MAX_BLOCK_BINDINGS - 2) * 2};
            case 0x8A2F -> new double[] {UNIFORM_BINDINGS};
            case 0x8A30 -> new double[] {Gpu.limit(device, "maxUniformBufferBindingSize")};
            case 0x8A34 -> new double[] {Commands.ALIGNMENT};
            case 0x8A31, 0x8A33 -> new double[] {limits.vertexUniformVectors * 4 + 16384};
            case 0x8C8A -> new double[] {64};
            case 0x8C8B, 0x8C80 -> new double[] {Program.MAX_FEEDBACK_BUFFERS};
            case 0x8D57 -> new double[] {4};
            case 0x8904 -> new double[] {-8};
            case 0x8905 -> new double[] {7};
            case 0x8D6B -> new double[] {0xFFFFFFFFL};
            case 0x846D -> new double[] {1, 1024};
            case 0x846E -> new double[] {1, 1};
            case 0x84FF -> new double[] {16};
            case 0x9111 -> new double[] {0};
            case 0x8B9A -> new double[] {Gl.RGBA};
            case 0x8B9B -> new double[] {Gl.UNSIGNED_BYTE};
            case 0x86A2 -> new double[] {compressedFormats().length};
            case 0x86A3 -> compressedFormats();
            case 0x8DF9, 0x87FE -> new double[] {0};
            case 0x8DF8, 0x87FF -> new double[0];
            case 0x8DFA -> new double[] {1};
            case 0x0D50 -> new double[] {0};
            case 0x0D52, 0x0D53, 0x0D54 -> new double[] {8};
            case 0x0D55 -> new double[] {drawFramebuffer == screen ? 0 : 8};
            case 0x0D56 -> new double[] {24};
            case 0x0D57 -> new double[] {8};
            case 0x80A8 -> new double[] {0};
            case Gl.SAMPLES -> new double[] {0};
            case 0x0BE2 -> bool(blend);
            case 0x0B44 -> bool(cull);
            case 0x0B71 -> bool(depthTest);
            case 0x0B90 -> bool(stencilTest);
            case 0x0C11 -> bool(scissorTest);
            case 0x8037 -> bool(polygonOffsetFill);
            case 0x809E -> bool(alphaToCoverage);
            case 0x80A0 -> bool(sampleCoverage);
            case 0x8C89 -> bool(rasterizerDiscard);
            case 0x8D69 -> bool(primitiveRestart);
            case 0x0BD0 -> bool(dither);
            case 0x8005 -> new double[] {blendColor[0], blendColor[1], blendColor[2],
                blendColor[3]};
            case 0x8009 -> new double[] {blendEquationRgb};
            case 0x883D -> new double[] {blendEquationAlpha};
            case 0x80C9 -> new double[] {blendSourceRgb};
            case 0x80C8 -> new double[] {blendDestinationRgb};
            case 0x80CB -> new double[] {blendSourceAlpha};
            case 0x80CA -> new double[] {blendDestinationAlpha};
            case 0x0C22 -> new double[] {clearColor[0], clearColor[1], clearColor[2],
                clearColor[3]};
            case 0x0B73 -> new double[] {clearDepth};
            case 0x0B91 -> new double[] {clearStencil};
            case 0x0C23 -> new double[] {colorMask[0] ? 1 : 0, colorMask[1] ? 1 : 0,
                colorMask[2] ? 1 : 0, colorMask[3] ? 1 : 0};
            case 0x0B45 -> new double[] {cullMode};
            case 0x0B46 -> new double[] {frontFace};
            case 0x0B74 -> new double[] {depthFunc};
            case 0x0B72 -> bool(depthMask);
            case 0x0B70 -> new double[] {depthNear, depthFar};
            case 0x0B21 -> new double[] {lineWidth};
            case 0x8038 -> new double[] {polygonFactor};
            case 0x2A00 -> new double[] {polygonUnits};
            case 0x80AA -> new double[] {coverageValue};
            case 0x80AB -> bool(coverageInvert);
            case 0x0C10 -> new double[] {scissor[0], scissor[1], scissor[2], scissor[3]};
            case 0x0BA2 -> new double[] {viewport[0], viewport[1], viewport[2], viewport[3]};
            case 0x0B92 -> new double[] {stencilFunc[0]};
            case 0x8800 -> new double[] {stencilFunc[1]};
            case 0x0B97 -> new double[] {stencilReference[0]};
            case 0x8CA3 -> new double[] {stencilReference[1]};
            case 0x0B93 -> new double[] {stencilValueMask[0] & 0xFFFFFFFFL};
            case 0x8CA4 -> new double[] {stencilValueMask[1] & 0xFFFFFFFFL};
            case 0x0B98 -> new double[] {stencilWriteMask[0] & 0xFFFFFFFFL};
            case 0x8CA5 -> new double[] {stencilWriteMask[1] & 0xFFFFFFFFL};
            case 0x0B94 -> new double[] {stencilFail[0]};
            case 0x8801 -> new double[] {stencilFail[1]};
            case 0x0B95 -> new double[] {stencilDepthFail[0]};
            case 0x8802 -> new double[] {stencilDepthFail[1]};
            case 0x0B96 -> new double[] {stencilPass[0]};
            case 0x8803 -> new double[] {stencilPass[1]};
            case 0x84E0 -> new double[] {Gl.TEXTURE0 + activeUnit};
            case 0x8069 -> new double[] {nameOf(textures[activeUnit][0])};
            case 0x806A -> new double[] {nameOf(textures[activeUnit][1])};
            case 0x8514 -> new double[] {nameOf(textures[activeUnit][2])};
            case 0x8C1D -> new double[] {nameOf(textures[activeUnit][3])};
            case 0x8919 -> new double[] {nameOf(samplers[activeUnit])};
            case 0x8894 -> new double[] {nameOf(arrayBuffer)};
            case 0x8895 -> new double[] {nameOf(vertexArray.elements)};
            case Gl.COPY_READ_BUFFER -> new double[] {nameOf(copyReadBuffer)};
            case Gl.COPY_WRITE_BUFFER -> new double[] {nameOf(copyWriteBuffer)};
            case 0x88ED -> new double[] {nameOf(pixelPackBuffer)};
            case 0x88EF -> new double[] {nameOf(pixelUnpackBuffer)};
            case Gl.UNIFORM_BUFFER_BINDING -> new double[] {nameOf(uniformBuffer)};
            case Gl.TRANSFORM_FEEDBACK_BUFFER_BINDING -> new double[] {nameOf(feedbackBuffer)};
            case 0x8E25 -> new double[] {feedback == defaultFeedback ? 0 : nameOf(feedback)};
            case Gl.TRANSFORM_FEEDBACK_ACTIVE -> bool(feedback.active);
            case Gl.TRANSFORM_FEEDBACK_PAUSED -> bool(feedback.paused);
            case 0x85B5 -> new double[] {vertexArray == defaultArray ? 0 : nameOf(vertexArray)};
            case 0x8B8D -> new double[] {nameOf(program)};
            case 0x8CA6 -> new double[] {drawFramebuffer == screen ? 0 : nameOf(drawFramebuffer)};
            case 0x8CAA -> new double[] {readFramebuffer == screen ? 0 : nameOf(readFramebuffer)};
            case 0x8CA7 -> new double[] {nameOf(renderbuffer)};
            case 0x0C02 -> new double[] {readFramebuffer.readBuffer};
            case 0x0D05 -> new double[] {pack.alignment};
            case 0x0D02 -> new double[] {pack.rowLength};
            case 0x0D04 -> new double[] {pack.skipPixels};
            case 0x0D03 -> new double[] {pack.skipRows};
            case 0x0CF5 -> new double[] {unpack.alignment};
            case 0x0CF2 -> new double[] {unpack.rowLength};
            case 0x0CF4 -> new double[] {unpack.skipPixels};
            case 0x0CF3 -> new double[] {unpack.skipRows};
            case 0x806E -> new double[] {unpack.imageHeight};
            case 0x806D -> new double[] {unpack.skipImages};
            case 0x8192 -> new double[] {mipmapHint};
            case 0x8B8B -> new double[] {derivativeHint};
            default -> {
                if (name >= 0x8825 && name < 0x8825 + 8) {
                    int index = name - 0x8825;
                    yield new double[] {drawFramebuffer.drawBuffers[index]};
                }
                error(Gl.INVALID_ENUM);
                yield new double[0];
            }
        };
    }

    private static double[] bool(boolean value) {
        return new double[] {value ? 1 : 0};
    }

    private double nameOf(Object object) {
        if (object == null) {
            return 0;
        }
        for (int name = 1; name < objects.size(); name++) {
            if (objects.get(name) == object) {
                return name;
            }
        }
        return 0;
    }

    private double[] compressedFormats() {
        List<Double> formats = new ArrayList<>();
        for (int internal = 0x83F0; internal <= 0x93DD; internal++) {
            Formats.Format format = Formats.of(internal);
            if (format != null && format.compressed() && Gpu.feature(device, format.feature)) {
                formats.add((double) internal);
            }
        }
        double[] out = new double[formats.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = formats.get(index);
        }
        return out;
    }

    @Override
    public long getIndexedParameter(int target, int index) {
        switch (target) {
            case Gl.UNIFORM_BUFFER_BINDING, Gl.UNIFORM_BUFFER_START, Gl.UNIFORM_BUFFER_SIZE -> {
                if (index < 0 || index >= UNIFORM_BINDINGS) {
                    error(Gl.INVALID_VALUE);
                    return 0;
                }
                return target == Gl.UNIFORM_BUFFER_BINDING ? (long) nameOf(uniformBindings[index])
                        : target == Gl.UNIFORM_BUFFER_START ? uniformOffsets[index]
                        : uniformSizes[index];
            }
            case Gl.TRANSFORM_FEEDBACK_BUFFER_BINDING, Gl.TRANSFORM_FEEDBACK_BUFFER_START,
                 Gl.TRANSFORM_FEEDBACK_BUFFER_SIZE -> {
                if (index < 0 || index >= Program.MAX_FEEDBACK_BUFFERS) {
                    error(Gl.INVALID_VALUE);
                    return 0;
                }
                return target == Gl.TRANSFORM_FEEDBACK_BUFFER_BINDING
                        ? (long) nameOf(feedback.buffers[index])
                        : target == Gl.TRANSFORM_FEEDBACK_BUFFER_START ? feedback.offsets[index]
                        : feedback.sizes[index];
            }
            default -> {
                error(Gl.INVALID_ENUM);
                return 0;
            }
        }
    }

    @Override
    public String getString(int name) {
        return switch (name) {
            case Gl.VENDOR -> "Flagon";
            case Gl.RENDERER -> "WebGPU " + (Gpu.info(device, "vendor") + " "
                    + Gpu.info(device, "architecture")).trim();
            case Gl.VERSION -> "OpenGL ES 3.0 Flagon WebGPU";
            case Gl.SHADING_LANGUAGE_VERSION -> "OpenGL ES GLSL ES 3.00 Flagon WebGPU";
            case Gl.EXTENSIONS -> String.join(" ", extensions);
            default -> {
                error(Gl.INVALID_ENUM);
                yield null;
            }
        };
    }

    @Override
    public String[] extensions() {
        return extensions.clone();
    }

    // ---- buffers

    @Override
    public int createBuffer() {
        return add(new Buffer());
    }

    @Override
    public void deleteBuffer(int name) {
        Buffer buffer = object(name, Buffer.class);
        if (buffer == null) {
            return;
        }
        if (arrayBuffer == buffer) {
            arrayBuffer = null;
        }
        if (vertexArray.elements == buffer) {
            vertexArray.elements = null;
        }
        for (GlObjects.Pointer pointer : vertexArray.pointers) {
            if (pointer.buffer == buffer) {
                pointer.buffer = null;
            }
        }
        if (copyReadBuffer == buffer) {
            copyReadBuffer = null;
        }
        if (copyWriteBuffer == buffer) {
            copyWriteBuffer = null;
        }
        if (pixelPackBuffer == buffer) {
            pixelPackBuffer = null;
        }
        if (pixelUnpackBuffer == buffer) {
            pixelUnpackBuffer = null;
        }
        if (uniformBuffer == buffer) {
            uniformBuffer = null;
        }
        if (feedbackBuffer == buffer) {
            feedbackBuffer = null;
        }
        for (int index = 0; index < UNIFORM_BINDINGS; index++) {
            if (uniformBindings[index] == buffer) {
                uniformBindings[index] = null;
            }
        }
        commands.destroyLater(buffer.gpu);
        objects.remove(name);
    }

    @Override
    public boolean isBuffer(int name) {
        Buffer buffer = object(name, Buffer.class);
        return buffer != null && buffer.target != 0;
    }

    @Override
    public void bindBuffer(int target, int name) {
        Buffer buffer = null;
        if (name != 0) {
            buffer = object(name, Buffer.class);
            if (buffer == null) {
                if (objects.has(name)) {
                    error(Gl.INVALID_OPERATION);
                    return;
                }
                buffer = new Buffer();
                objects.put(name, buffer);
            }
            boolean element = target == Gl.ELEMENT_ARRAY_BUFFER;
            if (buffer.target != 0 && (buffer.target == Gl.ELEMENT_ARRAY_BUFFER) != element) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            if (buffer.target == 0) {
                buffer.target = target;
            }
        }
        switch (target) {
            case Gl.ARRAY_BUFFER -> arrayBuffer = buffer;
            case Gl.ELEMENT_ARRAY_BUFFER -> vertexArray.elements = buffer;
            case Gl.COPY_READ_BUFFER -> copyReadBuffer = buffer;
            case Gl.COPY_WRITE_BUFFER -> copyWriteBuffer = buffer;
            case Gl.PIXEL_PACK_BUFFER -> pixelPackBuffer = buffer;
            case Gl.PIXEL_UNPACK_BUFFER -> pixelUnpackBuffer = buffer;
            case Gl.UNIFORM_BUFFER -> uniformBuffer = buffer;
            case Gl.TRANSFORM_FEEDBACK_BUFFER -> feedbackBuffer = buffer;
            default -> error(Gl.INVALID_ENUM);
        }
    }

    Buffer boundBuffer(int target) {
        return switch (target) {
            case Gl.ARRAY_BUFFER -> arrayBuffer;
            case Gl.ELEMENT_ARRAY_BUFFER -> vertexArray.elements;
            case Gl.COPY_READ_BUFFER -> copyReadBuffer;
            case Gl.COPY_WRITE_BUFFER -> copyWriteBuffer;
            case Gl.PIXEL_PACK_BUFFER -> pixelPackBuffer;
            case Gl.PIXEL_UNPACK_BUFFER -> pixelUnpackBuffer;
            case Gl.UNIFORM_BUFFER -> uniformBuffer;
            case Gl.TRANSFORM_FEEDBACK_BUFFER -> feedbackBuffer;
            default -> null;
        };
    }

    private boolean validTarget(int target) {
        return switch (target) {
            case Gl.ARRAY_BUFFER, Gl.ELEMENT_ARRAY_BUFFER, Gl.COPY_READ_BUFFER,
                 Gl.COPY_WRITE_BUFFER, Gl.PIXEL_PACK_BUFFER, Gl.PIXEL_UNPACK_BUFFER,
                 Gl.UNIFORM_BUFFER, Gl.TRANSFORM_FEEDBACK_BUFFER -> true;
            default -> false;
        };
    }

    @Override
    public void bindBufferBase(int target, int index, int buffer) {
        Buffer found = object(buffer, Buffer.class);
        bindBufferRange(target, index, buffer, 0, found == null ? 0 : -1);
    }

    @Override
    public void bindBufferRange(int target, int index, int name, long offset, long size) {
        bindBuffer(target, name);
        Buffer buffer = object(name, Buffer.class);
        if (target == Gl.UNIFORM_BUFFER) {
            if (index < 0 || index >= UNIFORM_BINDINGS) {
                error(Gl.INVALID_VALUE);
                return;
            }
            if (size >= 0 && offset % Commands.ALIGNMENT != 0) {
                error(Gl.INVALID_VALUE);
                return;
            }
            uniformBindings[index] = buffer;
            uniformOffsets[index] = offset;
            uniformSizes[index] = size;
        } else if (target == Gl.TRANSFORM_FEEDBACK_BUFFER) {
            if (index < 0 || index >= Program.MAX_FEEDBACK_BUFFERS || feedback.active) {
                error(index < 0 || index >= Program.MAX_FEEDBACK_BUFFERS ? Gl.INVALID_VALUE
                        : Gl.INVALID_OPERATION);
                return;
            }
            if (size >= 0 && (offset % 4 != 0 || size % 4 != 0)) {
                error(Gl.INVALID_VALUE);
                return;
            }
            feedback.buffers[index] = buffer;
            feedback.offsets[index] = offset;
            feedback.sizes[index] = size;
        } else {
            error(Gl.INVALID_ENUM);
        }
    }

    @Override
    public void bufferData(int target, long size, int usage) {
        Buffer buffer = writableBuffer(target);
        if (buffer == null) {
            return;
        }
        if (size < 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        reallocate(buffer, size, usage);
    }

    @Override
    public void bufferData(int target, ByteBuffer data, int usage) {
        Buffer buffer = writableBuffer(target);
        if (buffer == null) {
            return;
        }
        int length = data.remaining();
        reallocate(buffer, length, usage);
        int aligned = length & ~3;
        if (aligned > 0) {
            Gpu.writeBuffer(commands.queue, buffer.gpu, 0, JsArrays.bytes(data), 0, aligned);
        }
        if (aligned < length) {
            byte[] tail = new byte[4];
            data.duplicate().position(data.position() + aligned).get(tail, 0, length - aligned);
            Gpu.writeBuffer(commands.queue, buffer.gpu, aligned, JsArrays.bytes(tail, 4), 0, 4);
        }
    }

    private Buffer writableBuffer(int target) {
        if (!validTarget(target)) {
            error(Gl.INVALID_ENUM);
            return null;
        }
        Buffer buffer = boundBuffer(target);
        if (buffer == null) {
            error(Gl.INVALID_OPERATION);
        }
        return buffer;
    }

    // a fresh gpu buffer, so pending draws keep the old contents
    private void reallocate(Buffer buffer, long size, int usage) {
        commands.destroyLater(buffer.gpu);
        // a uniform binding includes the padding after the block's last member
        buffer.gpu = Gpu.createBuffer(device, Math.max(16, (size + 15) & ~15L), Gpu.BUFFER_VERTEX
                | Gpu.BUFFER_INDEX | Gpu.BUFFER_UNIFORM | Gpu.BUFFER_STORAGE
                | Gpu.BUFFER_COPY_SRC | Gpu.BUFFER_COPY_DST);
        buffer.size = size;
        buffer.usage = usage;
        buffer.version++;
        buffer.lastUse = 0;
    }

    @Override
    public void bufferSubData(int target, long offset, ByteBuffer data) {
        Buffer buffer = writableBuffer(target);
        if (buffer == null) {
            return;
        }
        if (offset < 0 || offset + data.remaining() > buffer.size) {
            error(Gl.INVALID_VALUE);
            return;
        }
        writeBuffer(buffer, offset, data);
    }

    // in order with recorded draws: direct when nothing pending reads it, else staged
    void writeBuffer(Buffer buffer, long offset, ByteBuffer data) {
        int length = data.remaining();
        if (length == 0) {
            return;
        }
        boolean aligned = offset % 4 == 0 && length % 4 == 0;
        if (aligned && buffer.lastUse != commands.epoch) {
            Gpu.writeBuffer(commands.queue, buffer.gpu, offset, JsArrays.bytes(data), 0,
                    length);
            return;
        }
        int at = commands.stage(data);
        if (aligned) {
            commands.endPass();
            Gpu.copyBuffer(commands.encoder(), commands.arena(), at, buffer.gpu, offset, length);
        } else {
            blitter.patch(buffer.gpu, offset, commands.arena(), at, length);
        }
        buffer.lastUse = commands.epoch;
    }

    @Override
    public void getBufferSubData(int target, long offset, byte[] into) {
        Buffer buffer = writableBuffer(target);
        if (buffer == null) {
            return;
        }
        if (offset < 0 || offset + into.length > buffer.size) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (into.length == 0) {
            return;
        }
        long start = offset & ~3L;
        int length = (int) (((offset + into.length + 3) & ~3L) - start);
        JSObject staging = Gpu.createBuffer(device, length, Gpu.BUFFER_MAP_READ
                | Gpu.BUFFER_COPY_DST);
        commands.endPass();
        Gpu.copyBuffer(commands.encoder(), buffer.gpu, start, staging, 0, length);
        commands.flush();
        byte[] read = JsArrays.bytesOf(Gpu.read(staging, length));
        System.arraycopy(read, (int) (offset - start), into, 0, into.length);
        Gpu.destroy(staging);
    }

    @Override
    public void copyBufferSubData(int readTarget, int writeTarget, long readOffset,
                                  long writeOffset, long size) {
        Buffer source = writableBuffer(readTarget);
        Buffer target = writableBuffer(writeTarget);
        if (source == null || target == null) {
            return;
        }
        if (readOffset < 0 || writeOffset < 0 || size < 0 || readOffset + size > source.size
                || writeOffset + size > target.size || source == target
                && Math.abs(readOffset - writeOffset) < size) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (size == 0) {
            return;
        }
        commands.endPass();
        if (readOffset % 4 == 0 && writeOffset % 4 == 0 && size % 4 == 0) {
            Gpu.copyBuffer(commands.encoder(), source.gpu, readOffset, target.gpu, writeOffset,
                    size);
        } else {
            // a scratch copy of the aligned source range, then a byte patch
            long start = readOffset & ~3L;
            long length = ((readOffset + size + 3) & ~3L) - start;
            JSObject scratch = Gpu.createBuffer(device, length, Gpu.BUFFER_STORAGE
                    | Gpu.BUFFER_COPY_DST);
            Gpu.copyBuffer(commands.encoder(), source.gpu, start, scratch, 0, length);
            blitter.patch(target.gpu, writeOffset, scratch, readOffset - start, (int) size);
            commands.destroyLater(scratch);
        }
        source.lastUse = commands.epoch;
        target.lastUse = commands.epoch;
    }

    @Override
    public long getBufferParameter(int target, int name) {
        Buffer buffer = writableBuffer(target);
        if (buffer == null) {
            return 0;
        }
        return switch (name) {
            case Gl.BUFFER_SIZE -> buffer.size;
            case Gl.BUFFER_USAGE -> buffer.usage;
            case Gl.BUFFER_MAPPED -> 0;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    // ---- vertex arrays

    @Override
    public int createVertexArray() {
        return add(new VertexArray());
    }

    @Override
    public void deleteVertexArray(int name) {
        VertexArray array = object(name, VertexArray.class);
        if (array == null) {
            return;
        }
        if (vertexArray == array) {
            vertexArray = defaultArray;
        }
        objects.remove(name);
    }

    @Override
    public boolean isVertexArray(int name) {
        VertexArray array = object(name, VertexArray.class);
        return array != null && array.bound;
    }

    @Override
    public void bindVertexArray(int name) {
        if (name == 0) {
            vertexArray = defaultArray;
            return;
        }
        VertexArray array = object(name, VertexArray.class);
        if (array == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        array.bound = true;
        vertexArray = array;
    }

    private GlObjects.Pointer pointer(int index) {
        if (index < 0 || index >= 16) {
            error(Gl.INVALID_VALUE);
            return null;
        }
        return vertexArray.pointers[index];
    }

    @Override
    public void enableVertexAttribArray(int index) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer != null) {
            pointer.enabled = true;
        }
    }

    @Override
    public void disableVertexAttribArray(int index) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer != null) {
            pointer.enabled = false;
        }
    }

    @Override
    public void vertexAttribPointer(int index, int size, int type, boolean normalized,
                                    int stride, long offset) {
        attribute(index, size, type, normalized, false, stride, offset);
    }

    @Override
    public void vertexAttribIPointer(int index, int size, int type, int stride, long offset) {
        attribute(index, size, type, false, true, stride, offset);
    }

    private void attribute(int index, int size, int type, boolean normalized, boolean integer,
                           int stride, long offset) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer == null) {
            return;
        }
        boolean packed = type == Gl.INT_2_10_10_10_REV || type == Gl.UNSIGNED_INT_2_10_10_10_REV;
        if (size < 1 || size > 4 || stride < 0 || stride > 255 || offset < 0
                || packed && size != 4) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (arrayBuffer == null && vertexArray != defaultArray && offset != 0) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        pointer.buffer = arrayBuffer;
        pointer.size = size;
        pointer.type = type;
        pointer.normalized = normalized;
        pointer.integer = integer;
        pointer.stride = stride;
        pointer.offset = offset;
    }

    @Override
    public void vertexAttribDivisor(int index, int divisor) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer != null) {
            pointer.divisor = divisor;
        }
    }

    @Override
    public void vertexAttrib4f(int index, float x, float y, float z, float w) {
        constant(index, Program.ATTRIBUTE_FLOAT, Float.floatToRawIntBits(x),
                Float.floatToRawIntBits(y), Float.floatToRawIntBits(z), Float.floatToRawIntBits(w));
    }

    @Override
    public void vertexAttribI4i(int index, int x, int y, int z, int w) {
        constant(index, Program.ATTRIBUTE_SINT, x, y, z, w);
    }

    @Override
    public void vertexAttribI4ui(int index, int x, int y, int z, int w) {
        constant(index, Program.ATTRIBUTE_UINT, x, y, z, w);
    }

    private void constant(int index, int kind, int x, int y, int z, int w) {
        if (index < 0 || index >= 16) {
            error(Gl.INVALID_VALUE);
            return;
        }
        constants[index][0] = x;
        constants[index][1] = y;
        constants[index][2] = z;
        constants[index][3] = w;
        constantKinds[index] = kind;
    }

    @Override
    public double[] getVertexAttrib(int index, int name) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer == null) {
            return new double[0];
        }
        return switch (name) {
            case Gl.VERTEX_ATTRIB_ARRAY_ENABLED -> bool(pointer.enabled);
            case Gl.VERTEX_ATTRIB_ARRAY_SIZE -> new double[] {pointer.size};
            case Gl.VERTEX_ATTRIB_ARRAY_STRIDE -> new double[] {pointer.stride};
            case Gl.VERTEX_ATTRIB_ARRAY_TYPE -> new double[] {pointer.type};
            case Gl.VERTEX_ATTRIB_ARRAY_NORMALIZED -> bool(pointer.normalized);
            case Gl.VERTEX_ATTRIB_ARRAY_INTEGER -> bool(pointer.integer);
            case Gl.VERTEX_ATTRIB_ARRAY_DIVISOR -> new double[] {pointer.divisor};
            case Gl.VERTEX_ATTRIB_ARRAY_BUFFER_BINDING -> new double[] {nameOf(pointer.buffer)};
            case Gl.CURRENT_VERTEX_ATTRIB -> {
                double[] values = new double[4];
                for (int component = 0; component < 4; component++) {
                    int bits = constants[index][component];
                    values[component] = switch (constantKinds[index]) {
                        case Program.ATTRIBUTE_SINT -> bits;
                        case Program.ATTRIBUTE_UINT -> bits & 0xFFFFFFFFL;
                        default -> Float.intBitsToFloat(bits);
                    };
                }
                yield values;
            }
            default -> {
                error(Gl.INVALID_ENUM);
                yield new double[0];
            }
        };
    }

    @Override
    public long getVertexAttribOffset(int index, int name) {
        GlObjects.Pointer pointer = pointer(index);
        if (pointer == null || name != Gl.VERTEX_ATTRIB_ARRAY_POINTER) {
            if (pointer != null) {
                error(Gl.INVALID_ENUM);
            }
            return 0;
        }
        return pointer.offset;
    }

    // ---- drawing

    @Override
    public void drawArrays(int mode, int first, int count) {
        renderer.draw(mode, first, count, 0, 0, 1, -1, -1);
    }

    @Override
    public void drawElements(int mode, int count, int type, long offset) {
        renderer.draw(mode, 0, count, type, offset, 1, -1, -1);
    }

    @Override
    public void drawArraysInstanced(int mode, int first, int count, int instances) {
        renderer.draw(mode, first, count, 0, 0, instances, -1, -1);
    }

    @Override
    public void drawElementsInstanced(int mode, int count, int type, long offset,
                                      int instances) {
        renderer.draw(mode, 0, count, type, offset, instances, -1, -1);
    }

    @Override
    public void drawRangeElements(int mode, int start, int end, int count, int type,
                                  long offset) {
        if (end < start) {
            error(Gl.INVALID_VALUE);
            return;
        }
        renderer.draw(mode, 0, count, type, offset, 1, start, end);
    }

    // ---- textures

    @Override
    public int createTexture() {
        return add(new Texture());
    }

    @Override
    public void deleteTexture(int name) {
        Texture texture = object(name, Texture.class);
        if (texture == null) {
            return;
        }
        for (Texture[] unit : textures) {
            for (int index = 0; index < unit.length; index++) {
                if (unit[index] == texture) {
                    unit[index] = null;
                }
            }
        }
        detach(texture, null);
        commands.destroyLater(texture.gpu);
        objects.remove(name);
    }

    // removes a texture or renderbuffer from the bound framebuffers
    private void detach(Texture texture, Renderbuffer renderbuffer) {
        for (Framebuffer framebuffer : new Framebuffer[] {drawFramebuffer, readFramebuffer}) {
            if (framebuffer == screen) {
                continue;
            }
            for (int index = 0; index < framebuffer.colors.length; index++) {
                if (holds(framebuffer.colors[index], texture, renderbuffer)) {
                    framebuffer.colors[index] = null;
                    framebuffer.version++;
                }
            }
            if (holds(framebuffer.depth, texture, renderbuffer)) {
                framebuffer.depth = null;
                framebuffer.version++;
            }
            if (holds(framebuffer.stencil, texture, renderbuffer)) {
                framebuffer.stencil = null;
                framebuffer.version++;
            }
        }
    }

    private static boolean holds(Attachment attachment, Texture texture,
                                 Renderbuffer renderbuffer) {
        return attachment != null && (texture != null && attachment.texture == texture
                || renderbuffer != null && attachment.renderbuffer == renderbuffer);
    }

    @Override
    public boolean isTexture(int name) {
        Texture texture = object(name, Texture.class);
        return texture != null && texture.target != 0;
    }

    static int targetIndex(int target) {
        return switch (target) {
            case Gl.TEXTURE_2D -> 0;
            case Gl.TEXTURE_3D -> 1;
            case Gl.TEXTURE_CUBE_MAP -> 2;
            case Gl.TEXTURE_2D_ARRAY -> 3;
            default -> -1;
        };
    }

    @Override
    public void bindTexture(int target, int name) {
        int index = targetIndex(target);
        if (index < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Texture texture = null;
        if (name != 0) {
            texture = object(name, Texture.class);
            if (texture == null) {
                if (objects.has(name)) {
                    error(Gl.INVALID_OPERATION);
                    return;
                }
                texture = new Texture();
                objects.put(name, texture);
            }
            if (texture.target != 0 && texture.target != target) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            texture.target = target;
        }
        textures[activeUnit][index] = texture;
    }

    // the bound texture for a target or cube face, and the face index
    private Texture texture(int target) {
        int binding = target >= Gl.TEXTURE_CUBE_MAP_POSITIVE_X
                && target < Gl.TEXTURE_CUBE_MAP_POSITIVE_X + 6 ? Gl.TEXTURE_CUBE_MAP : target;
        int index = targetIndex(binding);
        if (index < 0) {
            error(Gl.INVALID_ENUM);
            return null;
        }
        Texture texture = textures[activeUnit][index];
        if (texture == null) {
            error(Gl.INVALID_OPERATION);
        }
        return texture;
    }

    private static int faceOf(int target) {
        return target >= Gl.TEXTURE_CUBE_MAP_POSITIVE_X
                && target < Gl.TEXTURE_CUBE_MAP_POSITIVE_X + 6
                ? target - Gl.TEXTURE_CUBE_MAP_POSITIVE_X : 0;
    }

    private boolean imageTarget(int target, boolean volume) {
        boolean valid = volume ? target == Gl.TEXTURE_3D || target == Gl.TEXTURE_2D_ARRAY
                : target == Gl.TEXTURE_2D || target >= Gl.TEXTURE_CUBE_MAP_POSITIVE_X
                && target < Gl.TEXTURE_CUBE_MAP_POSITIVE_X + 6;
        if (!valid) {
            error(Gl.INVALID_ENUM);
        }
        return valid;
    }

    @Override
    public void texImage2D(int target, int level, int internalFormat, int width, int height,
                           int border, int format, int type, ByteBuffer data) {
        texImage(target, level, internalFormat, width, height, 1, border, format, type, data,
                false);
    }

    @Override
    public void texImage2D(int target, int level, int internalFormat, int width, int height,
                           int border, int format, int type, long offset) {
        ByteBuffer data = unpacked(offset, width, height, 1, format, type);
        if (data != null || pixelUnpackBuffer == null) {
            texImage(target, level, internalFormat, width, height, 1, border, format, type, data,
                    false);
        }
    }

    // client data from the bound unpack buffer, or null without one
    private ByteBuffer unpacked(long offset, int width, int height, int depth, int format,
                            int type) {
        if (pixelUnpackBuffer == null) {
            return null;
        }
        int size = Formats.imageBytes(unpack, width, height, depth, format, type);
        if (offset < 0 || offset + size > pixelUnpackBuffer.size) {
            error(Gl.INVALID_OPERATION);
            return null;
        }
        return ByteBuffer.wrap(readBuffer(pixelUnpackBuffer, offset, size));
    }

    private byte[] readBuffer(Buffer buffer, long offset, int size) {
        byte[] out = new byte[size];
        if (size == 0) {
            return out;
        }
        long start = offset & ~3L;
        int length = (int) (((offset + size + 3) & ~3L) - start);
        JSObject staging = Gpu.createBuffer(device, length, Gpu.BUFFER_MAP_READ
                | Gpu.BUFFER_COPY_DST);
        commands.endPass();
        Gpu.copyBuffer(commands.encoder(), buffer.gpu, start, staging, 0, length);
        commands.flush();
        byte[] read = JsArrays.bytesOf(Gpu.read(staging, length));
        System.arraycopy(read, (int) (offset - start), out, 0, size);
        Gpu.destroy(staging);
        return out;
    }

    @Override
    public void texImage3D(int target, int level, int internalFormat, int width, int height,
                           int depth, int border, int format, int type, ByteBuffer data) {
        texImage(target, level, internalFormat, width, height, depth, border, format, type, data,
                true);
    }

    @Override
    public void texImage3D(int target, int level, int internalFormat, int width, int height,
                           int depth, int border, int format, int type, long offset) {
        ByteBuffer data = unpacked(offset, width, height, depth, format, type);
        if (data != null || pixelUnpackBuffer == null) {
            texImage(target, level, internalFormat, width, height, depth, border, format, type,
                    data, true);
        }
    }

    private void texImage(int target, int level, int internalFormat, int width, int height,
                          int depth, int border, int format, int type, ByteBuffer data,
                          boolean volume) {
        if (!imageTarget(target, volume)) {
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        if (texture.immutable) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (level < 0 || width < 0 || height < 0 || depth < 0 || border != 0
                || width > maxTextureSize || height > maxTextureSize) {
            error(Gl.INVALID_VALUE);
            return;
        }
        Formats.Format sized = Formats.sized(internalFormat, format, type);
        if (sized == null || sized.compressed()) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (target == Gl.TEXTURE_3D && sized.depth()) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (data != null && data.remaining() < Formats.imageBytes(unpack, width, height,
                depth, format, type)) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        int face = faceOf(target);
        texture.define(level, face, new Level(width, height, depth, sized));
        if (!allocate(texture)) {
            return;
        }
        if (data != null && width > 0 && height > 0 && depth > 0) {
            upload(texture, level, face, 0, 0, 0, width, height, depth, format, type, data);
        }
    }

    @Override
    public void texSubImage2D(int target, int level, int x, int y, int width, int height,
                              int format, int type, ByteBuffer data) {
        texSubImage(target, level, x, y, 0, width, height, 1, format, type, data, false);
    }

    @Override
    public void texSubImage2D(int target, int level, int x, int y, int width, int height,
                              int format, int type, long offset) {
        ByteBuffer data = unpacked(offset, width, height, 1, format, type);
        if (data != null) {
            texSubImage(target, level, x, y, 0, width, height, 1, format, type, data, false);
        } else if (pixelUnpackBuffer == null) {
            error(Gl.INVALID_VALUE);
        }
    }

    @Override
    public void texSubImage3D(int target, int level, int x, int y, int z, int width, int height,
                              int depth, int format, int type, ByteBuffer data) {
        texSubImage(target, level, x, y, z, width, height, depth, format, type, data, true);
    }

    @Override
    public void texSubImage3D(int target, int level, int x, int y, int z, int width, int height,
                              int depth, int format, int type, long offset) {
        ByteBuffer data = unpacked(offset, width, height, depth, format, type);
        if (data != null) {
            texSubImage(target, level, x, y, z, width, height, depth, format, type, data, true);
        } else if (pixelUnpackBuffer == null) {
            error(Gl.INVALID_VALUE);
        }
    }

    private void texSubImage(int target, int level, int x, int y, int z, int width, int height,
                             int depth, int format, int type, ByteBuffer data, boolean volume) {
        if (!imageTarget(target, volume)) {
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        int face = faceOf(target);
        Level spec = texture.level(level, face);
        if (spec == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (x < 0 || y < 0 || z < 0 || width < 0 || height < 0 || depth < 0
                || x + width > spec.width || y + height > spec.height
                || z + depth > spec.depth) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (spec.format.compressed()) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (data == null || data.remaining() < Formats.imageBytes(unpack, width, height, depth,
                format, type)) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (width > 0 && height > 0 && depth > 0) {
            upload(texture, level, face, x, y, z, width, height, depth, format, type, data);
        }
    }

    // makes the gpu texture match the defined levels, keeping what still fits
    boolean allocate(Texture texture) {
        int first = -1;
        for (int level = 0; level < texture.levels.size() && first < 0; level++) {
            if (texture.level(level, 0) != null) {
                first = level;
            }
        }
        if (first < 0) {
            return false;
        }
        Level spec = texture.level(first, 0);
        Formats.Format format = spec.format;
        if (format.feature != null && !Gpu.feature(device, format.feature)) {
            error(Gl.INVALID_ENUM);
            return false;
        }
        boolean volume = texture.target == Gl.TEXTURE_3D;
        boolean array = texture.target == Gl.TEXTURE_2D_ARRAY;
        int width = Math.max(1, spec.width << first);
        int height = Math.max(1, spec.height << first);
        int depth = volume ? Math.max(1, spec.depth << first) : array ? Math.max(1, spec.depth)
                : texture.faces();
        if (format.compressed()) {
            width = (width + format.blockWidth - 1) / format.blockWidth * format.blockWidth;
            height = (height + format.blockHeight - 1) / format.blockHeight * format.blockHeight;
        }
        int largest = Math.max(width, Math.max(height, volume ? depth : 1));
        int full = 32 - Integer.numberOfLeadingZeros(largest);
        int levels;
        if (texture.immutable) {
            levels = texture.immutableLevels;
        } else if (texture.mipmapped() || texture.levels.size() > 1) {
            levels = full;
        } else {
            levels = 1;
        }
        levels = Math.max(levels, Math.min(texture.levels.size(), full));
        if (texture.gpu != null && texture.format == format && texture.width == width
                && texture.height == height && texture.depth == depth
                && texture.allocatedLevels >= levels) {
            return true;
        }
        int usage = Gpu.TEXTURE_BINDING | Gpu.TEXTURE_COPY_DST | Gpu.TEXTURE_COPY_SRC;
        if (renderable(format)) {
            usage |= Gpu.TEXTURE_ATTACHMENT;
        }
        JSObject created = Gpu.createTexture(device, format.gpu, volume ? "3d" : "2d", width,
                height, depth, levels, 1, usage);
        if (texture.gpu != null && texture.format == format) {
            commands.endPass();
            for (int level = 0; level < Math.min(levels, texture.allocatedLevels); level++) {
                int oldWidth = Math.max(1, texture.width >> level);
                int oldHeight = Math.max(1, texture.height >> level);
                if (oldWidth != Math.max(1, width >> level)
                        || oldHeight != Math.max(1, height >> level)) {
                    continue;
                }
                int layers = volume ? Math.max(1, texture.depth >> level) : texture.depth;
                if (layers != (volume ? Math.max(1, depth >> level) : depth)) {
                    continue;
                }
                Gpu.copyTexture(commands.encoder(), texture.gpu, level, 0, 0, 0, created, level,
                        0, 0, 0, oldWidth, oldHeight, layers);
            }
        }
        commands.destroyLater(texture.gpu);
        texture.gpu = created;
        texture.format = format;
        texture.width = width;
        texture.height = height;
        texture.depth = depth;
        texture.allocatedLevels = levels;
        texture.version++;
        texture.forgetViews();
        texture.lastUse = commands.epoch;
        return true;
    }

    boolean renderable(Formats.Format format) {
        if (format.compressed() || format.signed && !format.integer()) {
            return false;
        }
        if (format.gpu.equals("rgb9e5ufloat")) {
            return false;
        }
        return !format.gpu.equals("rg11b10ufloat") || rg11b10Renderable;
    }

    private void upload(Texture texture, int level, int layer, int x, int y, int z, int width,
                        int height, int depth, int format, int type, ByteBuffer data) {
        Formats.Format target = texture.level(level, texture.target == Gl.TEXTURE_CUBE_MAP
                ? layer : 0).format;
        ByteBuffer texels = Formats.upload(target, format, type, data, unpack, width, height,
                depth);
        int slice = texture.target == Gl.TEXTURE_CUBE_MAP ? layer : z;
        writeTexels(texture, level, x, y, slice, width, height, depth, target, texels);
    }

    // texels into a texture, in order with recorded draws
    void writeTexels(Texture texture, int level, int x, int y, int z, int width, int height,
                     int depth, Formats.Format format, ByteBuffer texels) {
        boolean depthAspect = format.depth() && !format.gpu.equals("depth16unorm");
        if (depthAspect || format.stencil() && format.depth()) {
            renderer.writeDepthStencil(texture, level, x, y, z, width, height, format, texels);
            return;
        }
        int bytesPerRow;
        int rows;
        int copyWidth = width;
        int copyHeight = height;
        if (format.compressed()) {
            int blocksWide = (width + format.blockWidth - 1) / format.blockWidth;
            rows = (height + format.blockHeight - 1) / format.blockHeight;
            bytesPerRow = blocksWide * format.blockBytes;
            copyWidth = blocksWide * format.blockWidth;
            copyHeight = rows * format.blockHeight;
        } else {
            bytesPerRow = width * format.bytes;
            rows = height;
        }
        String aspect = format.kind == Formats.STENCIL ? "stencil-only" : "all";
        if (texture.lastUse != commands.epoch) {
            Gpu.writeTexture(commands.queue, texture.gpu, level, x, y, z, aspect,
                    JsArrays.bytes(texels), 0, bytesPerRow, rows, copyWidth, copyHeight, depth);
            return;
        }
        int padded = (bytesPerRow + 255) & ~255;
        int at = commands.stageRows(texels, bytesPerRow, padded, rows * depth);
        commands.endPass();
        Gpu.copyBufferToTexture(commands.encoder(), commands.arena(), at, padded, rows,
                texture.gpu, level, x, y, z, aspect, copyWidth, copyHeight, depth);
    }

    @Override
    public void compressedTexImage2D(int target, int level, int internalFormat, int width,
                                     int height, int border, ByteBuffer data) {
        compressedImage(target, level, internalFormat, width, height, 1, border, data, false);
    }

    @Override
    public void compressedTexImage2D(int target, int level, int internalFormat, int width,
                                     int height, int border, int size, long offset) {
        ByteBuffer data = compressedUnpacked(offset, size);
        if (data != null) {
            compressedImage(target, level, internalFormat, width, height, 1, border, data, false);
        }
    }

    private ByteBuffer compressedUnpacked(long offset, int size) {
        if (pixelUnpackBuffer == null || offset < 0 || offset + size > pixelUnpackBuffer.size) {
            error(Gl.INVALID_OPERATION);
            return null;
        }
        return ByteBuffer.wrap(readBuffer(pixelUnpackBuffer, offset, size));
    }

    @Override
    public void compressedTexSubImage2D(int target, int level, int x, int y, int width,
                                        int height, int format, ByteBuffer data) {
        compressedSubImage(target, level, x, y, 0, width, height, 1, format, data, false);
    }

    @Override
    public void compressedTexSubImage2D(int target, int level, int x, int y, int width,
                                        int height, int format, int size, long offset) {
        ByteBuffer data = compressedUnpacked(offset, size);
        if (data != null) {
            compressedSubImage(target, level, x, y, 0, width, height, 1, format, data, false);
        }
    }

    @Override
    public void compressedTexImage3D(int target, int level, int internalFormat, int width,
                                     int height, int depth, int border, ByteBuffer data) {
        compressedImage(target, level, internalFormat, width, height, depth, border, data, true);
    }

    @Override
    public void compressedTexImage3D(int target, int level, int internalFormat, int width,
                                     int height, int depth, int border, int size, long offset) {
        ByteBuffer data = compressedUnpacked(offset, size);
        if (data != null) {
            compressedImage(target, level, internalFormat, width, height, depth, border, data,
                    true);
        }
    }

    @Override
    public void compressedTexSubImage3D(int target, int level, int x, int y, int z, int width,
                                        int height, int depth, int format, ByteBuffer data) {
        compressedSubImage(target, level, x, y, z, width, height, depth, format, data, true);
    }

    @Override
    public void compressedTexSubImage3D(int target, int level, int x, int y, int z, int width,
                                        int height, int depth, int format, int size,
                                        long offset) {
        ByteBuffer data = compressedUnpacked(offset, size);
        if (data != null) {
            compressedSubImage(target, level, x, y, z, width, height, depth, format, data, true);
        }
    }

    private static int compressedSize(Formats.Format format, int width, int height, int depth) {
        return (width + format.blockWidth - 1) / format.blockWidth
                * ((height + format.blockHeight - 1) / format.blockHeight) * format.blockBytes
                * depth;
    }

    private void compressedImage(int target, int level, int internalFormat, int width,
                                 int height, int depth, int border, ByteBuffer data,
                                 boolean volume) {
        if (!imageTarget(target, volume)) {
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        Formats.Format format = Formats.of(internalFormat);
        if (format == null || !format.compressed() || !Gpu.feature(device, format.feature)
                || target == Gl.TEXTURE_3D) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (texture.immutable) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (level < 0 || width < 0 || height < 0 || border != 0
                || data.remaining() != compressedSize(format, width, height, depth)) {
            error(Gl.INVALID_VALUE);
            return;
        }
        int face = faceOf(target);
        texture.define(level, face, new Level(width, height, depth, format));
        if (allocate(texture) && width > 0 && height > 0) {
            writeTexels(texture, level, 0, 0, texture.target == Gl.TEXTURE_CUBE_MAP ? face : 0,
                    width, height, depth, format, data);
        }
    }

    private void compressedSubImage(int target, int level, int x, int y, int z, int width,
                                    int height, int depth, int internalFormat, ByteBuffer data,
                                    boolean volume) {
        if (!imageTarget(target, volume)) {
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        int face = faceOf(target);
        Level spec = texture.level(level, face);
        if (spec == null || spec.format.internal != internalFormat) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        Formats.Format format = spec.format;
        if (x % format.blockWidth != 0 || y % format.blockHeight != 0
                || x + width > spec.width || y + height > spec.height || z + depth > spec.depth
                || data.remaining() != compressedSize(format, width, height, depth)) {
            error(Gl.INVALID_VALUE);
            return;
        }
        writeTexels(texture, level, x, y, texture.target == Gl.TEXTURE_CUBE_MAP ? face : z,
                width, height, depth, format, data);
    }

    @Override
    public void copyTexImage2D(int target, int level, int internalFormat, int x, int y,
                               int width, int height, int border) {
        if (!imageTarget(target, false)) {
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        Attachment source = readAttachment();
        if (source == null) {
            return;
        }
        Formats.Format sized = Formats.sized(internalFormat, internalFormat,
                source.format().kind == Formats.FLOAT ? Gl.FLOAT : Gl.UNSIGNED_BYTE);
        if (sized == null || sized.depth() || sized.compressed()) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (texture.immutable || border != 0 || width < 0 || height < 0 || level < 0) {
            error(texture.immutable ? Gl.INVALID_OPERATION : Gl.INVALID_VALUE);
            return;
        }
        int face = faceOf(target);
        texture.define(level, face, new Level(width, height, 1, sized));
        if (allocate(texture)) {
            renderer.copyFromFramebuffer(source, texture, level, face, 0, 0, x, y, width,
                    height);
        }
    }

    @Override
    public void copyTexSubImage2D(int target, int level, int xOffset, int yOffset, int x, int y,
                                  int width, int height) {
        if (!imageTarget(target, false)) {
            return;
        }
        copySub(target, level, xOffset, yOffset, faceOf(target), x, y, width, height);
    }

    @Override
    public void copyTexSubImage3D(int target, int level, int xOffset, int yOffset, int zOffset,
                                  int x, int y, int width, int height) {
        if (!imageTarget(target, true)) {
            return;
        }
        copySub(target, level, xOffset, yOffset, zOffset, x, y, width, height);
    }

    private void copySub(int target, int level, int xOffset, int yOffset, int layer, int x,
                         int y, int width, int height) {
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        Level spec = texture.level(level, texture.target == Gl.TEXTURE_CUBE_MAP ? layer : 0);
        if (spec == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (xOffset < 0 || yOffset < 0 || xOffset + width > spec.width
                || yOffset + height > spec.height || layer < 0
                || texture.target != Gl.TEXTURE_CUBE_MAP && layer >= spec.depth) {
            error(Gl.INVALID_VALUE);
            return;
        }
        Attachment source = readAttachment();
        if (source != null && allocate(texture)) {
            renderer.copyFromFramebuffer(source, texture, level, layer, xOffset, yOffset, x, y,
                    width, height);
        }
    }

    // the read framebuffer's color source, after the checks a copy needs
    Attachment readAttachment() {
        if (checkFramebufferStatus(Gl.READ_FRAMEBUFFER) != Gl.FRAMEBUFFER_COMPLETE) {
            error(Gl.INVALID_FRAMEBUFFER_OPERATION);
            return null;
        }
        Framebuffer framebuffer = readFramebuffer;
        Attachment source;
        if (framebuffer == screen) {
            source = framebuffer.readBuffer == Gl.NONE ? null : screen.colors[0];
        } else {
            int index = framebuffer.readBuffer - Gl.COLOR_ATTACHMENT0;
            source = index >= 0 && index < 8 ? framebuffer.colors[index] : null;
        }
        if (source == null || source.samples() > 1) {
            error(Gl.INVALID_OPERATION);
            return null;
        }
        return source;
    }

    @Override
    public void texStorage2D(int target, int levels, int internalFormat, int width,
                             int height) {
        texStorage(target, levels, internalFormat, width, height, 1);
    }

    @Override
    public void texStorage3D(int target, int levels, int internalFormat, int width, int height,
                             int depth) {
        texStorage(target, levels, internalFormat, width, height, depth);
    }

    private void texStorage(int target, int levels, int internalFormat, int width, int height,
                            int depth) {
        if (targetIndex(target) < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Texture texture = texture(target);
        if (texture == null) {
            return;
        }
        Formats.Format format = Formats.of(internalFormat);
        if (format == null || internalFormat == Gl.LUMINANCE || internalFormat == Gl.ALPHA
                || internalFormat == Gl.LUMINANCE_ALPHA) {
            error(Gl.INVALID_ENUM);
            return;
        }
        int largest = Math.max(width, Math.max(height, target == Gl.TEXTURE_3D ? depth : 1));
        if (levels < 1 || width < 1 || height < 1 || depth < 1
                || levels > 32 - Integer.numberOfLeadingZeros(largest)) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (texture.immutable) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        texture.immutable = true;
        texture.immutableLevels = levels;
        texture.levels.clear();
        for (int level = 0; level < levels; level++) {
            int levelDepth = target == Gl.TEXTURE_3D ? Math.max(1, depth >> level) : depth;
            for (int face = 0; face < texture.faces(); face++) {
                texture.define(level, face, new Level(Math.max(1, width >> level),
                        Math.max(1, height >> level), levelDepth, format));
            }
        }
        allocate(texture);
    }

    @Override
    public void generateMipmap(int target) {
        int index = targetIndex(target);
        if (index < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Texture texture = textures[activeUnit][index];
        if (texture == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        Level base = texture.level(texture.baseLevel, 0);
        if (base == null || base.format.integer() || base.format.depth()
                || base.format.compressed() || !renderable(base.format)
                || base.format.kind == Formats.FLOAT && base.format.bytes / base.format
                .components() == 4 && !floatFilterable) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        for (int face = 1; face < texture.faces(); face++) {
            Level other = texture.level(texture.baseLevel, face);
            if (other == null || other.width != base.width || other.height != base.height) {
                error(Gl.INVALID_OPERATION);
                return;
            }
        }
        int size = Math.max(base.width, Math.max(base.height,
                target == Gl.TEXTURE_3D ? base.depth : 1));
        int last = Math.min(texture.maxLevel,
                texture.baseLevel + 31 - Integer.numberOfLeadingZeros(size));
        if (texture.immutable) {
            last = Math.min(last, texture.immutableLevels - 1);
        }
        for (int level = texture.baseLevel + 1; level <= last; level++) {
            int shift = level - texture.baseLevel;
            int depth = target == Gl.TEXTURE_3D ? Math.max(1, base.depth >> shift) : base.depth;
            for (int face = 0; face < texture.faces(); face++) {
                texture.define(level, face, new Level(Math.max(1, base.width >> shift),
                        Math.max(1, base.height >> shift), depth, base.format));
            }
        }
        if (allocate(texture)) {
            renderer.mipmaps(texture, texture.baseLevel, last);
        }
    }

    @Override
    public void texParameteri(int target, int name, int value) {
        texParameter(target, name, value);
    }

    @Override
    public void texParameterf(int target, int name, float value) {
        texParameter(target, name, value);
    }

    private void texParameter(int target, int name, float value) {
        int index = targetIndex(target);
        if (index < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Texture texture = textures[activeUnit][index];
        if (texture == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        switch (name) {
            case Gl.TEXTURE_BASE_LEVEL -> {
                if (value < 0) {
                    error(Gl.INVALID_VALUE);
                    return;
                }
                texture.baseLevel = (int) value;
                texture.forgetViews();
            }
            case Gl.TEXTURE_MAX_LEVEL -> {
                if (value < 0) {
                    error(Gl.INVALID_VALUE);
                    return;
                }
                texture.maxLevel = (int) value;
                texture.forgetViews();
            }
            case Gl.TEXTURE_SWIZZLE_R, Gl.TEXTURE_SWIZZLE_G, Gl.TEXTURE_SWIZZLE_B,
                 Gl.TEXTURE_SWIZZLE_A -> texture.swizzle[name - Gl.TEXTURE_SWIZZLE_R] = (int) value;
            case Gl.TEXTURE_IMMUTABLE_FORMAT, Gl.TEXTURE_IMMUTABLE_LEVELS ->
                    error(Gl.INVALID_ENUM);
            default -> samplerParameter(texture, name, value);
        }
    }

    private void samplerParameter(SamplerState state, int name, float value) {
        int mode = (int) value;
        switch (name) {
            case Gl.TEXTURE_MIN_FILTER -> {
                if (mode != Gl.NEAREST && mode != Gl.LINEAR && (mode < Gl.NEAREST_MIPMAP_NEAREST
                        || mode > Gl.LINEAR_MIPMAP_LINEAR)) {
                    error(Gl.INVALID_ENUM);
                    return;
                }
                state.minFilter = mode;
            }
            case Gl.TEXTURE_MAG_FILTER -> {
                if (mode != Gl.NEAREST && mode != Gl.LINEAR) {
                    error(Gl.INVALID_ENUM);
                    return;
                }
                state.magFilter = mode;
            }
            case Gl.TEXTURE_WRAP_S, Gl.TEXTURE_WRAP_T, Gl.TEXTURE_WRAP_R -> {
                if (mode != Gl.REPEAT && mode != Gl.CLAMP_TO_EDGE && mode != Gl.MIRRORED_REPEAT) {
                    error(Gl.INVALID_ENUM);
                    return;
                }
                if (name == Gl.TEXTURE_WRAP_S) {
                    state.wrapS = mode;
                } else if (name == Gl.TEXTURE_WRAP_T) {
                    state.wrapT = mode;
                } else {
                    state.wrapR = mode;
                }
            }
            case Gl.TEXTURE_MIN_LOD -> state.minLod = value;
            case Gl.TEXTURE_MAX_LOD -> state.maxLod = value;
            case Gl.TEXTURE_COMPARE_MODE -> state.compareMode = mode;
            case Gl.TEXTURE_COMPARE_FUNC -> {
                if (mode < Gl.NEVER || mode > Gl.ALWAYS) {
                    error(Gl.INVALID_ENUM);
                    return;
                }
                state.compareFunc = mode;
            }
            case Gl.TEXTURE_MAX_ANISOTROPY -> {
                if (value < 1) {
                    error(Gl.INVALID_VALUE);
                    return;
                }
                state.anisotropy = Math.min(16, value);
            }
            default -> error(Gl.INVALID_ENUM);
        }
    }

    @Override
    public double getTexParameter(int target, int name) {
        int index = targetIndex(target);
        Texture texture = index < 0 ? null : textures[activeUnit][index];
        if (texture == null) {
            error(index < 0 ? Gl.INVALID_ENUM : Gl.INVALID_OPERATION);
            return 0;
        }
        return switch (name) {
            case Gl.TEXTURE_BASE_LEVEL -> texture.baseLevel;
            case Gl.TEXTURE_MAX_LEVEL -> texture.maxLevel;
            case Gl.TEXTURE_IMMUTABLE_FORMAT -> texture.immutable ? 1 : 0;
            case Gl.TEXTURE_IMMUTABLE_LEVELS -> texture.immutable ? texture.immutableLevels : 0;
            case Gl.TEXTURE_SWIZZLE_R, Gl.TEXTURE_SWIZZLE_G, Gl.TEXTURE_SWIZZLE_B,
                 Gl.TEXTURE_SWIZZLE_A -> texture.swizzle[name - Gl.TEXTURE_SWIZZLE_R];
            default -> samplerValue(texture, name);
        };
    }

    private double samplerValue(SamplerState state, int name) {
        return switch (name) {
            case Gl.TEXTURE_MIN_FILTER -> state.minFilter;
            case Gl.TEXTURE_MAG_FILTER -> state.magFilter;
            case Gl.TEXTURE_WRAP_S -> state.wrapS;
            case Gl.TEXTURE_WRAP_T -> state.wrapT;
            case Gl.TEXTURE_WRAP_R -> state.wrapR;
            case Gl.TEXTURE_MIN_LOD -> state.minLod;
            case Gl.TEXTURE_MAX_LOD -> state.maxLod;
            case Gl.TEXTURE_COMPARE_MODE -> state.compareMode;
            case Gl.TEXTURE_COMPARE_FUNC -> state.compareFunc;
            case Gl.TEXTURE_MAX_ANISOTROPY -> state.anisotropy;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    // ---- framebuffers

    @Override
    public int createFramebuffer() {
        return add(new Framebuffer());
    }

    @Override
    public void deleteFramebuffer(int name) {
        Framebuffer framebuffer = object(name, Framebuffer.class);
        if (framebuffer == null) {
            return;
        }
        if (drawFramebuffer == framebuffer) {
            drawFramebuffer = screen;
        }
        if (readFramebuffer == framebuffer) {
            readFramebuffer = screen;
        }
        objects.remove(name);
    }

    @Override
    public boolean isFramebuffer(int name) {
        Framebuffer framebuffer = object(name, Framebuffer.class);
        return framebuffer != null && framebuffer.bound;
    }

    @Override
    public void bindFramebuffer(int target, int name) {
        Framebuffer framebuffer = screen;
        if (name != 0) {
            framebuffer = object(name, Framebuffer.class);
            if (framebuffer == null) {
                if (objects.has(name)) {
                    error(Gl.INVALID_OPERATION);
                    return;
                }
                framebuffer = new Framebuffer();
                objects.put(name, framebuffer);
            }
            framebuffer.bound = true;
        }
        switch (target) {
            case Gl.FRAMEBUFFER -> {
                drawFramebuffer = framebuffer;
                readFramebuffer = framebuffer;
            }
            case Gl.DRAW_FRAMEBUFFER -> drawFramebuffer = framebuffer;
            case Gl.READ_FRAMEBUFFER -> readFramebuffer = framebuffer;
            default -> error(Gl.INVALID_ENUM);
        }
    }

    private Framebuffer framebuffer(int target) {
        return switch (target) {
            case Gl.FRAMEBUFFER, Gl.DRAW_FRAMEBUFFER -> drawFramebuffer;
            case Gl.READ_FRAMEBUFFER -> readFramebuffer;
            default -> {
                error(Gl.INVALID_ENUM);
                yield null;
            }
        };
    }

    @Override
    public int checkFramebufferStatus(int target) {
        Framebuffer framebuffer = framebuffer(target);
        if (framebuffer == null) {
            return 0;
        }
        return status(framebuffer);
    }

    private final List<Attachment> checked = new ArrayList<>();

    int status(Framebuffer framebuffer) {
        if (framebuffer == screen) {
            return Gl.FRAMEBUFFER_COMPLETE;
        }
        int width = -1;
        int height = -1;
        int samples = -1;
        boolean any = false;
        List<Attachment> all = checked;
        all.clear();
        for (Attachment color : framebuffer.colors) {
            if (color != null) {
                Formats.Format format = color.format();
                if (format == null || format.depth() || format.stencil() || !renderable(format)
                        || format.kind == Formats.FLOAT && !colorBufferFloat(format)) {
                    return Gl.FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
                }
                all.add(color);
            }
        }
        if (framebuffer.depth != null) {
            Formats.Format format = framebuffer.depth.format();
            if (format == null || !format.depth()) {
                return Gl.FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
            }
            all.add(framebuffer.depth);
        }
        if (framebuffer.stencil != null) {
            Formats.Format format = framebuffer.stencil.format();
            if (format == null || !format.stencil()) {
                return Gl.FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
            }
            if (framebuffer.depth != null && !sameImage(framebuffer.depth, framebuffer.stencil)) {
                return Gl.FRAMEBUFFER_UNSUPPORTED;
            }
            all.add(framebuffer.stencil);
        }
        for (Attachment attachment : all) {
            any = true;
            if (attachment.width() == 0 || attachment.height() == 0) {
                return Gl.FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
            }
            if (width < 0) {
                width = attachment.width();
                height = attachment.height();
                samples = attachment.samples();
            } else if (attachment.samples() != samples) {
                return Gl.FRAMEBUFFER_INCOMPLETE_MULTISAMPLE;
            } else if (attachment.width() != width || attachment.height() != height) {
                return Gl.FRAMEBUFFER_UNSUPPORTED;
            }
        }
        return any ? Gl.FRAMEBUFFER_COMPLETE : Gl.FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT;
    }

    // float formats are renderable through EXT_color_buffer_float
    private static boolean colorBufferFloat(Formats.Format format) {
        return !format.gpu.equals("rgb9e5ufloat");
    }

    private static boolean sameImage(Attachment a, Attachment b) {
        return a.texture == b.texture && a.renderbuffer == b.renderbuffer && a.level == b.level
                && a.layer == b.layer;
    }

    private boolean attach(int target, int attachment, Attachment value) {
        Framebuffer framebuffer = framebuffer(target);
        if (framebuffer == null) {
            return false;
        }
        if (framebuffer == screen) {
            error(Gl.INVALID_OPERATION);
            return false;
        }
        if (attachment >= Gl.COLOR_ATTACHMENT0 && attachment < Gl.COLOR_ATTACHMENT0 + 8) {
            int index = attachment - Gl.COLOR_ATTACHMENT0;
            if (index >= limits.drawBuffers) {
                error(Gl.INVALID_OPERATION);
                return false;
            }
            framebuffer.colors[index] = value;
        } else if (attachment == Gl.DEPTH_ATTACHMENT) {
            framebuffer.depth = value;
        } else if (attachment == Gl.STENCIL_ATTACHMENT) {
            framebuffer.stencil = value;
        } else if (attachment == Gl.DEPTH_STENCIL_ATTACHMENT) {
            framebuffer.depth = value;
            framebuffer.stencil = value;
        } else {
            error(Gl.INVALID_ENUM);
            return false;
        }
        framebuffer.version++;
        return true;
    }

    @Override
    public void framebufferTexture2D(int target, int attachment, int textureTarget, int name,
                                     int level) {
        if (name == 0) {
            attach(target, attachment, null);
            return;
        }
        Texture texture = object(name, Texture.class);
        if (texture == null || level < 0) {
            error(texture == null ? Gl.INVALID_OPERATION : Gl.INVALID_VALUE);
            return;
        }
        boolean cube = textureTarget >= Gl.TEXTURE_CUBE_MAP_POSITIVE_X
                && textureTarget < Gl.TEXTURE_CUBE_MAP_POSITIVE_X + 6;
        if (textureTarget != Gl.TEXTURE_2D && !cube) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (texture.target != (cube ? Gl.TEXTURE_CUBE_MAP : Gl.TEXTURE_2D)) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        attach(target, attachment, new Attachment(texture, null, level, faceOf(textureTarget),
                textureTarget));
    }

    @Override
    public void framebufferTextureLayer(int target, int attachment, int name, int level,
                                        int layer) {
        if (name == 0) {
            attach(target, attachment, null);
            return;
        }
        Texture texture = object(name, Texture.class);
        if (texture == null || texture.target != Gl.TEXTURE_3D
                && texture.target != Gl.TEXTURE_2D_ARRAY) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (level < 0 || layer < 0) {
            error(Gl.INVALID_VALUE);
            return;
        }
        attach(target, attachment, new Attachment(texture, null, level, layer, texture.target));
    }

    @Override
    public void framebufferRenderbuffer(int target, int attachment, int renderbufferTarget,
                                        int name) {
        if (renderbufferTarget != Gl.RENDERBUFFER) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (name == 0) {
            attach(target, attachment, null);
            return;
        }
        Renderbuffer found = object(name, Renderbuffer.class);
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        attach(target, attachment, new Attachment(null, found, 0, 0, 0));
    }

    @Override
    public int getFramebufferAttachmentParameter(int target, int attachment, int name) {
        Framebuffer framebuffer = framebuffer(target);
        if (framebuffer == null) {
            return 0;
        }
        Attachment found;
        if (framebuffer == screen) {
            found = switch (attachment) {
                case Gl.BACK_BUFFER -> screen.colors[0];
                case Gl.DEPTH, Gl.STENCIL -> screen.depth;
                default -> null;
            };
            if (name == Gl.FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE) {
                return found == null ? Gl.NONE : Gl.FRAMEBUFFER_DEFAULT;
            }
        } else {
            found = attachment >= Gl.COLOR_ATTACHMENT0 && attachment < Gl.COLOR_ATTACHMENT0 + 8
                    ? framebuffer.colors[attachment - Gl.COLOR_ATTACHMENT0]
                    : attachment == Gl.DEPTH_ATTACHMENT || attachment == Gl.DEPTH_STENCIL_ATTACHMENT
                    ? framebuffer.depth : attachment == Gl.STENCIL_ATTACHMENT
                    ? framebuffer.stencil : null;
            if (name == Gl.FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE) {
                return found == null ? Gl.NONE : found.texture != null ? Gl.TEXTURE
                        : Gl.RENDERBUFFER;
            }
        }
        if (found == null) {
            if (name != Gl.FRAMEBUFFER_ATTACHMENT_OBJECT_NAME) {
                error(Gl.INVALID_OPERATION);
            }
            return 0;
        }
        Formats.Format format = found.format();
        int[] bits = format == null ? new int[6] : format.bits;
        return switch (name) {
            case Gl.FRAMEBUFFER_ATTACHMENT_OBJECT_NAME -> (int) nameOf(found.texture != null
                    ? found.texture : found.renderbuffer);
            case Gl.FRAMEBUFFER_ATTACHMENT_TEXTURE_LEVEL -> found.level;
            case Gl.FRAMEBUFFER_ATTACHMENT_TEXTURE_CUBE_MAP_FACE -> found.texture != null
                    && found.texture.target == Gl.TEXTURE_CUBE_MAP
                    ? Gl.TEXTURE_CUBE_MAP_POSITIVE_X + found.layer : 0;
            case Gl.FRAMEBUFFER_ATTACHMENT_TEXTURE_LAYER -> found.layer;
            case Gl.FRAMEBUFFER_ATTACHMENT_COLOR_ENCODING -> format != null && format.srgb
                    ? Gl.SRGB : Gl.LINEAR_ENCODING;
            case Gl.FRAMEBUFFER_ATTACHMENT_COMPONENT_TYPE -> format == null ? Gl.NONE
                    : format.kind == Formats.SINT ? Gl.INT : format.kind == Formats.UINT
                    ? Gl.UNSIGNED_INT : format.kind == Formats.FLOAT ? Gl.FLOAT
                    : format.signed ? Gl.SIGNED_NORMALIZED : Gl.UNSIGNED_NORMALIZED;
            case Gl.FRAMEBUFFER_ATTACHMENT_RED_SIZE -> bits[0];
            case Gl.FRAMEBUFFER_ATTACHMENT_GREEN_SIZE -> bits[1];
            case Gl.FRAMEBUFFER_ATTACHMENT_BLUE_SIZE -> bits[2];
            case Gl.FRAMEBUFFER_ATTACHMENT_ALPHA_SIZE -> bits[3];
            case Gl.FRAMEBUFFER_ATTACHMENT_DEPTH_SIZE -> bits[4];
            case Gl.FRAMEBUFFER_ATTACHMENT_STENCIL_SIZE -> bits[5];
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    @Override
    public int createRenderbuffer() {
        return add(new Renderbuffer());
    }

    @Override
    public void deleteRenderbuffer(int name) {
        Renderbuffer found = object(name, Renderbuffer.class);
        if (found == null) {
            return;
        }
        if (renderbuffer == found) {
            renderbuffer = null;
        }
        detach(null, found);
        commands.destroyLater(found.gpu);
        objects.remove(name);
    }

    @Override
    public boolean isRenderbuffer(int name) {
        Renderbuffer found = object(name, Renderbuffer.class);
        return found != null && found.version > 0;
    }

    @Override
    public void bindRenderbuffer(int target, int name) {
        if (target != Gl.RENDERBUFFER) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (name == 0) {
            renderbuffer = null;
            return;
        }
        Renderbuffer found = object(name, Renderbuffer.class);
        if (found == null) {
            if (objects.has(name)) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            found = new Renderbuffer();
            objects.put(name, found);
        }
        if (found.version == 0) {
            found.version = 1;
        }
        renderbuffer = found;
    }

    @Override
    public void renderbufferStorage(int target, int internalFormat, int width, int height) {
        renderbufferStorageMultisample(target, 0, internalFormat, width, height);
    }

    @Override
    public void renderbufferStorageMultisample(int target, int samples, int internalFormat,
                                               int width, int height) {
        if (target != Gl.RENDERBUFFER) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (renderbuffer == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        int sized = internalFormat == 0x8D48 ? Gl.STENCIL_INDEX8 : internalFormat;
        Formats.Format format = Formats.of(sized);
        if (format == null || !renderable(format) || sized == Gl.LUMINANCE
                || sized == Gl.ALPHA || sized == Gl.LUMINANCE_ALPHA) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (width < 0 || height < 0 || width > maxTextureSize || height > maxTextureSize
                || samples < 0 || samples > 4) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (samples > 0 && format.integer()) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        renderbuffer.format = format;
        renderbuffer.internal = internalFormat;
        allocateRenderbuffer(renderbuffer, width, height, samples > 0 ? 4 : 0);
        for (Framebuffer framebuffer : new Framebuffer[] {drawFramebuffer, readFramebuffer}) {
            framebuffer.version++;
        }
    }

    void allocateRenderbuffer(Renderbuffer target, int width, int height, int samples) {
        commands.destroyLater(target.gpu);
        target.width = width;
        target.height = height;
        target.samples = samples;
        target.version++;
        if (width == 0 || height == 0) {
            target.gpu = null;
            target.view = null;
            return;
        }
        int usage = Gpu.TEXTURE_ATTACHMENT | Gpu.TEXTURE_COPY_SRC;
        if (samples <= 1) {
            usage |= Gpu.TEXTURE_BINDING | Gpu.TEXTURE_COPY_DST;
        } else {
            usage |= Gpu.TEXTURE_BINDING;
        }
        target.gpu = Gpu.createTexture(device, target.format.gpu, "2d", width, height, 1, 1,
                Math.max(samples, 1), usage);
        target.view = Gpu.createView(target.gpu, null, "2d", 0, 1, 0, 1, "all");
        target.lastUse = commands.epoch;
    }

    @Override
    public int getRenderbufferParameter(int target, int name) {
        if (target != Gl.RENDERBUFFER || renderbuffer == null) {
            error(target != Gl.RENDERBUFFER ? Gl.INVALID_ENUM : Gl.INVALID_OPERATION);
            return 0;
        }
        int[] bits = renderbuffer.format == null ? new int[6] : renderbuffer.format.bits;
        return switch (name) {
            case Gl.RENDERBUFFER_WIDTH -> renderbuffer.width;
            case Gl.RENDERBUFFER_HEIGHT -> renderbuffer.height;
            case Gl.RENDERBUFFER_INTERNAL_FORMAT -> renderbuffer.format == null ? Gl.RGBA4
                    : renderbuffer.internal;
            case Gl.RENDERBUFFER_SAMPLES -> renderbuffer.samples;
            case Gl.RENDERBUFFER_RED_SIZE -> bits[0];
            case Gl.RENDERBUFFER_GREEN_SIZE -> bits[1];
            case Gl.RENDERBUFFER_BLUE_SIZE -> bits[2];
            case Gl.RENDERBUFFER_ALPHA_SIZE -> bits[3];
            case Gl.RENDERBUFFER_DEPTH_SIZE -> bits[4];
            case Gl.RENDERBUFFER_STENCIL_SIZE -> bits[5];
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    @Override
    public int[] getInternalformatParameter(int target, int internalFormat, int name) {
        Formats.Format format = Formats.of(internalFormat);
        boolean multisample = format != null && renderable(format) && !format.integer();
        return switch (name) {
            case Gl.NUM_SAMPLE_COUNTS -> new int[] {multisample ? 1 : 0};
            case Gl.SAMPLES -> multisample ? new int[] {4} : new int[0];
            default -> {
                error(Gl.INVALID_ENUM);
                yield new int[0];
            }
        };
    }

    @Override
    public void blitFramebuffer(int sourceX0, int sourceY0, int sourceX1, int sourceY1,
                                int targetX0, int targetY0, int targetX1, int targetY1, int mask,
                                int filter) {
        if ((mask & ~(Gl.COLOR_BUFFER_BIT | Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT)) != 0
                || filter != Gl.NEAREST && filter != Gl.LINEAR) {
            error(filter != Gl.NEAREST && filter != Gl.LINEAR ? Gl.INVALID_ENUM
                    : Gl.INVALID_VALUE);
            return;
        }
        if (status(drawFramebuffer) != Gl.FRAMEBUFFER_COMPLETE
                || status(readFramebuffer) != Gl.FRAMEBUFFER_COMPLETE) {
            error(Gl.INVALID_FRAMEBUFFER_OPERATION);
            return;
        }
        if (filter == Gl.LINEAR && (mask & (Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT)) != 0) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        renderer.blitFramebuffer(new int[] {sourceX0, sourceY0, sourceX1, sourceY1},
                new int[] {targetX0, targetY0, targetX1, targetY1}, mask, filter == Gl.LINEAR);
    }

    @Override
    public void drawBuffers(int[] buffers) {
        Framebuffer framebuffer = drawFramebuffer;
        if (buffers.length > limits.drawBuffers) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (framebuffer == screen) {
            if (buffers.length != 1 || buffers[0] != Gl.BACK_BUFFER && buffers[0] != Gl.NONE) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            screen.drawBuffers[0] = buffers[0];
            screen.version++;
            return;
        }
        for (int index = 0; index < buffers.length; index++) {
            if (buffers[index] != Gl.NONE && buffers[index] != Gl.COLOR_ATTACHMENT0 + index) {
                error(Gl.INVALID_OPERATION);
                return;
            }
        }
        Arrays.fill(framebuffer.drawBuffers, Gl.NONE);
        System.arraycopy(buffers, 0, framebuffer.drawBuffers, 0, buffers.length);
        framebuffer.version++;
    }

    @Override
    public void readBuffer(int source) {
        Framebuffer framebuffer = readFramebuffer;
        if (framebuffer == screen) {
            if (source != Gl.BACK_BUFFER && source != Gl.NONE) {
                error(Gl.INVALID_OPERATION);
                return;
            }
        } else if (source != Gl.NONE && (source < Gl.COLOR_ATTACHMENT0
                || source >= Gl.COLOR_ATTACHMENT0 + limits.drawBuffers)) {
            error(source == Gl.BACK_BUFFER ? Gl.INVALID_OPERATION : Gl.INVALID_ENUM);
            return;
        }
        framebuffer.readBuffer = source;
    }

    @Override
    public void invalidateFramebuffer(int target, int[] attachments) {
        framebuffer(target);
    }

    @Override
    public void invalidateSubFramebuffer(int target, int[] attachments, int x, int y, int width,
                                         int height) {
        framebuffer(target);
    }

    @Override
    public void clearBufferiv(int buffer, int drawBuffer, int[] values) {
        if (buffer == Gl.STENCIL) {
            if (drawBuffer != 0) {
                error(Gl.INVALID_VALUE);
                return;
            }
            clearBuffer(Gl.STENCIL_BUFFER_BIT, 0, null, 0, values[0], Formats.SINT);
            return;
        }
        clearColorBuffer(buffer, drawBuffer, values, Formats.SINT);
    }

    @Override
    public void clearBufferuiv(int buffer, int drawBuffer, int[] values) {
        clearColorBuffer(buffer, drawBuffer, values, Formats.UINT);
    }

    @Override
    public void clearBufferfv(int buffer, int drawBuffer, float[] values) {
        if (buffer == Gl.DEPTH) {
            if (drawBuffer != 0) {
                error(Gl.INVALID_VALUE);
                return;
            }
            clearBuffer(Gl.DEPTH_BUFFER_BIT, 0, null, clamp(values[0]), 0, Formats.FLOAT);
            return;
        }
        int[] bits = new int[4];
        for (int index = 0; index < 4; index++) {
            bits[index] = Float.floatToRawIntBits(values[index]);
        }
        clearColorBuffer(buffer, drawBuffer, bits, Formats.FLOAT);
    }

    @Override
    public void clearBufferfi(int buffer, int drawBuffer, float depth, int stencil) {
        if (buffer != Gl.DEPTH_STENCIL || drawBuffer != 0) {
            error(buffer != Gl.DEPTH_STENCIL ? Gl.INVALID_ENUM : Gl.INVALID_VALUE);
            return;
        }
        clearBuffer(Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT, 0, null, clamp(depth), stencil,
                Formats.FLOAT);
    }

    private void clearColorBuffer(int buffer, int drawBuffer, int[] values, int kind) {
        if (buffer != Gl.COLOR) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (drawBuffer < 0 || drawBuffer >= limits.drawBuffers) {
            error(Gl.INVALID_VALUE);
            return;
        }
        clearBuffer(Gl.COLOR_BUFFER_BIT, drawBuffer, values, 0, 0, kind);
    }

    private void clearBuffer(int mask, int drawBuffer, int[] color, float depth, int stencil,
                             int kind) {
        if (status(drawFramebuffer) != Gl.FRAMEBUFFER_COMPLETE) {
            error(Gl.INVALID_FRAMEBUFFER_OPERATION);
            return;
        }
        if (rasterizerDiscard) {
            return;
        }
        if (color != null) {
            Attachment target = renderer.drawAttachment(drawFramebuffer, drawBuffer);
            if (target == null) {
                return;
            }
            int targetKind = target.format().integer() ? target.format().kind : Formats.FLOAT;
            if (targetKind != kind) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            renderer.clearDrawBuffer(drawFramebuffer, drawBuffer, color);
            return;
        }
        renderer.clearAttachments(drawFramebuffer, mask, clearColor, depth, stencil, false);
    }

    @Override
    public void readPixels(int x, int y, int width, int height, int format, int type,
                           byte[] into) {
        if (pixelPackBuffer != null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        readPixels(x, y, width, height, format, type, into, 0);
    }

    @Override
    public void readPixels(int x, int y, int width, int height, int format, int type,
                           long offset) {
        if (pixelPackBuffer == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        int size = Formats.imageBytes(pack, width, height, 1, format, type);
        if (offset < 0 || offset + size > pixelPackBuffer.size) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        byte[] into = readBuffer(pixelPackBuffer, offset, size);
        if (readPixels(x, y, width, height, format, type, into, 0)) {
            writeBuffer(pixelPackBuffer, offset, ByteBuffer.wrap(into, 0, size));
        }
    }

    private boolean readPixels(int x, int y, int width, int height, int format, int type,
                               byte[] into, int offset) {
        if (width < 0 || height < 0) {
            error(Gl.INVALID_VALUE);
            return false;
        }
        Attachment source = readAttachment();
        if (source == null) {
            return false;
        }
        Formats.Format sourceFormat = source.format();
        if (!readable(sourceFormat, format, type)) {
            error(Gl.INVALID_OPERATION);
            return false;
        }
        if (into.length - offset < Formats.imageBytes(pack, width, height, 1, format, type)) {
            error(Gl.INVALID_OPERATION);
            return false;
        }
        int left = Math.max(0, x);
        int bottom = Math.max(0, y);
        int right = Math.min(source.width(), x + width);
        int top = Math.min(source.height(), y + height);
        if (right <= left || top <= bottom) {
            return true;
        }
        int copyWidth = right - left;
        int copyHeight = top - bottom;
        int row = (copyWidth * sourceFormat.bytes + 255) & ~255;
        JSObject staging = Gpu.createBuffer(device, (long) row * copyHeight,
                Gpu.BUFFER_MAP_READ | Gpu.BUFFER_COPY_DST);
        renderer.copyAttachmentToBuffer(source, left, bottom, copyWidth, copyHeight, staging,
                row);
        commands.flush();
        byte[] texels = JsArrays.bytesOf(Gpu.read(staging, row * copyHeight));
        Gpu.destroy(staging);
        Formats.Store store = new Formats.Store();
        store.alignment = pack.alignment;
        store.rowLength = pack.rowLength > 0 ? pack.rowLength : width;
        store.skipPixels = pack.skipPixels + (left - x);
        store.skipRows = pack.skipRows + (bottom - y);
        Formats.readback(sourceFormat, texels, 0, row, format, type, store, copyWidth,
                copyHeight, into, offset);
        return true;
    }

    private static boolean readable(Formats.Format source, int format, int type) {
        if (source.integer()) {
            return format == Gl.RGBA_INTEGER && (source.kind == Formats.SINT ? type == Gl.INT
                    : type == Gl.UNSIGNED_INT);
        }
        if (format == Gl.RGBA && type == Gl.UNSIGNED_BYTE) {
            return source.kind == Formats.NORMALIZED;
        }
        if (format == Gl.RGBA && type == Gl.FLOAT) {
            return source.kind == Formats.FLOAT;
        }
        if (source.gpu.equals("rgb10a2unorm")) {
            return format == Gl.RGBA && type == Gl.UNSIGNED_INT_2_10_10_10_REV;
        }
        return format == Gl.RGBA && (type == Gl.HALF_FLOAT || type == Gl.UNSIGNED_BYTE)
                || format == Gl.RGB && type == Gl.UNSIGNED_BYTE
                || format == Gl.ALPHA && type == Gl.UNSIGNED_BYTE;
    }

    // ---- shaders

    @Override
    public int createShader(int type) {
        if (type != Gl.VERTEX_SHADER && type != Gl.FRAGMENT_SHADER) {
            error(Gl.INVALID_ENUM);
            return 0;
        }
        return add(new Shader(type));
    }

    @Override
    public void deleteShader(int name) {
        Shader shader = object(name, Shader.class);
        if (shader == null) {
            if (name != 0) {
                error(Gl.INVALID_VALUE);
            }
            return;
        }
        shader.deleted = true;
        if (shader.attached == 0) {
            objects.remove(name);
        }
    }

    @Override
    public boolean isShader(int name) {
        return object(name, Shader.class) != null;
    }

    private Shader shader(int name) {
        Shader shader = object(name, Shader.class);
        if (shader == null) {
            error(objects.has(name) ? Gl.INVALID_OPERATION : Gl.INVALID_VALUE);
        }
        return shader;
    }

    @Override
    public void shaderSource(int name, String source) {
        Shader shader = shader(name);
        if (shader != null) {
            shader.source = source;
        }
    }

    @Override
    public void compileShader(int name) {
        Shader shader = shader(name);
        if (shader == null) {
            return;
        }
        try {
            shader.compiled = Parser.parse(shader.source, shader.type == Gl.VERTEX_SHADER,
                    limits);
            shader.status = true;
            shader.log = "";
        } catch (ShaderError failure) {
            shader.compiled = null;
            shader.status = false;
            shader.log = failure.getMessage() + "\n";
        }
    }

    @Override
    public int getShaderParameter(int name, int parameter) {
        Shader shader = shader(name);
        if (shader == null) {
            return 0;
        }
        return switch (parameter) {
            case Gl.SHADER_TYPE -> shader.type;
            case Gl.DELETE_STATUS -> shader.deleted ? 1 : 0;
            case Gl.COMPILE_STATUS -> shader.status ? 1 : 0;
            case Gl.INFO_LOG_LENGTH -> shader.log.isEmpty() ? 0 : shader.log.length() + 1;
            case Gl.SHADER_SOURCE_LENGTH -> shader.source.isEmpty() ? 0
                    : shader.source.length() + 1;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    @Override
    public String getShaderInfoLog(int name) {
        Shader shader = shader(name);
        return shader == null ? "" : shader.log;
    }

    @Override
    public String getShaderSource(int name) {
        Shader shader = shader(name);
        return shader == null ? "" : shader.source;
    }

    @Override
    public int[] getShaderPrecisionFormat(int shaderType, int precisionType) {
        if (precisionType >= Gl.LOW_FLOAT && precisionType < Gl.LOW_FLOAT + 3) {
            return new int[] {127, 127, 23};
        }
        return new int[] {31, 30, 0};
    }

    // ---- programs

    @Override
    public int createProgram() {
        ProgramObject created = new ProgramObject();
        created.serial = ++programSerial;
        return add(created);
    }

    private ProgramObject programObject(int name) {
        ProgramObject found = object(name, ProgramObject.class);
        if (found == null) {
            error(objects.has(name) ? Gl.INVALID_OPERATION : Gl.INVALID_VALUE);
        }
        return found;
    }

    @Override
    public void deleteProgram(int name) {
        ProgramObject found = object(name, ProgramObject.class);
        if (found == null) {
            if (name != 0) {
                error(Gl.INVALID_VALUE);
            }
            return;
        }
        found.deleted = true;
        if (program != found) {
            release(name, found);
        }
    }

    private void release(int name, ProgramObject found) {
        for (Shader shader : found.shaders) {
            shader.attached--;
            if (shader.deleted && shader.attached == 0) {
                objects.remove((int) nameOf(shader));
            }
        }
        found.shaders.clear();
        objects.remove(name);
    }

    @Override
    public boolean isProgram(int name) {
        return object(name, ProgramObject.class) != null;
    }

    @Override
    public void attachShader(int name, int shaderName) {
        ProgramObject found = programObject(name);
        Shader shader = shader(shaderName);
        if (found == null || shader == null) {
            return;
        }
        for (Shader attached : found.shaders) {
            if (attached == shader || attached.type == shader.type) {
                error(Gl.INVALID_OPERATION);
                return;
            }
        }
        found.shaders.add(shader);
        shader.attached++;
    }

    @Override
    public void detachShader(int name, int shaderName) {
        ProgramObject found = programObject(name);
        Shader shader = shader(shaderName);
        if (found == null || shader == null) {
            return;
        }
        if (!found.shaders.remove(shader)) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        shader.attached--;
        if (shader.deleted && shader.attached == 0) {
            objects.remove(shaderName);
        }
    }

    @Override
    public int[] getAttachedShaders(int name) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return new int[0];
        }
        int[] out = new int[found.shaders.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = (int) nameOf(found.shaders.get(index));
        }
        return out;
    }

    @Override
    public void bindAttribLocation(int name, int index, String attribute) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return;
        }
        if (index < 0 || index >= limits.vertexAttributes) {
            error(Gl.INVALID_VALUE);
            return;
        }
        if (attribute.startsWith("gl_")) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        found.boundAttributes.put(attribute, index);
    }

    @Override
    public void linkProgram(int name) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return;
        }
        if (found == program && feedback.active) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        Shader vertex = null;
        Shader fragment = null;
        for (Shader shader : found.shaders) {
            if (shader.type == Gl.VERTEX_SHADER) {
                vertex = shader;
            } else {
                fragment = shader;
            }
        }
        found.status = false;
        found.linked = null;
        found.modules.clear();
        found.serial = ++programSerial;
        if (vertex == null || fragment == null || vertex.compiled == null
                || fragment.compiled == null) {
            found.log = "ERROR: both a compiled vertex and fragment shader are needed\n";
            return;
        }
        try {
            // a fresh parse so links never share mutable syntax trees
            Ast.Shader vertexTree = Parser.parse(vertex.source, true, limits);
            Ast.Shader fragmentTree = Parser.parse(fragment.source, false, limits);
            List<String> captured = found.feedbackNames.length == 0 ? null
                    : List.of(found.feedbackNames);
            Program linked = Program.link(vertexTree, fragmentTree, found.boundAttributes,
                    captured, found.feedbackMode == Gl.SEPARATE_ATTRIBS, limits);
            found.linked = linked;
            found.status = true;
            found.log = "";
            found.uniforms = new byte[Math.max(16, linked.uniformSize)];
            found.dirty = true;
            found.locations.clear();
            found.locationNames.clear();
            found.samplerUnits = new int[linked.samplers.size()];
            found.blockBindings = new int[linked.blocks.size()];
            for (Program.Uniform uniform : linked.uniforms) {
                if (uniform.block >= 0) {
                    continue;
                }
                String base = uniform.name.endsWith("[0]")
                        ? uniform.name.substring(0, uniform.name.length() - 3) : uniform.name;
                for (int element = 0; element < uniform.size; element++) {
                    int location = found.locations.size();
                    found.locations.add(new Location(uniform, element));
                    if (uniform.name.endsWith("[0]")) {
                        found.locationNames.put(base + "[" + element + "]", location);
                        if (element == 0) {
                            found.locationNames.put(base, location);
                        }
                    } else {
                        found.locationNames.put(uniform.name, location);
                    }
                }
            }
        } catch (ShaderError failure) {
            found.log = failure.getMessage() + "\n";
        }
    }

    @Override
    public void validateProgram(int name) {
        ProgramObject found = programObject(name);
        if (found != null) {
            found.validated = found.status;
        }
    }

    @Override
    public void useProgram(int name) {
        if (feedback.active && !feedback.paused) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        ProgramObject previous = program;
        if (name == 0) {
            program = null;
        } else {
            ProgramObject found = programObject(name);
            if (found == null) {
                return;
            }
            if (!found.status) {
                error(Gl.INVALID_OPERATION);
                return;
            }
            program = found;
        }
        if (previous != null && previous != program && previous.deleted) {
            release((int) nameOf(previous), previous);
        }
    }

    @Override
    public int getProgramParameter(int name, int parameter) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return 0;
        }
        Program linked = found.linked;
        return switch (parameter) {
            case Gl.DELETE_STATUS -> found.deleted ? 1 : 0;
            case Gl.LINK_STATUS -> found.status ? 1 : 0;
            case Gl.VALIDATE_STATUS -> found.validated ? 1 : 0;
            case Gl.INFO_LOG_LENGTH -> found.log.isEmpty() ? 0 : found.log.length() + 1;
            case Gl.ATTACHED_SHADERS -> found.shaders.size();
            case Gl.ACTIVE_ATTRIBUTES -> linked == null ? 0 : linked.attributes.size();
            case Gl.ACTIVE_ATTRIBUTE_MAX_LENGTH -> {
                int longest = 0;
                if (linked != null) {
                    for (Program.Attribute attribute : linked.attributes) {
                        longest = Math.max(longest, attribute.name.length() + 1);
                    }
                }
                yield longest;
            }
            case Gl.ACTIVE_UNIFORMS -> linked == null ? 0 : linked.uniforms.size();
            case Gl.ACTIVE_UNIFORM_MAX_LENGTH -> {
                int longest = 0;
                if (linked != null) {
                    for (Program.Uniform uniform : linked.uniforms) {
                        longest = Math.max(longest, uniform.name.length() + 1);
                    }
                }
                yield longest;
            }
            case Gl.ACTIVE_UNIFORM_BLOCKS -> linked == null ? 0 : linked.blocks.size();
            case Gl.ACTIVE_UNIFORM_BLOCK_MAX_NAME_LENGTH -> {
                int longest = 0;
                if (linked != null) {
                    for (Program.Block block : linked.blocks) {
                        longest = Math.max(longest, block.name.length() + 1);
                    }
                }
                yield longest;
            }
            case Gl.TRANSFORM_FEEDBACK_BUFFER_MODE -> found.feedbackMode;
            case Gl.TRANSFORM_FEEDBACK_VARYINGS -> linked == null ? 0 : linked.feedback.size();
            case Gl.TRANSFORM_FEEDBACK_VARYING_MAX_LENGTH -> {
                int longest = 0;
                if (linked != null) {
                    for (Program.Feedback item : linked.feedback) {
                        longest = Math.max(longest, item.name.length() + 1);
                    }
                }
                yield longest;
            }
            case Gl.PROGRAM_BINARY_RETRIEVABLE_HINT -> 0;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    @Override
    public String getProgramInfoLog(int name) {
        ProgramObject found = programObject(name);
        return found == null ? "" : found.log;
    }

    private Program linked(int name) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return null;
        }
        if (found.linked == null) {
            error(Gl.INVALID_OPERATION);
        }
        return found.linked;
    }

    @Override
    public int getAttribLocation(int name, String attribute) {
        Program linked = linked(name);
        if (linked == null) {
            return -1;
        }
        for (Program.Attribute active : linked.attributes) {
            if (active.name.equals(attribute)) {
                return active.location;
            }
        }
        return -1;
    }

    @Override
    public int getFragDataLocation(int name, String output) {
        Program linked = linked(name);
        return linked == null ? -1 : linked.fragDataLocation(output);
    }

    @Override
    public Variable getActiveAttrib(int name, int index) {
        Program linked = linked(name);
        if (linked == null || index < 0 || index >= linked.attributes.size()) {
            if (linked != null) {
                error(Gl.INVALID_VALUE);
            }
            return null;
        }
        Program.Attribute attribute = linked.attributes.get(index);
        return new Variable(attribute.name, 1, glType(attribute.type));
    }

    @Override
    public Variable getActiveUniform(int name, int index) {
        Program linked = linked(name);
        if (linked == null || index < 0 || index >= linked.uniforms.size()) {
            if (linked != null) {
                error(Gl.INVALID_VALUE);
            }
            return null;
        }
        Program.Uniform uniform = linked.uniforms.get(index);
        return new Variable(uniform.name, uniform.size, glType(uniform.type));
    }

    static int glType(Type type) {
        if (type.isSampler()) {
            int base = switch (type.dimension) {
                case Type.DIM_3D -> Gl.SAMPLER_3D;
                case Type.DIM_CUBE -> type.shadow ? Gl.SAMPLER_CUBE_SHADOW : Gl.SAMPLER_CUBE;
                case Type.DIM_2D_ARRAY -> type.shadow ? Gl.SAMPLER_2D_ARRAY_SHADOW
                        : Gl.SAMPLER_2D_ARRAY;
                default -> type.shadow ? Gl.SAMPLER_2D_SHADOW : Gl.SAMPLER_2D;
            };
            if (type.sampled == Type.INT) {
                return switch (type.dimension) {
                    case Type.DIM_3D -> Gl.INT_SAMPLER_3D;
                    case Type.DIM_CUBE -> Gl.INT_SAMPLER_CUBE;
                    case Type.DIM_2D_ARRAY -> Gl.INT_SAMPLER_2D_ARRAY;
                    default -> Gl.INT_SAMPLER_2D;
                };
            }
            if (type.sampled == Type.UINT) {
                return switch (type.dimension) {
                    case Type.DIM_3D -> Gl.UNSIGNED_INT_SAMPLER_3D;
                    case Type.DIM_CUBE -> Gl.UNSIGNED_INT_SAMPLER_CUBE;
                    case Type.DIM_2D_ARRAY -> Gl.UNSIGNED_INT_SAMPLER_2D_ARRAY;
                    default -> Gl.UNSIGNED_INT_SAMPLER_2D;
                };
            }
            return base;
        }
        if (type.isMatrix()) {
            if (type.columns == type.rows) {
                return Gl.FLOAT_MAT2 + type.columns - 2;
            }
            return switch (type.columns * 10 + type.rows) {
                case 23 -> Gl.FLOAT_MAT2X3;
                case 24 -> Gl.FLOAT_MAT2X4;
                case 32 -> Gl.FLOAT_MAT3X2;
                case 34 -> Gl.FLOAT_MAT3X4;
                case 42 -> Gl.FLOAT_MAT4X2;
                default -> Gl.FLOAT_MAT4X3;
            };
        }
        int rows = type.rows;
        return switch (type.base) {
            case Type.BOOL -> rows == 1 ? Gl.BOOL : Gl.BOOL_VEC2 + rows - 2;
            case Type.INT -> rows == 1 ? Gl.INT : Gl.INT_VEC2 + rows - 2;
            case Type.UINT -> rows == 1 ? Gl.UNSIGNED_INT : Gl.UNSIGNED_INT_VEC2 + rows - 2;
            default -> rows == 1 ? Gl.FLOAT : Gl.FLOAT_VEC2 + rows - 2;
        };
    }

    @Override
    public int getUniformLocation(int name, String uniform) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return -1;
        }
        if (found.linked == null) {
            error(Gl.INVALID_OPERATION);
            return -1;
        }
        Integer location = found.locationNames.get(uniform);
        return location == null ? -1 : location;
    }

    // ---- uniform values

    private static final int FLOATS = 0;
    private static final int INTS = 1;
    private static final int UINTS = 2;

    private Location location(int location) {
        if (location == -1) {
            return null;
        }
        if (program == null || location < 0 || location >= program.locations.size()) {
            error(Gl.INVALID_OPERATION);
            return null;
        }
        return program.locations.get(location);
    }

    @Override
    public void uniform1f(int location, float x) {
        uniformfv(location, 1, new float[] {x});
    }

    @Override
    public void uniform2f(int location, float x, float y) {
        uniformfv(location, 2, new float[] {x, y});
    }

    @Override
    public void uniform3f(int location, float x, float y, float z) {
        uniformfv(location, 3, new float[] {x, y, z});
    }

    @Override
    public void uniform4f(int location, float x, float y, float z, float w) {
        uniformfv(location, 4, new float[] {x, y, z, w});
    }

    @Override
    public void uniform1i(int location, int x) {
        uniformiv(location, 1, new int[] {x});
    }

    @Override
    public void uniform2i(int location, int x, int y) {
        uniformiv(location, 2, new int[] {x, y});
    }

    @Override
    public void uniform3i(int location, int x, int y, int z) {
        uniformiv(location, 3, new int[] {x, y, z});
    }

    @Override
    public void uniform4i(int location, int x, int y, int z, int w) {
        uniformiv(location, 4, new int[] {x, y, z, w});
    }

    @Override
    public void uniform1ui(int location, int x) {
        uniformuiv(location, 1, new int[] {x});
    }

    @Override
    public void uniform2ui(int location, int x, int y) {
        uniformuiv(location, 2, new int[] {x, y});
    }

    @Override
    public void uniform3ui(int location, int x, int y, int z) {
        uniformuiv(location, 3, new int[] {x, y, z});
    }

    @Override
    public void uniform4ui(int location, int x, int y, int z, int w) {
        uniformuiv(location, 4, new int[] {x, y, z, w});
    }

    @Override
    public void uniformfv(int location, int components, float[] values) {
        int[] bits = new int[values.length];
        for (int index = 0; index < values.length; index++) {
            bits[index] = Float.floatToRawIntBits(values[index]);
        }
        uniformValues(location, components, bits, FLOATS);
    }

    @Override
    public void uniformiv(int location, int components, int[] values) {
        uniformValues(location, components, values, INTS);
    }

    @Override
    public void uniformuiv(int location, int components, int[] values) {
        uniformValues(location, components, values, UINTS);
    }

    private void uniformValues(int name, int components, int[] values, int kind) {
        Location location = location(name);
        if (location == null) {
            return;
        }
        Program.Uniform uniform = location.uniform;
        Type type = uniform.type;
        boolean valid = !type.isMatrix() && (type.isSampler() ? kind == INTS && components == 1
                : type.rows == components && (type.base == Type.BOOL
                || kind == FLOATS && type.base == Type.FLOAT
                || kind == INTS && type.base == Type.INT
                || kind == UINTS && type.base == Type.UINT));
        int count = values.length / components;
        if (!valid || count > 1 && uniform.size == 1 || count == 0) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        count = Math.min(count, uniform.size - location.element);
        if (type.isSampler()) {
            for (int index = 0; index < count; index++) {
                int unit = values[index];
                if (unit < 0 || unit >= UNITS) {
                    error(Gl.INVALID_VALUE);
                    return;
                }
                program.samplerUnits[uniform.binding + location.element + index] = unit;
            }
            return;
        }
        byte[] bytes = program.uniforms;
        for (int element = 0; element < count; element++) {
            int at = uniform.offset + (location.element + element) * uniform.arrayStride;
            for (int component = 0; component < components; component++) {
                int bits = values[element * components + component];
                if (type.base == Type.BOOL) {
                    bits = kind == FLOATS ? (Float.intBitsToFloat(bits) != 0 ? 1 : 0)
                            : bits != 0 ? 1 : 0;
                }
                Formats.putInt(bytes, at + component * 4, bits);
            }
        }
        program.dirty = true;
    }

    @Override
    public void uniformMatrixfv(int name, int columns, int rows, boolean transpose,
                               float[] values) {
        Location location = location(name);
        if (location == null) {
            return;
        }
        Program.Uniform uniform = location.uniform;
        Type type = uniform.type;
        int size = columns * rows;
        int count = values.length / size;
        if (!type.isMatrix() || type.columns != columns || type.rows != rows
                || count > 1 && uniform.size == 1 || count == 0) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        count = Math.min(count, uniform.size - location.element);
        byte[] bytes = program.uniforms;
        for (int element = 0; element < count; element++) {
            int at = uniform.offset + (location.element + element) * uniform.arrayStride;
            for (int column = 0; column < columns; column++) {
                for (int row = 0; row < rows; row++) {
                    float value = transpose ? values[element * size + row * columns + column]
                            : values[element * size + column * rows + row];
                    Formats.putInt(bytes, at + column * 16 + row * 4,
                            Float.floatToRawIntBits(value));
                }
            }
        }
        program.dirty = true;
    }

    @Override
    public double[] getUniform(int name, int location) {
        ProgramObject found = programObject(name);
        if (found == null || found.linked == null || location < 0
                || location >= found.locations.size()) {
            error(Gl.INVALID_OPERATION);
            return new double[0];
        }
        Location at = found.locations.get(location);
        Program.Uniform uniform = at.uniform;
        Type type = uniform.type;
        if (type.isSampler()) {
            return new double[] {found.samplerUnits[uniform.binding + at.element]};
        }
        double[] out = new double[type.components()];
        int base = uniform.offset + at.element * uniform.arrayStride;
        for (int column = 0; column < type.columns; column++) {
            for (int row = 0; row < type.rows; row++) {
                int offset = base + column * 16 + row * 4;
                int bits = (found.uniforms[offset] & 0xFF) | (found.uniforms[offset + 1] & 0xFF)
                        << 8 | (found.uniforms[offset + 2] & 0xFF) << 16
                        | found.uniforms[offset + 3] << 24;
                out[column * type.rows + row] = switch (type.base) {
                    case Type.FLOAT -> Float.intBitsToFloat(bits);
                    case Type.UINT -> bits & 0xFFFFFFFFL;
                    default -> bits;
                };
            }
        }
        return out;
    }

    // ---- uniform blocks

    @Override
    public int getUniformBlockIndex(int name, String block) {
        Program linked = linked(name);
        if (linked == null) {
            return INVALID_INDEX;
        }
        return linked.blockIndex(block);
    }

    private Program.Block block(int name, int index) {
        Program linked = linked(name);
        if (linked == null) {
            return null;
        }
        if (index < 0 || index >= linked.blocks.size()) {
            error(Gl.INVALID_VALUE);
            return null;
        }
        return linked.blocks.get(index);
    }

    @Override
    public int[] getActiveUniformBlockParameter(int name, int index, int parameter) {
        Program.Block block = block(name, index);
        if (block == null) {
            return new int[0];
        }
        ProgramObject found = object(name, ProgramObject.class);
        return switch (parameter) {
            case Gl.UNIFORM_BLOCK_BINDING -> new int[] {found.blockBindings[index]};
            case Gl.UNIFORM_BLOCK_DATA_SIZE -> new int[] {block.size};
            case Gl.UNIFORM_BLOCK_NAME_LENGTH -> new int[] {block.name.length() + 1};
            case Gl.UNIFORM_BLOCK_ACTIVE_UNIFORMS -> new int[] {block.uniforms.size()};
            case Gl.UNIFORM_BLOCK_ACTIVE_UNIFORM_INDICES -> {
                int[] out = new int[block.uniforms.size()];
                for (int at = 0; at < out.length; at++) {
                    out[at] = block.uniforms.get(at);
                }
                yield out;
            }
            case Gl.UNIFORM_BLOCK_REFERENCED_BY_VERTEX_SHADER -> new int[] {block.vertex ? 1 : 0};
            case Gl.UNIFORM_BLOCK_REFERENCED_BY_FRAGMENT_SHADER ->
                    new int[] {block.fragment ? 1 : 0};
            default -> {
                error(Gl.INVALID_ENUM);
                yield new int[0];
            }
        };
    }

    @Override
    public String getActiveUniformBlockName(int name, int index) {
        Program.Block block = block(name, index);
        return block == null ? "" : block.name;
    }

    @Override
    public void uniformBlockBinding(int name, int index, int binding) {
        Program.Block block = block(name, index);
        if (block == null) {
            return;
        }
        if (binding < 0 || binding >= UNIFORM_BINDINGS) {
            error(Gl.INVALID_VALUE);
            return;
        }
        object(name, ProgramObject.class).blockBindings[index] = binding;
    }

    @Override
    public int[] getUniformIndices(int name, String[] names) {
        Program linked = linked(name);
        int[] out = new int[names.length];
        Arrays.fill(out, INVALID_INDEX);
        if (linked == null) {
            return out;
        }
        for (int index = 0; index < names.length; index++) {
            for (int uniform = 0; uniform < linked.uniforms.size(); uniform++) {
                String reported = linked.uniforms.get(uniform).name;
                if (reported.equals(names[index]) || reported.endsWith("[0]")
                        && reported.substring(0, reported.length() - 3).equals(names[index])) {
                    out[index] = uniform;
                }
            }
        }
        return out;
    }

    @Override
    public int[] getActiveUniforms(int name, int[] indices, int parameter) {
        Program linked = linked(name);
        if (linked == null) {
            return new int[0];
        }
        int[] out = new int[indices.length];
        for (int index = 0; index < indices.length; index++) {
            if (indices[index] < 0 || indices[index] >= linked.uniforms.size()) {
                error(Gl.INVALID_VALUE);
                return new int[0];
            }
            Program.Uniform uniform = linked.uniforms.get(indices[index]);
            out[index] = switch (parameter) {
                case Gl.UNIFORM_TYPE -> glType(uniform.type);
                case Gl.UNIFORM_SIZE -> uniform.size;
                case Gl.UNIFORM_NAME_LENGTH -> uniform.name.length() + 1;
                case Gl.UNIFORM_BLOCK_INDEX -> uniform.block;
                case Gl.UNIFORM_OFFSET -> uniform.block >= 0 ? uniform.offset : -1;
                case Gl.UNIFORM_ARRAY_STRIDE -> uniform.block >= 0 ? uniform.arrayStride : -1;
                case Gl.UNIFORM_MATRIX_STRIDE -> uniform.block >= 0 ? uniform.matrixStride : -1;
                case Gl.UNIFORM_IS_ROW_MAJOR -> uniform.rowMajor ? 1 : 0;
                default -> {
                    error(Gl.INVALID_ENUM);
                    yield 0;
                }
            };
        }
        return out;
    }

    // ---- transform feedback

    @Override
    public int createTransformFeedback() {
        return add(new Feedback());
    }

    @Override
    public void deleteTransformFeedback(int name) {
        Feedback found = object(name, Feedback.class);
        if (found == null) {
            return;
        }
        if (found.active) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (feedback == found) {
            feedback = defaultFeedback;
        }
        objects.remove(name);
    }

    @Override
    public boolean isTransformFeedback(int name) {
        Feedback found = object(name, Feedback.class);
        return found != null && found.bound;
    }

    @Override
    public void bindTransformFeedback(int target, int name) {
        if (target != Gl.TRANSFORM_FEEDBACK) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (feedback.active && !feedback.paused) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        if (name == 0) {
            feedback = defaultFeedback;
            return;
        }
        Feedback found = object(name, Feedback.class);
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        found.bound = true;
        feedback = found;
    }

    @Override
    public void beginTransformFeedback(int mode) {
        if (mode != Gl.POINTS && mode != Gl.LINES && mode != Gl.TRIANGLES) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (feedback.active || program == null || program.linked.feedback.isEmpty()) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        int needed = program.feedbackMode == Gl.SEPARATE_ATTRIBS
                ? program.linked.feedback.size() : 1;
        for (int index = 0; index < needed; index++) {
            if (feedback.buffers[index] == null) {
                error(Gl.INVALID_OPERATION);
                return;
            }
        }
        feedback.active = true;
        feedback.paused = false;
        feedback.mode = mode;
        feedback.program = program;
        feedback.written = 0;
    }

    @Override
    public void endTransformFeedback() {
        if (!feedback.active) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        feedback.active = false;
        feedback.paused = false;
        feedback.program = null;
    }

    @Override
    public void pauseTransformFeedback() {
        if (!feedback.active || feedback.paused) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        feedback.paused = true;
    }

    @Override
    public void resumeTransformFeedback() {
        if (!feedback.active || !feedback.paused || feedback.program != program) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        feedback.paused = false;
    }

    @Override
    public void transformFeedbackVaryings(int name, String[] varyings, int bufferMode) {
        ProgramObject found = programObject(name);
        if (found == null) {
            return;
        }
        if (bufferMode != Gl.INTERLEAVED_ATTRIBS && bufferMode != Gl.SEPARATE_ATTRIBS) {
            error(Gl.INVALID_ENUM);
            return;
        }
        if (bufferMode == Gl.SEPARATE_ATTRIBS
                && varyings.length > Program.MAX_FEEDBACK_BUFFERS) {
            error(Gl.INVALID_VALUE);
            return;
        }
        found.feedbackNames = varyings.clone();
        found.feedbackMode = bufferMode;
    }

    @Override
    public Variable getTransformFeedbackVarying(int name, int index) {
        Program linked = linked(name);
        if (linked == null || index < 0 || index >= linked.feedback.size()) {
            if (linked != null) {
                error(Gl.INVALID_VALUE);
            }
            return null;
        }
        Program.Feedback item = linked.feedback.get(index);
        return new Variable(item.name, item.size, glType(item.type));
    }

    // ---- queries

    @Override
    public int createQuery() {
        return add(new Query());
    }

    @Override
    public void deleteQuery(int name) {
        Query found = object(name, Query.class);
        if (found == null) {
            return;
        }
        for (int index = 0; index < queries.length; index++) {
            if (queries[index] == found) {
                queries[index] = null;
                renderer.queryEnded(found);
            }
        }
        objects.remove(name);
    }

    @Override
    public boolean isQuery(int name) {
        Query found = object(name, Query.class);
        return found != null && found.target != 0;
    }

    private static int querySlot(int target) {
        return switch (target) {
            case Gl.ANY_SAMPLES_PASSED, Gl.ANY_SAMPLES_PASSED_CONSERVATIVE -> 0;
            case Gl.TRANSFORM_FEEDBACK_PRIMITIVES_WRITTEN -> 1;
            default -> -1;
        };
    }

    @Override
    public void beginQuery(int target, int name) {
        int slot = querySlot(target);
        if (slot < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Query found = object(name, Query.class);
        if (found == null || queries[slot] != null || found.active
                || found.target != 0 && found.target != target) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        found.target = target;
        found.active = true;
        found.available = false;
        found.result = 0;
        found.anyPassed = false;
        found.pending = 0;
        queries[slot] = found;
        if (slot == 0) {
            renderer.queryBegan(found);
        }
    }

    @Override
    public void endQuery(int target) {
        int slot = querySlot(target);
        if (slot < 0) {
            error(Gl.INVALID_ENUM);
            return;
        }
        Query found = queries[slot];
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        queries[slot] = null;
        found.active = false;
        if (slot == 1) {
            found.available = true;
        } else {
            renderer.queryEnded(found);
        }
    }

    @Override
    public int getQuery(int target, int name) {
        int slot = querySlot(target);
        if (slot < 0 || name != Gl.CURRENT_QUERY) {
            error(Gl.INVALID_ENUM);
            return 0;
        }
        Query found = queries[slot];
        return found != null && found.target == target ? (int) nameOf(found) : 0;
    }

    @Override
    public long getQueryParameter(int name, int parameter) {
        Query found = object(name, Query.class);
        if (found == null || found.active) {
            error(Gl.INVALID_OPERATION);
            return 0;
        }
        if (!found.available && commands.pending()) {
            commands.flush();
        }
        return switch (parameter) {
            case Gl.QUERY_RESULT -> found.result;
            case Gl.QUERY_RESULT_AVAILABLE -> found.available ? 1 : 0;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    // ---- sampler objects

    @Override
    public int createSampler() {
        return add(new Sampler());
    }

    @Override
    public void deleteSampler(int name) {
        Sampler found = object(name, Sampler.class);
        if (found == null) {
            return;
        }
        for (int unit = 0; unit < UNITS; unit++) {
            if (samplers[unit] == found) {
                samplers[unit] = null;
            }
        }
        objects.remove(name);
    }

    @Override
    public boolean isSampler(int name) {
        return object(name, Sampler.class) != null;
    }

    @Override
    public void bindSampler(int unit, int name) {
        if (unit < 0 || unit >= UNITS) {
            error(Gl.INVALID_VALUE);
            return;
        }
        Sampler found = name == 0 ? null : object(name, Sampler.class);
        if (name != 0 && found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        samplers[unit] = found;
    }

    @Override
    public void samplerParameteri(int name, int parameter, int value) {
        Sampler found = object(name, Sampler.class);
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        samplerParameter(found, parameter, value);
    }

    @Override
    public void samplerParameterf(int name, int parameter, float value) {
        Sampler found = object(name, Sampler.class);
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return;
        }
        samplerParameter(found, parameter, value);
    }

    @Override
    public double getSamplerParameter(int name, int parameter) {
        Sampler found = object(name, Sampler.class);
        if (found == null) {
            error(Gl.INVALID_OPERATION);
            return 0;
        }
        return samplerValue(found, parameter);
    }

    // ---- sync objects

    @Override
    public int fenceSync(int condition, int flags) {
        if (condition != Gl.SYNC_GPU_COMMANDS_COMPLETE || flags != 0) {
            error(condition != Gl.SYNC_GPU_COMMANDS_COMPLETE ? Gl.INVALID_ENUM
                    : Gl.INVALID_VALUE);
            return 0;
        }
        Sync sync = new Sync();
        commands.flush();
        Gpu.whenDone(commands.queue, () -> sync.signaled = true);
        return add(sync);
    }

    @Override
    public void deleteSync(int name) {
        if (object(name, Sync.class) != null) {
            objects.remove(name);
        } else if (name != 0) {
            error(Gl.INVALID_VALUE);
        }
    }

    @Override
    public boolean isSync(int name) {
        return object(name, Sync.class) != null;
    }

    @Override
    public int clientWaitSync(int name, int flags, long timeout) {
        Sync sync = object(name, Sync.class);
        if (sync == null) {
            error(Gl.INVALID_VALUE);
            return Gl.WAIT_FAILED;
        }
        if ((flags & Gl.SYNC_FLUSH_COMMANDS_BIT) != 0 && commands.pending()) {
            commands.flush();
        }
        return sync.signaled ? Gl.ALREADY_SIGNALED : Gl.TIMEOUT_EXPIRED;
    }

    @Override
    public void waitSync(int name, int flags, long timeout) {
        if (object(name, Sync.class) == null) {
            error(Gl.INVALID_VALUE);
        }
    }

    @Override
    public int getSyncParameter(int name, int parameter) {
        Sync sync = object(name, Sync.class);
        if (sync == null) {
            error(Gl.INVALID_VALUE);
            return 0;
        }
        return switch (parameter) {
            case Gl.OBJECT_TYPE -> Gl.SYNC_FENCE;
            case Gl.SYNC_STATUS -> sync.signaled ? Gl.SIGNALED : Gl.UNSIGNALED;
            case Gl.SYNC_CONDITION -> Gl.SYNC_GPU_COMMANDS_COMPLETE;
            case Gl.SYNC_FLAGS -> 0;
            default -> {
                error(Gl.INVALID_ENUM);
                yield 0;
            }
        };
    }

    // a view of a texture for sampling, cached per shape
    Handle sampleView(Texture texture, int dimension, boolean depthOnly, int base, int count) {
        int shape = dimension | (depthOnly ? 4 : 0) | base << 3 | count << 8;
        for (int at = 0; at < texture.sampled.size(); at++) {
            Handle view = texture.sampled.get(at);
            if (view.shape == shape) {
                return view;
            }
        }
        int layers = dimension == Type.DIM_CUBE ? 6 : dimension == Type.DIM_3D ? 1
                : texture.depth;
        Handle view = new Handle(Gpu.createView(texture.gpu, null, Renderer.DIMENSIONS[dimension],
                base, count, 0, layers, depthOnly ? "depth-only" : "all"));
        view.shape = shape;
        texture.sampled.add(view);
        return view;
    }

    // a single level and layer of a texture, for attachments and copies
    JSObject attachmentView(Texture texture, int level, int layer, String aspect) {
        boolean volume = texture.target == Gl.TEXTURE_3D;
        String key = "att" + level + "," + (volume ? 0 : layer) + aspect;
        JSObject view = texture.views.get(key);
        if (view == null) {
            view = Gpu.createView(texture.gpu, null, volume ? "3d" : "2d", level, 1,
                    volume ? 0 : layer, 1, aspect);
            texture.views.put(key, view);
        }
        return view;
    }

    static Int8Array bytes(byte[] data) {
        return JsArrays.bytes(data, data.length);
    }
}
