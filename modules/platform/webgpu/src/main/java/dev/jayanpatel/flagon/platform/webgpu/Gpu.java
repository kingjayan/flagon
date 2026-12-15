package dev.jayanpatel.flagon.platform.webgpu;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

// the webgpu calls this backend makes; objects stay opaque. calls that need more than plain
// property access go through the page's __flagonGpu helper, so bundles need no eval
final class Gpu {
    static final int BUFFER_MAP_READ = 0x1;
    static final int BUFFER_COPY_SRC = 0x4;
    static final int BUFFER_COPY_DST = 0x8;
    static final int BUFFER_INDEX = 0x10;
    static final int BUFFER_VERTEX = 0x20;
    static final int BUFFER_UNIFORM = 0x40;
    static final int BUFFER_STORAGE = 0x80;
    static final int BUFFER_QUERY_RESOLVE = 0x200;

    static final int TEXTURE_COPY_SRC = 0x1;
    static final int TEXTURE_COPY_DST = 0x2;
    static final int TEXTURE_BINDING = 0x4;
    static final int TEXTURE_ATTACHMENT = 0x10;

    static final int STAGE_VERTEX = 0x1;
    static final int STAGE_FRAGMENT = 0x2;
    static final int STAGE_COMPUTE = 0x4;

    private Gpu() {
    }

    @JSFunctor
    interface Done extends JSObject {
        void done(JSObject result);
    }

    @JSFunctor
    interface Finished extends JSObject {
        void finished();
    }

    // ---- setup

    @JSBody(script = "return typeof self.__flagonGpu !== 'undefined';")
    private static native boolean hasHelper();

    @JSBody(script = "return self.__flagonGpu.available();")
    private static native boolean helperAvailable();

    static boolean available() {
        return hasHelper() && helperAvailable();
    }

    // features as a comma separated list
    @Async
    static native JSObject requestDevice(String features);

    private static void requestDevice(String features, AsyncCallback<JSObject> callback) {
        requestDevice(features, (Done) callback::complete);
    }

    @JSBody(params = {"features", "done"},
            script = "self.__flagonGpu.requestDevice(features, done);")
    private static native void requestDevice(String features, Done done);

    @JSBody(params = "device", script = "return self.__flagonGpu.lost(device);")
    static native boolean lost(JSObject device);

    @JSBody(params = {"device", "name"}, script = "return device.features.has(name);")
    static native boolean feature(JSObject device, String name);

    @JSBody(params = {"device", "name"}, script = "return self.__flagonGpu.limit(device, name);")
    static native double limit(JSObject device, String name);

    @JSBody(params = {"device", "name"}, script = "return self.__flagonGpu.info(device, name);")
    static native String info(JSObject device, String name);

    @JSBody(params = "canvas", script = "return canvas.getContext('webgpu');")
    static native JSObject canvasContext(JSObject canvas);

    @JSBody(script = "return navigator.gpu.getPreferredCanvasFormat();")
    static native String preferredFormat();

    @JSBody(params = {"context", "device", "format", "alpha"},
            script = "self.__flagonGpu.configure(context, device, format, alpha);")
    static native void configure(JSObject context, JSObject device, String format,
                                 boolean alpha);

    @JSBody(params = "context", script = "return context.getCurrentTexture();")
    static native JSObject currentTexture(JSObject context);

    @JSBody(params = "device", script = "return device.queue;")
    static native JSObject queue(JSObject device);

    // ---- generic objects for descriptors

    @JSBody(script = "return {};")
    static native JSObject object();

    @JSBody(script = "return new Array();")
    static native JSObject array();

    @JSBody(params = {"array", "value"}, script = "array.push(value);")
    static native void push(JSObject array, JSObject value);

    @JSBody(params = "array", script = "array.push(null);")
    static native void pushNull(JSObject array);

    @JSBody(params = {"object", "key", "value"}, script = "Reflect.set(object, key, value);")
    static native void set(JSObject object, String key, JSObject value);

    @JSBody(params = {"object", "key", "value"}, script = "Reflect.set(object, key, value);")
    static native void set(JSObject object, String key, String value);

    @JSBody(params = {"object", "key", "value"}, script = "Reflect.set(object, key, value);")
    static native void set(JSObject object, String key, double value);

    @JSBody(params = {"object", "key", "value"}, script = "Reflect.set(object, key, value);")
    static native void set(JSObject object, String key, boolean value);

    @JSBody(params = {"object", "key"}, script = "return Reflect.get(object, key);")
    static native JSObject get(JSObject object, String key);

    // ---- resources

    @JSBody(params = {"device", "size", "usage"},
            script = "return self.__flagonGpu.createBuffer(device, size, usage);")
    static native JSObject createBuffer(JSObject device, double size, int usage);

    @JSBody(params = "object", script = "object.destroy();")
    static native void destroy(JSObject object);

    @JSBody(params = {"queue", "buffer", "offset", "data", "start", "size"},
            script = "self.__flagonGpu.writeBuffer(queue, buffer, offset, data, start, size);")
    static native void writeBuffer(JSObject queue, JSObject buffer, double offset, Int8Array data,
                                   int start, int size);

    @JSBody(params = {"device", "format", "dimension", "width", "height", "layers", "levels",
                      "samples", "usage"},
            script = "return self.__flagonGpu.createTexture(device, format, dimension, width, "
                    + "height, layers, levels, samples, usage);")
    static native JSObject createTexture(JSObject device, String format, String dimension,
                                         int width, int height, int layers, int levels,
                                         int samples, int usage);

    @JSBody(params = {"texture", "format", "dimension", "baseLevel", "levels", "baseLayer",
                      "layers", "aspect"},
            script = "return self.__flagonGpu.createView(texture, format, dimension, baseLevel, "
                    + "levels, baseLayer, layers, aspect);")
    static native JSObject createView(JSObject texture, String format, String dimension,
                                      int baseLevel, int levels, int baseLayer, int layers,
                                      String aspect);

    @JSBody(params = {"queue", "texture", "level", "x", "y", "z", "aspect", "data", "offset",
                      "bytesPerRow", "rows", "width", "height", "depth"},
            script = "self.__flagonGpu.writeTexture(queue, texture, level, x, y, z, aspect, data, "
                    + "offset, bytesPerRow, rows, width, height, depth);")
    static native void writeTexture(JSObject queue, JSObject texture, int level, int x, int y,
                                    int z, String aspect, Int8Array data, int offset,
                                    int bytesPerRow, int rows, int width, int height, int depth);

    @JSBody(params = {"device", "u", "v", "w", "mag", "min", "mip", "lodMin", "lodMax",
                      "compare", "anisotropy"},
            script = "return self.__flagonGpu.createSampler(device, u, v, w, mag, min, mip, "
                    + "lodMin, lodMax, compare, anisotropy);")
    static native JSObject createSampler(JSObject device, String u, String v, String w,
                                         String mag, String min, String mip, double lodMin,
                                         double lodMax, String compare, int anisotropy);

    @JSBody(params = {"device", "code"},
            script = "return self.__flagonGpu.createShaderModule(device, code);")
    static native JSObject createShaderModule(JSObject device, String code);

    @JSBody(params = {"device", "entries"},
            script = "return self.__flagonGpu.createBindGroupLayout(device, entries);")
    static native JSObject createBindGroupLayout(JSObject device, JSObject entries);

    @JSBody(params = {"device", "layout"},
            script = "return self.__flagonGpu.createPipelineLayout(device, layout);")
    static native JSObject createPipelineLayout(JSObject device, JSObject layout);

    @JSBody(params = {"device", "descriptor"},
            script = "return device.createRenderPipeline(descriptor);")
    static native JSObject createRenderPipeline(JSObject device, JSObject descriptor);

    // a failure leaves the pipeline to be made when first used
    @JSBody(params = {"device", "descriptor", "done"},
            script = "device.createRenderPipelineAsync(descriptor).then(done, function() {});")
    static native void createRenderPipelineAsync(JSObject device, JSObject descriptor, Done done);

    @JSBody(params = {"device", "layout", "module"},
            script = "return self.__flagonGpu.createComputePipeline(device, layout, module);")
    static native JSObject createComputePipeline(JSObject device, JSObject layout,
                                                 JSObject module);

    @JSBody(params = {"device", "layout", "entries"},
            script = "return self.__flagonGpu.createBindGroup(device, layout, entries);")
    static native JSObject createBindGroup(JSObject device, JSObject layout, JSObject entries);

    @JSBody(params = {"entries", "binding", "resource"},
            script = "self.__flagonGpu.bindResource(entries, binding, resource);")
    static native void bindResource(JSObject entries, int binding, JSObject resource);

    @JSBody(params = {"entries", "binding", "buffer", "offset", "size"},
            script = "self.__flagonGpu.bindBuffer(entries, binding, buffer, offset, size);")
    static native void bindBuffer(JSObject entries, int binding, JSObject buffer, double offset,
                                  double size);

    @JSBody(params = {"entries", "binding", "buffer"},
            script = "self.__flagonGpu.bindWholeBuffer(entries, binding, buffer);")
    static native void bindResourceBuffer(JSObject entries, int binding, JSObject buffer);

    @JSBody(script = "return 'auto';")
    static native JSObject auto();

    @JSBody(params = "pipeline", script = "return pipeline.getBindGroupLayout(0);")
    static native JSObject groupLayout(JSObject pipeline);

    @JSBody(params = {"device", "count"},
            script = "return self.__flagonGpu.createOcclusionQuerySet(device, count);")
    static native JSObject createOcclusionQuerySet(JSObject device, int count);

    // ---- commands

    @JSBody(params = "device", script = "return device.createCommandEncoder();")
    static native JSObject createEncoder(JSObject device);

    @JSBody(params = {"queue", "encoder"}, script = "self.__flagonGpu.submit(queue, encoder);")
    static native void submit(JSObject queue, JSObject encoder);

    @JSBody(params = {"encoder", "descriptor"},
            script = "return encoder.beginRenderPass(descriptor);")
    static native JSObject beginRenderPass(JSObject encoder, JSObject descriptor);

    @JSBody(params = "encoder", script = "return encoder.beginComputePass();")
    static native JSObject beginComputePass(JSObject encoder);

    @JSBody(params = "pass", script = "pass.end();")
    static native void end(JSObject pass);

    @JSBody(params = {"pass", "pipeline"}, script = "pass.setPipeline(pipeline);")
    static native void setPipeline(JSObject pass, JSObject pipeline);

    @JSBody(params = {"pass", "group", "first", "second"},
            script = "self.__flagonGpu.setBindGroup(pass, group, first, second);")
    static native void setBindGroup(JSObject pass, JSObject group, int first, int second);

    @JSBody(params = {"pass", "group"}, script = "pass.setBindGroup(0, group);")
    static native void setBindGroup0(JSObject pass, JSObject group);

    @JSBody(params = {"pass", "slot", "buffer", "offset"},
            script = "pass.setVertexBuffer(slot, buffer, offset);")
    static native void setVertexBuffer(JSObject pass, int slot, JSObject buffer, double offset);

    @JSBody(params = {"pass", "buffer", "format", "offset"},
            script = "pass.setIndexBuffer(buffer, format, offset);")
    static native void setIndexBuffer(JSObject pass, JSObject buffer, String format,
                                      double offset);

    @JSBody(params = {"pass", "vertices", "instances", "first", "firstInstance"},
            script = "pass.draw(vertices, instances, first, firstInstance);")
    static native void draw(JSObject pass, int vertices, int instances, int first,
                            int firstInstance);

    @JSBody(params = {"pass", "indices", "instances", "first", "base"},
            script = "pass.drawIndexed(indices, instances, first, base, 0);")
    static native void drawIndexed(JSObject pass, int indices, int instances, int first,
                                   int base);

    @JSBody(params = {"pass", "x", "y", "width", "height", "near", "far"},
            script = "pass.setViewport(x, y, width, height, near, far);")
    static native void setViewport(JSObject pass, double x, double y, double width,
                                   double height, double near, double far);

    @JSBody(params = {"pass", "x", "y", "width", "height"},
            script = "pass.setScissorRect(x, y, width, height);")
    static native void setScissor(JSObject pass, int x, int y, int width, int height);

    @JSBody(params = {"pass", "r", "g", "b", "a"},
            script = "self.__flagonGpu.setBlendConstant(pass, r, g, b, a);")
    static native void setBlendConstant(JSObject pass, double r, double g, double b, double a);

    @JSBody(params = {"pass", "reference"}, script = "pass.setStencilReference(reference);")
    static native void setStencilReference(JSObject pass, int reference);

    @JSBody(params = {"pass", "index"}, script = "pass.beginOcclusionQuery(index);")
    static native void beginOcclusionQuery(JSObject pass, int index);

    @JSBody(params = "pass", script = "pass.endOcclusionQuery();")
    static native void endOcclusionQuery(JSObject pass);

    @JSBody(params = {"pass", "x"}, script = "pass.dispatchWorkgroups(x);")
    static native void dispatch(JSObject pass, int x);

    @JSBody(params = {"encoder", "source", "sourceOffset", "target", "targetOffset", "size"},
            script = "encoder.copyBufferToBuffer(source, sourceOffset, target, targetOffset, "
                    + "size);")
    static native void copyBuffer(JSObject encoder, JSObject source, double sourceOffset,
                                  JSObject target, double targetOffset, double size);

    @JSBody(params = {"encoder", "source", "sourceLevel", "sx", "sy", "sz", "target",
                      "targetLevel", "tx", "ty", "tz", "width", "height", "depth"},
            script = "self.__flagonGpu.copyTexture(encoder, source, sourceLevel, sx, sy, sz, "
                    + "target, targetLevel, tx, ty, tz, width, height, depth);")
    static native void copyTexture(JSObject encoder, JSObject source, int sourceLevel, int sx,
                                   int sy, int sz, JSObject target, int targetLevel, int tx,
                                   int ty, int tz, int width, int height, int depth);

    @JSBody(params = {"encoder", "texture", "level", "x", "y", "z", "aspect", "buffer",
                      "offset", "bytesPerRow", "width", "height"},
            script = "self.__flagonGpu.copyTextureToBuffer(encoder, texture, level, x, y, z, "
                    + "aspect, buffer, offset, bytesPerRow, width, height);")
    static native void copyTextureToBuffer(JSObject encoder, JSObject texture, int level, int x,
                                           int y, int z, String aspect, JSObject buffer,
                                           double offset, int bytesPerRow, int width,
                                           int height);

    @JSBody(params = {"encoder", "buffer", "offset", "bytesPerRow", "rows", "texture", "level",
                      "x", "y", "z", "aspect", "width", "height", "depth"},
            script = "self.__flagonGpu.copyBufferToTexture(encoder, buffer, offset, bytesPerRow, "
                    + "rows, texture, level, x, y, z, aspect, width, height, depth);")
    static native void copyBufferToTexture(JSObject encoder, JSObject buffer, double offset,
                                           int bytesPerRow, int rows, JSObject texture,
                                           int level, int x, int y, int z, String aspect,
                                           int width, int height, int depth);

    @JSBody(params = {"encoder", "set", "first", "count", "buffer", "offset"},
            script = "encoder.resolveQuerySet(set, first, count, buffer, offset);")
    static native void resolveQuerySet(JSObject encoder, JSObject set, int first, int count,
                                       JSObject buffer, double offset);

    // ---- test hooks

    @JSBody(script = "return self.__flagonGpu.wantsFrame();")
    static native boolean wantsFrame();

    @JSBody(params = {"width", "height", "row", "data"},
            script = "self.__flagonGpu.frame(width, height, row, data);")
    static native void frame(int width, int height, int row, JSObject data);

    // ---- completion

    @JSBody(params = {"queue", "finished"},
            script = "self.__flagonGpu.whenDone(queue, finished);")
    static native void whenDone(JSObject queue, Finished finished);

    @Async
    static native void settle(JSObject queue);

    private static void settle(JSObject queue, AsyncCallback<Void> callback) {
        whenDone(queue, () -> callback.complete(null));
    }

    // a copy of a mappable buffer's first bytes, zeros if mapping fails
    @Async
    static native Int8Array read(JSObject buffer, int size);

    private static void read(JSObject buffer, int size, AsyncCallback<Int8Array> callback) {
        readLater(buffer, size, result -> callback.complete(result == null
                ? new Int8Array(size) : (Int8Array) result));
    }

    // the same without waiting; the copy is null when mapping fails
    @JSBody(params = {"buffer", "size", "done"},
            script = "self.__flagonGpu.read(buffer, size, done);")
    static native void readLater(JSObject buffer, int size, Done done);
}
