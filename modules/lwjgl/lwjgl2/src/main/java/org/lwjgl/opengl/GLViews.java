package org.lwjgl.opengl;

import dev.jayanpatel.flagon.lwjgl.internal.Buffers;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

/** lwjgl 3's array and typed-buffer overloads, seen as the buffers the main forms take */
final class GLViews {

    private GLViews() {
    }

    static ShortBuffer of(short[] values) {
        return values == null ? null : ShortBuffer.wrap(values);
    }

    static IntBuffer of(int[] values) {
        return values == null ? null : IntBuffer.wrap(values);
    }

    static FloatBuffer of(float[] values) {
        return values == null ? null : FloatBuffer.wrap(values);
    }

    static DoubleBuffer of(double[] values) {
        return values == null ? null : DoubleBuffer.wrap(values);
    }

    static LongBuffer of(long[] values) {
        return values == null ? null : LongBuffer.wrap(values);
    }

    /** the remaining elements as native-order bytes */
    static ByteBuffer bytes(Buffer data) {
        return data == null ? null
                : ByteBuffer.wrap(Buffers.readRemaining(data)).order(ByteOrder.nativeOrder());
    }
}
