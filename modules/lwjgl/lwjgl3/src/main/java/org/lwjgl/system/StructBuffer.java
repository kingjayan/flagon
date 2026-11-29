package org.lwjgl.system;

import java.util.Arrays;
import java.util.Iterator;
import java.util.function.IntFunction;

public abstract class StructBuffer<T, SELF extends StructBuffer<T, SELF>> implements Iterable<T> {
    private final Object[] elements;
    private int position;
    private int limit;

    protected StructBuffer(int capacity, IntFunction<T> element) {
        elements = new Object[capacity];
        Arrays.setAll(elements, element::apply);
        limit = capacity;
    }

    public int capacity() {
        return elements.length;
    }

    public int position() {
        return position;
    }

    public SELF position(int position) {
        if (position < 0 || position > limit) {
            throw new IllegalArgumentException("position " + position + " is past " + limit);
        }
        this.position = position;
        return self();
    }

    public int limit() {
        return limit;
    }

    public SELF limit(int limit) {
        if (limit < 0 || limit > elements.length) {
            throw new IllegalArgumentException("limit " + limit + " is past " + elements.length);
        }
        this.limit = limit;
        position = Math.min(position, limit);
        return self();
    }

    public int remaining() {
        return limit - position;
    }

    public boolean hasRemaining() {
        return position < limit;
    }

    public SELF flip() {
        limit = position;
        position = 0;
        return self();
    }

    public SELF rewind() {
        position = 0;
        return self();
    }

    public SELF clear() {
        position = 0;
        limit = elements.length;
        return self();
    }

    public T get() {
        if (position >= limit) {
            throw new java.nio.BufferUnderflowException();
        }
        return get(position++);
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= limit) {
            throw new IndexOutOfBoundsException(index);
        }
        return (T) elements[index];
    }

    public void free() {
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int next = position;

            @Override
            public boolean hasNext() {
                return next < limit;
            }

            @Override
            public T next() {
                if (next >= limit) {
                    throw new java.util.NoSuchElementException();
                }
                return get(next++);
            }
        };
    }

    @SuppressWarnings("unchecked")
    private SELF self() {
        return (SELF) this;
    }
}
