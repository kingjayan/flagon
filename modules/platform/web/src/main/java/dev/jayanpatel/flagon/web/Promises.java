package dev.jayanpatel.flagon.web;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.core.JSPromise;

public final class Promises {
    private Promises() {
    }

    @Async
    public static native <T> T await(JSPromise<T> promise);

    private static <T> void await(JSPromise<T> promise, AsyncCallback<T> callback) {
        promise.then(value -> {
            callback.complete(value);
            return null;
        }, error -> {
            callback.error(WebException.of(error));
            return null;
        });
    }
}
