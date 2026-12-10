package dev.jayanpatel.flagon.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

// objects behind native handles; each gets a real address
public final class Handles {
    private static final Map<Long, Object> HELD = new HashMap<>();
    private static final Map<Long, ByteBuffer> ANCHORS = new HashMap<>();

    private Handles() {
    }

    public static long add(Object value) {
        ByteBuffer anchor = ByteBuffer.allocateDirect(1);
        long address = Addresses.of(anchor);
        HELD.put(address, value);
        ANCHORS.put(address, anchor);
        return address;
    }

    public static <T> T get(long address, Class<T> type) {
        Object value = HELD.get(address);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public static void drop(long address) {
        HELD.remove(address);
        ANCHORS.remove(address);
    }
}
