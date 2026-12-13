package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_TextEditingEvent extends Struct<SDL_TextEditingEvent> implements NativeResource {
    public static final int SIZEOF = 40;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int TEXT = 24;
    public static final int START = 32;
    public static final int LENGTH = 36;

    public SDL_TextEditingEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_TextEditingEvent malloc() {
        return new SDL_TextEditingEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_TextEditingEvent calloc() {
        return malloc();
    }

    public static SDL_TextEditingEvent create() {
        return new SDL_TextEditingEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_TextEditingEvent malloc(MemoryStack stack) {
        return new SDL_TextEditingEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_TextEditingEvent calloc(MemoryStack stack) {
        return new SDL_TextEditingEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_TextEditingEvent create(long address) {
        return new SDL_TextEditingEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_TextEditingEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_TextEditingEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_TextEditingEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public String textString() {
        return MemoryUtil.memUTF8Safe(container.getLong(TEXT));
    }

    public int start() {
        return container.getInt(START);
    }

    public SDL_TextEditingEvent start(int value) {
        container.putInt(START, value);
        return this;
    }

    public int length() {
        return container.getInt(LENGTH);
    }

    public SDL_TextEditingEvent length(int value) {
        container.putInt(LENGTH, value);
        return this;
    }
}
