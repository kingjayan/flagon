package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface USBDeviceRequestOptions extends JSObject {
    static USBDeviceRequestOptions create(USBDeviceFilter... filters) {
        USBDeviceRequestOptions options = JSObjects.create();
        options.setFilters(filters);
        return options;
    }

    @JSProperty
    void setFilters(USBDeviceFilter[] filters);
}
