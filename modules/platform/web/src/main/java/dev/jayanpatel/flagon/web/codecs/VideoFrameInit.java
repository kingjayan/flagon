package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface VideoFrameInit extends JSObject {
    static VideoFrameInit create(double timestamp) {
        VideoFrameInit init = JSObjects.create();
        init.setTimestamp(timestamp);
        return init;
    }

    @JSProperty
    void setTimestamp(double timestamp);

    @JSProperty
    void setDuration(double duration);
}
