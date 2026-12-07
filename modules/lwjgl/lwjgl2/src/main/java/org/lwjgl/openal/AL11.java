package org.lwjgl.openal;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public class AL11 extends AL10 {
    public static final int AL_SEC_OFFSET = 0x1024;
    public static final int AL_SAMPLE_OFFSET = 0x1025;
    public static final int AL_BYTE_OFFSET = 0x1026;
    public static final int AL_STATIC = 0x1028;
    public static final int AL_STREAMING = 0x1029;
    public static final int AL_UNDETERMINED = 0x1030;
    public static final int AL_ILLEGAL_COMMAND = 0xA004;

    protected AL11() {
    }

    public static void alSource3i(int source, int parameter, int x, int y, int z) {
        alSource3f(source, parameter, x, y, z);
    }

    public static void alSourceiv(int source, int parameter, IntBuffer values) {
        if (vectorSize(parameter) == 1) {
            alSourcei(source, parameter, values.get(values.position()));
            return;
        }
        float[] vector = floats(values, 3);
        if (vector != null) {
            alSource3f(source, parameter, vector[0], vector[1], vector[2]);
        }
    }

    public static void alSourceiv(int source, int parameter, int[] values) {
        alSourceiv(source, parameter, IntBuffer.wrap(values));
    }

    public static void alSource(int source, int parameter, IntBuffer values) {
        alSourceiv(source, parameter, values);
    }

    public static void alListener3i(int parameter, int x, int y, int z) {
        alListener3f(parameter, x, y, z);
    }

    public static void alListeneriv(int parameter, IntBuffer values) {
        if (parameter != AL_POSITION && parameter != AL_VELOCITY && parameter != AL_ORIENTATION) {
            state().fail(AL_INVALID_ENUM);
            return;
        }
        float[] vector = floats(values, parameter == AL_ORIENTATION ? 6 : 3);
        if (vector != null) {
            alListener(parameter, FloatBuffer.wrap(vector));
        }
    }

    public static void alListeneriv(int parameter, int[] values) {
        alListeneriv(parameter, IntBuffer.wrap(values));
    }

    public static void alGetListeneriv(int parameter, IntBuffer values) {
        float[] vector = listenerVector(parameter);
        if (vector != null) {
            write(values, vector);
        }
    }

    public static void alGetListeneriv(int parameter, int[] values) {
        alGetListeneriv(parameter, IntBuffer.wrap(values));
    }

    public static void alGetListeneri(int parameter, FloatBuffer values) {
        alGetListenerfv(parameter, values);
    }

    // openal 1.1 has no settable buffer property

    public static void alBufferf(int buffer, int parameter, float value) {
        refuseBufferProperty(buffer);
    }

    public static void alBuffer3f(int buffer, int parameter, float x, float y, float z) {
        refuseBufferProperty(buffer);
    }

    public static void alBufferfv(int buffer, int parameter, FloatBuffer values) {
        refuseBufferProperty(buffer);
    }

    public static void alBufferfv(int buffer, int parameter, float[] values) {
        refuseBufferProperty(buffer);
    }

    public static void alBuffer(int buffer, int parameter, FloatBuffer values) {
        refuseBufferProperty(buffer);
    }

    public static void alBufferi(int buffer, int parameter, int value) {
        refuseBufferProperty(buffer);
    }

    public static void alBuffer3i(int buffer, int parameter, int x, int y, int z) {
        refuseBufferProperty(buffer);
    }

    public static void alBufferiv(int buffer, int parameter, IntBuffer values) {
        refuseBufferProperty(buffer);
    }

    public static void alBufferiv(int buffer, int parameter, int[] values) {
        refuseBufferProperty(buffer);
    }

    public static void alBuffer(int buffer, int parameter, IntBuffer values) {
        refuseBufferProperty(buffer);
    }

    public static void alGetBufferiv(int buffer, int parameter, IntBuffer values) {
        alGetBufferi(buffer, parameter, values);
    }

    public static void alGetBufferiv(int buffer, int parameter, int[] values) {
        alGetBufferi(buffer, parameter, values);
    }

    public static void alGetBuffer(int buffer, int parameter, IntBuffer values) {
        alGetBufferi(buffer, parameter, values);
    }

    public static void alGetBufferfv(int buffer, int parameter, FloatBuffer values) {
        alGetBufferf(buffer, parameter, values);
    }

    public static void alGetBufferfv(int buffer, int parameter, float[] values) {
        alGetBufferf(buffer, parameter, values);
    }

    public static void alGetBuffer(int buffer, int parameter, FloatBuffer values) {
        alGetBufferf(buffer, parameter, values);
    }

    public static void alGetListener3i(int parameter, IntBuffer x, IntBuffer y, IntBuffer z) {
        float[] fx = new float[1];
        float[] fy = new float[1];
        float[] fz = new float[1];
        if (unchanged(() -> alGetListener3f(parameter, fx, fy, fz))) {
            ints(fx, fy, fz, x, y, z);
        }
    }

    public static void alGetListener3i(int parameter, int[] x, int[] y, int[] z) {
        alGetListener3i(parameter, IntBuffer.wrap(x), IntBuffer.wrap(y), IntBuffer.wrap(z));
    }

    public static void alGetSource3i(int source, int parameter, IntBuffer x, IntBuffer y,
                                     IntBuffer z) {
        float[] fx = new float[1];
        float[] fy = new float[1];
        float[] fz = new float[1];
        if (unchanged(() -> alGetSource3f(source, parameter, fx, fy, fz))) {
            ints(fx, fy, fz, x, y, z);
        }
    }

    public static void alGetSource3i(int source, int parameter, int[] x, int[] y, int[] z) {
        alGetSource3i(source, parameter, IntBuffer.wrap(x), IntBuffer.wrap(y), IntBuffer.wrap(z));
    }

    public static void alGetBuffer3i(int buffer, int parameter, IntBuffer x, IntBuffer y,
                                     IntBuffer z) {
        refuseBufferProperty(buffer);
    }

    public static void alGetBuffer3i(int buffer, int parameter, int[] x, int[] y, int[] z) {
        refuseBufferProperty(buffer);
    }

    public static void alGetBuffer3f(int buffer, int parameter, FloatBuffer x, FloatBuffer y,
                                     FloatBuffer z) {
        refuseBufferProperty(buffer);
    }

    public static void alGetBuffer3f(int buffer, int parameter, float[] x, float[] y, float[] z) {
        refuseBufferProperty(buffer);
    }

    public static void alListener3iDirect(long context, int arg1, int arg2, int arg3, int arg4) {
        throw direct();
    }

    public static void alGetListener3iDirect(long context, int arg1, IntBuffer arg2, IntBuffer arg3,
                                             IntBuffer arg4) {
        throw direct();
    }

    public static void alGetListenerivDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static void alSource3iDirect(long context, int arg1, int arg2, int arg3, int arg4,
                                        int arg5) {
        throw direct();
    }

    public static void alGetSource3iDirect(long context, int arg1, int arg2, IntBuffer arg3,
                                           IntBuffer arg4, IntBuffer arg5) {
        throw direct();
    }

    public static void alListenerivDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static void alSourceivDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static void alBufferfDirect(long context, int arg1, int arg2, float arg3) {
        throw direct();
    }

    public static void alBuffer3fDirect(long context, int arg1, int arg2, float arg3, float arg4,
                                        float arg5) {
        throw direct();
    }

    public static void alBufferfvDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static void alBufferiDirect(long context, int arg1, int arg2, int arg3) {
        throw direct();
    }

    public static void alBuffer3iDirect(long context, int arg1, int arg2, int arg3, int arg4,
                                        int arg5) {
        throw direct();
    }

    public static void alBufferivDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static void alGetBuffer3iDirect(long context, int arg1, int arg2, IntBuffer arg3,
                                           IntBuffer arg4, IntBuffer arg5) {
        throw direct();
    }

    public static void alGetBufferivDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static void alGetBuffer3fDirect(long context, int arg1, int arg2, FloatBuffer arg3,
                                           FloatBuffer arg4, FloatBuffer arg5) {
        throw direct();
    }

    public static void alGetBufferfvDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static void alSpeedOfSoundDirect(long context, float arg1) {
        throw direct();
    }

    public static void alGetListener3iDirect(long context, int arg1, int[] arg2, int[] arg3,
                                             int[] arg4) {
        throw direct();
    }

    public static void alGetListenerivDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alGetSource3iDirect(long context, int arg1, int arg2, int[] arg3, int[] arg4,
                                           int[] arg5) {
        throw direct();
    }

    public static void alListenerivDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alSourceivDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alBufferfvDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    public static void alBufferivDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alGetBuffer3iDirect(long context, int arg1, int arg2, int[] arg3, int[] arg4,
                                           int[] arg5) {
        throw direct();
    }

    public static void alGetBufferivDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alGetBuffer3fDirect(long context, int arg1, int arg2, float[] arg3,
                                           float[] arg4, float[] arg5) {
        throw direct();
    }

    public static void alGetBufferfvDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    // whether the read raised no error, so a failed one leaves the outputs alone
    private static boolean unchanged(Runnable read) {
        int pending = state().takeError();
        read.run();
        int raised = state().takeError();
        state().fail(pending != AL_NO_ERROR ? pending : raised);
        return raised == AL_NO_ERROR;
    }

    private static void ints(float[] fx, float[] fy, float[] fz, IntBuffer x, IntBuffer y,
                             IntBuffer z) {
        x.put(x.position(), (int) fx[0]);
        y.put(y.position(), (int) fy[0]);
        z.put(z.position(), (int) fz[0]);
    }

    private static void refuseBufferProperty(int buffer) {
        state().fail(device().isBuffer(buffer) ? AL_INVALID_ENUM : AL_INVALID_NAME);
    }

    private static float[] floats(IntBuffer values, int count) {
        if (values == null || values.remaining() < count) {
            state().fail(AL_INVALID_VALUE);
            return null;
        }
        float[] read = new float[count];
        for (int at = 0; at < count; at++) {
            read[at] = values.get(values.position() + at);
        }
        return read;
    }
}
