package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.BufferTarget;
import dev.jayanpatel.flagon.platform.graphics.BufferUsage;
import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;

final class QuadIndices {
    private final GraphicsDevice device;
    private final int buffer;

    private int uploadedQuads;

    QuadIndices(GraphicsDevice device) {
        this.device = device;
        this.buffer = device.createBuffer();
    }

    void bind(int quads) {
        device.bindBuffer(BufferTarget.ELEMENT, buffer);
        if (quads <= uploadedQuads) {
            return;
        }
        // blocks ring around, so the quad count creeps up
        quads = Math.max(quads, uploadedQuads * 2);
        int[] indices = new int[quads * DrawMode.QUAD_INDICES];
        write(indices, quads);
        device.bufferData(BufferTarget.ELEMENT, indices, indices.length, BufferUsage.STATIC);
        uploadedQuads = quads;
    }

    static void write(int[] indices, int quads) {
        for (int quad = 0, out = 0; quad < quads; quad++) {
            int base = quad * DrawMode.QUAD_VERTICES;
            indices[out++] = base;
            indices[out++] = base + 1;
            indices[out++] = base + 2;
            indices[out++] = base;
            indices[out++] = base + 2;
            indices[out++] = base + 3;
        }
    }

    void dispose() {
        device.deleteBuffer(buffer);
    }
}
