package org.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.vulkan.Memory;
import java.nio.ByteBuffer;

public abstract class Callback implements Pointer, AutoCloseable {
    private static final ByteBuffer HANDLES = ByteBuffer.allocateDirect(1);

    private boolean freed;

    protected Callback() {
    }

    @Override
    public long address() {
        return Addresses.of(HANDLES);
    }

    public boolean isFreed() {
        return freed;
    }

    public void free() {
        freed = true;
        Memory.release(this);
    }

    @Override
    public void close() {
        free();
    }
}
