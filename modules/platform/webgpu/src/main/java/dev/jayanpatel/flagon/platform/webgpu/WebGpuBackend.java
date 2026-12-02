package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.browser.graphics.GpuBackend;
import dev.jayanpatel.flagon.platform.browser.graphics.ScreenDevice;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

// opens a webgpu device for a canvas, or gives null so webgl 2 takes over
public final class WebGpuBackend implements GpuBackend {
    private static final String FEATURES = "float32-filterable,float32-blendable,"
            + "depth32float-stencil8,rg11b10ufloat-renderable,texture-compression-bc,"
            + "texture-compression-etc2,texture-compression-astc";

    @JSBody(params = "canvas", script = "return canvas.width;")
    private static native int width(JSObject canvas);

    @JSBody(params = "canvas", script = "return canvas.height;")
    private static native int height(JSObject canvas);

    @Override
    public ScreenDevice open(JSObject canvas) {
        if (!Gpu.available()) {
            return null;
        }
        JSObject device = Gpu.requestDevice(FEATURES);
        if (device == null) {
            return null;
        }
        JSObject context = Gpu.canvasContext(canvas);
        if (context == null) {
            return null;
        }
        String format = Gpu.preferredFormat();
        Gpu.configure(context, device, format, false);
        WebGpuEsContext es = new WebGpuEsContext(device, width(canvas), height(canvas));
        return new WebGpuGraphicsDevice(es, canvas, context, format);
    }
}
