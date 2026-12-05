package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.browser.js.JsArrays;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.util.List;
import java.util.Map;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSNumber;
import org.teavm.jso.core.JSString;
import org.teavm.jso.typedarrays.Int8Array;
import org.teavm.jso.typedarrays.Uint32Array;

// the shared webgpu device as the platform's WebGpu; descriptors become js objects
final class WebGpuApi implements WebGpu {
    // the canvas's gl context, which shows presented views
    static WebGpuEsContext screen;

    private final JSObject device;
    private final JSObject queue;

    private static final class Handle {
        final JSObject value;

        Handle(JSObject value) {
            this.value = value;
        }
    }

    WebGpuApi(JSObject device) {
        this.device = device;
        this.queue = Gpu.queue(device);
    }

    private static Object wrap(JSObject value) {
        return value == null ? null : new Handle(value);
    }

    private static JSObject js(Object handle) {
        return ((Handle) handle).value;
    }

    private static JSObject convert(Object value) {
        if (value instanceof Handle handle) {
            return handle.value;
        }
        if (value instanceof Map<?, ?> map) {
            JSObject object = Gpu.object();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = (String) entry.getKey();
                Object field = entry.getValue();
                if (field instanceof String text) {
                    Gpu.set(object, key, text);
                } else if (field instanceof Number number) {
                    Gpu.set(object, key, number.doubleValue());
                } else if (field instanceof Boolean flag) {
                    Gpu.set(object, key, flag.booleanValue());
                } else if (field != null) {
                    Gpu.set(object, key, convert(field));
                }
            }
            return object;
        }
        if (value instanceof List<?> list) {
            JSObject array = Gpu.array();
            for (Object item : list) {
                if (item == null) {
                    Gpu.pushNull(array);
                } else {
                    Gpu.push(array, convert(item));
                }
            }
            return array;
        }
        if (value instanceof String text) {
            return JSString.valueOf(text);
        }
        if (value instanceof Number number) {
            return JSNumber.valueOf(number.doubleValue());
        }
        throw new IllegalArgumentException("no webgpu value for " + value);
    }

    @Override
    public String canvasFormat() {
        return Gpu.preferredFormat();
    }

    @Override
    public boolean hasFeature(String name) {
        return Gpu.feature(device, name);
    }

    @Override
    public double limit(String name) {
        return Gpu.limit(device, name);
    }

    @Override
    public String adapterInfo(String name) {
        return Gpu.info(device, name);
    }

    @JSBody(params = {"device", "kind", "descriptor"},
            script = "return self.__flagonGpu.create(device, kind, descriptor);")
    private static native JSObject create(JSObject device, String kind, JSObject descriptor);

    @Override
    public Object create(String kind, Map<String, ?> descriptor) {
        return wrap(create(device, kind, convert(descriptor)));
    }

    @JSBody(params = {"texture", "descriptor"}, script = "return texture.createView(descriptor);")
    private static native JSObject createView(JSObject texture, JSObject descriptor);

    @Override
    public Object createView(Object texture, Map<String, ?> descriptor) {
        return wrap(createView(js(texture), convert(descriptor)));
    }

    @JSBody(params = "object", script = "self.__flagonGpu.release(object);")
    private static native void destroy(JSObject object);

    @Override
    public void destroy(Object handle) {
        destroy(js(handle));
    }

    @Override
    public void writeBuffer(Object buffer, long offset, byte[] data, int start, int size) {
        Gpu.writeBuffer(queue, js(buffer), offset, JsArrays.bytes(data, data.length), start, size);
    }

    @JSBody(params = {"queue", "destination", "data", "start", "size", "layout", "width",
                      "height", "depth"},
            script = "self.__flagonGpu.writeTextureRange(queue, destination, data, start, size, "
                    + "layout, width, height, depth);")
    private static native void writeTexture(JSObject queue, JSObject destination, Int8Array data,
                                            int start, int size, JSObject layout, int width,
                                            int height, int depth);

    @Override
    public void writeTexture(Map<String, ?> destination, byte[] data, int start, int size,
                             Map<String, ?> layout, int width, int height, int depth) {
        writeTexture(queue, convert(destination), JsArrays.bytes(data, data.length), start, size,
                convert(layout), width, height, depth);
    }

    @Override
    public Object createEncoder() {
        return wrap(Gpu.createEncoder(device));
    }

    @Override
    public Object beginRenderPass(Object encoder, Map<String, ?> descriptor) {
        return wrap(Gpu.beginRenderPass(js(encoder), convert(descriptor)));
    }

    @Override
    public Object beginComputePass(Object encoder) {
        return wrap(Gpu.beginComputePass(js(encoder)));
    }

    @Override
    public void end(Object pass) {
        Gpu.end(js(pass));
    }

    @Override
    public void submit(Object encoder) {
        Gpu.submit(queue, js(encoder));
    }

    @Override
    public void copyBufferToBuffer(Object encoder, Object source, long sourceOffset,
                                   Object target, long targetOffset, long size) {
        Gpu.copyBuffer(js(encoder), js(source), sourceOffset, js(target), targetOffset, size);
    }

    @JSBody(params = {"encoder", "kind", "source", "target", "width", "height", "depth"},
            script = "self.__flagonGpu.copyRegion(encoder, kind, source, target, width, height, "
                    + "depth);")
    private static native void copy(JSObject encoder, String kind, JSObject source,
                                    JSObject target, int width, int height, int depth);

    @Override
    public void copy(Object encoder, String kind, Map<String, ?> source, Map<String, ?> target,
                     int width, int height, int depth) {
        copy(js(encoder), kind, convert(source), convert(target), width, height, depth);
    }

    @JSBody(params = {"encoder", "buffer", "offset", "size"},
            script = "encoder.clearBuffer(buffer, offset, size);")
    private static native void clearBuffer(JSObject encoder, JSObject buffer, double offset,
                                           double size);

    @Override
    public void clearBuffer(Object encoder, Object buffer, long offset, long size) {
        clearBuffer(js(encoder), js(buffer), (double) offset, (double) size);
    }

    @Override
    public void resolveQuerySet(Object encoder, Object set, int first, int count, Object buffer,
                                long offset) {
        Gpu.resolveQuerySet(js(encoder), js(set), first, count, js(buffer), offset);
    }

    @Override
    public void setPipeline(Object pass, Object pipeline) {
        Gpu.setPipeline(js(pass), js(pipeline));
    }

    @JSBody(params = {"pass", "index", "group", "offsets"},
            script = "self.__flagonGpu.setBindGroupOffsets(pass, index, group, offsets);")
    private static native void setBindGroup(JSObject pass, int index, JSObject group,
                                            Uint32Array offsets);

    @Override
    public void setBindGroup(Object pass, int index, Object group, int[] dynamicOffsets) {
        setBindGroup(js(pass), index, js(group), JsArrays.unsignedInts(dynamicOffsets,
                dynamicOffsets.length));
    }

    @JSBody(params = {"pass", "slot", "buffer", "offset", "size"},
            script = "self.__flagonGpu.setVertexRange(pass, slot, buffer, offset, size);")
    private static native void setVertexBuffer(JSObject pass, int slot, JSObject buffer,
                                               double offset, double size);

    @Override
    public void setVertexBuffer(Object pass, int slot, Object buffer, long offset, long size) {
        setVertexBuffer(js(pass), slot, js(buffer), (double) offset, (double) size);
    }

    @JSBody(params = {"pass", "buffer", "format", "offset", "size"},
            script = "self.__flagonGpu.setIndexRange(pass, buffer, format, offset, size);")
    private static native void setIndexBuffer(JSObject pass, JSObject buffer, String format,
                                              double offset, double size);

    @Override
    public void setIndexBuffer(Object pass, Object buffer, String format, long offset,
                               long size) {
        setIndexBuffer(js(pass), js(buffer), format, (double) offset, (double) size);
    }

    @Override
    public void draw(Object pass, int vertices, int instances, int firstVertex,
                     int firstInstance) {
        Gpu.draw(js(pass), vertices, instances, firstVertex, firstInstance);
    }

    @JSBody(params = {"pass", "indices", "instances", "first", "base", "firstInstance"},
            script = "pass.drawIndexed(indices, instances, first, base, firstInstance);")
    private static native void drawIndexed(JSObject pass, int indices, int instances, int first,
                                           int base, int firstInstance);

    @Override
    public void drawIndexed(Object pass, int indices, int instances, int firstIndex,
                            int baseVertex, int firstInstance) {
        drawIndexed(js(pass), indices, instances, firstIndex, baseVertex, firstInstance);
    }

    @JSBody(params = {"pass", "buffer", "offset", "indexed"},
            script = "self.__flagonGpu.drawFrom(pass, buffer, offset, indexed);")
    private static native void drawIndirect(JSObject pass, JSObject buffer, double offset,
                                            boolean indexed);

    @Override
    public void drawIndirect(Object pass, Object buffer, long offset, boolean indexed) {
        drawIndirect(js(pass), js(buffer), (double) offset, indexed);
    }

    @JSBody(params = {"pass", "x", "y", "z"}, script = "pass.dispatchWorkgroups(x, y, z);")
    private static native void dispatch(JSObject pass, int x, int y, int z);

    @Override
    public void dispatch(Object pass, int x, int y, int z) {
        dispatch(js(pass), x, y, z);
    }

    @JSBody(params = {"pass", "buffer", "offset"},
            script = "pass.dispatchWorkgroupsIndirect(buffer, offset);")
    private static native void dispatchIndirect(JSObject pass, JSObject buffer, double offset);

    @Override
    public void dispatchIndirect(Object pass, Object buffer, long offset) {
        dispatchIndirect(js(pass), js(buffer), (double) offset);
    }

    @Override
    public void setViewport(Object pass, float x, float y, float width, float height,
                            float near, float far) {
        Gpu.setViewport(js(pass), x, y, width, height, near, far);
    }

    @Override
    public void setScissor(Object pass, int x, int y, int width, int height) {
        Gpu.setScissor(js(pass), x, y, width, height);
    }

    @Override
    public void setBlendConstant(Object pass, double red, double green, double blue,
                                 double alpha) {
        Gpu.setBlendConstant(js(pass), red, green, blue, alpha);
    }

    @Override
    public void setStencilReference(Object pass, int reference) {
        Gpu.setStencilReference(js(pass), reference);
    }

    @Override
    public void beginOcclusionQuery(Object pass, int index) {
        Gpu.beginOcclusionQuery(js(pass), index);
    }

    @Override
    public void endOcclusionQuery(Object pass) {
        Gpu.endOcclusionQuery(js(pass));
    }

    @Override
    public void whenDone(Runnable done) {
        Gpu.whenDone(queue, done::run);
    }

    @Override
    public void waitIdle() {
        Gpu.settle(queue);
    }

    @Override
    public byte[] read(Object buffer, int size) {
        return JsArrays.bytesOf(Gpu.read(js(buffer), size));
    }

    @Override
    public void present(Object view) {
        if (screen == null) {
            throw new IllegalStateException("vulkan presents to a canvas that has no webgpu "
                    + "context");
        }
        screen.show(js(view));
    }
}
