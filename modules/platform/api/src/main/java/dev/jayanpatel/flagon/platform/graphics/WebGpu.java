package dev.jayanpatel.flagon.platform.graphics;

import java.util.Map;

public interface WebGpu {
    String canvasFormat();

    boolean hasFeature(String name);

    double limit(String name);

    String adapterInfo(String name);

    // device.create<Kind>, such as "Buffer", "Texture" or "RenderPipeline"
    Object create(String kind, Map<String, ?> descriptor);

    Object createView(Object texture, Map<String, ?> descriptor);

    void destroy(Object handle);

    void writeBuffer(Object buffer, long offset, byte[] data, int start, int size);

    void writeTexture(Map<String, ?> destination, byte[] data, int start, int size,
                      Map<String, ?> layout, int width, int height, int depth);

    // ---- encoders

    Object createEncoder();

    Object beginRenderPass(Object encoder, Map<String, ?> descriptor);

    Object beginComputePass(Object encoder);

    void end(Object pass);

    void submit(Object encoder);

    void copyBufferToBuffer(Object encoder, Object source, long sourceOffset, Object target,
                            long targetOffset, long size);

    // "BufferToTexture", "TextureToBuffer" or "TextureToTexture"
    void copy(Object encoder, String kind, Map<String, ?> source, Map<String, ?> target,
              int width, int height, int depth);

    void clearBuffer(Object encoder, Object buffer, long offset, long size);

    void resolveQuerySet(Object encoder, Object set, int first, int count, Object buffer,
                         long offset);

    // ---- passes

    void setPipeline(Object pass, Object pipeline);

    void setBindGroup(Object pass, int index, Object group, int[] dynamicOffsets);

    void setVertexBuffer(Object pass, int slot, Object buffer, long offset, long size);

    void setIndexBuffer(Object pass, Object buffer, String format, long offset, long size);

    void draw(Object pass, int vertices, int instances, int firstVertex, int firstInstance);

    void drawIndexed(Object pass, int indices, int instances, int firstIndex, int baseVertex,
                     int firstInstance);

    void drawIndirect(Object pass, Object buffer, long offset, boolean indexed);

    void dispatch(Object pass, int x, int y, int z);

    void dispatchIndirect(Object pass, Object buffer, long offset);

    void setViewport(Object pass, float x, float y, float width, float height, float near,
                     float far);

    void setScissor(Object pass, int x, int y, int width, int height);

    void setBlendConstant(Object pass, double red, double green, double blue, double alpha);

    void setStencilReference(Object pass, int reference);

    void beginOcclusionQuery(Object pass, int index);

    void endOcclusionQuery(Object pass);

    // ---- completion

    // runs when the work submitted so far finishes
    void whenDone(Runnable done);

    // pauses the calling green thread until the work submitted so far finishes
    void waitIdle();

    // pauses the calling green thread; the buffer has MAP_READ usage
    byte[] read(Object buffer, int size);

    // draws this texture view on the canvas at the display's next present
    void present(Object view);
}
