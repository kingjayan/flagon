package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_DropEvent extends Struct<SDL_DropEvent> implements NativeResource {
    public static final int SIZEOF = 48;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int X = 20;
    public static final int Y = 24;
    public static final int SOURCE = 32;
    public static final int DATA = 40;

    public SDL_DropEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_DropEvent malloc() {
        return new SDL_DropEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_DropEvent calloc() {
        return malloc();
    }

    public static SDL_DropEvent create() {
        return new SDL_DropEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_DropEvent malloc(MemoryStack stack) {
        return new SDL_DropEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DropEvent calloc(MemoryStack stack) {
        return new SDL_DropEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DropEvent create(long address) {
        return new SDL_DropEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_DropEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_DropEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_DropEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public float x() {
        return container.getFloat(X);
    }

    public SDL_DropEvent x(float value) {
        container.putFloat(X, value);
        return this;
    }

    public float y() {
        return container.getFloat(Y);
    }

    public SDL_DropEvent y(float value) {
        container.putFloat(Y, value);
        return this;
    }

    public String sourceString() {
        return MemoryUtil.memUTF8Safe(container.getLong(SOURCE));
    }

    public String dataString() {
        return MemoryUtil.memUTF8Safe(container.getLong(DATA));
    }
}
