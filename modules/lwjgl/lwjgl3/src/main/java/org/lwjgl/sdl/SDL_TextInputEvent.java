package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_TextInputEvent extends Struct<SDL_TextInputEvent> implements NativeResource {
    public static final int SIZEOF = 32;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int TEXT = 24;

    public SDL_TextInputEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_TextInputEvent malloc() {
        return new SDL_TextInputEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_TextInputEvent calloc() {
        return malloc();
    }

    public static SDL_TextInputEvent create() {
        return new SDL_TextInputEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_TextInputEvent malloc(MemoryStack stack) {
        return new SDL_TextInputEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_TextInputEvent calloc(MemoryStack stack) {
        return new SDL_TextInputEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_TextInputEvent create(long address) {
        return new SDL_TextInputEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_TextInputEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_TextInputEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_TextInputEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public String textString() {
        return MemoryUtil.memUTF8Safe(container.getLong(TEXT));
    }
}
