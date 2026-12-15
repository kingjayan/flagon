package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;
import org.lwjgl.system.Struct;

// what the generated vulkan structs read and write memory with
public final class Memory {
    // callbacks a struct holds, by handle, until freed; 0 is none
    private static final Map<Long, Object> CALLBACKS = new HashMap<>();
    private static final Map<Object, Long> HANDLES = new IdentityHashMap<>();
    private static long nextCallback = 1;

    private Memory() {
    }

    public static long callback(Object callback) {
        if (callback == null) {
            return 0;
        }
        Long handle = HANDLES.get(callback);
        if (handle == null) {
            handle = nextCallback++;
            HANDLES.put(callback, handle);
            CALLBACKS.put(handle, callback);
        }
        return handle;
    }

    public static Object callback(long handle) {
        return CALLBACKS.get(handle);
    }

    // the handle calls through this callback now, and goes when it is freed
    public static void adopt(long handle, Object callback) {
        Object old = CALLBACKS.put(handle, callback);
        if (old != null) {
            HANDLES.remove(old);
        }
        HANDLES.put(callback, handle);
    }

    public static void release(Object callback) {
        Long handle = HANDLES.remove(callback);
        if (handle != null) {
            CALLBACKS.remove(handle);
        }
    }

    public static ByteBuffer allocate(int size) {
        ByteBuffer bytes = ByteBuffer.allocateDirect(Math.max(size, 1))
                .order(ByteOrder.LITTLE_ENDIAN);
        return Addresses.slice(bytes, 0, size);
    }

    public static ByteBuffer stack(MemoryStack stack, int align, int size, boolean zero) {
        ByteBuffer block = stack.malloc(align, size);
        if (zero) {
            for (int at = 0; at < size; at++) {
                block.put(at, (byte) 0);
            }
        }
        return block.order(ByteOrder.LITTLE_ENDIAN);
    }

    public static ByteBuffer at(long address, int size) {
        if (address == MemoryUtil.NULL) {
            throw new NullPointerException("a struct at the null address");
        }
        return Addresses.view(address, size).order(ByteOrder.LITTLE_ENDIAN);
    }

    public static ByteBuffer container(ByteBuffer from, int size) {
        if (from.remaining() < size) {
            throw new IllegalArgumentException("a struct of " + size + " bytes in "
                    + from.remaining());
        }
        return Addresses.slice(from, from.position(), size);
    }

    public static ByteBuffer slice(ByteBuffer container, int offset, int size) {
        return Addresses.slice(container, offset, size);
    }

    public static long address(Buffer value) {
        return MemoryUtil.memAddressSafe(value);
    }

    public static long address(Pointer value) {
        return value == null ? MemoryUtil.NULL : value.address();
    }

    public static PointerBuffer pointer(Pointer value) {
        PointerBuffer one = PointerBuffer.allocateDirect(1);
        one.put(0, value.address());
        return one;
    }

    // ---- pointers to buffers

    public static ByteBuffer bytes(long address, int count) {
        return address == MemoryUtil.NULL ? null : at(address, count);
    }

    public static ShortBuffer shorts(long address, int count) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        ByteBuffer bytes = at(address, count * Short.BYTES);
        return Addresses.derive(bytes.asShortBuffer(), bytes, 0);
    }

    public static IntBuffer ints(long address, int count) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        ByteBuffer bytes = at(address, count * Integer.BYTES);
        return Addresses.derive(bytes.asIntBuffer(), bytes, 0);
    }

    public static LongBuffer longs(long address, int count) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        ByteBuffer bytes = at(address, count * Long.BYTES);
        return Addresses.derive(bytes.asLongBuffer(), bytes, 0);
    }

    public static FloatBuffer floats(long address, int count) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        ByteBuffer bytes = at(address, count * Float.BYTES);
        return Addresses.derive(bytes.asFloatBuffer(), bytes, 0);
    }

    public static DoubleBuffer doubles(long address, int count) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        ByteBuffer bytes = at(address, count * Double.BYTES);
        return Addresses.derive(bytes.asDoubleBuffer(), bytes, 0);
    }

    public static PointerBuffer pointers(long address, int count) {
        return address == MemoryUtil.NULL ? null
                : PointerBuffer.create(at(address, count * Long.BYTES));
    }

    // a null-terminated string without its terminator
    public static ByteBuffer string(long address) {
        if (address == MemoryUtil.NULL) {
            return null;
        }
        return at(address, Addresses.string(address).remaining());
    }

    public static String utf8(long address) {
        return address == MemoryUtil.NULL ? null : MemoryUtil.memUTF8(address);
    }

    public static String utf8(ByteBuffer container, int offset, int max) {
        int length = 0;
        while (length < max && container.get(offset + length) != 0) {
            length++;
        }
        byte[] bytes = new byte[length];
        for (int at = 0; at < length; at++) {
            bytes[at] = container.get(offset + at);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    // ---- arrays inside a struct

    public static ByteBuffer inlineBytes(ByteBuffer container, int offset, int count) {
        return slice(container, offset, count);
    }

    public static ShortBuffer inlineShorts(ByteBuffer container, int offset, int count) {
        ByteBuffer bytes = slice(container, offset, count * Short.BYTES);
        return Addresses.derive(bytes.asShortBuffer(), bytes, 0);
    }

    public static IntBuffer inlineInts(ByteBuffer container, int offset, int count) {
        ByteBuffer bytes = slice(container, offset, count * Integer.BYTES);
        return Addresses.derive(bytes.asIntBuffer(), bytes, 0);
    }

    public static LongBuffer inlineLongs(ByteBuffer container, int offset, int count) {
        ByteBuffer bytes = slice(container, offset, count * Long.BYTES);
        return Addresses.derive(bytes.asLongBuffer(), bytes, 0);
    }

    public static FloatBuffer inlineFloats(ByteBuffer container, int offset, int count) {
        ByteBuffer bytes = slice(container, offset, count * Float.BYTES);
        return Addresses.derive(bytes.asFloatBuffer(), bytes, 0);
    }

    public static DoubleBuffer inlineDoubles(ByteBuffer container, int offset, int count) {
        ByteBuffer bytes = slice(container, offset, count * Double.BYTES);
        return Addresses.derive(bytes.asDoubleBuffer(), bytes, 0);
    }

    public static PointerBuffer inlinePointers(ByteBuffer container, int offset, int count) {
        return PointerBuffer.create(slice(container, offset, count * Long.BYTES));
    }

    // ---- copies

    public static void copy(Struct<?> value, ByteBuffer target, int offset, int size) {
        ByteBuffer source = at(value.address(), size);
        for (int at = 0; at < size; at++) {
            target.put(offset + at, source.get(at));
        }
    }

    public static void copy(Buffer value, ByteBuffer target, int offset, int count) {
        int from = value.position();
        int length = Math.min(count, value.remaining());
        for (int at = 0; at < length; at++) {
            if (value instanceof ByteBuffer bytes) {
                target.put(offset + at, bytes.get(from + at));
            } else if (value instanceof ShortBuffer shorts) {
                target.putShort(offset + at * 2, shorts.get(from + at));
            } else if (value instanceof IntBuffer ints) {
                target.putInt(offset + at * 4, ints.get(from + at));
            } else if (value instanceof LongBuffer longs) {
                target.putLong(offset + at * 8, longs.get(from + at));
            } else if (value instanceof FloatBuffer floats) {
                target.putFloat(offset + at * 4, floats.get(from + at));
            } else if (value instanceof DoubleBuffer doubles) {
                target.putDouble(offset + at * 8, doubles.get(from + at));
            }
        }
    }

    public static void copy(PointerBuffer value, ByteBuffer target, int offset, int count) {
        int from = value.position();
        for (int at = 0; at < Math.min(count, value.remaining()); at++) {
            target.putLong(offset + at * 8, value.get(from + at));
        }
    }
}
