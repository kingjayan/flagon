package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

// receiver must close each block
@JSFunctor
public interface AudioDataOutputCallback extends JSObject {
    void call(AudioData data);
}
