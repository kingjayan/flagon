package dev.jayanpatel.flagon.web.usb;

import org.teavm.jso.JSProperty;
import org.teavm.jso.dom.events.Event;

public interface USBConnectionEvent extends Event {
    @JSProperty
    USBDevice getDevice();
}
