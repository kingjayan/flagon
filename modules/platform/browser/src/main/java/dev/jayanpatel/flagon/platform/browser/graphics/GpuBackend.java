package dev.jayanpatel.flagon.platform.browser.graphics;

import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import org.teavm.jso.JSObject;

// an optional graphics backend for a canvas that has no context yet
public interface GpuBackend {
    // the device, or null so the canvas falls back to webgl 2
    ScreenDevice open(JSObject canvas);

    // the device as the platform's WebGpu, or null
    WebGpu webgpu();
}
