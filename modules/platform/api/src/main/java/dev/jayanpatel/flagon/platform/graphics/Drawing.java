package dev.jayanpatel.flagon.platform.graphics;

import dev.jayanpatel.flagon.platform.UnsupportedCapabilityException;

import java.io.IOException;

public interface Drawing {
    boolean isAvailable();

    Canvas2D canvas(int width, int height);

    Decoded decode(byte[] file) throws IOException;

    record Decoded(int width, int height, int[] argb) {
    }

    static Drawing unavailable(String reason) {
        return new Drawing() {
            @Override
            public boolean isAvailable() {
                return false;
            }

            @Override
            public Canvas2D canvas(int width, int height) {
                throw new UnsupportedCapabilityException(reason);
            }

            @Override
            public Decoded decode(byte[] file) throws IOException {
                throw new IOException(reason);
            }
        };
    }
}
