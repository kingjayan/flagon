package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class FT_Matrix extends Struct<FT_Matrix> implements NativeResource {
    public static final int SIZEOF = 32;
    public static final int XX = 0;
    public static final int XY = 8;
    public static final int YX = 16;
    public static final int YY = 24;

    public FT_Matrix(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static FT_Matrix malloc() {
        return new FT_Matrix(MemoryUtil.memCalloc(SIZEOF));
    }

    public static FT_Matrix calloc() {
        return malloc();
    }

    public static FT_Matrix create() {
        return new FT_Matrix(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static FT_Matrix malloc(MemoryStack stack) {
        return new FT_Matrix(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static FT_Matrix calloc(MemoryStack stack) {
        return new FT_Matrix(stack.calloc(Long.BYTES, SIZEOF));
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

    public long xx() {
        return container.getLong(XX);
    }

    public FT_Matrix xx(long value) {
        container.putLong(XX, value);
        return this;
    }

    public long xy() {
        return container.getLong(XY);
    }

    public FT_Matrix xy(long value) {
        container.putLong(XY, value);
        return this;
    }

    public long yx() {
        return container.getLong(YX);
    }

    public FT_Matrix yx(long value) {
        container.putLong(YX, value);
        return this;
    }

    public long yy() {
        return container.getLong(YY);
    }

    public FT_Matrix yy(long value) {
        container.putLong(YY, value);
        return this;
    }

    public FT_Matrix set(long xx, long xy, long yx, long yy) {
        return xx(xx).xy(xy).yx(yx).yy(yy);
    }

    public FT_Matrix set(FT_Matrix src) {
        return set(src.xx(), src.xy(), src.yx(), src.yy());
    }

    public static class Buffer extends StructBuffer<FT_Matrix, Buffer> implements NativeResource {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, FT_Matrix::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }
    }
}
