package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_DisplayEvent extends Struct<SDL_DisplayEvent> implements NativeResource {
    public static final int SIZEOF = 32;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int DISPLAYID = 16;
    public static final int DATA1 = 20;
    public static final int DATA2 = 24;

    public SDL_DisplayEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_DisplayEvent malloc() {
        return new SDL_DisplayEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_DisplayEvent calloc() {
        return malloc();
    }

    public static SDL_DisplayEvent create() {
        return new SDL_DisplayEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_DisplayEvent malloc(MemoryStack stack) {
        return new SDL_DisplayEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DisplayEvent calloc(MemoryStack stack) {
        return new SDL_DisplayEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DisplayEvent create(long address) {
        return new SDL_DisplayEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_DisplayEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_DisplayEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int displayID() {
        return container.getInt(DISPLAYID);
    }

    public SDL_DisplayEvent displayID(int value) {
        container.putInt(DISPLAYID, value);
        return this;
    }

    public int data1() {
        return container.getInt(DATA1);
    }

    public SDL_DisplayEvent data1(int value) {
        container.putInt(DATA1, value);
        return this;
    }

    public int data2() {
        return container.getInt(DATA2);
    }

    public SDL_DisplayEvent data2(int value) {
        container.putInt(DATA2, value);
        return this;
    }
}
