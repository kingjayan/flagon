package dev.jayanpatel.flagon.web.transport;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface WebTransportOptions extends JSObject {
    static WebTransportOptions create() {
        return JSObjects.create();
    }

    @JSProperty
    void setAllowPooling(boolean allowPooling);

    @JSProperty
    void setCongestionControl(String congestionControl);

    @JSProperty
    void setRequireUnreliable(boolean requireUnreliable);

    @JSProperty
    void setServerCertificateHashes(WebTransportHash[] hashes);
}
