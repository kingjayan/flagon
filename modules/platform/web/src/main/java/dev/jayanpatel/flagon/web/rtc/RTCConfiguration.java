package dev.jayanpatel.flagon.web.rtc;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface RTCConfiguration extends JSObject {
    static RTCConfiguration create(RTCIceServer... iceServers) {
        RTCConfiguration configuration = JSObjects.create();
        configuration.setIceServers(iceServers);
        return configuration;
    }

    @JSProperty
    void setIceServers(RTCIceServer[] iceServers);

    @JSProperty
    void setIceTransportPolicy(String policy);
}
