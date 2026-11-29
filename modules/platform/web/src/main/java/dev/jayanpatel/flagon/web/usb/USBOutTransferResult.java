package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

public interface USBOutTransferResult extends JSObject {
    @JSProperty
    int getBytesWritten();

    @JSProperty
    String getStatus();
}
