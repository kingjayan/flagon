package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_MouseButtonEvent extends Struct<SDL_MouseButtonEvent> implements NativeResource {
    public static final int SIZEOF = 40;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int WHICH = 20;
    public static final int BUTTON = 24;
    public static final int DOWN = 25;
    public static final int CLICKS = 26;
    public static final int X = 28;
    public static final int Y = 32;

    public SDL_MouseButtonEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_MouseButtonEvent malloc() {
        return new SDL_MouseButtonEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_MouseButtonEvent calloc() {
        return malloc();
    }

    public static SDL_MouseButtonEvent create() {
        return new SDL_MouseButtonEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_MouseButtonEvent malloc(MemoryStack stack) {
        return new SDL_MouseButtonEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseButtonEvent calloc(MemoryStack stack) {
        return new SDL_MouseButtonEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseButtonEvent create(long address) {
        return new SDL_MouseButtonEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_MouseButtonEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_MouseButtonEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_MouseButtonEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public int which() {
        return container.getInt(WHICH);
    }

    public SDL_MouseButtonEvent which(int value) {
        container.putInt(WHICH, value);
        return this;
    }

    public byte button() {
        return container.get(BUTTON);
    }

    public SDL_MouseButtonEvent button(byte value) {
        container.put(BUTTON, value);
        return this;
    }

    public boolean down() {
        return container.get(DOWN) != 0;
    }

    public SDL_MouseButtonEvent down(boolean value) {
        container.put(DOWN, (byte) (value ? 1 : 0));
        return this;
    }

    public byte clicks() {
        return container.get(CLICKS);
    }

    public SDL_MouseButtonEvent clicks(byte value) {
        container.put(CLICKS, value);
        return this;
    }

    public float x() {
        return container.getFloat(X);
    }

    public SDL_MouseButtonEvent x(float value) {
        container.putFloat(X, value);
        return this;
    }

    public float y() {
        return container.getFloat(Y);
    }

    public SDL_MouseButtonEvent y(float value) {
        container.putFloat(Y, value);
        return this;
    }
}
