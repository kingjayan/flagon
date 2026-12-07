package dev.jayanpatel.flagon.platform;

import java.nio.Buffer;
import java.nio.ByteBuffer;

// teavm's buffers stop at java 8
public final class Buffers {

    private Buffers() {
    }

    public static ByteBuffer slice(ByteBuffer buffer, int index, int length) {
        ByteBuffer copy = buffer.duplicate();
        // Buffer's own setters: teavm has no covariant ones
        ((Buffer) copy).limit(index + length);
        ((Buffer) copy).position(index);
        return copy.slice();
    }
}
