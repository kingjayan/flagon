package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class FT_Vector extends Struct<FT_Vector> implements NativeResource {
    public static final int SIZEOF = 16;
    public static final int X = 0;
    public static final int Y = 8;

    public FT_Vector(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static FT_Vector malloc() {
        return new FT_Vector(MemoryUtil.memCalloc(SIZEOF));
    }

    public static FT_Vector calloc() {
        return malloc();
    }

    public static FT_Vector create() {
        return new FT_Vector(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static FT_Vector malloc(MemoryStack stack) {
        return new FT_Vector(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static FT_Vector calloc(MemoryStack stack) {
        return new FT_Vector(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static Buffer malloc(int capacity) {
        return new Buffer(MemoryUtil.memCalloc(capacity * SIZEOF));
    }

    public static Buffer calloc(int capacity) {
        return malloc(capacity);
    }

    public static Buffer create(int capacity) {
        return new Buffer(BufferUtils.createByteBuffer(capacity * SIZEOF));
    }

    public static Buffer malloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public static Buffer calloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public long x() {
        return container.getLong(X);
    }

    public long y() {
        return container.getLong(Y);
    }

    public FT_Vector x(long value) {
        container.putLong(X, value);
        return this;
    }

    public FT_Vector y(long value) {
        container.putLong(Y, value);
        return this;
    }

    public FT_Vector set(long x, long y) {
        return x(x).y(y);
    }

    public FT_Vector set(FT_Vector src) {
        return set(src.x(), src.y());
    }

    public static class Buffer extends StructBuffer<FT_Vector, Buffer> implements NativeResource {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, FT_Vector::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }
    }
}
