package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_WindowEvent extends Struct<SDL_WindowEvent> implements NativeResource {
    public static final int SIZEOF = 32;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int DATA1 = 20;
    public static final int DATA2 = 24;

    public SDL_WindowEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_WindowEvent malloc() {
        return new SDL_WindowEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_WindowEvent calloc() {
        return malloc();
    }

    public static SDL_WindowEvent create() {
        return new SDL_WindowEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_WindowEvent malloc(MemoryStack stack) {
        return new SDL_WindowEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_WindowEvent calloc(MemoryStack stack) {
        return new SDL_WindowEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_WindowEvent create(long address) {
        return new SDL_WindowEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_WindowEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_WindowEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_WindowEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public int data1() {
        return container.getInt(DATA1);
    }

    public SDL_WindowEvent data1(int value) {
        container.putInt(DATA1, value);
        return this;
    }

    public int data2() {
        return container.getInt(DATA2);
    }

    public SDL_WindowEvent data2(int value) {
        container.putInt(DATA2, value);
        return this;
    }
}
