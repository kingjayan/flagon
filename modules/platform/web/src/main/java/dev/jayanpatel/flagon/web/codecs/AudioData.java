package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSClass;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.typedarrays.ArrayBufferView;

@JSClass
public class AudioData implements JSObject {
    public AudioData(AudioDataInit init) {
    }

    @JSBody(script = "return typeof AudioData !== 'undefined';")
    public static native boolean isSupported();

    @JSProperty
    public native String getFormat();

    @JSProperty
    public native float getSampleRate();

    @JSProperty
    public native int getNumberOfFrames();

    @JSProperty
    public native int getNumberOfChannels();

    @JSProperty
    public native double getTimestamp();

    @JSProperty
    public native double getDuration();

    public native int allocationSize(AudioDataCopyToOptions options);

    public native void copyTo(ArrayBufferView destination, AudioDataCopyToOptions options);

    public native AudioData clone();

    public native void close();
}
