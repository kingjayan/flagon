package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface AudioDataCopyToOptions extends JSObject {
    static AudioDataCopyToOptions plane(int planeIndex) {
        AudioDataCopyToOptions options = JSObjects.create();
        options.setPlaneIndex(planeIndex);
        return options;
    }

    @JSProperty
    void setPlaneIndex(int planeIndex);

    @JSProperty
    void setFormat(String format);
}
