package org.example.arcade;

import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Random;

public final class Tones {
    private static final int RATE = 22_050;

    private final ArrayList<Integer> sources = new ArrayList<>();
    private final ArrayList<Integer> buffers = new ArrayList<>();
    private final Random noise = new Random(7);

    // soft overtones and a fading tail
    public int note(float hertz, int millis, float gain) {
        int frames = RATE * millis / 1000;
        float[] wave = new float[frames];
        for (int frame = 0; frame < frames; frame++) {
            double phase = 2.0 * Math.PI * hertz * frame / RATE;
            double tone = Math.sin(phase) + 0.3 * Math.sin(2.0 * phase)
                    + 0.12 * Math.sin(3.0 * phase);
            wave[frame] = (float) (tone * envelope(frame, frames) * 0.7);
        }
        return source(wave, gain);
    }

    // a pitch glide, square-ish for a retro edge
    public int glide(float fromHertz, float toHertz, int millis, float gain) {
        int frames = RATE * millis / 1000;
        float[] wave = new float[frames];
        double phase = 0.0;
        for (int frame = 0; frame < frames; frame++) {
            double hertz = fromHertz + (toHertz - fromHertz) * frame / frames;
            phase += 2.0 * Math.PI * hertz / RATE;
            double square = Math.tanh(4.0 * Math.sin(phase));
            wave[frame] = (float) (square * envelope(frame, frames) * 0.45);
        }
        return source(wave, gain);
    }

    // low rumble for explosions
    public int rumble(int millis, float gain) {
        int frames = RATE * millis / 1000;
        float[] wave = new float[frames];
        float smooth = 0.0f;
        for (int frame = 0; frame < frames; frame++) {
            smooth += (noise.nextFloat() * 2.0f - 1.0f - smooth) * 0.18f;
            wave[frame] = smooth * 2.2f * (float) envelope(frame, frames);
        }
        return source(wave, gain);
    }

    public static void play(int source) {
        AL10.alSourceStop(source);
        AL10.alSourcePlay(source);
    }

    public void release() {
        for (int source : sources) {
            AL10.alDeleteSources(source);
        }
        for (int buffer : buffers) {
            AL10.alDeleteBuffers(buffer);
        }
        sources.clear();
        buffers.clear();
    }

    private static double envelope(int frame, int frames) {
        double attack = Math.min(1.0, frame / (RATE * 0.004));
        double left = 1.0 - (double) frame / frames;
        return attack * left * left;
    }

    private int source(float[] wave, float gain) {
        ByteBuffer pcm = BufferUtils.createByteBuffer(wave.length * 2);
        for (float value : wave) {
            short sample = (short) (Math.max(-1.0f, Math.min(1.0f, value)) * Short.MAX_VALUE);
            pcm.put((byte) (sample & 0xFF)).put((byte) ((sample >> 8) & 0xFF));
        }
        pcm.flip();
        int buffer = AL10.alGenBuffers();
        AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, pcm, RATE);
        int source = AL10.alGenSources();
        AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
        AL10.alSourcef(source, AL10.AL_GAIN, gain);
        buffers.add(buffer);
        sources.add(source);
        return source;
    }
}
