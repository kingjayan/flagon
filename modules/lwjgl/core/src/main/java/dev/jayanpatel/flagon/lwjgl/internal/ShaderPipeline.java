package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;
import dev.jayanpatel.flagon.platform.graphics.IndexType;

public final class ShaderPipeline {
    private final GraphicsDevice device;
    private final StagingArrays staging;
    private final QuadIndices quadIndices;

    public ShaderPipeline(GraphicsDevice device, int attributes) {
        this.device = device;
        this.staging = new StagingArrays(device, attributes);
        this.quadIndices = new QuadIndices(device);
    }

    public void drawArrays(DrawMode mode, int first, int count, GenericArrays arrays) {
        int drawable = mode.usableVertices(count);
        if (drawable == 0 || !arrays.canDraw()) {
            return;
        }
        if (mode.isIndexed()) {
            bind(arrays, first, drawable, first);
            int quads = drawable / DrawMode.QUAD_VERTICES;
            quadIndices.bind(quads);
            device.drawElements(mode.primitive(), quads * DrawMode.QUAD_INDICES,
                    IndexType.UNSIGNED_INT, 0);
        } else {
            bind(arrays, first, drawable, 0);
            device.drawArrays(mode.primitive(), first, drawable);
        }
    }

    public void drawElements(DrawMode mode, int count, IndexType indexType, int offsetInBytes,
                             GenericArrays arrays) {
        if (count == 0 || !arrays.canDraw()) {
            return;
        }
        if (mode.isIndexed()) {
            throw new UnsupportedOperationException(
                    "glDrawElements cannot emulate GL_QUADS: expanding quads into triangle pairs "
                            + "means rewriting the index buffer, which belongs to the caller. draw "
                            + "the quads with glDrawArrays, or supply triangle indices");
        }
        bind(arrays, 0, StagingArrays.WHOLE, 0);
        device.drawElements(mode.primitive(), count, indexType, offsetInBytes);
    }

    public void drawArraysInstanced(DrawMode mode, int first, int count, int instances,
                                    GenericArrays arrays) {
        if (mode.isIndexed()) {
            throw new UnsupportedOperationException(
                    "glDrawArraysInstanced cannot emulate GL_QUADS; the core profile has no quads");
        }
        if (count == 0 || instances == 0 || !arrays.canDraw()) {
            return;
        }
        bind(arrays, first, count, 0);
        device.drawArraysInstanced(mode.primitive(), first, count, instances);
    }

    // webgl has no base vertex, so the attributes start baseVertex vertices later
    public void drawElementsInstanced(DrawMode mode, int count, IndexType indexType,
                                      int offsetInBytes, int instances, int baseVertex,
                                      GenericArrays arrays) {
        if (mode.isIndexed()) {
            throw new UnsupportedOperationException(
                    "glDrawElementsInstanced cannot emulate GL_QUADS; the core profile has no"
                            + " quads");
        }
        if (count == 0 || instances == 0 || !arrays.canDraw()) {
            return;
        }
        bind(arrays, 0, StagingArrays.WHOLE, baseVertex);
        device.drawElementsInstanced(mode.primitive(), count, indexType, offsetInBytes, instances);
    }

    private void bind(GenericArrays arrays, int first, int count, int base) {
        staging.begin();
        for (int slot = 0; slot < arrays.count(); slot++) {
            ClientArray array = arrays.slot(slot);
            if (array.isEnabled() && array.isBound()) {
                staging.need(array, first, count);
            }
        }
        for (int slot = 0; slot < arrays.count(); slot++) {
            ClientArray array = arrays.slot(slot);
            if (!array.isEnabled() || !array.isBound()) {
                device.disableAttribute(slot);
                continue;
            }
            device.enableAttribute(slot);
            staging.bind(slot, array, base);
            device.attributeDivisor(slot, array.divisor());
        }
    }

    public void dispose() {
        staging.dispose();
        quadIndices.dispose();
    }
}
