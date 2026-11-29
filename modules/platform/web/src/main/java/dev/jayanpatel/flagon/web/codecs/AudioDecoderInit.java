package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface AudioDecoderInit extends JSObject {
    static AudioDecoderInit create(AudioDataOutputCallback output,
            WebCodecsErrorCallback error) {
        AudioDecoderInit init = JSObjects.create();
        init.setOutput(output);
        init.setError(error);
        return init;
    }

    @JSProperty
    void setOutput(AudioDataOutputCallback output);

    @JSProperty
    void setError(WebCodecsErrorCallback error);
}
