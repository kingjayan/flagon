package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.typedarrays.DataView;

public interface USBInTransferResult extends JSObject {
    @JSProperty
    DataView getData();

    @JSProperty
    String getStatus();
}
