package dev.jayanpatel.flagon.platform.audio;

import dev.jayanpatel.flagon.platform.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SilentAudioDeviceTest {

    /** a clock the test moves by hand, so playback can be watched running out. */
    private static final class TestClock implements Clock {
        long millis = 1_000L;

        @Override
        public long currentTimeMillis() {
            return millis;
        }

        @Override
        public long nanoTime() {
            return millis * 1_000_000L;
        }
    }

    private TestClock clock;
    private SilentAudioDevice device;

    @BeforeEach
    void setUp() {
        clock = new TestClock();
        device = new SilentAudioDevice(clock);
    }

    /** one second of 16-bit mono at 8 kHz. */
    private int oneSecondBuffer() {
        int buffer = device.createBuffer();
        device.bufferData(buffer, AudioFormat.MONO_16, new byte[16_000], 16_000, 8_000);
        return buffer;
    }

    @Test
    void genUniqueNames() {
        int first = device.createBuffer();
        int second = device.createSource();

        assertTrue(device.isBuffer(first));
        assertTrue(device.isSource(second));
        assertFalse(device.isBuffer(second));
        assertFalse(device.isSource(first));
    }

    @Test
    void reportsBuf() {
        int buffer = oneSecondBuffer();

        assertEquals(AudioFormat.MONO_16, device.bufferFormat(buffer));
        assertEquals(8_000, device.bufferSampleRate(buffer));
        assertEquals(16_000, device.bufferSizeInBytes(buffer));
    }

    @Test
    void startsInitial() {
        int source = device.createSource();

        assertEquals(SourceState.INITIAL, device.sourceState(source));
    }

    @Test
    void stopsEmptySrc() {
        int source = device.createSource();

        device.play(source);

        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    /** the point of timing a silent device: code that waits for a sound to end has to be let go. */
    @Test
    void stopsAtEnd() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.play(source);

        clock.millis += 500;
        assertEquals(SourceState.PLAYING, device.sourceState(source));

        clock.millis += 600;
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void loops() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.setLooping(source, true);
        device.play(source);

        clock.millis += 10_000;

        assertEquals(SourceState.PLAYING, device.sourceState(source));
    }

    @Test
    void resumesFromPause() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.play(source);

        clock.millis += 900;
        device.pause(source);
        assertEquals(SourceState.PAUSED, device.sourceState(source));

        clock.millis += 10_000;
        device.play(source);
        assertEquals(SourceState.PLAYING, device.sourceState(source));

        clock.millis += 200;
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void rewindsOnStop() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.play(source);
        clock.millis += 500;
        device.stop(source);

        device.play(source);
        clock.millis += 900;

        assertEquals(SourceState.PLAYING, device.sourceState(source));
    }

    @Test
    void rewinds() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.play(source);
        device.rewind(source);

        assertEquals(SourceState.INITIAL, device.sourceState(source));
    }

    /** a doubled rate plays a one-second buffer out in half a second. */
    @Test
    void scalesByPitch() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.setPitch(source, 2.0f);
        device.play(source);

        clock.millis += 400;
        assertEquals(SourceState.PLAYING, device.sourceState(source));

        clock.millis += 200;
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void keepsPlayedOnPitchChange() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.play(source);

        clock.millis += 900;
        device.setPitch(source, 4.0f);
        assertEquals(SourceState.PLAYING, device.sourceState(source));

        clock.millis += 50;
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void rejectsZeroPitch() {
        int source = device.createSource();

        assertThrows(AudioException.class, () -> device.setPitch(source, 0.0f));
    }

    @Test
    void rejectsUnknownBuf() {
        int source = device.createSource();

        assertThrows(AudioException.class, () -> device.attachBuffer(source, 404));
    }

    @Test
    void detachesBuf() {
        int source = device.createSource();
        device.attachBuffer(source, oneSecondBuffer());
        device.attachBuffer(source, AudioDevice.NO_BUFFER);

        assertEquals(AudioDevice.NO_BUFFER, device.attachedBuffer(source));
        device.play(source);
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void roundTripsVecs() {
        int source = device.createSource();
        device.setSourcePosition(source, 1.0f, 2.0f, 3.0f);
        device.setSourceVelocity(source, -1.0f, 0.0f, 0.5f);
        device.setListenerPosition(4.0f, 5.0f, 6.0f);

        float[] read = new float[3];
        device.sourcePosition(source, read);
        assertArrayEquals(new float[] {1.0f, 2.0f, 3.0f}, read);
        device.sourceVelocity(source, read);
        assertArrayEquals(new float[] {-1.0f, 0.0f, 0.5f}, read);
        device.listenerPosition(read);
        assertArrayEquals(new float[] {4.0f, 5.0f, 6.0f}, read);
    }

    @Test
    void defaultsOrientation() {
        float[] read = new float[6];
        device.listenerOrientation(read);

        assertArrayEquals(new float[] {0.0f, 0.0f, -1.0f, 0.0f, 1.0f, 0.0f}, read);
    }

    @Test
    void rejectsShortOrientation() {
        assertThrows(AudioException.class, () -> device.setListenerOrientation(new float[3]));
    }

    @Test
    void rejectsDeleted() {
        int source = device.createSource();
        device.deleteSource(source);

        assertFalse(device.isSource(source));
        assertThrows(AudioException.class, () -> device.play(source));
    }

    @Test
    void releasesOnShutdown() {
        int source = device.createSource();
        int buffer = oneSecondBuffer();

        device.setDistanceModel(DistanceModel.LINEAR);
        device.setListenerGain(0.5f);

        device.shutdown();

        assertFalse(device.isSource(source));
        assertFalse(device.isBuffer(buffer));
        assertEquals(DistanceModel.INVERSE_CLAMPED, device.distanceModel());
        assertEquals(1.0f, device.listenerGain());
    }

    /** a queue is played through in order, and its clock keeps running as buffers are taken back */
    @Test
    void countsProcessed() {
        int source = device.createSource();
        int first = oneSecondBuffer();
        int second = oneSecondBuffer();
        device.queueBuffers(source, new int[]{first, second});

        assertEquals(2, device.buffersQueued(source));
        device.play(source);

        clock.millis += 1_100;
        assertEquals(1, device.buffersProcessed(source));
        assertEquals(SourceState.PLAYING, device.sourceState(source));

        assertArrayEquals(new int[]{first}, device.unqueueBuffers(source, 1));
        assertEquals(1, device.buffersQueued(source));
        assertEquals(0, device.buffersProcessed(source));

        clock.millis += 1_000;
        assertEquals(1, device.buffersProcessed(source));
        assertEquals(SourceState.STOPPED, device.sourceState(source));
    }

    @Test
    void rejectsPlayingUnqueue() {
        int source = device.createSource();
        device.queueBuffers(source, new int[]{oneSecondBuffer()});
        device.play(source);

        assertThrows(AudioException.class, () -> device.unqueueBuffers(source, 1));
    }

    @Test
    void rejectsMixedQueue() {
        int streaming = device.createSource();
        int buffer = oneSecondBuffer();
        device.queueBuffers(streaming, new int[]{buffer});
        device.play(streaming);
        assertThrows(AudioException.class, () -> device.attachBuffer(streaming, buffer));

        int single = device.createSource();
        device.attachBuffer(single, buffer);
        assertThrows(AudioException.class, () -> device.queueBuffers(single, new int[]{buffer}));
    }

    @Test
    void marksQueuePlayedOnStop() {
        int source = device.createSource();
        device.queueBuffers(source, new int[]{oneSecondBuffer(), oneSecondBuffer()});
        device.play(source);

        device.stop(source);

        assertEquals(2, device.buffersProcessed(source));
        assertEquals(2, device.unqueueBuffers(source, 2).length);
    }
}
