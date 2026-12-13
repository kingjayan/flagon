package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_KeyboardEvent extends Struct<SDL_KeyboardEvent> implements NativeResource {
    public static final int SIZEOF = 40;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int WHICH = 20;
    public static final int SCANCODE = 24;
    public static final int KEY = 28;
    public static final int MOD = 32;
    public static final int RAW = 34;
    public static final int DOWN = 36;
    public static final int REPEAT = 37;

    public SDL_KeyboardEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_KeyboardEvent malloc() {
        return new SDL_KeyboardEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_KeyboardEvent calloc() {
        return malloc();
    }

    public static SDL_KeyboardEvent create() {
        return new SDL_KeyboardEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_KeyboardEvent malloc(MemoryStack stack) {
        return new SDL_KeyboardEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_KeyboardEvent calloc(MemoryStack stack) {
        return new SDL_KeyboardEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_KeyboardEvent create(long address) {
        return new SDL_KeyboardEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_KeyboardEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_KeyboardEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_KeyboardEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public int which() {
        return container.getInt(WHICH);
    }

    public SDL_KeyboardEvent which(int value) {
        container.putInt(WHICH, value);
        return this;
    }

    public int scancode() {
        return container.getInt(SCANCODE);
    }

    public SDL_KeyboardEvent scancode(int value) {
        container.putInt(SCANCODE, value);
        return this;
    }

    public int key() {
        return container.getInt(KEY);
    }

    public SDL_KeyboardEvent key(int value) {
        container.putInt(KEY, value);
        return this;
    }

    public short mod() {
        return container.getShort(MOD);
    }

    public SDL_KeyboardEvent mod(short value) {
        container.putShort(MOD, value);
        return this;
    }

    public short raw() {
        return container.getShort(RAW);
    }

    public SDL_KeyboardEvent raw(short value) {
        container.putShort(RAW, value);
        return this;
    }

    public boolean down() {
        return container.get(DOWN) != 0;
    }

    public SDL_KeyboardEvent down(boolean value) {
        container.put(DOWN, (byte) (value ? 1 : 0));
        return this;
    }

    public boolean repeat() {
        return container.get(REPEAT) != 0;
    }

    public SDL_KeyboardEvent repeat(boolean value) {
        container.put(REPEAT, (byte) (value ? 1 : 0));
        return this;
    }
}
