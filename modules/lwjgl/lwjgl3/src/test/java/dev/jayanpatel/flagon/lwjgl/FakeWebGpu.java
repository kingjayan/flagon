package dev.jayanpatel.flagon.lwjgl;

import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// a webgpu device that records each call as a line and hands out named handles
final class FakeWebGpu implements WebGpu {
    final List<String> calls = new ArrayList<>();
    final Map<String, Map<String, ?>> created = new HashMap<>();
    final Map<String, byte[]> buffers = new HashMap<>();
    private final List<Runnable> pending = new ArrayList<>();
    private int next;

    String last(String prefix) {
        for (int at = calls.size() - 1; at >= 0; at--) {
            if (calls.get(at).startsWith(prefix)) {
                return calls.get(at);
            }
        }
        return null;
    }

    long count(String prefix) {
        return calls.stream().filter(call -> call.startsWith(prefix)).count();
    }

    @Override
    public String canvasFormat() {
        return "bgra8unorm";
    }

    @Override
    public boolean hasFeature(String name) {
        return name.equals("float32-filterable");
    }

    @Override
    public double limit(String name) {
        return switch (name) {
            case "maxTextureDimension1D", "maxTextureDimension2D" -> 8192;
            case "maxTextureDimension3D", "maxTextureArrayLayers" -> 256;
            case "maxBindGroups" -> 4;
            case "maxUniformBufferBindingSize" -> 65536;
            case "maxStorageBufferBindingSize" -> 1 << 27;
            case "minUniformBufferOffsetAlignment", "minStorageBufferOffsetAlignment" -> 256;
            case "maxVertexAttributes" -> 16;
            case "maxVertexBuffers" -> 8;
            case "maxColorAttachments" -> 8;
            case "maxComputeWorkgroupSizeX", "maxComputeWorkgroupSizeY" -> 256;
            case "maxComputeWorkgroupSizeZ" -> 64;
            default -> 16;
        };
    }

    @Override
    public String adapterInfo(String name) {
        return name.equals("description") ? "fake" : "";
    }

    private String handle(String kind) {
        return kind + "#" + next++;
    }

    @Override
    public Object create(String kind, Map<String, ?> descriptor) {
        String handle = handle(kind);
        created.put(handle, descriptor);
        calls.add("create" + kind + " " + handle);
        if (kind.equals("Buffer")) {
            buffers.put(handle, new byte[(int) ((Number) descriptor.get("size")).longValue()]);
        }
        return handle;
    }

    @Override
    public Object createView(Object texture, Map<String, ?> descriptor) {
        String handle = handle("View");
        created.put(handle, descriptor);
        return handle;
    }

    @Override
    public void destroy(Object handle) {
        calls.add("destroy " + handle);
    }

    @Override
    public void writeBuffer(Object buffer, long offset, ByteBuffer data) {
        byte[] bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        calls.add("writeBuffer " + buffer + " " + offset + " "
                + Arrays.toString(bytes));
        System.arraycopy(bytes, 0, buffers.get((String) buffer), (int) offset, bytes.length);
    }

    @Override
    public void writeTexture(Map<String, ?> destination, ByteBuffer data,
                             Map<String, ?> layout, int width, int height, int depth) {
        calls.add("writeTexture " + destination.get("texture") + " " + data.remaining() + " "
                + layout.get("bytesPerRow"));
    }

    @Override
    public Object createEncoder() {
        return handle("Encoder");
    }

    @Override
    public Object beginRenderPass(Object encoder, Map<String, ?> descriptor) {
        calls.add("beginRenderPass " + descriptor);
        return handle("Pass");
    }

    @Override
    public Object beginComputePass(Object encoder) {
        calls.add("beginComputePass");
        return handle("Pass");
    }

    @Override
    public void end(Object pass) {
        calls.add("end");
    }

    @Override
    public void submit(Object encoder) {
        calls.add("submit");
    }

    @Override
    public void copyBufferToBuffer(Object encoder, Object source, long sourceOffset,
                                   Object target, long targetOffset, long size) {
        calls.add("copyBufferToBuffer " + source + " " + sourceOffset + " " + target + " "
                + targetOffset + " " + size);
        System.arraycopy(buffers.get((String) source), (int) sourceOffset,
                buffers.get((String) target), (int) targetOffset, (int) size);
    }

    @Override
    public void copy(Object encoder, String kind, Map<String, ?> source, Map<String, ?> target,
                     int width, int height, int depth) {
        calls.add("copy" + kind + " " + width + "x" + height + "x" + depth);
    }

    @Override
    public void clearBuffer(Object encoder, Object buffer, long offset, long size) {
        calls.add("clearBuffer " + buffer);
    }

    @Override
    public void resolveQuerySet(Object encoder, Object set, int first, int count, Object buffer,
                                long offset) {
        calls.add("resolveQuerySet " + count);
    }

    @Override
    public void setPipeline(Object pass, Object pipeline) {
        calls.add("setPipeline " + pipeline);
    }

    @Override
    public void setBindGroup(Object pass, int index, Object group, int[] dynamicOffsets) {
        calls.add("setBindGroup " + index + " " + group + " " + Arrays.toString(dynamicOffsets));
    }

    @Override
    public void setVertexBuffer(Object pass, int slot, Object buffer, long offset, long size) {
        calls.add("setVertexBuffer " + slot + " " + buffer + " " + offset);
    }

    @Override
    public void setIndexBuffer(Object pass, Object buffer, String format, long offset,
                               long size) {
        calls.add("setIndexBuffer " + buffer + " " + format);
    }

    @Override
    public void draw(Object pass, int vertices, int instances, int firstVertex,
                     int firstInstance) {
        calls.add("draw " + vertices + " " + instances);
    }

    @Override
    public void drawIndexed(Object pass, int indices, int instances, int firstIndex,
                            int baseVertex, int firstInstance) {
        calls.add("drawIndexed " + indices + " " + instances);
    }

    @Override
    public void drawIndirect(Object pass, Object buffer, long offset, boolean indexed) {
        calls.add("drawIndirect " + offset + " " + indexed);
    }

    @Override
    public void dispatch(Object pass, int x, int y, int z) {
        calls.add("dispatch " + x + " " + y + " " + z);
    }

    @Override
    public void dispatchIndirect(Object pass, Object buffer, long offset) {
        calls.add("dispatchIndirect " + offset);
    }

    @Override
    public void setViewport(Object pass, float x, float y, float width, float height,
                            float near, float far) {
        calls.add("setViewport " + x + " " + y + " " + width + " " + height);
    }

    @Override
    public void setScissor(Object pass, int x, int y, int width, int height) {
        calls.add("setScissor " + x + " " + y + " " + width + " " + height);
    }

    @Override
    public void setBlendConstant(Object pass, double red, double green, double blue,
                                 double alpha) {
    }

    @Override
    public void setStencilReference(Object pass, int reference) {
    }

    @Override
    public void beginOcclusionQuery(Object pass, int index) {
        calls.add("beginOcclusionQuery " + index);
    }

    @Override
    public void endOcclusionQuery(Object pass) {
        calls.add("endOcclusionQuery");
    }

    @Override
    public void whenDone(Runnable done) {
        pending.add(done);
    }

    @Override
    public void waitIdle() {
        calls.add("waitIdle");
        List<Runnable> ready = new ArrayList<>(pending);
        pending.clear();
        ready.forEach(Runnable::run);
    }

    @Override
    public byte[] read(Object buffer, int size) {
        calls.add("read " + buffer);
        return Arrays.copyOf(buffers.get((String) buffer), size);
    }

    @Override
    public void present(Object view) {
        calls.add("present");
    }
}
