package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.audio.AudioDevice;
import dev.jayanpatel.flagon.runtime.Program;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.ALCcontext;
import org.lwjgl.openal.ALCdevice;
import org.lwjgl.util.WaveData;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 unmodified openal against the browser's mixer, from raw pcm to a source running out
 */
public final class AudioDemoProgram implements Program {

    private static final int SAMPLE_RATE = 22_050;
    private static final int TONE_MILLIS = 250;
    private static final float TONE_HZ = 440.0f;

    @Override
    public String id() {
        return "audio";
    }

    @Override
    public String description() {
        return "plays pcm through OpenAL";
    }

    @Override
    public void run(String[] arguments) throws Exception {
        ConsoleSink console = Platforms.get().console();
        context(console);
        lwjgl3(console);
        AL.create();
        try {
            console.info("audio device: " + AL10.alGetString(AL10.AL_RENDERER));
            console.info("output live: " + Platforms.get().audio().isOutputLive());

            int buffer = AL10.alGenBuffers();
            ByteBuffer pcm = tone();
            AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, pcm, SAMPLE_RATE);
            console.info("buffered " + AL10.alGetBufferi(buffer, AL10.AL_SIZE) + " bytes at "
                    + AL10.alGetBufferi(buffer, AL10.AL_FREQUENCY) + " Hz");

            int source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcef(source, AL10.AL_GAIN, 0.2f);
            AL10.alSource3f(source, AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
            AL10.alListener3f(AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
            check(console, "setup");

            AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, 2.0f);
            AL10.alDistanceModel(AL10.AL_NONE);
            console.info("distance model: "
                    + (AL10.alGetInteger(AL10.AL_DISTANCE_MODEL) == AL10.AL_NONE)
                    + ", rolloff kept: "
                    + (AL10.alGetSourcef(source, AL10.AL_ROLLOFF_FACTOR) == 2.0f));
            AL10.alDistanceModel(AL10.AL_INVERSE_DISTANCE_CLAMPED);

            doppler(console, source);
            play(console, source);
            streamed(console);
            wave(console);
            latch(console);

            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
            console.info("released: " + !AL10.alIsSource(source) + " " + !AL10.alIsBuffer(buffer));
            check(console, "teardown");
        } finally {
            AL.destroy();
        }
        restart(console);
        console.info("audio: done");
    }

    /** a game that reloads its sounds destroys openal and creates it again on the same mixer */
    private void restart(ConsoleSink console) throws Exception {
        AL.create();
        try {
            int buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, tone(), SAMPLE_RATE);
            int source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            console.info("restarted: output live " + Platforms.get().audio().isOutputLive());
            play(console, source);
        } finally {
            AL.destroy();
        }
    }

    /** a source is only proved to have played by taking as long to finish as its buffer is long. */
    private void play(ConsoleSink console, int source) throws Exception {
        AL10.alSourcePlay(source);
        console.info("source state: " + name(AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE)));

        long started = Platforms.get().clock().currentTimeMillis();
        long waited = 0;
        while (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING
                && waited < 5_000) {
            Thread.sleep(20);
            waited = Platforms.get().clock().currentTimeMillis() - started;
        }
        console.info("source state: " + name(AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE))
                + " after " + waited + " ms");
        if (waited < TONE_MILLIS / 2) {
            throw new IllegalStateException(
                    "a " + TONE_MILLIS + " ms tone ended after " + waited + " ms; nothing played");
        }
    }

    /** the context layer a game opens before its first al* call */
    private void context(ConsoleSink console) {
        ALCdevice device = ALC10.alcOpenDevice((String) null);
        ALCcontext context = ALC10.alcCreateContext(device, null);
        boolean current = ALC10.alcMakeContextCurrent(context) == ALC10.ALC_TRUE;
        console.info("alc: " + ALC10.alcGetString(device, ALC10.ALC_DEFAULT_DEVICE_SPECIFIER)
                + ", current: " + current
                + ", no error: " + (ALC10.alcGetError(device) == ALC10.ALC_NO_ERROR));
    }

    /** the same mixer through lwjgl 3's handles, which stays current for the rest */
    private void lwjgl3(ConsoleSink console) {
        long device = ALC10.alcOpenDevice((ByteBuffer) null);
        ALCCapabilities deviceCapabilities = ALC.createCapabilities(device);
        long context = ALC10.alcCreateContext(device, (IntBuffer) null);
        ALC10.alcMakeContextCurrent(context);
        boolean openal11 = AL.createCapabilities(deviceCapabilities).OpenAL11;

        int buffer = AL10.alGenBuffers();
        AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, new short[SAMPLE_RATE / 10], SAMPLE_RATE);
        int[] sources = new int[1];
        AL10.alGenSources(sources);
        AL10.alSourcei(sources[0], AL10.AL_BUFFER, buffer);
        AL10.alSourcePlayv(sources);
        console.info("lwjgl 3: OpenAL11 " + openal11 + ", buffered "
                + AL10.alGetBufferi(buffer, AL10.AL_SIZE) + " bytes, "
                + name(AL10.alGetSourcei(sources[0], AL10.AL_SOURCE_STATE)) + ", no error "
                + (AL10.alGetError() == AL10.AL_NO_ERROR && ALC10.alcGetError(device) == 0));
        AL10.alSourceStopv(sources);
        AL10.alDeleteSources(sources);
        AL10.alDeleteBuffers(buffer);
    }

    /** what music is: buffers queued ahead, taken back as they play, and filled again */
    private void streamed(ConsoleSink console) throws Exception {
        int source = AL10.alGenSources();
        int first = AL10.alGenBuffers();
        int second = AL10.alGenBuffers();
        AL10.alBufferData(first, AL10.AL_FORMAT_MONO16, tone(), SAMPLE_RATE);
        AL10.alBufferData(second, AL10.AL_FORMAT_MONO16, tone(), SAMPLE_RATE);
        AL10.alSourcef(source, AL10.AL_GAIN, 0.2f);
        AL10.alSourceQueueBuffers(source, first);
        AL10.alSourceQueueBuffers(source, second);
        console.info("streamed: queued " + AL10.alGetSourcei(source, AL10.AL_BUFFERS_QUEUED));

        AL10.alSourcePlay(source);
        int taken = AudioDevice.NO_BUFFER;
        long started = Platforms.get().clock().currentTimeMillis();
        while (Platforms.get().clock().currentTimeMillis() - started < 5_000) {
            if (AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED) > 0) {
                taken = AL10.alSourceUnqueueBuffers(source);
                break;
            }
            Thread.sleep(20);
        }
        console.info("streamed: took back " + (taken == first) + ", queued "
                + AL10.alGetSourcei(source, AL10.AL_BUFFERS_QUEUED));

        AL10.alSourceQueueBuffers(source, taken);
        console.info("streamed: refilled to " + AL10.alGetSourcei(source, AL10.AL_BUFFERS_QUEUED));
        AL10.alSourceStop(source);
        AL10.alDeleteSources(source);
        check(console, "streaming");
    }

    /** a wave file read the way a game reads one off its classpath */
    private void wave(ConsoleSink console) {
        WaveData read = WaveData.create(waveFile());
        console.info("wave: mono16 " + (read.format == AL10.AL_FORMAT_MONO16) + " at "
                + read.samplerate + " Hz, " + read.data.remaining() + " bytes");

        int buffer = AL10.alGenBuffers();
        AL10.alBufferData(buffer, read.format, read.data, read.samplerate);
        console.info("wave: buffered " + AL10.alGetBufferi(buffer, AL10.AL_SIZE) + " bytes");
        read.dispose();
        AL10.alDeleteBuffers(buffer);
        check(console, "wave");
    }

    private byte[] waveFile() {
        ByteBuffer pcm = tone();
        byte[] samples = new byte[pcm.remaining()];
        pcm.get(samples);
        ByteArrayOutputStream wave = new ByteArrayOutputStream();
        tag(wave, "RIFF");
        int32(wave, 36 + samples.length);
        tag(wave, "WAVE");
        tag(wave, "fmt ");
        int32(wave, 16);
        int16(wave, 1);
        int16(wave, 1);
        int32(wave, SAMPLE_RATE);
        int32(wave, SAMPLE_RATE * 2);
        int16(wave, 2);
        int16(wave, 16);
        tag(wave, "data");
        int32(wave, samples.length);
        wave.write(samples, 0, samples.length);
        return wave.toByteArray();
    }

    private static void tag(ByteArrayOutputStream wave, String name) {
        for (int at = 0; at < 4; at++) {
            wave.write(name.charAt(at));
        }
    }

    private static void int16(ByteArrayOutputStream wave, int value) {
        wave.write(value & 0xFF);
        wave.write((value >> 8) & 0xFF);
    }

    private static void int32(ByteArrayOutputStream wave, int value) {
        int16(wave, value & 0xFFFF);
        int16(wave, (value >>> 16) & 0xFFFF);
    }

    /** openal reports a bad name through alGetError rather than by throwing, and so does this */
    private void latch(ConsoleSink console) {
        AL10.alSourcePlay(9_999);
        console.info("missing source reports "
                + (AL10.alGetError() == AL10.AL_INVALID_NAME ? "AL_INVALID_NAME" : "nothing"));
        console.info("error cleared: " + (AL10.alGetError() == AL10.AL_NO_ERROR));
    }

    private ByteBuffer tone() {
        int frames = SAMPLE_RATE * TONE_MILLIS / 1000;
        ByteBuffer pcm = BufferUtils.createByteBuffer(frames * 2);
        for (int frame = 0; frame < frames; frame++) {
            double angle = 2.0 * Math.PI * TONE_HZ * frame / SAMPLE_RATE;
            short sample = (short) (Math.sin(angle) * Short.MAX_VALUE);
            pcm.put((byte) (sample & 0xFF));
            pcm.put((byte) ((sample >> 8) & 0xFF));
        }
        pcm.flip();
        return pcm;
    }

    /** the shift a moving source gets, which web audio has no doppler of its own to give it */
    private void doppler(ConsoleSink console, int source) {
        AudioDevice device = Platforms.get().audio();
        AL10.alListener3f(AL10.AL_POSITION, 0.0f, 0.0f, 10.0f);
        AL10.alSource3f(source, AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
        AL10.alSource3f(source, AL10.AL_VELOCITY, 0.0f, 0.0f, 0.0f);
        console.info("doppler: still " + rounded(device.dopplerShift(source)));

        AL10.alSource3f(source, AL10.AL_VELOCITY, 0.0f, 0.0f, 34.33f);
        console.info("doppler: approaching " + rounded(device.dopplerShift(source)));

        AL10.alSource3f(source, AL10.AL_VELOCITY, 0.0f, 0.0f, -34.33f);
        console.info("doppler: receding " + rounded(device.dopplerShift(source)));

        AL10.alDopplerFactor(0.0f);
        console.info("doppler: switched off " + rounded(device.dopplerShift(source)));

        AL10.alDopplerFactor(1.0f);
        AL10.alSource3f(source, AL10.AL_VELOCITY, 0.0f, 0.0f, 0.0f);
        AL10.alListener3f(AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
        check(console, "doppler");
    }

    private static String rounded(float shift) {
        return String.valueOf(Math.round(shift * 100.0f) / 100.0f);
    }

    private void check(ConsoleSink console, String phase) {
        int error = AL10.alGetError();
        if (error != AL10.AL_NO_ERROR) {
            throw new IllegalStateException(phase + " left error 0x" + Integer.toHexString(error));
        }
        console.info(phase + ": no error");
    }

    private static String name(int state) {
        if (state == AL10.AL_PLAYING) {
            return "playing";
        }
        if (state == AL10.AL_PAUSED) {
            return "paused";
        }
        if (state == AL10.AL_STOPPED) {
            return "stopped";
        }
        return "initial";
    }
}
