package dev.jayanpatel.flagon.web.codecs;

import org.teavm.jso.JSClass;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.typedarrays.ArrayBufferView;

@JSClass
public class EncodedVideoChunk implements JSObject {
    public EncodedVideoChunk(EncodedChunkInit init) {
    }

    @JSProperty
    public native String getType();

    @JSProperty
    public native double getTimestamp();

    @JSProperty
    public native double getDuration();

    @JSProperty
    public native int getByteLength();

    public native void copyTo(ArrayBufferView destination);
}
