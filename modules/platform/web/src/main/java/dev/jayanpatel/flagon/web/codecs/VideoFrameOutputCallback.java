package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

// receiver must close each frame
@JSFunctor
public interface VideoFrameOutputCallback extends JSObject {
    void call(VideoFrame frame);
}
