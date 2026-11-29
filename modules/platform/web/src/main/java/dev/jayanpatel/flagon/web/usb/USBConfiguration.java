package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

public interface USBConfiguration extends JSObject {
    @JSProperty
    int getConfigurationValue();

    @JSProperty
    String getConfigurationName();
}
