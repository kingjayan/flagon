package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSObjects;

public interface VideoEncoderConfig extends JSObject {
    static VideoEncoderConfig create(String codec, int width, int height) {
        VideoEncoderConfig config = JSObjects.create();
        config.setCodec(codec);
        config.setWidth(width);
        config.setHeight(height);
        return config;
    }

    @JSProperty
    String getCodec();

    @JSProperty
    void setCodec(String codec);

    @JSProperty
    int getWidth();

    @JSProperty
    void setWidth(int width);

    @JSProperty
    int getHeight();

    @JSProperty
    void setHeight(int height);

    @JSProperty
    void setBitrate(double bitrate);

    @JSProperty
    void setFramerate(double framerate);

    @JSProperty
    void setLatencyMode(String latencyMode);

    @JSProperty
    void setHardwareAcceleration(String hardwareAcceleration);
}
