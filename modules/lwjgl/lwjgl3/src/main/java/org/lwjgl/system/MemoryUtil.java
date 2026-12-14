package org.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.Allocations;
import dev.jayanpatel.flagon.reflect.Reflectable;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.PointerBuffer;
import org.teavm.classlib.java.nio.TLinearBuffers;

public final class MemoryUtil {
    public static final long NULL = Addresses.NULL;

    private MemoryUtil() {
    }

    public static ByteBuffer memAlloc(int size) {
        return Allocations.allocate(size);
    }

    public static ByteBuffer memCalloc(int size) {
        return memAlloc(size);
    }

    public static ShortBuffer memAllocShort(int size) {
        return view(memAlloc(size * Short.BYTES), buffer -> buffer.asShortBuffer());
    }

    public static IntBuffer memAllocInt(int size) {
        return view(memAlloc(size * Integer.BYTES), buffer -> buffer.asIntBuffer());
    }

    public static LongBuffer memAllocLong(int size) {
        return view(memAlloc(size * Long.BYTES), buffer -> buffer.asLongBuffer());
    }

    public static FloatBuffer memAllocFloat(int size) {
        return view(memAlloc(size * Float.BYTES), buffer -> buffer.asFloatBuffer());
    }

    public static DoubleBuffer memAllocDouble(int size) {
        return view(memAlloc(size * Double.BYTES), buffer -> buffer.asDoubleBuffer());
    }

    public static PointerBuffer memAllocPointer(int size) {
        return PointerBuffer.create(memAlloc(size * Long.BYTES));
    }

    private static <B extends Buffer> B view(ByteBuffer bytes,
                                             java.util.function.Function<ByteBuffer, B> cut) {
        return Addresses.derive(cut.apply(bytes), bytes, 0);
    }

    public static long nmemAlloc(long size) {
        return memAddress(memAlloc(Math.toIntExact(size)));
    }

    public static long nmemCalloc(long count, long size) {
        return nmemAlloc(Math.multiplyExact(count, size));
    }

    public static void nmemFree(long address) {
        Allocations.free(address);
    }

    public static long nmemRealloc(long address, long size) {
        long moved = nmemAlloc(size);
        ByteBuffer old = Allocations.get(address);
        if (old != null) {
            memCopy(address, moved, Math.min(old.capacity(), size));
            nmemFree(address);
        }
        return moved;
    }

    public static MemoryAllocator getAllocator() {
        return PAGE;
    }

    public static MemoryAllocator getAllocator(boolean tracked) {
        return PAGE;
    }

    public static ByteBuffer memRealloc(ByteBuffer buffer, int size) {
        ByteBuffer moved = memAlloc(size);
        if (buffer != null) {
            ByteBuffer from = buffer.duplicate();
            from.clear().limit(Math.min(buffer.capacity(), size));
            moved.put(from);
            moved.position(Math.min(buffer.position(), size));
            memFree(buffer);
        }
        return moved;
    }

    public static PointerBuffer memRealloc(PointerBuffer buffer, int size) {
        PointerBuffer moved = memAllocPointer(size);
        if (buffer != null) {
            for (int at = 0, kept = Math.min(buffer.limit(), size); at < kept; at++) {
                moved.put(at, buffer.get(at));
            }
            moved.position(Math.min(buffer.position(), size));
            memFree(buffer);
        }
        return moved;
    }

    public static ByteBuffer memSlice(ByteBuffer buffer, int offset, int capacity) {
        return Addresses.slice(buffer, buffer.position() + offset, capacity);
    }

    public static void memFree(Buffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(ByteBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(CustomBuffer<?> buffer) {
        if (buffer != null) {
            nmemFree(buffer.address0());
        }
    }

    public static void memFree(ShortBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(IntBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(LongBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(FloatBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static void memFree(DoubleBuffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress(buffer, 0));
        }
    }

    public static long memAddress(ByteBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(ShortBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(IntBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(LongBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(FloatBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(DoubleBuffer buffer) {
        return Addresses.of(buffer);
    }

    public static ByteBuffer memByteBuffer(ShortBuffer buffer) {
        return Addresses.bytes(Addresses.of(buffer), buffer.remaining() * Short.BYTES);
    }

    public static ByteBuffer memByteBuffer(IntBuffer buffer) {
        return Addresses.bytes(Addresses.of(buffer), buffer.remaining() * Integer.BYTES);
    }

    public static ByteBuffer memByteBuffer(LongBuffer buffer) {
        return Addresses.bytes(Addresses.of(buffer), buffer.remaining() * Long.BYTES);
    }

    public static ByteBuffer memByteBuffer(FloatBuffer buffer) {
        return Addresses.bytes(Addresses.of(buffer), buffer.remaining() * Float.BYTES);
    }

    public static void memCopy(long source, long target, long bytes) {
        int size = Math.toIntExact(bytes);
        if (Addresses.isLinear(source) && Addresses.isLinear(target)) {
            TLinearBuffers.copy((int) source, (int) target, size);
            return;
        }
        byte[] moved = new byte[size];
        Addresses.bytes(source, size).get(moved);
        Addresses.bytes(target, size).put(moved);
    }

    public static void memSet(CustomBuffer<?> buffer, int value) {
        memSet(buffer.address(), value, (long) buffer.remaining() * buffer.sizeof());
    }

    public static void memSet(long address, int value, long bytes) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.fill((int) address, (byte) value, Math.toIntExact(bytes));
            return;
        }
        ByteBuffer target = Addresses.bytes(address, Math.toIntExact(bytes));
        for (int at = 0; at < target.capacity(); at++) {
            target.put(at, (byte) value);
        }
    }

    public static byte memGetByte(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getByte((int) address);
        }
        return Addresses.bytes(address, Byte.BYTES).get(0);
    }

    public static short memGetShort(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getShort((int) address);
        }
        return Addresses.bytes(address, Short.BYTES).getShort(0);
    }

    public static int memGetInt(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getInt((int) address);
        }
        return Addresses.bytes(address, Integer.BYTES).getInt(0);
    }

    public static long memGetLong(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getLong((int) address);
        }
        return Addresses.bytes(address, Long.BYTES).getLong(0);
    }

    public static float memGetFloat(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getFloat((int) address);
        }
        return Addresses.bytes(address, Float.BYTES).getFloat(0);
    }

    public static double memGetDouble(long address) {
        if (Addresses.isLinear(address)) {
            return TLinearBuffers.getDouble((int) address);
        }
        return Addresses.bytes(address, Double.BYTES).getDouble(0);
    }

    public static long memGetAddress(long address) {
        return memGetLong(address);
    }

    public static void memPutByte(long address, byte value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putByte((int) address, value);
            return;
        }
        Addresses.bytes(address, Byte.BYTES).put(0, value);
    }

    public static void memPutShort(long address, short value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putShort((int) address, value);
            return;
        }
        Addresses.bytes(address, Short.BYTES).putShort(0, value);
    }

    public static void memPutInt(long address, int value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putInt((int) address, value);
            return;
        }
        Addresses.bytes(address, Integer.BYTES).putInt(0, value);
    }

    public static void memPutLong(long address, long value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putLong((int) address, value);
            return;
        }
        Addresses.bytes(address, Long.BYTES).putLong(0, value);
    }

    public static void memPutFloat(long address, float value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putFloat((int) address, value);
            return;
        }
        Addresses.bytes(address, Float.BYTES).putFloat(0, value);
    }

    public static void memPutDouble(long address, double value) {
        if (Addresses.isLinear(address)) {
            TLinearBuffers.putDouble((int) address, value);
            return;
        }
        Addresses.bytes(address, Double.BYTES).putDouble(0, value);
    }

    public static void memPutAddress(long address, long value) {
        memPutLong(address, value);
    }

    // minecraft reads the allocator by reflection, as lwjgl names it
    @Reflectable
    static final class LazyInit {
        static final MemoryAllocator ALLOCATOR = PAGE;

        private LazyInit() {
        }
    }

    // lwjgl's allocator over page memory; there are no native function pointers
    public interface MemoryAllocator {

        default long getMalloc() {
            return NULL;
        }

        default long getCalloc() {
            return NULL;
        }

        default long getRealloc() {
            return NULL;
        }

        default long getFree() {
            return NULL;
        }

        default long getAlignedAlloc() {
            return NULL;
        }

        default long getAlignedFree() {
            return NULL;
        }

        long malloc(long size);

        long calloc(long count, long size);

        long realloc(long address, long size);

        void free(long address);

        long aligned_alloc(long alignment, long size);

        void aligned_free(long address);
    }

    private static final MemoryAllocator PAGE = new MemoryAllocator() {
        @Override
        public long malloc(long size) {
            return nmemAlloc(size);
        }

        @Override
        public long calloc(long count, long size) {
            return nmemCalloc(count, size);
        }

        @Override
        public long realloc(long address, long size) {
            return nmemRealloc(address, size);
        }

        @Override
        public void free(long address) {
            nmemFree(address);
        }

        @Override
        public long aligned_alloc(long alignment, long size) {
            return Allocations.allocateAligned(Math.toIntExact(alignment),
                    Math.toIntExact(size));
        }

        @Override
        public void aligned_free(long address) {
            nmemFree(address);
        }
    };

    public static void memFree(PointerBuffer buffer) {
        if (buffer != null) {
            nmemFree(buffer.address0());
        }
    }

    public static long memAddress(Buffer buffer) {
        return Addresses.of(buffer);
    }

    public static long memAddress(Buffer buffer, int index) {
        return Addresses.of(buffer, index);
    }

    public static long memAddress(PointerBuffer buffer) {
        return buffer.address();
    }

    public static long memAddressSafe(Buffer buffer) {
        return buffer == null ? NULL : Addresses.of(buffer);
    }

    public static long memAddressSafe(PointerBuffer buffer) {
        return buffer == null ? NULL : buffer.address();
    }

    public static ByteBuffer memByteBuffer(long address, int capacity) {
        return Addresses.view(address, capacity);
    }

    public static ByteBuffer memByteBufferSafe(long address, int capacity) {
        return address == NULL ? null : memByteBuffer(address, capacity);
    }

    public static IntBuffer memIntBuffer(long address, int capacity) {
        return view(memByteBuffer(address, capacity * Integer.BYTES), ByteBuffer::asIntBuffer);
    }

    public static FloatBuffer memFloatBuffer(long address, int capacity) {
        return view(memByteBuffer(address, capacity * Float.BYTES), ByteBuffer::asFloatBuffer);
    }

    public static LongBuffer memLongBuffer(long address, int capacity) {
        return view(memByteBuffer(address, capacity * Long.BYTES), ByteBuffer::asLongBuffer);
    }

    public static PointerBuffer memPointerBuffer(long address, int capacity) {
        return PointerBuffer.create(memByteBuffer(address, capacity * Long.BYTES));
    }

    public static void memCopy(ByteBuffer source, ByteBuffer target) {
        for (int at = 0; at < source.remaining(); at++) {
            target.put(target.position() + at, source.get(source.position() + at));
        }
    }

    public static ByteBuffer memUTF8(CharSequence text) {
        return memUTF8(text, true);
    }

    public static ByteBuffer memUTF8(CharSequence text, boolean terminated) {
        byte[] encoded = text.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer target = memAlloc(encoded.length + (terminated ? 1 : 0));
        target.put(encoded);
        if (terminated) {
            target.put((byte) 0);
        }
        target.flip();
        return target;
    }

    public static ByteBuffer memASCII(CharSequence text) {
        return memASCII(text, true);
    }

    public static ByteBuffer memASCII(CharSequence text, boolean terminated) {
        ByteBuffer target = memAlloc(text.length() + (terminated ? 1 : 0));
        for (int at = 0; at < text.length(); at++) {
            target.put((byte) text.charAt(at));
        }
        if (terminated) {
            target.put((byte) 0);
        }
        target.flip();
        return target;
    }

    public static String memUTF8(long address) {
        return new String(untilTerminator(address), StandardCharsets.UTF_8);
    }

    public static String memUTF8Safe(long address) {
        return address == NULL ? null : memUTF8(address);
    }

    public static String memASCII(long address) {
        byte[] bytes = untilTerminator(address);
        StringBuilder text = new StringBuilder(bytes.length);
        for (byte value : bytes) {
            text.append((char) (value & 0xFF));
        }
        return text.toString();
    }

    public static String memASCIISafe(long address) {
        return address == NULL ? null : memASCII(address);
    }

    public static String memUTF8(ByteBuffer source) {
        byte[] bytes = new byte[source.remaining()];
        for (int at = 0; at < bytes.length; at++) {
            bytes[at] = source.get(source.position() + at);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static byte[] untilTerminator(long address) {
        ByteBuffer bytes = Addresses.string(address);
        byte[] read = new byte[bytes.remaining()];
        bytes.get(read);
        return read;
    }
}
