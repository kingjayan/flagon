package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

@JSFunctor
public interface EncodedVideoChunkOutputCallback extends JSObject {
    void call(EncodedVideoChunk chunk, JSObject metadata);
}
