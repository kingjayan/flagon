package dev.jayanpatel.flagon.shims;

import java.util.List;

// subclasses of these read their generic superclass, so they keep it; netty's
// TypeParameterMatcher picks the messages a handler takes
public final class TypeCaptures {
    public static final List<String> CLASSES = List.of(
            "com.google.common.reflect.TypeCapture", "com.google.gson.reflect.TypeToken",
            "com.fasterxml.jackson.core.type.TypeReference",
            "io.netty.handler.codec.MessageToByteEncoder",
            "io.netty.handler.codec.MessageToMessageEncoder",
            "io.netty.handler.codec.MessageToMessageDecoder",
            "io.netty.handler.codec.MessageToMessageCodec",
            "io.netty.handler.codec.ByteToMessageCodec",
            "io.netty.channel.SimpleChannelInboundHandler",
            "io.netty.channel.SimpleUserEventChannelHandler",
            "io.netty.resolver.AbstractAddressResolver");

    private TypeCaptures() {
    }
}
