package org.lwjgl.opengl;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.EsWaits;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ByteOrder;

import dev.jayanpatel.flagon.lwjgl.internal.GLState;

public class GL33C extends GL32 {
    protected GL33C() {
    }

    public static final int GL_SRC1_COLOR = 0x88F9;
    public static final int GL_ONE_MINUS_SRC1_COLOR = 0x88FA;
    public static final int GL_ONE_MINUS_SRC1_ALPHA = 0x88FB;
    public static final int GL_MAX_DUAL_SOURCE_DRAW_BUFFERS = 0x88FC;
    public static final int GL_RGB10_A2UI = 0x906F;
    public static final int GL_TEXTURE_SWIZZLE_R = 0x8E42;
    public static final int GL_TEXTURE_SWIZZLE_G = 0x8E43;
    public static final int GL_TEXTURE_SWIZZLE_B = 0x8E44;
    public static final int GL_TEXTURE_SWIZZLE_A = 0x8E45;
    public static final int GL_TEXTURE_SWIZZLE_RGBA = 0x8E46;
    public static final int GL_TIME_ELAPSED = 0x88BF;
    public static final int GL_INT_2_10_10_10_REV = 0x8D9F;

    public static final int GL_VERTEX_ATTRIB_ARRAY_DIVISOR = 0x88FE;
    public static final int GL_TIMESTAMP = 0x8E28;
    public static final int GL_SAMPLER_BINDING = 0x8919;
    public static final int GL_ANY_SAMPLES_PASSED = 0x8C2F;
    public static void glVertexAttribDivisor(int index, int divisor) {
        if (divisor < 0) {
            throw new IllegalArgumentException(
                    "glVertexAttribDivisor: divisor must not be negative: " + divisor);
        }
        GLState.get().attributes().slot(index).setDivisor(divisor);
    }

    public static int glGenSamplers() {
        return es().createSampler();
    }

    public static void glGenSamplers(IntBuffer samplers) {
        for (int i = samplers.position(); i < samplers.limit(); i++) {
            samplers.put(i, glGenSamplers());
        }
    }

    public static void glDeleteSamplers(int sampler) {
        es().deleteSampler(sampler);
    }

    public static void glDeleteSamplers(IntBuffer samplers) {
        for (int i = samplers.position(); i < samplers.limit(); i++) {
            glDeleteSamplers(samplers.get(i));
        }
    }

    public static boolean glIsSampler(int sampler) {
        return es().isSampler(sampler);
    }

    public static void glBindSampler(int unit, int sampler) {
        es().bindSampler(unit, sampler);
    }

    public static void glSamplerParameteri(int sampler, int pname, int param) {
        es().samplerParameteri(sampler, pname, param);
    }

    public static void glSamplerParameterf(int sampler, int pname, float param) {
        es().samplerParameterf(sampler, pname, param);
    }

    public static void glSamplerParameteriv(int sampler, int pname, IntBuffer params) {
        glSamplerParameteri(sampler, pname, params.get(params.position()));
    }

    public static void glSamplerParameterfv(int sampler, int pname, FloatBuffer params) {
        glSamplerParameterf(sampler, pname, params.get(params.position()));
    }

    public static void glSamplerParameterIiv(int sampler, int pname, IntBuffer params) {
        glSamplerParameteriv(sampler, pname, params);
    }

    public static void glSamplerParameterIuiv(int sampler, int pname, IntBuffer params) {
        glSamplerParameteriv(sampler, pname, params);
    }

    public static int glGetSamplerParameteri(int sampler, int pname) {
        return (int) es().getSamplerParameter(sampler, pname);
    }

    public static float glGetSamplerParameterf(int sampler, int pname) {
        return (float) es().getSamplerParameter(sampler, pname);
    }

    public static void glGetSamplerParameteriv(int sampler, int pname, IntBuffer params) {
        params.put(params.position(), glGetSamplerParameteri(sampler, pname));
    }

    public static void glGetSamplerParameterfv(int sampler, int pname, FloatBuffer params) {
        params.put(params.position(), glGetSamplerParameterf(sampler, pname));
    }

    public static int glGetSamplerParameterIi(int sampler, int pname) {
        return glGetSamplerParameteri(sampler, pname);
    }

    public static void glGetSamplerParameterIiv(int sampler, int pname, IntBuffer params) {
        glGetSamplerParameteriv(sampler, pname, params);
    }

    public static int glGetSamplerParameterIui(int sampler, int pname) {
        return glGetSamplerParameteri(sampler, pname);
    }

    public static void glGetSamplerParameterIuiv(int sampler, int pname, IntBuffer params) {
        glGetSamplerParameteriv(sampler, pname, params);
    }

    public static void glQueryCounter(int id, int target) {
        if (target != GL_TIMESTAMP) {
            throw new IllegalArgumentException(
                    "glQueryCounter takes GL_TIMESTAMP, got 0x" + Integer.toHexString(target));
        }
        EsWaits.stamp(id);
    }

    public static long glGetQueryObjecti64(int id, int pname) {
        return EsWaits.queryResult(es(), id, pname);
    }

    public static void glGetQueryObjecti64v(int id, int pname, LongBuffer params) {
        params.put(params.position(), glGetQueryObjecti64(id, pname));
    }

    public static long glGetQueryObjectui64(int id, int pname) {
        return glGetQueryObjecti64(id, pname);
    }

    public static void glGetQueryObjectui64v(int id, int pname, LongBuffer params) {
        glGetQueryObjecti64v(id, pname, params);
    }

    public static void glGenSamplers(int[] samplers) {
        glGenSamplers(GLViews.of(samplers));
    }

    public static void glDeleteSamplers(int[] samplers) {
        glDeleteSamplers(GLViews.of(samplers));
    }

    public static void glSamplerParameteriv(int sampler, int pname, int[] params) {
        glSamplerParameteriv(sampler, pname, GLViews.of(params));
    }

    public static void glSamplerParameterfv(int sampler, int pname, float[] params) {
        glSamplerParameterfv(sampler, pname, GLViews.of(params));
    }

    public static void glSamplerParameterIiv(int sampler, int pname, int[] params) {
        glSamplerParameterIiv(sampler, pname, GLViews.of(params));
    }

    public static void glSamplerParameterIuiv(int sampler, int pname, int[] params) {
        glSamplerParameterIuiv(sampler, pname, GLViews.of(params));
    }

    public static void glGetSamplerParameteriv(int sampler, int pname, int[] params) {
        glGetSamplerParameteriv(sampler, pname, GLViews.of(params));
    }

    public static void glGetSamplerParameterfv(int sampler, int pname, float[] params) {
        glGetSamplerParameterfv(sampler, pname, GLViews.of(params));
    }

    public static void glGetSamplerParameterIiv(int sampler, int pname, int[] params) {
        glGetSamplerParameterIiv(sampler, pname, GLViews.of(params));
    }

    public static void glGetSamplerParameterIuiv(int sampler, int pname, int[] params) {
        glGetSamplerParameterIuiv(sampler, pname, GLViews.of(params));
    }

    public static void glGetQueryObjecti64v(int id, int pname, long[] params) {
        glGetQueryObjecti64v(id, pname, GLViews.of(params));
    }

    public static void glGetQueryObjectui64v(int id, int pname, long[] params) {
        glGetQueryObjectui64v(id, pname, GLViews.of(params));
    }

    public static void glGetQueryObjecti64v(int id, int pname, long params) {
        Addresses.bytes(params, 8).order(ByteOrder.nativeOrder())
                .putLong(0, glGetQueryObjecti64(id, pname));
    }

    public static void glGetQueryObjectui64v(int id, int pname, long params) {
        glGetQueryObjecti64v(id, pname, params);
    }
}
