package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSClass;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.core.JSUndefined;

@JSClass
public class VideoDecoder implements JSObject {
    public VideoDecoder(VideoDecoderInit init) {
    }

    @JSBody(script = "return typeof VideoDecoder !== 'undefined';")
    public static native boolean isSupported();

    public static native JSPromise<CodecSupport<VideoDecoderConfig>> isConfigSupported(
            VideoDecoderConfig config);

    @JSProperty
    public native String getState();

    @JSProperty
    public native int getDecodeQueueSize();

    public native void configure(VideoDecoderConfig config);

    public native void decode(EncodedVideoChunk input);

    public native JSPromise<JSUndefined> flush();

    public native void reset();

    public native void close();
}
