package dev.jayanpatel.flagon.web.rtc;

import org.teavm.jso.JSProperty;
import org.teavm.jso.dom.events.Event;

public interface RTCPeerConnectionIceEvent extends Event {
    @JSProperty
    RTCIceCandidateInit getCandidate();
}
