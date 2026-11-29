package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSClass;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.typedarrays.ArrayBufferView;

@JSClass
public class VideoFrame implements JSObject {
    public VideoFrame(JSObject image, VideoFrameInit init) {
    }

    public VideoFrame(ArrayBufferView data, VideoFrameBufferInit init) {
    }

    @JSBody(script = "return typeof VideoFrame !== 'undefined';")
    public static native boolean isSupported();

    @JSProperty
    public native String getFormat();

    @JSProperty
    public native int getCodedWidth();

    @JSProperty
    public native int getCodedHeight();

    @JSProperty
    public native int getDisplayWidth();

    @JSProperty
    public native int getDisplayHeight();

    @JSProperty
    public native double getTimestamp();

    @JSProperty
    public native double getDuration();

    public native int allocationSize();

    public native JSPromise<JSObject> copyTo(ArrayBufferView destination);

    public native VideoFrame clone();

    public native void close();
}
