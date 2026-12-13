package org.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.internal.Allocations;

// position, limit and mark over elements at an address, as lwjgl 3's
public abstract class CustomBuffer<SELF extends CustomBuffer<SELF>>
        implements Pointer, NativeResource {
    private final int capacity;
    private int mark = -1;
    private int position;
    private int limit;

    protected CustomBuffer(int capacity) {
        this.capacity = capacity;
        limit = capacity;
    }

    public abstract int sizeof();

    // address of element 0, whatever the position
    public abstract long address0();

    // length elements from index, sharing memory
    public abstract SELF slice(int index, int length);

    public final int capacity() {
        return capacity;
    }

    public final int position() {
        return position;
    }

    public SELF position(int position) {
        if (position < 0 || position > limit) {
            throw new IllegalArgumentException("position " + position + " is past " + limit);
        }
        this.position = position;
        if (mark > position) {
            mark = -1;
        }
        return self();
    }

    public final int limit() {
        return limit;
    }

    public SELF limit(int limit) {
        if (limit < 0 || limit > capacity) {
            throw new IllegalArgumentException("limit " + limit + " is past " + capacity);
        }
        this.limit = limit;
        position = Math.min(position, limit);
        if (mark > limit) {
            mark = -1;
        }
        return self();
    }

    public SELF mark() {
        mark = position;
        return self();
    }

    public SELF reset() {
        if (mark < 0) {
            throw new java.nio.InvalidMarkException();
        }
        position = mark;
        return self();
    }

    public SELF clear() {
        position = 0;
        limit = capacity;
        mark = -1;
        return self();
    }

    public SELF flip() {
        limit = position;
        position = 0;
        mark = -1;
        return self();
    }

    public SELF rewind() {
        position = 0;
        mark = -1;
        return self();
    }

    public final int remaining() {
        return limit - position;
    }

    public final boolean hasRemaining() {
        return position < limit;
    }

    @Override
    public void free() {
        Allocations.free(address0());
    }

    // the next index for a relative get or put
    protected final int next() {
        if (position >= limit) {
            throw new java.nio.BufferOverflowException();
        }
        return position++;
    }

    protected final int checked(int index) {
        if (index < 0 || index >= limit) {
            throw new IndexOutOfBoundsException(index);
        }
        return index;
    }

    @SuppressWarnings("unchecked")
    private SELF self() {
        return (SELF) this;
    }
}
