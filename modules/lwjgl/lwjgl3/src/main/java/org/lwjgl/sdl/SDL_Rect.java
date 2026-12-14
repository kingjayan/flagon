package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class SDL_Rect extends Struct<SDL_Rect> implements NativeResource {
    public static final int SIZEOF = 16;
    public static final int X = 0;
    public static final int Y = 4;
    public static final int W = 8;
    public static final int H = 12;

    public SDL_Rect(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_Rect malloc() {
        return new SDL_Rect(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_Rect calloc() {
        return malloc();
    }

    public static SDL_Rect create() {
        return new SDL_Rect(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_Rect malloc(MemoryStack stack) {
        return new SDL_Rect(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Rect calloc(MemoryStack stack) {
        return new SDL_Rect(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Rect create(long address) {
        return new SDL_Rect(MemoryUtil.memByteBuffer(address, SIZEOF));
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

    public static Buffer create(long address, int capacity) {
        return new Buffer(MemoryUtil.memByteBuffer(address, capacity * SIZEOF));
    }

    public static Buffer malloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public static Buffer calloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public int x() {
        return container.getInt(X);
    }

    public SDL_Rect x(int value) {
        container.putInt(X, value);
        return this;
    }

    public int y() {
        return container.getInt(Y);
    }

    public SDL_Rect y(int value) {
        container.putInt(Y, value);
        return this;
    }

    public int w() {
        return container.getInt(W);
    }

    public SDL_Rect w(int value) {
        container.putInt(W, value);
        return this;
    }

    public int h() {
        return container.getInt(H);
    }

    public SDL_Rect h(int value) {
        container.putInt(H, value);
        return this;
    }

    public SDL_Rect set(int x, int y, int w, int h) {
        return x(x).y(y).w(w).h(h);
    }

    public SDL_Rect set(SDL_Rect src) {
        return set(src.x(), src.y(), src.w(), src.h());
    }

    public static class Buffer extends StructBuffer<SDL_Rect, Buffer>
            implements NativeResource {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, SDL_Rect::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }

        public int x() {
            return get(position()).x();
        }

        public Buffer x(int value) {
            get(position()).x(value);
            return this;
        }

        public int y() {
            return get(position()).y();
        }

        public Buffer y(int value) {
            get(position()).y(value);
            return this;
        }

        public int w() {
            return get(position()).w();
        }

        public Buffer w(int value) {
            get(position()).w(value);
            return this;
        }

        public int h() {
            return get(position()).h();
        }

        public Buffer h(int value) {
            get(position()).h(value);
            return this;
        }
    }
}
