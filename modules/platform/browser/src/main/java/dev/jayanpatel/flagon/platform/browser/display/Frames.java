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

    // after a drawn frame
    public static void awaitNextFrame() {
        awaitFrame(true);
    }

    // with nothing new drawn, so the frame counter skips it
    public static void skipFrame() {
        awaitFrame(false);
    }

    @Async
    private static native void awaitFrame(boolean counted);

    private static void awaitFrame(boolean counted, AsyncCallback<Void> callback) {
        requestAnimationFrame(timestamp -> {
            if (counted) {
                countFrame(++drawn);
            }
            callback.complete(null);
        });
    }

    @JSBody(params = "handler", script = "requestAnimationFrame(handler);")
    private static native void requestAnimationFrame(FrameHandler handler);

    // read by the browser tests
    @JSBody(params = "count", script = "self.__flagonFrames = count;")
    private static native void countFrame(int count);
}
