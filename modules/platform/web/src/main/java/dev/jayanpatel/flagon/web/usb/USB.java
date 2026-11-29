package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSBody;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.dom.events.EventListener;
import org.teavm.jso.dom.events.EventTarget;
import org.teavm.jso.dom.events.Registration;

public abstract class USB implements EventTarget {
    public static boolean isSupported() {
        return hasNavigator() && hasUSB();
    }

    public static USB get() {
        return isSupported() ? usb() : null;
    }

    public abstract JSPromise<USBDevice> requestDevice(USBDeviceRequestOptions options);

    public abstract JSPromise<JSArray<USBDevice>> getDevices();

    public final Registration onConnect(EventListener<USBConnectionEvent> listener) {
        return onEvent("connect", listener);
    }

    public final Registration onDisconnect(EventListener<USBConnectionEvent> listener) {
        return onEvent("disconnect", listener);
    }

    @JSBody(script = "return typeof navigator !== 'undefined';")
    private static native boolean hasNavigator();

    @JSBody(script = "return navigator.usb != null;")
    private static native boolean hasUSB();

    @JSBody(script = "return navigator.usb;")
    private static native USB usb();
}
