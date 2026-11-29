package dev.jayanpatel.flagon.platform;

import java.io.ByteArrayOutputStream;

public final class Streams {

    private Streams() {
    }

    public static void writeBytes(ByteArrayOutputStream stream, byte[] bytes) {
        stream.write(bytes, 0, bytes.length);
    }
}
