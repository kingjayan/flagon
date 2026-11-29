package dev.jayanpatel.flagon.web.bluetooth;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface RequestDeviceOptions extends JSObject {
    static RequestDeviceOptions create(BluetoothLEScanFilter... filters) {
        RequestDeviceOptions options = JSObjects.create();
        options.setFilters(filters);
        return options;
    }

    static RequestDeviceOptions acceptAll() {
        RequestDeviceOptions options = JSObjects.create();
        options.setAcceptAllDevices(true);
        return options;
    }

    @JSProperty
    void setFilters(BluetoothLEScanFilter[] filters);

    @JSProperty
    void setAcceptAllDevices(boolean acceptAllDevices);

    @JSProperty
    void setOptionalServices(String[] services);
}
