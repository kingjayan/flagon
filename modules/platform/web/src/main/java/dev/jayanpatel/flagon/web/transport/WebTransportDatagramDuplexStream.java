package dev.jayanpatel.flagon.web.transport;

import dev.jayanpatel.flagon.web.streams.WritableStream;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.streams.ReadableStream;

/** https://developer.mozilla.org/docs/Web/API/WebTransportDatagramDuplexStream */
public interface WebTransportDatagramDuplexStream extends JSObject {
    @JSProperty
    ReadableStream getReadable();

    @JSProperty
    WritableStream getWritable();

    @JSProperty
    int getMaxDatagramSize();
}
