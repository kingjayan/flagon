package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class SDL_MessageBoxButtonData extends Struct<SDL_MessageBoxButtonData>
        implements NativeResource {
    public static final int SIZEOF = 16;
    public static final int FLAGS = 0;
    public static final int BUTTONID = 4;
    public static final int TEXT = 8;

    public SDL_MessageBoxButtonData(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_MessageBoxButtonData malloc() {
        return new SDL_MessageBoxButtonData(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_MessageBoxButtonData calloc() {
        return malloc();
    }

    public static SDL_MessageBoxButtonData create() {
        return new SDL_MessageBoxButtonData(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_MessageBoxButtonData malloc(MemoryStack stack) {
        return new SDL_MessageBoxButtonData(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MessageBoxButtonData calloc(MemoryStack stack) {
        return new SDL_MessageBoxButtonData(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MessageBoxButtonData create(long address) {
        return new SDL_MessageBoxButtonData(MemoryUtil.memByteBuffer(address, SIZEOF));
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

    public int flags() {
        return container.getInt(FLAGS);
    }

    public SDL_MessageBoxButtonData flags(int value) {
        container.putInt(FLAGS, value);
        return this;
    }

    public int buttonID() {
        return container.getInt(BUTTONID);
    }

    public SDL_MessageBoxButtonData buttonID(int value) {
        container.putInt(BUTTONID, value);
        return this;
    }

    public String textString() {
        return MemoryUtil.memUTF8Safe(container.getLong(TEXT));
    }

    public SDL_MessageBoxButtonData text(ByteBuffer value) {
        container.putLong(TEXT, MemoryUtil.memAddress(value));
        keep(TEXT, value);
        return this;
    }

    public static class Buffer extends StructBuffer<SDL_MessageBoxButtonData, Buffer>
            implements NativeResource {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, SDL_MessageBoxButtonData::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }

        public int flags() {
            return get(position()).flags();
        }

        public Buffer flags(int value) {
            get(position()).flags(value);
            return this;
        }

        public int buttonID() {
            return get(position()).buttonID();
        }

        public Buffer buttonID(int value) {
            get(position()).buttonID(value);
            return this;
        }
    }
}
