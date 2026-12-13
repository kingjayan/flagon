package org.lwjgl.opengl;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.MappedBuffers;
import dev.jayanpatel.flagon.lwjgl.internal.Framebuffers;
import dev.jayanpatel.flagon.lwjgl.internal.GLEnums;
import dev.jayanpatel.flagon.lwjgl.internal.GLState;
import dev.jayanpatel.flagon.platform.graphics.AttributeType;
import dev.jayanpatel.flagon.platform.graphics.BufferTarget;
import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;
import dev.jayanpatel.flagon.platform.graphics.GraphicsInfo;

import java.nio.IntBuffer;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

public class GL30C extends GL21 {
    protected GL30C() {
    }

    public static final int GL_CONTEXT_FLAG_FORWARD_COMPATIBLE_BIT = 0x1;
    public static final int GL_COMPARE_REF_TO_TEXTURE = 0x884E;
    public static final int GL_CLIP_DISTANCE0 = 0x3000;
    public static final int GL_CLIP_DISTANCE1 = 0x3001;
    public static final int GL_CLIP_DISTANCE2 = 0x3002;
    public static final int GL_CLIP_DISTANCE3 = 0x3003;
    public static final int GL_CLIP_DISTANCE4 = 0x3004;
    public static final int GL_CLIP_DISTANCE5 = 0x3005;
    public static final int GL_CLIP_DISTANCE6 = 0x3006;
    public static final int GL_CLIP_DISTANCE7 = 0x3007;
    public static final int GL_MAX_CLIP_DISTANCES = 0xD32;
    public static final int GL_MAX_VARYING_COMPONENTS = 0x8B4B;
    public static final int GL_VERTEX_ATTRIB_ARRAY_INTEGER = 0x88FD;
    public static final int GL_SAMPLER_1D_ARRAY = 0x8DC0;
    public static final int GL_SAMPLER_2D_ARRAY = 0x8DC1;
    public static final int GL_SAMPLER_1D_ARRAY_SHADOW = 0x8DC3;
    public static final int GL_SAMPLER_2D_ARRAY_SHADOW = 0x8DC4;
    public static final int GL_SAMPLER_CUBE_SHADOW = 0x8DC5;
    public static final int GL_UNSIGNED_INT_VEC2 = 0x8DC6;
    public static final int GL_UNSIGNED_INT_VEC3 = 0x8DC7;
    public static final int GL_UNSIGNED_INT_VEC4 = 0x8DC8;
    public static final int GL_INT_SAMPLER_1D = 0x8DC9;
    public static final int GL_INT_SAMPLER_2D = 0x8DCA;
    public static final int GL_INT_SAMPLER_3D = 0x8DCB;
    public static final int GL_INT_SAMPLER_CUBE = 0x8DCC;
    public static final int GL_INT_SAMPLER_1D_ARRAY = 0x8DCE;
    public static final int GL_INT_SAMPLER_2D_ARRAY = 0x8DCF;
    public static final int GL_UNSIGNED_INT_SAMPLER_1D = 0x8DD1;
    public static final int GL_UNSIGNED_INT_SAMPLER_2D = 0x8DD2;
    public static final int GL_UNSIGNED_INT_SAMPLER_3D = 0x8DD3;
    public static final int GL_UNSIGNED_INT_SAMPLER_CUBE = 0x8DD4;
    public static final int GL_UNSIGNED_INT_SAMPLER_1D_ARRAY = 0x8DD6;
    public static final int GL_UNSIGNED_INT_SAMPLER_2D_ARRAY = 0x8DD7;
    public static final int GL_MIN_PROGRAM_TEXEL_OFFSET = 0x8904;
    public static final int GL_MAX_PROGRAM_TEXEL_OFFSET = 0x8905;
    public static final int GL_QUERY_WAIT = 0x8E13;
    public static final int GL_QUERY_NO_WAIT = 0x8E14;
    public static final int GL_QUERY_BY_REGION_WAIT = 0x8E15;
    public static final int GL_QUERY_BY_REGION_NO_WAIT = 0x8E16;
    public static final int GL_MAP_READ_BIT = 0x1;
    public static final int GL_MAP_WRITE_BIT = 0x2;
    public static final int GL_MAP_INVALIDATE_RANGE_BIT = 0x4;
    public static final int GL_MAP_INVALIDATE_BUFFER_BIT = 0x8;
    public static final int GL_MAP_FLUSH_EXPLICIT_BIT = 0x10;
    public static final int GL_MAP_UNSYNCHRONIZED_BIT = 0x20;
    public static final int GL_BUFFER_ACCESS_FLAGS = 0x911F;
    public static final int GL_BUFFER_MAP_LENGTH = 0x9120;
    public static final int GL_BUFFER_MAP_OFFSET = 0x9121;
    public static final int GL_CLAMP_READ_COLOR = 0x891C;
    public static final int GL_FIXED_ONLY = 0x891D;
    public static final int GL_DEPTH_COMPONENT32F = 0x8CAC;
    public static final int GL_DEPTH32F_STENCIL8 = 0x8CAD;
    public static final int GL_FLOAT_32_UNSIGNED_INT_24_8_REV = 0x8DAD;
    public static final int GL_TEXTURE_RED_TYPE = 0x8C10;
    public static final int GL_TEXTURE_GREEN_TYPE = 0x8C11;
    public static final int GL_TEXTURE_BLUE_TYPE = 0x8C12;
    public static final int GL_TEXTURE_ALPHA_TYPE = 0x8C13;
    public static final int GL_TEXTURE_DEPTH_TYPE = 0x8C16;
    public static final int GL_UNSIGNED_NORMALIZED = 0x8C17;
    public static final int GL_RGB32F = 0x8815;
    public static final int GL_RGB16F = 0x881B;
    public static final int GL_R11F_G11F_B10F = 0x8C3A;
    public static final int GL_UNSIGNED_INT_10F_11F_11F_REV = 0x8C3B;
    public static final int GL_RGB9_E5 = 0x8C3D;
    public static final int GL_UNSIGNED_INT_5_9_9_9_REV = 0x8C3E;
    public static final int GL_TEXTURE_SHARED_SIZE = 0x8C3F;
    public static final int GL_STENCIL_INDEX1 = 0x8D46;
    public static final int GL_STENCIL_INDEX4 = 0x8D47;
    public static final int GL_STENCIL_INDEX16 = 0x8D49;
    public static final int GL_RENDERBUFFER_WIDTH = 0x8D42;
    public static final int GL_RENDERBUFFER_HEIGHT = 0x8D43;
    public static final int GL_RENDERBUFFER_INTERNAL_FORMAT = 0x8D44;
    public static final int GL_RENDERBUFFER_RED_SIZE = 0x8D50;
    public static final int GL_RENDERBUFFER_GREEN_SIZE = 0x8D51;
    public static final int GL_RENDERBUFFER_BLUE_SIZE = 0x8D52;
    public static final int GL_RENDERBUFFER_ALPHA_SIZE = 0x8D53;
    public static final int GL_RENDERBUFFER_DEPTH_SIZE = 0x8D54;
    public static final int GL_RENDERBUFFER_STENCIL_SIZE = 0x8D55;
    public static final int GL_RENDERBUFFER_SAMPLES = 0x8CAB;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE = 0x8CD0;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME = 0x8CD1;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_TEXTURE_LEVEL = 0x8CD2;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_TEXTURE_CUBE_MAP_FACE = 0x8CD3;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_TEXTURE_LAYER = 0x8CD4;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_COLOR_ENCODING = 0x8210;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_COMPONENT_TYPE = 0x8211;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_RED_SIZE = 0x8212;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_GREEN_SIZE = 0x8213;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_BLUE_SIZE = 0x8214;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_ALPHA_SIZE = 0x8215;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_DEPTH_SIZE = 0x8216;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_STENCIL_SIZE = 0x8217;
    public static final int GL_FRAMEBUFFER_DEFAULT = 0x8218;
    public static final int GL_COLOR_ATTACHMENT1 = 0x8CE1;
    public static final int GL_COLOR_ATTACHMENT2 = 0x8CE2;
    public static final int GL_COLOR_ATTACHMENT3 = 0x8CE3;
    public static final int GL_COLOR_ATTACHMENT4 = 0x8CE4;
    public static final int GL_COLOR_ATTACHMENT5 = 0x8CE5;
    public static final int GL_COLOR_ATTACHMENT6 = 0x8CE6;
    public static final int GL_COLOR_ATTACHMENT7 = 0x8CE7;
    public static final int GL_COLOR_ATTACHMENT8 = 0x8CE8;
    public static final int GL_COLOR_ATTACHMENT9 = 0x8CE9;
    public static final int GL_COLOR_ATTACHMENT10 = 0x8CEA;
    public static final int GL_COLOR_ATTACHMENT11 = 0x8CEB;
    public static final int GL_COLOR_ATTACHMENT12 = 0x8CEC;
    public static final int GL_COLOR_ATTACHMENT13 = 0x8CED;
    public static final int GL_COLOR_ATTACHMENT14 = 0x8CEE;
    public static final int GL_COLOR_ATTACHMENT15 = 0x8CEF;
    public static final int GL_COLOR_ATTACHMENT16 = 0x8CF0;
    public static final int GL_COLOR_ATTACHMENT17 = 0x8CF1;
    public static final int GL_COLOR_ATTACHMENT18 = 0x8CF2;
    public static final int GL_COLOR_ATTACHMENT19 = 0x8CF3;
    public static final int GL_COLOR_ATTACHMENT20 = 0x8CF4;
    public static final int GL_COLOR_ATTACHMENT21 = 0x8CF5;
    public static final int GL_COLOR_ATTACHMENT22 = 0x8CF6;
    public static final int GL_COLOR_ATTACHMENT23 = 0x8CF7;
    public static final int GL_COLOR_ATTACHMENT24 = 0x8CF8;
    public static final int GL_COLOR_ATTACHMENT25 = 0x8CF9;
    public static final int GL_COLOR_ATTACHMENT26 = 0x8CFA;
    public static final int GL_COLOR_ATTACHMENT27 = 0x8CFB;
    public static final int GL_COLOR_ATTACHMENT28 = 0x8CFC;
    public static final int GL_COLOR_ATTACHMENT29 = 0x8CFD;
    public static final int GL_COLOR_ATTACHMENT30 = 0x8CFE;
    public static final int GL_COLOR_ATTACHMENT31 = 0x8CFF;
    public static final int GL_MAX_SAMPLES = 0x8D57;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_DRAW_BUFFER = 0x8CDB;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_READ_BUFFER = 0x8CDC;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = 0x8D56;
    public static final int GL_FRAMEBUFFER_UNDEFINED = 0x8219;
    public static final int GL_DRAW_FRAMEBUFFER_BINDING = 0x8CA6;
    public static final int GL_READ_FRAMEBUFFER_BINDING = 0x8CAA;
    public static final int GL_RENDERBUFFER_BINDING = 0x8CA7;
    public static final int GL_MAX_COLOR_ATTACHMENTS = 0x8CDF;
    public static final int GL_MAX_RENDERBUFFER_SIZE = 0x84E8;
    public static final int GL_UNSIGNED_INT_24_8 = 0x84FA;
    public static final int GL_TEXTURE_STENCIL_SIZE = 0x88F1;
    public static final int GL_RGBA32UI = 0x8D70;
    public static final int GL_RGB32UI = 0x8D71;
    public static final int GL_RGBA16UI = 0x8D76;
    public static final int GL_RGB16UI = 0x8D77;
    public static final int GL_RGBA8UI = 0x8D7C;
    public static final int GL_RGB8UI = 0x8D7D;
    public static final int GL_RGBA32I = 0x8D82;
    public static final int GL_RGB32I = 0x8D83;
    public static final int GL_RGBA16I = 0x8D88;
    public static final int GL_RGB16I = 0x8D89;
    public static final int GL_RGBA8I = 0x8D8E;
    public static final int GL_RGB8I = 0x8D8F;
    public static final int GL_RED_INTEGER = 0x8D94;
    public static final int GL_GREEN_INTEGER = 0x8D95;
    public static final int GL_BLUE_INTEGER = 0x8D96;
    public static final int GL_RGB_INTEGER = 0x8D98;
    public static final int GL_RGBA_INTEGER = 0x8D99;
    public static final int GL_BGR_INTEGER = 0x8D9A;
    public static final int GL_BGRA_INTEGER = 0x8D9B;
    public static final int GL_TEXTURE_1D_ARRAY = 0x8C18;
    public static final int GL_TEXTURE_2D_ARRAY = 0x8C1A;
    public static final int GL_PROXY_TEXTURE_2D_ARRAY = 0x8C1B;
    public static final int GL_PROXY_TEXTURE_1D_ARRAY = 0x8C19;
    public static final int GL_TEXTURE_BINDING_1D_ARRAY = 0x8C1C;
    public static final int GL_TEXTURE_BINDING_2D_ARRAY = 0x8C1D;
    public static final int GL_MAX_ARRAY_TEXTURE_LAYERS = 0x88FF;
    public static final int GL_COMPRESSED_RED_RGTC1 = 0x8DBB;
    public static final int GL_COMPRESSED_SIGNED_RED_RGTC1 = 0x8DBC;
    public static final int GL_COMPRESSED_RG_RGTC2 = 0x8DBD;
    public static final int GL_COMPRESSED_SIGNED_RG_RGTC2 = 0x8DBE;
    public static final int GL_R16 = 0x822A;
    public static final int GL_RG16 = 0x822C;
    public static final int GL_R16F = 0x822D;
    public static final int GL_R32F = 0x822E;
    public static final int GL_RG16F = 0x822F;
    public static final int GL_RG32F = 0x8230;
    public static final int GL_R8I = 0x8231;
    public static final int GL_R8UI = 0x8232;
    public static final int GL_R16I = 0x8233;
    public static final int GL_R16UI = 0x8234;
    public static final int GL_R32I = 0x8235;
    public static final int GL_R32UI = 0x8236;
    public static final int GL_RG8I = 0x8237;
    public static final int GL_RG8UI = 0x8238;
    public static final int GL_RG16I = 0x8239;
    public static final int GL_RG16UI = 0x823A;
    public static final int GL_RG32I = 0x823B;
    public static final int GL_RG32UI = 0x823C;
    public static final int GL_RG = 0x8227;
    public static final int GL_COMPRESSED_RED = 0x8225;
    public static final int GL_COMPRESSED_RG = 0x8226;
    public static final int GL_RG_INTEGER = 0x8228;
    public static final int GL_TRANSFORM_FEEDBACK_BUFFER = 0x8C8E;
    public static final int GL_TRANSFORM_FEEDBACK_BUFFER_START = 0x8C84;
    public static final int GL_TRANSFORM_FEEDBACK_BUFFER_SIZE = 0x8C85;
    public static final int GL_TRANSFORM_FEEDBACK_BUFFER_BINDING = 0x8C8F;
    public static final int GL_INTERLEAVED_ATTRIBS = 0x8C8C;
    public static final int GL_SEPARATE_ATTRIBS = 0x8C8D;
    public static final int GL_PRIMITIVES_GENERATED = 0x8C87;
    public static final int GL_TRANSFORM_FEEDBACK_PRIMITIVES_WRITTEN = 0x8C88;
    public static final int GL_RASTERIZER_DISCARD = 0x8C89;
    public static final int GL_MAX_TRANSFORM_FEEDBACK_INTERLEAVED_COMPONENTS = 0x8C8A;
    public static final int GL_MAX_TRANSFORM_FEEDBACK_SEPARATE_ATTRIBS = 0x8C8B;
    public static final int GL_MAX_TRANSFORM_FEEDBACK_SEPARATE_COMPONENTS = 0x8C80;
    public static final int GL_TRANSFORM_FEEDBACK_VARYINGS = 0x8C83;
    public static final int GL_TRANSFORM_FEEDBACK_BUFFER_MODE = 0x8C7F;
    public static final int GL_TRANSFORM_FEEDBACK_VARYING_MAX_LENGTH = 0x8C76;
    public static final int GL_FRAMEBUFFER_SRGB = 0x8DB9;

    public static final int GL_MAJOR_VERSION = 0x821B;
    public static final int GL_MINOR_VERSION = 0x821C;
    public static final int GL_NUM_EXTENSIONS = 0x821D;
    public static final int GL_CONTEXT_FLAGS = 0x821E;
    public static final int GL_CONTEXT_CORE_PROFILE_BIT = 0x00000001;
    public static final int GL_CONTEXT_COMPATIBILITY_PROFILE_BIT = 0x00000002;
    public static final int GL_VERTEX_ARRAY_BINDING = 0x85B5;
    public static final int GL_EXTENSIONS = 0x1F03;
    public static final int GL_TEXTURE_2D = 0x0DE1;
    public static final int GL_FRAMEBUFFER = 0x8D40;
    public static final int GL_READ_FRAMEBUFFER = 0x8CA8;
    public static final int GL_DRAW_FRAMEBUFFER = 0x8CA9;
    public static final int GL_RENDERBUFFER = 0x8D41;
    public static final int GL_FRAMEBUFFER_BINDING = 0x8CA6;
    public static final int GL_COLOR_ATTACHMENT0 = 0x8CE0;
    public static final int GL_DEPTH_ATTACHMENT = 0x8D00;
    public static final int GL_STENCIL_ATTACHMENT = 0x8D20;
    public static final int GL_DEPTH_STENCIL_ATTACHMENT = 0x821A;
    public static final int GL_FRAMEBUFFER_COMPLETE = 0x8CD5;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = 0x8CD6;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = 0x8CD7;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_DIMENSIONS = 0x8CD9;
    public static final int GL_FRAMEBUFFER_UNSUPPORTED = 0x8CDD;
    public static final int GL_DEPTH_COMPONENT = 0x1902;
    public static final int GL_DEPTH_STENCIL = 0x84F9;
    public static final int GL_DEPTH_COMPONENT16 = 0x81A5;
    public static final int GL_DEPTH_COMPONENT24 = 0x81A6;
    public static final int GL_DEPTH24_STENCIL8 = 0x88F0;
    public static final int GL_RGBA8 = 0x8058;
    public static final int GL_STENCIL_INDEX8 = 0x8D48;
    public static final int GL_RGBA32F = 0x8814;
    public static final int GL_RGBA16F = 0x881A;
    public static final int GL_R8 = 0x8229;
    public static final int GL_RG8 = 0x822B;
    public static final int GL_HALF_FLOAT = 0x140B;
    public static int glGenFramebuffers() {
        return Framebuffers.create();
    }
    public static void glGenFramebuffers(IntBuffer framebuffers) {
        Framebuffers.createInto(framebuffers);
    }
    public static void glBindFramebuffer(int target, int framebuffer) {
        Framebuffers.bind(target, framebuffer, "glBindFramebuffer");
    }
    public static void glDeleteFramebuffers(int framebuffer) {
        Framebuffers.delete(framebuffer);
    }
    public static void glDeleteFramebuffers(IntBuffer framebuffers) {
        Framebuffers.deleteAll(framebuffers);
    }
    public static boolean glIsFramebuffer(int framebuffer) {
        return Framebuffers.isFramebuffer(framebuffer);
    }
    public static void glFramebufferTexture2D(int target, int attachment, int textureTarget,
                                              int texture, int level) {
        Framebuffers.attachTexture(target, attachment, textureTarget, texture, level,
                "glFramebufferTexture2D");
    }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbufferTarget,
                                                 int renderbuffer) {
        Framebuffers.attachRenderbuffer(target, attachment, renderbufferTarget, renderbuffer,
                "glFramebufferRenderbuffer");
    }
    public static int glCheckFramebufferStatus(int target) {
        return Framebuffers.status(target, "glCheckFramebufferStatus");
    }
    public static int glGenRenderbuffers() {
        return Framebuffers.createRenderbuffer();
    }
    public static void glGenRenderbuffers(IntBuffer renderbuffers) {
        Framebuffers.createRenderbuffersInto(renderbuffers);
    }
    public static void glBindRenderbuffer(int target, int renderbuffer) {
        Framebuffers.bindRenderbuffer(target, renderbuffer, "glBindRenderbuffer");
    }
    public static void glDeleteRenderbuffers(int renderbuffer) {
        Framebuffers.deleteRenderbuffer(renderbuffer);
    }
    public static void glDeleteRenderbuffers(IntBuffer renderbuffers) {
        Framebuffers.deleteRenderbuffers(renderbuffers);
    }
    public static void glRenderbufferStorage(int target, int format, int width, int height) {
        Framebuffers.renderbufferStorage(target, format, width, height, "glRenderbufferStorage");
    }
    public static void glGenerateMipmap(int target) {
        if (target == GL_TEXTURE_CUBE_MAP) {
            es().generateMipmap(target);
            return;
        }
        if (target != GL_TEXTURE_2D) {
            throw new UnsupportedOperationException(
                    "glGenerateMipmap emulates GL_TEXTURE_2D and GL_TEXTURE_CUBE_MAP only, got 0x"
                            + Integer.toHexString(target));
        }
        GLState.get().device().generateMipmap();
    }
    public static int glGenVertexArrays() {
        return GLState.get().createVertexArray();
    }
    public static void glGenVertexArrays(IntBuffer arrays) {
        for (int i = arrays.position(); i < arrays.limit(); i++) {
            arrays.put(i, glGenVertexArrays());
        }
    }
    public static void glBindVertexArray(int array) {
        GLState.get().bindVertexArray(array);
    }
    public static void glDeleteVertexArrays(int array) {
        GLState.get().deleteVertexArray(array);
    }
    public static void glDeleteVertexArrays(IntBuffer arrays) {
        for (int i = arrays.position(); i < arrays.limit(); i++) {
            glDeleteVertexArrays(arrays.get(i));
        }
    }
    public static boolean glIsVertexArray(int array) {
        return array != 0 && GLState.get().boundVertexArray() == array;
    }
    public static String glGetStringi(int name, int index) {
        if (name != GL_EXTENSIONS) {
            throw new UnsupportedOperationException(
                    "glGetStringi emulates GL_EXTENSIONS only, got 0x" + Integer.toHexString(name));
        }
        String[] extensions = extensions();
        if (index < 0 || index >= extensions.length) {
            throw new IndexOutOfBoundsException(
                    "extension " + index + " of " + extensions.length);
        }
        return extensions[index];
    }
    public static int glGetInteger(int name) {
        return switch (name) {
            case GL_MAJOR_VERSION -> 3;
            case GL_MINOR_VERSION -> 2;
            case GL_NUM_EXTENSIONS -> extensions().length;
            case GL_CONTEXT_FLAGS -> 0;
            case GL_VERTEX_ARRAY_BINDING -> GLState.get().boundVertexArray();
            case GL_FRAMEBUFFER_BINDING -> GLState.get().boundFramebuffer();
            case GL_MAX_DRAW_BUFFERS, GL_MAX_COLOR_ATTACHMENTS, GL_MAX_SAMPLES,
                 GL_MAX_RENDERBUFFER_SIZE, GL31C.GL_MAX_UNIFORM_BUFFER_BINDINGS,
                 GL31C.GL_MAX_UNIFORM_BLOCK_SIZE, GL31C.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT ->
                    (int) es().getParameter(name)[0];
            default -> GL11C.glGetInteger(name);
        };
    }
    public static int glGetIntegeri(int name, int index) {
        return glGetInteger(name);
    }
    public static void glBindFragDataLocation(int program, int colorNumber, CharSequence name) {
        if (colorNumber != 0) {
            throw new UnsupportedOperationException(
                    "glBindFragDataLocation can only bind colour 0; webgl2 draws to one colour "
                            + "buffer here, and the shader declares its own location");
        }
    }
    public static void glVertexAttribIPointer(int index, int size, int type, int stride,
                                              long offset) {
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("glVertexAttribIPointer: offset out of range: "
                    + offset);
        }
        GLState state = GLState.get();
        int buffer = state.boundBuffer(BufferTarget.ARRAY);
        if (buffer == GraphicsDevice.NO_BUFFER) {
            throw new UnsupportedOperationException(
                    "glVertexAttribIPointer was given an offset with no GL_ARRAY_BUFFER bound; the "
                            + "core profile has no client-side arrays");
        }
        AttributeType component = GLEnums.integerAttributeType(type, "glVertexAttribIPointer");
        state.attributes().slot(index)
                .pointAtIntegers(buffer, (int) offset, size, component, stride);
    }
    static String[] extensions() {
        String reported = GLState.get().device().information(GraphicsInfo.EXTENSIONS);
        if (reported == null || reported.isBlank()) {
            return new String[0];
        }
        return reported.trim().split("\\s+");
    }

    public static void glUniform1uiv(int location, int[] value) {
        glUniform1uiv(location, GLViews.of(value));
    }

    public static void glUniform2uiv(int location, int[] value) {
        glUniform2uiv(location, GLViews.of(value));
    }

    public static void glUniform3uiv(int location, int[] value) {
        glUniform3uiv(location, GLViews.of(value));
    }

    public static void glUniform4uiv(int location, int[] value) {
        glUniform4uiv(location, GLViews.of(value));
    }

    public static void glDeleteRenderbuffers(int[] renderbuffers) {
        glDeleteRenderbuffers(GLViews.of(renderbuffers));
    }

    public static void glGenRenderbuffers(int[] renderbuffers) {
        glGenRenderbuffers(GLViews.of(renderbuffers));
    }

    public static void glDeleteFramebuffers(int[] framebuffers) {
        glDeleteFramebuffers(GLViews.of(framebuffers));
    }

    public static void glGenFramebuffers(int[] framebuffers) {
        glGenFramebuffers(GLViews.of(framebuffers));
    }

    public static void glDeleteVertexArrays(int[] arrays) {
        glDeleteVertexArrays(GLViews.of(arrays));
    }

    public static void glGenVertexArrays(int[] arrays) {
        glGenVertexArrays(GLViews.of(arrays));
    }

    public static void glBindFragDataLocation(int program, int colorNumber, ByteBuffer name) {
        glBindFragDataLocation(program, colorNumber, text(name));
    }

    public static void glVertexAttribIPointer(int index, int size, int type, int stride,
                                              ByteBuffer pointer) {
        pointAtIntegers(index, size, type, stride, pointer);
    }

    public static void glVertexAttribIPointer(int index, int size, int type, int stride,
                                              ShortBuffer pointer) {
        pointAtIntegers(index, size, type, stride, pointer);
    }

    public static void glVertexAttribIPointer(int index, int size, int type, int stride,
                                              IntBuffer pointer) {
        pointAtIntegers(index, size, type, stride, pointer);
    }

    private static void pointAtIntegers(int index, int size, int type, int stride,
                                        Buffer pointer) {
        attribute(index).pointAtIntegers(pointer, size,
                GLEnums.integerAttributeType(type, "glVertexAttribIPointer"), stride);
    }

    public static void glBindBufferBase(int target, int index, int buffer) {
        device().es().bindBufferBase(target, index, buffer);
    }

    public static void glBindBufferRange(int target, int index, int buffer, long offset,
                                         long size) {
        device().es().bindBufferRange(target, index, buffer, offset, size);
    }

    public static void glClearBufferiv(int buffer, int drawbuffer, IntBuffer value) {
        device().es().clearBufferiv(buffer, drawbuffer, ints(value));
    }

    public static void glClearBufferuiv(int buffer, int drawbuffer, IntBuffer value) {
        device().es().clearBufferuiv(buffer, drawbuffer, ints(value));
    }

    public static void glClearBufferfv(int buffer, int drawbuffer, FloatBuffer value) {
        float[] values = new float[value.remaining()];
        value.duplicate().get(values);
        device().es().clearBufferfv(buffer, drawbuffer, values);
    }

    public static void glClearBufferfi(int buffer, int drawbuffer, float depth, int stencil) {
        device().es().clearBufferfi(buffer, drawbuffer, depth, stencil);
    }

    private static int[] ints(IntBuffer values) {
        int[] read = new int[values.remaining()];
        values.duplicate().get(read);
        return read;
    }

    public static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0,
                                         int dstY0, int dstX1, int dstY1, int mask,
                                         int filter) {
        device().es().blitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1,
                mask, filter);
    }

    public static void glRenderbufferStorageMultisample(int target, int samples,
                                                        int internalformat, int width,
                                                        int height) {
        device().es().renderbufferStorageMultisample(target, samples, internalformat, width,
                height);
    }

    public static ByteBuffer glMapBufferRange(int target, long offset, long length, int access) {
        return MappedBuffers.map(device().es(), bound(target), offset, length, access);
    }

    public static ByteBuffer glMapBufferRange(int target, long offset, long length, int access,
                                              ByteBuffer old_buffer) {
        return glMapBufferRange(target, offset, length, access);
    }

    public static long nglMapBufferRange(int target, long offset, long length, int access) {
        ByteBuffer mapped = glMapBufferRange(target, offset, length, access);
        return mapped == null ? 0L : Addresses.of(mapped);
    }

    // webgl 2 keeps one mask and one blend switch for every draw buffer; buffer 0 sets them
    public static void glColorMaski(int buffer, boolean red, boolean green, boolean blue,
                                    boolean alpha) {
        if (buffer == 0) {
            glColorMask(red, green, blue, alpha);
        }
    }

    public static void glEnablei(int target, int index) {
        if (index == 0) {
            glEnable(target);
        }
    }

    public static void glDisablei(int target, int index) {
        if (index == 0) {
            glDisable(target);
        }
    }

    public static void glFlushMappedBufferRange(int target, long offset, long length) {
        MappedBuffers.flush(device().es(), bound(target), offset, length);
    }

    public static void glGetIntegeri_v(int target, int index, IntBuffer data) {
        data.put(data.position(), glGetIntegeri(target, index));
    }

    public static void glUniform1ui(int location, int v0) {
        device().uniformUnsignedInts(location, 1, new int[] {v0}, 1);
    }

    public static void glUniform2ui(int location, int v0, int v1) {
        device().uniformUnsignedInts(location, 2, new int[] {v0, v1}, 1);
    }

    public static void glUniform3ui(int location, int v0, int v1, int v2) {
        device().uniformUnsignedInts(location, 3, new int[] {v0, v1, v2}, 1);
    }

    public static void glUniform4ui(int location, int v0, int v1, int v2, int v3) {
        device().uniformUnsignedInts(location, 4, new int[] {v0, v1, v2, v3}, 1);
    }

    public static void glUniform1uiv(int location, IntBuffer value) {
        unsigned(location, 1, value);
    }

    public static void glUniform2uiv(int location, IntBuffer value) {
        unsigned(location, 2, value);
    }

    public static void glUniform3uiv(int location, IntBuffer value) {
        unsigned(location, 3, value);
    }

    public static void glUniform4uiv(int location, IntBuffer value) {
        unsigned(location, 4, value);
    }

    private static void unsigned(int location, int components, IntBuffer value) {
        int[] values = ints(value);
        device().uniformUnsignedInts(location, components, values, values.length / components);
    }

    public static void glClearBufferiv(int buffer, int drawbuffer, int[] value) {
        glClearBufferiv(buffer, drawbuffer, GLViews.of(value));
    }

    public static void glClearBufferuiv(int buffer, int drawbuffer, int[] value) {
        glClearBufferuiv(buffer, drawbuffer, GLViews.of(value));
    }

    public static void glClearBufferfv(int buffer, int drawbuffer, float[] value) {
        glClearBufferfv(buffer, drawbuffer, GLViews.of(value));
    }

    public static void glGetIntegeri_v(int target, int index, int[] data) {
        glGetIntegeri_v(target, index, GLViews.of(data));
    }
}
