package org.lwjgl.openal;

import dev.jayanpatel.flagon.lwjgl.internal.ALState;
import dev.jayanpatel.flagon.lwjgl.internal.Buffers;
import dev.jayanpatel.flagon.platform.audio.AudioDevice;
import dev.jayanpatel.flagon.platform.audio.AudioException;
import dev.jayanpatel.flagon.platform.audio.AudioFormat;
import dev.jayanpatel.flagon.platform.audio.SourceState;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.List;

public class AL10 {
    public static final int AL_INVALID = -1;
    public static final int AL_NONE = 0;
    public static final int AL_FALSE = 0;
    public static final int AL_TRUE = 1;

    public static final int AL_SOURCE_ABSOLUTE = 0x201;
    public static final int AL_SOURCE_RELATIVE = 0x202;
    public static final int AL_CONE_INNER_ANGLE = 0x1001;
    public static final int AL_CONE_OUTER_ANGLE = 0x1002;
    public static final int AL_PITCH = 0x1003;
    public static final int AL_POSITION = 0x1004;
    public static final int AL_DIRECTION = 0x1005;
    public static final int AL_VELOCITY = 0x1006;
    public static final int AL_LOOPING = 0x1007;
    public static final int AL_BUFFER = 0x1009;
    public static final int AL_GAIN = 0x100A;
    public static final int AL_MIN_GAIN = 0x100D;
    public static final int AL_MAX_GAIN = 0x100E;
    public static final int AL_ORIENTATION = 0x100F;

    public static final int AL_SOURCE_TYPE = 0x1027;
    public static final int AL_CHANNEL_MASK = 0x3000;

    public static final int AL_SOURCE_STATE = 0x1010;
    public static final int AL_INITIAL = 0x1011;
    public static final int AL_PLAYING = 0x1012;
    public static final int AL_PAUSED = 0x1013;
    public static final int AL_STOPPED = 0x1014;

    public static final int AL_BUFFERS_QUEUED = 0x1015;
    public static final int AL_BUFFERS_PROCESSED = 0x1016;

    public static final int AL_REFERENCE_DISTANCE = 0x1020;
    public static final int AL_ROLLOFF_FACTOR = 0x1021;
    public static final int AL_CONE_OUTER_GAIN = 0x1022;
    public static final int AL_MAX_DISTANCE = 0x1023;

    public static final int AL_FORMAT_MONO8 = 0x1100;
    public static final int AL_FORMAT_MONO16 = 0x1101;
    public static final int AL_FORMAT_STEREO8 = 0x1102;
    public static final int AL_FORMAT_STEREO16 = 0x1103;
    public static final int AL_FORMAT_VORBIS_EXT = 0x10003;

    public static final int AL_FREQUENCY = 0x2001;
    public static final int AL_BITS = 0x2002;
    public static final int AL_CHANNELS = 0x2003;
    public static final int AL_SIZE = 0x2004;
    public static final int AL_DATA = 0x2005;

    public static final int AL_UNUSED = 0x2010;
    public static final int AL_PENDING = 0x2011;
    public static final int AL_PROCESSED = 0x2012;

    public static final int AL_NO_ERROR = ALState.NO_ERROR;
    public static final int AL_INVALID_NAME = ALState.INVALID_NAME;
    public static final int AL_INVALID_ENUM = ALState.INVALID_ENUM;
    public static final int AL_INVALID_VALUE = ALState.INVALID_VALUE;
    public static final int AL_INVALID_OPERATION = ALState.INVALID_OPERATION;
    public static final int AL_OUT_OF_MEMORY = 0xA005;

    public static final int AL_VENDOR = 0xB001;
    public static final int AL_VERSION = 0xB002;
    public static final int AL_RENDERER = 0xB003;
    public static final int AL_EXTENSIONS = 0xB004;

    public static final int AL_DOPPLER_FACTOR = 0xC000;
    public static final int AL_DOPPLER_VELOCITY = 0xC001;
    public static final int AL_SPEED_OF_SOUND = 0xC003;

    public static final int AL_DISTANCE_MODEL = 0xD000;

    private static final int AL_SOURCE_DISTANCE_MODEL = 0x200;
    private static final List<String> EXTENSIONS = List.of("AL_EXT_EXPONENT_DISTANCE",
            "AL_EXT_LINEAR_DISTANCE", "AL_EXT_source_distance_model");
    public static final int AL_INVERSE_DISTANCE = ALState.INVERSE_DISTANCE;
    public static final int AL_INVERSE_DISTANCE_CLAMPED = ALState.INVERSE_DISTANCE_CLAMPED;
    public static final int AL_LINEAR_DISTANCE = ALState.LINEAR_DISTANCE;
    public static final int AL_LINEAR_DISTANCE_CLAMPED = ALState.LINEAR_DISTANCE_CLAMPED;
    public static final int AL_EXPONENT_DISTANCE = ALState.EXPONENT_DISTANCE;
    public static final int AL_EXPONENT_DISTANCE_CLAMPED = ALState.EXPONENT_DISTANCE_CLAMPED;

    protected AL10() {
    }

    static ALState state() {
        return ALState.get();
    }

    static AudioDevice device() {
        return ALState.get().device();
    }

    public static int alGetError() {
        return state().takeError();
    }

    public static String alGetString(int parameter) {
        switch (parameter) {
            case AL_VENDOR:
                return "Flagon";
            case AL_VERSION:
                return "1.1 ALSOFT-compatible";
            case AL_RENDERER:
                return device().name();
            case AL_EXTENSIONS:
                return String.join(" ", EXTENSIONS);
            default:
                state().fail(AL_INVALID_ENUM);
                return null;
        }
    }

    public static int alGenBuffers() {
        return device().createBuffer();
    }

    public static void alGenBuffers(IntBuffer buffers) {
        AudioDevice device = device();
        for (int at = buffers.position(); at < buffers.limit(); at++) {
            buffers.put(at, device.createBuffer());
        }
    }

    public static void alDeleteBuffers(int buffer) {
        if (!device().isBuffer(buffer)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().deleteBuffer(buffer);
    }

    public static void alDeleteBuffers(IntBuffer buffers) {
        for (int at = buffers.position(); at < buffers.limit(); at++) {
            alDeleteBuffers(buffers.get(at));
        }
    }

    public static void alGenBuffers(int[] buffers) {
        alGenBuffers(IntBuffer.wrap(buffers));
    }

    public static void alDeleteBuffers(int[] buffers) {
        alDeleteBuffers(IntBuffer.wrap(buffers));
    }

    public static boolean alIsBuffer(int buffer) {
        return device().isBuffer(buffer);
    }

    // raw pcm only, as in openal
    public static void alBufferData(int buffer, int format, ByteBuffer data, int frequency) {
        bufferData(buffer, format, Buffers.readRemaining(data), frequency);
    }

    public static void alBufferData(int buffer, int format, ShortBuffer data, int frequency) {
        bufferData(buffer, format, Buffers.readRemaining(data), frequency);
    }

    public static void alBufferData(int buffer, int format, IntBuffer data, int frequency) {
        bufferData(buffer, format, Buffers.readRemaining(data), frequency);
    }

    public static void alBufferData(int buffer, int format, FloatBuffer data, int frequency) {
        bufferData(buffer, format, Buffers.readRemaining(data), frequency);
    }

    public static void alBufferData(int buffer, int format, short[] data, int frequency) {
        alBufferData(buffer, format, ShortBuffer.wrap(data), frequency);
    }

    public static void alBufferData(int buffer, int format, int[] data, int frequency) {
        alBufferData(buffer, format, IntBuffer.wrap(data), frequency);
    }

    public static void alBufferData(int buffer, int format, float[] data, int frequency) {
        alBufferData(buffer, format, FloatBuffer.wrap(data), frequency);
    }

    private static void bufferData(int buffer, int format, byte[] bytes, int frequency) {
        if (!device().isBuffer(buffer)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        AudioFormat pcm = format(format);
        if (pcm == null) {
            state().fail(AL_INVALID_ENUM);
            return;
        }
        try {
            device().bufferData(buffer, pcm, bytes, bytes.length, frequency);
        } catch (AudioException failed) {
            state().fail(AL_INVALID_VALUE);
        }
    }

    public static int alGetBufferi(int buffer, int parameter) {
        AudioDevice device = device();
        if (!device.isBuffer(buffer)) {
            state().fail(AL_INVALID_NAME);
            return 0;
        }
        switch (parameter) {
            case AL_FREQUENCY:
                return device.bufferSampleRate(buffer);
            case AL_BITS:
                return device.bufferFormat(buffer).bitsPerSample();
            case AL_CHANNELS:
                return device.bufferFormat(buffer).channels();
            case AL_SIZE:
                return device.bufferSizeInBytes(buffer);
            default:
                state().fail(AL_INVALID_ENUM);
                return 0;
        }
    }

    public static void alGetBufferi(int buffer, int parameter, IntBuffer value) {
        value.put(value.position(), alGetBufferi(buffer, parameter));
    }

    public static void alGetBufferi(int buffer, int parameter, int[] value) {
        value[0] = alGetBufferi(buffer, parameter);
    }

    public static float alGetBufferf(int buffer, int parameter) {
        state().fail(device().isBuffer(buffer) ? AL_INVALID_ENUM : AL_INVALID_NAME);
        return 0.0f;
    }

    public static void alGetBufferf(int buffer, int parameter, FloatBuffer value) {
        value.put(value.position(), alGetBufferf(buffer, parameter));
    }

    public static void alGetBufferf(int buffer, int parameter, float[] value) {
        value[0] = alGetBufferf(buffer, parameter);
    }

    public static int alGenSources() {
        return device().createSource();
    }

    public static void alGenSources(IntBuffer sources) {
        AudioDevice device = device();
        for (int at = sources.position(); at < sources.limit(); at++) {
            sources.put(at, device.createSource());
        }
    }

    public static void alDeleteSources(int source) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().deleteSource(source);
    }

    public static void alDeleteSources(IntBuffer sources) {
        for (int at = sources.position(); at < sources.limit(); at++) {
            alDeleteSources(sources.get(at));
        }
    }

    public static void alGenSources(int[] sources) {
        alGenSources(IntBuffer.wrap(sources));
    }

    public static void alDeleteSources(int[] sources) {
        alDeleteSources(IntBuffer.wrap(sources));
    }

    public static boolean alIsSource(int source) {
        return device().isSource(source);
    }

    public static void alSourcei(int source, int parameter, int value) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        switch (parameter) {
            case AL_BUFFER:
                if (value != AudioDevice.NO_BUFFER && !device.isBuffer(value)) {
                    state().fail(AL_INVALID_NAME);
                    return;
                }
                try {
                    device.attachBuffer(source, value);
                } catch (AudioException streaming) {
                    state().fail(AL_INVALID_OPERATION);
                }
                return;
            case AL_LOOPING:
                device.setLooping(source, value != AL_FALSE);
                return;
            case AL_SOURCE_RELATIVE:
                device.setSourceRelative(source, value != AL_FALSE);
                return;
            case AL_DISTANCE_MODEL:
                if (!state().setSourceDistanceModel(source, value)) {
                    state().fail(AL_INVALID_VALUE);
                }
                return;
            default:
                unsupportedSourceParameter("alSourcei", parameter);
        }
    }

    public static void alSourcef(int source, int parameter, float value) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        switch (parameter) {
            case AL_PITCH:
                if (value <= 0.0f) {
                    state().fail(AL_INVALID_VALUE);
                    return;
                }
                device.setPitch(source, value);
                return;
            case AL_GAIN:
                if (value < 0.0f) {
                    state().fail(AL_INVALID_VALUE);
                    return;
                }
                device.setGain(source, value);
                return;
            case AL_REFERENCE_DISTANCE:
                state().setReferenceDistance(source, value);
                return;
            case AL_ROLLOFF_FACTOR:
                state().setRolloffFactor(source, value);
                return;
            case AL_MAX_DISTANCE:
                state().setMaxDistance(source, value);
                return;
            default:
                unsupportedSourceParameter("alSourcef", parameter);
        }
    }

    public static void alSource3f(int source, int parameter, float x, float y, float z) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        switch (parameter) {
            case AL_POSITION:
                device.setSourcePosition(source, x, y, z);
                return;
            case AL_VELOCITY:
                device.setSourceVelocity(source, x, y, z);
                return;
            default:
                unsupportedSourceParameter("alSource3f", parameter);
        }
    }

    public static void alSourcefv(int source, int parameter, FloatBuffer values) {
        float[] read = read(values, vectorSize(parameter));
        if (read == null) {
            return;
        }
        if (read.length == 3) {
            alSource3f(source, parameter, read[0], read[1], read[2]);
        } else {
            alSourcef(source, parameter, read[0]);
        }
    }

    public static void alSourcefv(int source, int parameter, float[] values) {
        alSourcefv(source, parameter, FloatBuffer.wrap(values));
    }

    public static void alSource(int source, int parameter, FloatBuffer values) {
        alSourcefv(source, parameter, values);
    }

    public static int alGetSourcei(int source, int parameter) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return 0;
        }
        switch (parameter) {
            case AL_SOURCE_STATE:
                return sourceState(device.sourceState(source));
            case AL_BUFFER:
                return device.attachedBuffer(source);
            case AL_LOOPING:
                return device.isLooping(source) ? AL_TRUE : AL_FALSE;
            case AL_SOURCE_RELATIVE:
                return device.isSourceRelative(source) ? AL_TRUE : AL_FALSE;
            case AL_BUFFERS_QUEUED:
                return device.buffersQueued(source);
            case AL_BUFFERS_PROCESSED:
                return device.buffersProcessed(source);
            case AL_DISTANCE_MODEL:
                return state().sourceDistanceModel(source);
            default:
                unsupportedSourceParameter("alGetSourcei", parameter);
                return 0;
        }
    }

    public static float alGetSourcef(int source, int parameter) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return 0.0f;
        }
        switch (parameter) {
            case AL_PITCH:
                return device.pitch(source);
            case AL_GAIN:
                return device.gain(source);
            case AL_REFERENCE_DISTANCE:
                return state().referenceDistance(source);
            case AL_ROLLOFF_FACTOR:
                return state().rolloffFactor(source);
            case AL_MAX_DISTANCE:
                return state().maxDistance(source);
            default:
                unsupportedSourceParameter("alGetSourcef", parameter);
                return 0.0f;
        }
    }

    public static void alGetSourcef(int source, int parameter, FloatBuffer value) {
        value.put(value.position(), alGetSourcef(source, parameter));
    }

    public static void alGetSourcef(int source, int parameter, float[] value) {
        value[0] = alGetSourcef(source, parameter);
    }

    public static void alGetSource3f(int source, int parameter, FloatBuffer x, FloatBuffer y,
                                     FloatBuffer z) {
        float[] vector = sourceVector(source, parameter, "alGetSource3f");
        if (vector != null) {
            x.put(x.position(), vector[0]);
            y.put(y.position(), vector[1]);
            z.put(z.position(), vector[2]);
        }
    }

    public static void alGetSource3f(int source, int parameter, float[] x, float[] y, float[] z) {
        alGetSource3f(source, parameter, FloatBuffer.wrap(x), FloatBuffer.wrap(y),
                FloatBuffer.wrap(z));
    }

    public static void alGetSourcefv(int source, int parameter, FloatBuffer values) {
        getSource(source, parameter, values, "alGetSourcefv");
    }

    public static void alGetSourcefv(int source, int parameter, float[] values) {
        alGetSourcefv(source, parameter, FloatBuffer.wrap(values));
    }

    public static void alGetSource(int source, int parameter, FloatBuffer values) {
        getSource(source, parameter, values, "alGetSource");
    }

    public static void alGetSourcei(int source, int parameter, IntBuffer value) {
        value.put(value.position(), alGetSourcei(source, parameter));
    }

    public static void alGetSourcei(int source, int parameter, int[] value) {
        value[0] = alGetSourcei(source, parameter);
    }

    public static void alGetSourceiv(int source, int parameter, IntBuffer values) {
        if (vectorSize(parameter) == 1) {
            alGetSourcei(source, parameter, values);
            return;
        }
        float[] vector = sourceVector(source, parameter, "alGetSourceiv");
        if (vector != null) {
            write(values, vector);
        }
    }

    public static void alGetSourceiv(int source, int parameter, int[] values) {
        alGetSourceiv(source, parameter, IntBuffer.wrap(values));
    }

    private static void getSource(int source, int parameter, FloatBuffer values, String call) {
        if (vectorSize(parameter) == 1) {
            alGetSourcef(source, parameter, values);
            return;
        }
        float[] vector = sourceVector(source, parameter, call);
        if (vector != null) {
            write(values, vector);
        }
    }

    static float[] sourceVector(int source, int parameter, String call) {
        AudioDevice device = device();
        if (!device.isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return null;
        }
        float[] vector = new float[3];
        switch (parameter) {
            case AL_POSITION:
                device.sourcePosition(source, vector);
                return vector;
            case AL_VELOCITY:
                device.sourceVelocity(source, vector);
                return vector;
            default:
                unsupportedSourceParameter(call, parameter);
                return null;
        }
    }

    static int vectorSize(int parameter) {
        switch (parameter) {
            case AL_POSITION:
            case AL_VELOCITY:
            case AL_DIRECTION:
                return 3;
            default:
                return 1;
        }
    }

    public static void alSourcePlay(int source) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().play(source);
    }

    public static void alSourcePause(int source) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().pause(source);
    }

    public static void alSourceStop(int source) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().stop(source);
    }

    public static void alSourceRewind(int source) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        device().rewind(source);
    }

    public static void alSourcePlay(IntBuffer sources) {
        each(sources, AL10::alSourcePlay);
    }

    public static void alSourcePause(IntBuffer sources) {
        each(sources, AL10::alSourcePause);
    }

    public static void alSourceStop(IntBuffer sources) {
        each(sources, AL10::alSourceStop);
    }

    public static void alSourceRewind(IntBuffer sources) {
        each(sources, AL10::alSourceRewind);
    }

    public static void alSourcePlayv(IntBuffer sources) {
        alSourcePlay(sources);
    }

    public static void alSourcePausev(IntBuffer sources) {
        alSourcePause(sources);
    }

    public static void alSourceStopv(IntBuffer sources) {
        alSourceStop(sources);
    }

    public static void alSourceRewindv(IntBuffer sources) {
        alSourceRewind(sources);
    }

    public static void alSourcePlayv(int[] sources) {
        alSourcePlay(IntBuffer.wrap(sources));
    }

    public static void alSourcePausev(int[] sources) {
        alSourcePause(IntBuffer.wrap(sources));
    }

    public static void alSourceStopv(int[] sources) {
        alSourceStop(IntBuffer.wrap(sources));
    }

    public static void alSourceRewindv(int[] sources) {
        alSourceRewind(IntBuffer.wrap(sources));
    }

    public static void alSourceQueueBuffers(int source, IntBuffer buffers) {
        int[] names = new int[buffers.remaining()];
        for (int at = 0; at < names.length; at++) {
            names[at] = buffers.get(buffers.position() + at);
        }
        queue(source, names);
    }

    public static void alSourceQueueBuffers(int source, int buffer) {
        queue(source, new int[]{buffer});
    }

    public static void alSourceUnqueueBuffers(int source, IntBuffer buffers) {
        int[] taken = unqueue(source, buffers.remaining());
        for (int at = 0; at < taken.length; at++) {
            buffers.put(buffers.position() + at, taken[at]);
        }
    }

    public static void alSourceQueueBuffers(int source, int[] buffers) {
        queue(source, buffers.clone());
    }

    public static void alSourceUnqueueBuffers(int source, int[] buffers) {
        int[] taken = unqueue(source, buffers.length);
        System.arraycopy(taken, 0, buffers, 0, taken.length);
    }

    public static int alSourceUnqueueBuffers(int source) {
        int[] taken = unqueue(source, 1);
        return taken.length == 0 ? AudioDevice.NO_BUFFER : taken[0];
    }

    private static void queue(int source, int[] buffers) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return;
        }
        try {
            device().queueBuffers(source, buffers);
        } catch (AudioException refused) {
            state().fail(AL_INVALID_OPERATION);
        }
    }

    private static int[] unqueue(int source, int count) {
        if (!device().isSource(source)) {
            state().fail(AL_INVALID_NAME);
            return new int[0];
        }
        try {
            return device().unqueueBuffers(source, count);
        } catch (AudioException tooMany) {
            state().fail(AL_INVALID_VALUE);
            return new int[0];
        }
    }

    public static void alListenerf(int parameter, float value) {
        if (parameter == AL_GAIN) {
            device().setListenerGain(value);
            return;
        }
        state().fail(AL_INVALID_ENUM);
    }

    public static void alListener3f(int parameter, float x, float y, float z) {
        switch (parameter) {
            case AL_POSITION:
                device().setListenerPosition(x, y, z);
                return;
            case AL_VELOCITY:
                device().setListenerVelocity(x, y, z);
                return;
            default:
                state().fail(AL_INVALID_ENUM);
        }
    }

    public static void alListener(int parameter, FloatBuffer values) {
        switch (parameter) {
            case AL_ORIENTATION: {
                float[] orientation = read(values, 6);
                if (orientation == null) {
                    return;
                }
                device().setListenerOrientation(orientation);
                return;
            }
            case AL_POSITION: {
                float[] position = read(values, 3);
                if (position == null) {
                    return;
                }
                device().setListenerPosition(position[0], position[1], position[2]);
                return;
            }
            case AL_VELOCITY: {
                float[] velocity = read(values, 3);
                if (velocity == null) {
                    return;
                }
                device().setListenerVelocity(velocity[0], velocity[1], velocity[2]);
                return;
            }
            default:
                state().fail(AL_INVALID_ENUM);
        }
    }

    public static void alListeneri(int parameter, int value) {
        state().fail(AL_INVALID_ENUM);
    }

    public static void alListenerfv(int parameter, FloatBuffer values) {
        if (parameter != AL_GAIN) {
            alListener(parameter, values);
            return;
        }
        float[] gain = read(values, 1);
        if (gain != null) {
            alListenerf(parameter, gain[0]);
        }
    }

    public static void alListenerfv(int parameter, float[] values) {
        alListenerfv(parameter, FloatBuffer.wrap(values));
    }

    public static float alGetListenerf(int parameter) {
        if (parameter == AL_GAIN) {
            return device().listenerGain();
        }
        state().fail(AL_INVALID_ENUM);
        return 0.0f;
    }

    public static void alGetListenerf(int parameter, FloatBuffer value) {
        value.put(value.position(), alGetListenerf(parameter));
    }

    public static void alGetListenerf(int parameter, float[] value) {
        value[0] = alGetListenerf(parameter);
    }

    public static int alGetListeneri(int parameter) {
        state().fail(AL_INVALID_ENUM);
        return 0;
    }

    public static void alGetListeneri(int parameter, IntBuffer value) {
        alGetListeneri(parameter);
    }

    public static void alGetListeneri(int parameter, int[] value) {
        alGetListeneri(parameter);
    }

    public static void alGetListener3f(int parameter, FloatBuffer x, FloatBuffer y, FloatBuffer z) {
        if (parameter == AL_ORIENTATION) {
            state().fail(AL_INVALID_ENUM);
            return;
        }
        float[] vector = listenerVector(parameter);
        if (vector != null) {
            x.put(x.position(), vector[0]);
            y.put(y.position(), vector[1]);
            z.put(z.position(), vector[2]);
        }
    }

    public static void alGetListener3f(int parameter, float[] x, float[] y, float[] z) {
        alGetListener3f(parameter, FloatBuffer.wrap(x), FloatBuffer.wrap(y), FloatBuffer.wrap(z));
    }

    public static void alGetListenerfv(int parameter, FloatBuffer values) {
        if (parameter == AL_GAIN) {
            alGetListenerf(parameter, values);
        } else {
            alGetListener(parameter, values);
        }
    }

    public static void alGetListenerfv(int parameter, float[] values) {
        alGetListenerfv(parameter, FloatBuffer.wrap(values));
    }

    public static void alGetListener(int parameter, FloatBuffer values) {
        float[] vector = listenerVector(parameter);
        if (vector != null) {
            write(values, vector);
        }
    }

    static float[] listenerVector(int parameter) {
        float[] vector;
        switch (parameter) {
            case AL_POSITION:
                vector = new float[3];
                device().listenerPosition(vector);
                return vector;
            case AL_VELOCITY:
                vector = new float[3];
                device().listenerVelocity(vector);
                return vector;
            case AL_ORIENTATION:
                vector = new float[6];
                device().listenerOrientation(vector);
                return vector;
            default:
                state().fail(AL_INVALID_ENUM);
                return null;
        }
    }

    public static void alDistanceModel(int model) {
        if (!state().setDistanceModel(model)) {
            state().fail(AL_INVALID_ENUM);
        }
    }

    public static void alEnable(int capability) {
        if (hasCapability(capability)) {
            device().useSourceDistanceModels(true);
        }
    }

    public static void alDisable(int capability) {
        if (hasCapability(capability)) {
            device().useSourceDistanceModels(false);
        }
    }

    public static boolean alIsEnabled(int capability) {
        return hasCapability(capability) && device().usesSourceDistanceModels();
    }

    private static boolean hasCapability(int capability) {
        if (capability == AL_SOURCE_DISTANCE_MODEL) {
            return true;
        }
        state().fail(AL_INVALID_ENUM);
        return false;
    }

    public static boolean alGetBoolean(int parameter) {
        return number(parameter) != 0.0;
    }

    public static int alGetInteger(int parameter) {
        return (int) number(parameter);
    }

    public static double alGetDouble(int parameter) {
        return number(parameter);
    }

    public static void alGetBooleanv(int parameter, ByteBuffer value) {
        value.put(value.position(), (byte) (alGetBoolean(parameter) ? AL_TRUE : AL_FALSE));
    }

    public static void alGetIntegerv(int parameter, IntBuffer value) {
        value.put(value.position(), alGetInteger(parameter));
    }

    public static void alGetIntegerv(int parameter, int[] value) {
        value[0] = alGetInteger(parameter);
    }

    public static void alGetInteger(int parameter, IntBuffer value) {
        alGetIntegerv(parameter, value);
    }

    public static void alGetFloatv(int parameter, FloatBuffer value) {
        value.put(value.position(), alGetFloat(parameter));
    }

    public static void alGetFloatv(int parameter, float[] value) {
        value[0] = alGetFloat(parameter);
    }

    public static void alGetFloat(int parameter, FloatBuffer value) {
        alGetFloatv(parameter, value);
    }

    public static void alGetDoublev(int parameter, DoubleBuffer value) {
        value.put(value.position(), alGetDouble(parameter));
    }

    public static void alGetDoublev(int parameter, double[] value) {
        value[0] = alGetDouble(parameter);
    }

    public static void alGetDouble(int parameter, DoubleBuffer value) {
        alGetDoublev(parameter, value);
    }

    public static void alDopplerFactor(float factor) {
        if (factor < 0.0f) {
            state().fail(AL_INVALID_VALUE);
            return;
        }
        device().setDopplerFactor(factor);
    }

    public static void alDopplerVelocity(float velocity) {
        if (velocity <= 0.0f) {
            state().fail(AL_INVALID_VALUE);
            return;
        }
        device().setSpeedOfSound(velocity);
    }

    public static void alSpeedOfSound(float speed) {
        if (speed <= 0.0f) {
            state().fail(AL_INVALID_VALUE);
            return;
        }
        device().setSpeedOfSound(speed);
    }

    public static float alGetFloat(int parameter) {
        return (float) number(parameter);
    }

    private static double number(int parameter) {
        switch (parameter) {
            case AL_DISTANCE_MODEL:
                return state().distanceModel();
            case AL_DOPPLER_FACTOR:
                return device().dopplerFactor();
            case AL_DOPPLER_VELOCITY:
            case AL_SPEED_OF_SOUND:
                return device().speedOfSound();
            default:
                state().fail(AL_INVALID_ENUM);
                return 0.0;
        }
    }

    public static boolean alIsExtensionPresent(String name) {
        return EXTENSIONS.stream().anyMatch(name::equalsIgnoreCase);
    }

    public static boolean alIsExtensionPresent(CharSequence name) {
        return alIsExtensionPresent(name.toString());
    }

    public static boolean alIsExtensionPresent(ByteBuffer name) {
        return alIsExtensionPresent(Enums.text(name));
    }

    public static int alGetEnumValue(String name) {
        return Enums.valueOf(name);
    }

    public static int alGetEnumValue(CharSequence name) {
        return Enums.valueOf(name.toString());
    }

    public static int alGetEnumValue(ByteBuffer name) {
        return Enums.valueOf(Enums.text(name));
    }

    public static long alGetProcAddress(CharSequence name) {
        return 0L;
    }

    public static long alGetProcAddress(ByteBuffer name) {
        return 0L;
    }

    private static int sourceState(SourceState state) {
        switch (state) {
            case PLAYING:
                return AL_PLAYING;
            case PAUSED:
                return AL_PAUSED;
            case STOPPED:
                return AL_STOPPED;
            default:
                return AL_INITIAL;
        }
    }

    private static AudioFormat format(int format) {
        switch (format) {
            case AL_FORMAT_MONO8:
                return AudioFormat.MONO_8;
            case AL_FORMAT_MONO16:
                return AudioFormat.MONO_16;
            case AL_FORMAT_STEREO8:
                return AudioFormat.STEREO_8;
            case AL_FORMAT_STEREO16:
                return AudioFormat.STEREO_16;
            default:
                return null;
        }
    }

    private interface SourceCall {
        void call(int source);
    }

    private static void each(IntBuffer sources, SourceCall call) {
        for (int at = sources.position(); at < sources.limit(); at++) {
            call.call(sources.get(at));
        }
    }

    static float[] read(FloatBuffer values, int count) {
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

    static void write(IntBuffer values, float[] vector) {
        if (values.remaining() < vector.length) {
            state().fail(AL_INVALID_VALUE);
            return;
        }
        for (int at = 0; at < vector.length; at++) {
            values.put(values.position() + at, (int) vector[at]);
        }
    }

    static void write(FloatBuffer values, float[] vector) {
        if (values.remaining() < vector.length) {
            state().fail(AL_INVALID_VALUE);
            return;
        }
        for (int at = 0; at < vector.length; at++) {
            values.put(values.position() + at, vector[at]);
        }
    }

    static void unsupportedSourceParameter(String call, int parameter) {
        switch (parameter) {
            case AL_MIN_GAIN:
            case AL_MAX_GAIN:
            case AL_CONE_INNER_ANGLE:
            case AL_CONE_OUTER_ANGLE:
            case AL_CONE_OUTER_GAIN:
            case AL_DIRECTION:
                throw new UnsupportedOperationException(call + " with parameter 0x"
                        + Integer.toHexString(parameter) + " is not emulated; web audio's panner "
                        + "has no equivalent, and a source at the wrong volume is worse than a "
                        + "stack trace");
            default:
                state().fail(AL_INVALID_ENUM);
        }
    }

    // AL_EXT_direct_context, which ALCapabilities reports absent
    static UnsupportedOperationException direct() {
        return new UnsupportedOperationException("AL_EXT_direct_context is not supported");
    }

    public static int alGetErrorDirect(long context) {
        throw direct();
    }

    public static void alEnableDirect(long context, int arg1) {
        throw direct();
    }

    public static void alDisableDirect(long context, int arg1) {
        throw direct();
    }

    public static boolean alIsEnabledDirect(long context, int arg1) {
        throw direct();
    }

    public static boolean alGetBooleanDirect(long context, int arg1) {
        throw direct();
    }

    public static int alGetIntegerDirect(long context, int arg1) {
        throw direct();
    }

    public static float alGetFloatDirect(long context, int arg1) {
        throw direct();
    }

    public static double alGetDoubleDirect(long context, int arg1) {
        throw direct();
    }

    public static void alGetBooleanvDirect(long context, int arg1, ByteBuffer arg2) {
        throw direct();
    }

    public static void alGetIntegervDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static void alGetFloatvDirect(long context, int arg1, FloatBuffer arg2) {
        throw direct();
    }

    public static void alGetDoublevDirect(long context, int arg1, DoubleBuffer arg2) {
        throw direct();
    }

    public static String alGetStringDirect(long context, int arg1) {
        throw direct();
    }

    public static void alDistanceModelDirect(long context, int arg1) {
        throw direct();
    }

    public static void alDopplerFactorDirect(long context, float arg1) {
        throw direct();
    }

    public static void alListenerfDirect(long context, int arg1, float arg2) {
        throw direct();
    }

    public static void alListeneriDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alListener3fDirect(long context, int arg1, float arg2, float arg3,
                                          float arg4) {
        throw direct();
    }

    public static void alListenerfvDirect(long context, int arg1, FloatBuffer arg2) {
        throw direct();
    }

    public static void alGetListenerfDirect(long context, int arg1, FloatBuffer arg2) {
        throw direct();
    }

    public static float alGetListenerfDirect(long context, int arg1) {
        throw direct();
    }

    public static void alGetListeneriDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static int alGetListeneriDirect(long context, int arg1) {
        throw direct();
    }

    public static void alGetListener3fDirect(long context, int arg1, FloatBuffer arg2,
                                             FloatBuffer arg3, FloatBuffer arg4) {
        throw direct();
    }

    public static void alGetListenerfvDirect(long context, int arg1, FloatBuffer arg2) {
        throw direct();
    }

    public static void alGenSourcesDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static int alGenSourcesDirect(long context) {
        throw direct();
    }

    public static void alDeleteSourcesDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alDeleteSourcesDirect(long context, int arg1) {
        throw direct();
    }

    public static boolean alIsSourceDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourcefDirect(long context, int arg1, int arg2, float arg3) {
        throw direct();
    }

    public static void alSource3fDirect(long context, int arg1, int arg2, float arg3, float arg4,
                                        float arg5) {
        throw direct();
    }

    public static void alSourcefvDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static void alSourceiDirect(long context, int arg1, int arg2, int arg3) {
        throw direct();
    }

    public static void alGetSourcefDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static float alGetSourcefDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alGetSource3fDirect(long context, int arg1, int arg2, FloatBuffer arg3,
                                           FloatBuffer arg4, FloatBuffer arg5) {
        throw direct();
    }

    public static void alGetSourcefvDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static void alGetSourceiDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static int alGetSourceiDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alGetSourceivDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static void alSourceQueueBuffersDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static void alSourceQueueBuffersDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alSourceUnqueueBuffersDirect(long context, int arg1, IntBuffer arg2) {
        throw direct();
    }

    public static int alSourceUnqueueBuffersDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourcePlayDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourcePauseDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourceStopDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourceRewindDirect(long context, int arg1) {
        throw direct();
    }

    public static void alSourcePlayvDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alSourcePausevDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alSourceStopvDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alSourceRewindvDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alGenBuffersDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static int alGenBuffersDirect(long context) {
        throw direct();
    }

    public static void alDeleteBuffersDirect(long context, IntBuffer arg1) {
        throw direct();
    }

    public static void alDeleteBuffersDirect(long context, int arg1) {
        throw direct();
    }

    public static boolean alIsBufferDirect(long context, int arg1) {
        throw direct();
    }

    public static void alGetBufferfDirect(long context, int arg1, int arg2, FloatBuffer arg3) {
        throw direct();
    }

    public static float alGetBufferfDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alGetBufferiDirect(long context, int arg1, int arg2, IntBuffer arg3) {
        throw direct();
    }

    public static int alGetBufferiDirect(long context, int arg1, int arg2) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, ByteBuffer arg3,
                                          int arg4) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, ShortBuffer arg3,
                                          int arg4) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, IntBuffer arg3,
                                          int arg4) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, FloatBuffer arg3,
                                          int arg4) {
        throw direct();
    }

    public static int alGetEnumValueDirect(long context, ByteBuffer arg1) {
        throw direct();
    }

    public static int alGetEnumValueDirect(long context, CharSequence arg1) {
        throw direct();
    }

    public static long alGetProcAddressDirect(long context, ByteBuffer arg1) {
        throw direct();
    }

    public static long alGetProcAddressDirect(long context, CharSequence arg1) {
        throw direct();
    }

    public static boolean alIsExtensionPresentDirect(long context, ByteBuffer arg1) {
        throw direct();
    }

    public static boolean alIsExtensionPresentDirect(long context, CharSequence arg1) {
        throw direct();
    }

    public static void alGetIntegervDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alGetFloatvDirect(long context, int arg1, float[] arg2) {
        throw direct();
    }

    public static void alGetDoublevDirect(long context, int arg1, double[] arg2) {
        throw direct();
    }

    public static void alListenerfvDirect(long context, int arg1, float[] arg2) {
        throw direct();
    }

    public static void alGetListenerfDirect(long context, int arg1, float[] arg2) {
        throw direct();
    }

    public static void alGetListeneriDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alGetListener3fDirect(long context, int arg1, float[] arg2, float[] arg3,
                                             float[] arg4) {
        throw direct();
    }

    public static void alGetListenerfvDirect(long context, int arg1, float[] arg2) {
        throw direct();
    }

    public static void alGenSourcesDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alDeleteSourcesDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alSourcefvDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    public static void alGetSourcefDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    public static void alGetSource3fDirect(long context, int arg1, int arg2, float[] arg3,
                                           float[] arg4, float[] arg5) {
        throw direct();
    }

    public static void alGetSourcefvDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    public static void alGetSourceiDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alGetSourceivDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alSourceQueueBuffersDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alSourceUnqueueBuffersDirect(long context, int arg1, int[] arg2) {
        throw direct();
    }

    public static void alSourcePlayvDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alSourcePausevDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alSourceStopvDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alSourceRewindvDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alGenBuffersDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alDeleteBuffersDirect(long context, int[] arg1) {
        throw direct();
    }

    public static void alGetBufferfDirect(long context, int arg1, int arg2, float[] arg3) {
        throw direct();
    }

    public static void alGetBufferiDirect(long context, int arg1, int arg2, int[] arg3) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, short[] arg3,
                                          int arg4) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, int[] arg3, int arg4) {
        throw direct();
    }

    public static void alBufferDataDirect(long context, int arg1, int arg2, float[] arg3,
                                          int arg4) {
        throw direct();
    }
}
