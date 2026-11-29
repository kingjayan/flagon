package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

@JSFunctor
public interface WebCodecsErrorCallback extends JSObject {
    void call(JSObject error);
}
