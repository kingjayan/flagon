package dev.jayanpatel.flagon.platform.browser.graphics;

import org.teavm.jso.JSObject;

// an optional graphics backend for a canvas that has no context yet
public interface GpuBackend {
    // the device, or null so the canvas falls back to webgl 2
    ScreenDevice open(JSObject canvas);
}
