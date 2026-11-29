package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

public interface CodecSupport<T extends JSObject> extends JSObject {
    @JSProperty
    boolean isSupported();

    @JSProperty
    T getConfig();
}
