package org.lwjgl.vulkan;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

final class Strings {
    private Strings() {
    }

    static String of(ByteBuffer text) {
        if (text == null) {
            return null;
        }
        int end = text.position();
        while (end < text.limit() && text.get(end) != 0) {
            end++;
        }
        byte[] bytes = new byte[end - text.position()];
        for (int at = 0; at < bytes.length; at++) {
            bytes[at] = text.get(text.position() + at);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
