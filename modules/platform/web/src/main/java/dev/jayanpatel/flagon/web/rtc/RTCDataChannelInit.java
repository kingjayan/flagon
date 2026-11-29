package dev.jayanpatel.flagon.web.rtc;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface RTCDataChannelInit extends JSObject {
    static RTCDataChannelInit create() {
        return JSObjects.create();
    }

    @JSProperty
    void setOrdered(boolean ordered);

    @JSProperty
    void setMaxRetransmits(int maxRetransmits);

    @JSProperty
    void setMaxPacketLifeTime(int milliseconds);

    @JSProperty
    void setProtocol(String protocol);

    @JSProperty
    void setNegotiated(boolean negotiated);

    @JSProperty
    void setId(int id);
}
