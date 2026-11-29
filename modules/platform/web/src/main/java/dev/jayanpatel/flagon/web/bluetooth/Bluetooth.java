package dev.jayanpatel.flagon.web.bluetooth;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSBoolean;
import org.teavm.jso.core.JSPromise;

public abstract class Bluetooth implements JSObject {
    public static boolean isSupported() {
        return hasNavigator() && hasBluetooth();
    }

    public static Bluetooth get() {
        return isSupported() ? bluetooth() : null;
    }

    public abstract JSPromise<BluetoothDevice> requestDevice(RequestDeviceOptions options);

    public abstract JSPromise<JSBoolean> getAvailability();

    public abstract JSPromise<JSArray<BluetoothDevice>> getDevices();

    @JSBody(script = "return typeof navigator !== 'undefined';")
    private static native boolean hasNavigator();

    @JSBody(script = "return navigator.bluetooth != null;")
    private static native boolean hasBluetooth();

    @JSBody(script = "return navigator.bluetooth;")
    private static native Bluetooth bluetooth();
}
