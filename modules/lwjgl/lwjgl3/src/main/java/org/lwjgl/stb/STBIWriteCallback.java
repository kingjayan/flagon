package org.lwjgl.stb;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.system.Callback;
import org.lwjgl.system.MemoryUtil;

// each writer gets its own address, since stb is handed only that
public abstract class STBIWriteCallback extends Callback implements STBIWriteCallbackI {
    private static final Map<Long, STBIWriteCallback> LIVE = new HashMap<>();

    private final ByteBuffer handle = ByteBuffer.allocateDirect(1);
    private final long address = Addresses.of(handle);

    protected STBIWriteCallback() {
        LIVE.put(address, this);
    }

    public static STBIWriteCallback create(STBIWriteCallbackI delegate) {
        return delegate instanceof STBIWriteCallback already ? already : new STBIWriteCallback() {
            @Override
            public void invoke(long context, long data, int size) {
                delegate.invoke(context, data, size);
            }
        };
    }

    public static ByteBuffer getData(long data, int size) {
        return MemoryUtil.memByteBuffer(data, size);
    }

    static STBIWriteCallback of(long address) {
        return LIVE.get(address);
    }

    @Override
    public long address() {
        return address;
    }

    @Override
    public void free() {
        LIVE.remove(address);
        super.free();
    }
}
