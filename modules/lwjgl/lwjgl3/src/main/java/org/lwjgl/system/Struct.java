package org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// a struct over its own bytes; pointers in it hold buffer addresses
public abstract class Struct<SELF extends Struct<SELF>> implements Pointer, NativeResource {
    protected final ByteBuffer container;
    private int[] keptAt;
    private Object[] kept;

    protected Struct(ByteBuffer container) {
        this.container = container.order(ByteOrder.LITTLE_ENDIAN);
    }

    public abstract int sizeof();

    @Override
    public long address() {
        return MemoryUtil.memAddress(container, 0);
    }

    @Override
    public void free() {
        MemoryUtil.nmemFree(address());
    }

    // holds what a pointer member names while this view lives
    protected final void keep(int offset, Object value) {
        if (kept == null) {
            keptAt = new int[2];
            kept = new Object[2];
        }
        int free = -1;
        for (int at = 0; at < kept.length; at++) {
            if (kept[at] != null && keptAt[at] == offset) {
                kept[at] = value;
                return;
            }
            if (kept[at] == null && free < 0) {
                free = at;
            }
        }
        if (value == null) {
            return;
        }
        if (free < 0) {
            free = kept.length;
            keptAt = java.util.Arrays.copyOf(keptAt, free * 2);
            kept = java.util.Arrays.copyOf(kept, free * 2);
        }
        keptAt[free] = offset;
        kept[free] = value;
    }
}
