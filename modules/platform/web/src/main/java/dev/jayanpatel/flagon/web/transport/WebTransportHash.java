package dev.jayanpatel.flagon.web.transport;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;
import org.teavm.jso.typedarrays.ArrayBufferView;

public interface WebTransportHash extends JSObject {
    static WebTransportHash sha256(ArrayBufferView value) {
        WebTransportHash hash = JSObjects.create();
        hash.setAlgorithm("sha-256");
        hash.setValue(value);
        return hash;
    }

    @JSProperty
    void setAlgorithm(String algorithm);

    @JSProperty
    void setValue(ArrayBufferView value);
}
