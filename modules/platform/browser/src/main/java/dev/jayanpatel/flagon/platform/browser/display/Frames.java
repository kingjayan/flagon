package dev.jayanpatel.flagon.platform.browser.display;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

public final class Frames {
    @JSFunctor
    interface FrameHandler extends JSObject {
        void onFrame(double timestamp);
    }

    private Frames() {
    }

    private static int drawn;

    @Async
    public static native void awaitNextFrame();

    private static void awaitNextFrame(AsyncCallback<Void> callback) {
        requestAnimationFrame(timestamp -> {
            countFrame(++drawn);
            callback.complete(null);
        });
    }

    @JSBody(params = "handler", script = "requestAnimationFrame(handler);")
    private static native void requestAnimationFrame(FrameHandler handler);

    // read by the browser tests
    @JSBody(params = "count", script = "self.__flagonFrames = count;")
    private static native void countFrame(int count);
}
