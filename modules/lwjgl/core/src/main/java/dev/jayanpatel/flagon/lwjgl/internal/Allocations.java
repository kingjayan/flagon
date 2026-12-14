package dev.jayanpatel.flagon.lwjgl.internal;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import org.teavm.classlib.java.nio.TLinearBuffers;

// memory that stays until it is freed, whoever still holds its address
public final class Allocations {
    private static final Map<Long, ByteBuffer> LIVE = new HashMap<>();

    private Allocations() {
    }

    public static ByteBuffer allocate(int size) {
        ByteBuffer bytes = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
        LIVE.put(Addresses.of(bytes), bytes);
        return bytes;
    }

    public static long allocateAligned(int alignment, int size) {
        ByteBuffer bytes = ByteBuffer.allocateDirect(Math.addExact(size, alignment))
                .order(ByteOrder.nativeOrder());
        long address = Addresses.of(bytes) + alignment - 1 & -alignment;
        LIVE.put(address, bytes);
        return address;
    }

    public static ByteBuffer get(long address) {
        return LIVE.get(address);
    }

    public static void free(long address) {
        ByteBuffer bytes = LIVE.remove(address);
        // not an allocation, or freed already
        if (bytes != null && Addresses.isLinear(address)) {
            TLinearBuffers.release(bytes);
        }
    }
}
