package org.lwjgl;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.LongBuffer;
import java.util.Objects;
import org.lwjgl.system.CustomBuffer;
import org.lwjgl.system.Pointer;

// lwjgl 2 callers see PointerBuffer returns, lwjgl 3 callers CustomBuffer ones
public final class PointerBuffer extends CustomBuffer<PointerBuffer> {
    private final LongBuffer addresses;

    private PointerBuffer(LongBuffer addresses) {
        super(addresses.capacity());
        this.addresses = addresses;
    }

    public static PointerBuffer allocateDirect(int capacity) {
        ByteBuffer bytes = ByteBuffer.allocateDirect(capacity * Long.BYTES);
        bytes.order(ByteOrder.nativeOrder());
        return create(bytes);
    }

    public static PointerBuffer create(ByteBuffer source) {
        return new PointerBuffer(Addresses.derive(source.asLongBuffer(), source, 0));
    }

    @Override
    public int sizeof() {
        return Long.BYTES;
    }

    @Override
    public PointerBuffer position(int position) {
        return super.position(position);
    }

    @Override
    public PointerBuffer limit(int limit) {
        return super.limit(limit);
    }

    @Override
    public PointerBuffer clear() {
        return super.clear();
    }

    @Override
    public PointerBuffer flip() {
        return super.flip();
    }

    @Override
    public PointerBuffer rewind() {
        return super.rewind();
    }

    public long get() {
        return addresses.get(next());
    }

    public long get(int index) {
        return addresses.get(checked(index));
    }

    public PointerBuffer put(long value) {
        addresses.put(next(), value);
        return this;
    }

    public PointerBuffer put(int index, long value) {
        addresses.put(checked(index), value);
        return this;
    }

    public PointerBuffer put(Pointer value) {
        return put(value.address());
    }

    public PointerBuffer put(Buffer value) {
        return put(Addresses.of(value));
    }

    public PointerBuffer put(int index, Buffer value) {
        return put(index, Addresses.of(value));
    }

    public PointerBuffer put(ByteBuffer value) {
        return put(Addresses.of(value));
    }

    public PointerBuffer put(int index, ByteBuffer value) {
        return put(index, Addresses.of(value));
    }

    public ByteBuffer getByteBuffer(int index, int size) {
        return Addresses.bytes(addresses.get(checked(index)), size);
    }

    @Override
    public long address() {
        return Addresses.of(addresses, position());
    }

    @Override
    public long address0() {
        return Addresses.of(addresses, 0);
    }

    @Override
    public PointerBuffer slice(int index, int length) {
        Objects.checkFromIndexSize(index, length, capacity());
        return create(Addresses.bytes(Addresses.of(addresses, index), length * Long.BYTES)
                .order(ByteOrder.nativeOrder()));
    }
}
