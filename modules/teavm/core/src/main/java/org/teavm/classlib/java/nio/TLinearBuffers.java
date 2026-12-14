package org.teavm.classlib.java.nio;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import org.teavm.classlib.PlatformDetector;
import org.teavm.classlib.java.nio.file.TAddressBasedBuffer;
import org.teavm.interop.Address;
import org.teavm.runtime.heap.Heap;

// direct buffers by their wasm memory address; each method checks the platform, so js drops its body
public final class TLinearBuffers {

    private TLinearBuffers() {
    }

    // of the buffer's first element; 0 for heap buffers
    public static int address(Buffer buffer) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return (Object) buffer instanceof TAddressBasedBuffer direct
                ? direct.getDataAddress().toInt() : 0;
    }

    // owns nothing, like a native pointer
    public static ByteBuffer view(int address, int capacity) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return null;
        }
        var view = new TByteBufferWasmGC(null, null, 0, null, Address.fromInt(address), capacity,
                false);
        view.limit = capacity;
        return (ByteBuffer) (Object) view;
    }

    // frees the memory now and keeps the finalizer from freeing it again
    public static void release(ByteBuffer buffer) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        var owner = (TByteBufferWasmGC) (Object) buffer;
        if (owner.regKey != null) {
            TJSBufferHelper.WasmGC.unregister(owner.regToken);
            owner.regKey = null;
            owner.regToken = null;
            Heap.release(owner.address);
        }
    }

    public static void copy(int from, int to, int count) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.moveMemoryBlock(Address.fromInt(from), Address.fromInt(to), count);
    }

    public static void fill(int address, byte value, int count) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fill(Address.fromInt(address), value, count);
    }

    public static byte getByte(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getByte();
    }

    public static short getShort(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getShort();
    }

    public static int getInt(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getInt();
    }

    public static long getLong(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getLong();
    }

    public static float getFloat(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getFloat();
    }

    public static double getDouble(int address) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return 0;
        }
        return Address.fromInt(address).getDouble();
    }

    public static void putByte(int address, byte value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putByte(value);
    }

    public static void putShort(int address, short value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putShort(value);
    }

    public static void putInt(int address, int value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putInt(value);
    }

    public static void putLong(int address, long value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putLong(value);
    }

    public static void putFloat(int address, float value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putFloat(value);
    }

    public static void putDouble(int address, double value) {
        if (!PlatformDetector.isWebAssemblyGC()) {
            return;
        }
        Address.fromInt(address).putDouble(value);
    }
}
