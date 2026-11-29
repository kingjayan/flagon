package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSClass;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.core.JSUndefined;

@JSClass
public class VideoEncoder implements JSObject {
    public VideoEncoder(VideoEncoderInit init) {
    }

    @JSBody(script = "return typeof VideoEncoder !== 'undefined';")
    public static native boolean isSupported();

    public static native JSPromise<CodecSupport<VideoEncoderConfig>> isConfigSupported(
            VideoEncoderConfig config);

    @JSProperty
    public native String getState();

    @JSProperty
    public native int getEncodeQueueSize();

    public native void configure(VideoEncoderConfig config);

    public native void encode(VideoFrame input);

    public native void encode(VideoFrame frame, VideoEncoderEncodeOptions options);

    public native JSPromise<JSUndefined> flush();

    public native void reset();

    public native void close();
}
