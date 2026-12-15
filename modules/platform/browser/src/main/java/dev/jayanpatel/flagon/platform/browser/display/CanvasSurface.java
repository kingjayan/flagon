package dev.jayanpatel.flagon.platform.browser.display;

import dev.jayanpatel.flagon.platform.Clock;
import dev.jayanpatel.flagon.platform.UnsupportedCapabilityException;
import dev.jayanpatel.flagon.platform.browser.graphics.GpuBackend;
import dev.jayanpatel.flagon.platform.browser.graphics.GpuBackends;
import dev.jayanpatel.flagon.platform.browser.graphics.ScreenDevice;
import dev.jayanpatel.flagon.platform.browser.graphics.WebGL2;
import dev.jayanpatel.flagon.platform.browser.graphics.WebGLGraphicsDevice;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import dev.jayanpatel.flagon.platform.input.InputSource;
import org.teavm.jso.JSObject;

public final class CanvasSurface implements DisplaySurface {

    public static final String CANVAS_ID = "flagon-canvas";

    private final JSObject canvas;
    private final ScreenDevice graphics;
    private final BrowserInput input;
    private boolean destroyed;

    private CanvasSurface(JSObject canvas, ScreenDevice graphics, BrowserInput input) {
        this.canvas = canvas;
        this.graphics = graphics;
        this.input = input;
    }

    public static CanvasSurface open(int width, int height, String title, Clock clock) {
        JSObject canvas = Canvas.findOrCreate(CANVAS_ID, width, height);
        ScreenDevice graphics = webgpu(canvas);
        if (graphics == null) {
            WebGL2 gl = Canvas.context(canvas);
            if (gl == null) {
                throw new UnsupportedCapabilityException(
                        "this browser did not provide a WebGL2 context; the gpu may be "
                                + "blocklisted or hardware acceleration disabled");
            }
            graphics = new WebGLGraphicsDevice(gl);
            Canvas.announce("webgl");
        } else {
            Canvas.announce("webgpu");
        }
        Canvas.setTitle(title);
        BrowserInput input = new BrowserInput(canvas, clock);
        input.attach();
        return new CanvasSurface(canvas, graphics, input);
    }

    // ?gpu=webgl keeps webgl 2 in a bundle built with webgpu
    private static ScreenDevice webgpu(JSObject canvas) {
        GpuBackend backend = GpuBackends.webgpu();
        return backend == null || Canvas.forcesWebGL() ? null : backend.open(canvas);
    }

    // the device a canvas would draw with, for vulkan
    public static WebGpu webgpu() {
        GpuBackend backend = GpuBackends.webgpu();
        return backend == null || Canvas.forcesWebGL() ? null : backend.webgpu();
    }

    @Override
    public int width() {
        return Canvas.width(canvas);
    }

    @Override
    public int height() {
        return Canvas.height(canvas);
    }

    @Override
    public void setTitle(String title) {
        Canvas.setTitle(title);
    }

    @Override
    public void setSize(int width, int height) {
        Canvas.resize(canvas, width, height);
        graphics.resizeScreen();
    }

    @Override
    public boolean isFullscreen() {
        return Canvas.isFullscreen();
    }

    @Override
    public boolean setFullscreen(boolean fullscreen) {
        return fullscreen ? Canvas.requestFullscreen(canvas) : Canvas.exitFullscreen();
    }

    @Override
    public boolean isFocused() {
        return !destroyed && Canvas.isFocused(canvas);
    }

    @Override
    public boolean isVisible() {
        return !destroyed && Canvas.isVisible();
    }

    @Override
    public boolean isCloseRequested() {
        return destroyed || Canvas.isCloseRequested();
    }

    @Override
    public void requestClose() {
        Canvas.requestClose();
    }

    @Override
    public GraphicsDevice graphics() {
        return graphics;
    }

    @Override
    public InputSource input() {
        return input;
    }

    @Override
    public void present() {
        graphics.presentScreen();
        Frames.awaitNextFrame();
    }

    @Override
    public void waitForFrame() {
        Frames.skipFrame();
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    @Override
    public void destroy() {
        if (!destroyed) {
            destroyed = true;
            input.detach();
            Canvas.remove(canvas);
        }
    }
}
