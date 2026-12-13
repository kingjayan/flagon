package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

// a union: every view reads the same bytes
public class SDL_Event extends Struct<SDL_Event> implements NativeResource {
    public static final int SIZEOF = 128;
    public static final int TYPE = 0;

    public SDL_Event(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_Event malloc() {
        return new SDL_Event(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_Event calloc() {
        return malloc();
    }

    public static SDL_Event create() {
        return new SDL_Event(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_Event malloc(MemoryStack stack) {
        return new SDL_Event(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Event calloc(MemoryStack stack) {
        return new SDL_Event(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Event create(long address) {
        return new SDL_Event(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_DisplayEvent display() {
        return new SDL_DisplayEvent(container);
    }

    public SDL_WindowEvent window() {
        return new SDL_WindowEvent(container);
    }

    public SDL_KeyboardEvent key() {
        return new SDL_KeyboardEvent(container);
    }

    public SDL_TextEditingEvent edit() {
        return new SDL_TextEditingEvent(container);
    }

    public SDL_TextInputEvent text() {
        return new SDL_TextInputEvent(container);
    }

    public SDL_MouseMotionEvent motion() {
        return new SDL_MouseMotionEvent(container);
    }

    public SDL_MouseButtonEvent button() {
        return new SDL_MouseButtonEvent(container);
    }

    public SDL_MouseWheelEvent wheel() {
        return new SDL_MouseWheelEvent(container);
    }

    public SDL_DropEvent drop() {
        return new SDL_DropEvent(container);
    }

    SDL_Event clear(int type, long timestamp) {
        for (int at = 0; at < SIZEOF; at += 8) {
            container.putLong(at, 0L);
        }
        container.putInt(TYPE, type).putLong(SDL_KeyboardEvent.TIMESTAMP, timestamp);
        return this;
    }

    // text events point at utf-8 this event holds
    SDL_Event text(int offset, String text) {
        byte[] encoded = text.getBytes(StandardCharsets.UTF_8);
        ByteBuffer bytes = BufferUtils.createByteBuffer(encoded.length + 1).put(0, encoded);
        container.putLong(offset, MemoryUtil.memAddress(bytes));
        keep(offset, bytes);
        return this;
    }
}
