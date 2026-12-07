package org.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

// structs laid out back to back from the container's position, made when first read
public abstract class StructBuffer<T extends Struct<T>, SELF extends StructBuffer<T, SELF>>
        extends CustomBuffer<SELF> implements Iterable<T> {
    private final Object[] elements;
    private final ByteBuffer container;
    private final int stride;
    private final Function<ByteBuffer, T> view;

    protected StructBuffer(ByteBuffer container, int stride, Function<ByteBuffer, T> view) {
        super(container.remaining() / stride);
        int count = container.remaining() / stride;
        this.container = Addresses.slice(container, container.position(), count * stride);
        this.stride = stride;
        this.view = view;
        elements = new Object[count];
    }

    @Override
    public int sizeof() {
        return stride;
    }

    @Override
    public long address() {
        return address0() + (long) position() * stride;
    }

    @Override
    public long address0() {
        return Addresses.of(container, 0);
    }

    @Override
    public SELF slice(int index, int length) {
        Objects.checkFromIndexSize(index, length, capacity());
        return wrap(Addresses.slice(container, index * stride, length * stride));
    }

    // a buffer of this type over the container
    protected abstract SELF wrap(ByteBuffer container);

    public T get() {
        if (position() >= limit()) {
            throw new java.nio.BufferUnderflowException();
        }
        T element = get(position());
        position(position() + 1);
        return element;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checked(index);
        Object element = elements[index];
        if (element == null) {
            element = view.apply(Addresses.slice(container, index * stride, stride));
            elements[index] = element;
        }
        return (T) element;
    }

    public SELF put(T value) {
        return put(next(), value);
    }

    @SuppressWarnings("unchecked")
    public SELF put(int index, T value) {
        ByteBuffer from = value.container.duplicate();
        from.clear().limit(stride);
        Addresses.slice(container, checked(index) * stride, stride).put(from);
        return (SELF) this;
    }

    public Stream<T> stream() {
        return StreamSupport.stream(spliterator(), false);
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int at = position();

            @Override
            public boolean hasNext() {
                return at < limit();
            }

            @Override
            public T next() {
                if (at >= limit()) {
                    throw new NoSuchElementException();
                }
                return get(at++);
            }
        };
    }
}
