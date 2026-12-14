package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_MouseMotionEvent extends Struct<SDL_MouseMotionEvent> implements NativeResource {
    public static final int SIZEOF = 48;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int WHICH = 20;
    public static final int STATE = 24;
    public static final int X = 28;
    public static final int Y = 32;
    public static final int XREL = 36;
    public static final int YREL = 40;

    public SDL_MouseMotionEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_MouseMotionEvent malloc() {
        return new SDL_MouseMotionEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_MouseMotionEvent calloc() {
        return malloc();
    }

    public static SDL_MouseMotionEvent create() {
        return new SDL_MouseMotionEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_MouseMotionEvent malloc(MemoryStack stack) {
        return new SDL_MouseMotionEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseMotionEvent calloc(MemoryStack stack) {
        return new SDL_MouseMotionEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseMotionEvent create(long address) {
        return new SDL_MouseMotionEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_MouseMotionEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_MouseMotionEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_MouseMotionEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public int which() {
        return container.getInt(WHICH);
    }

    public SDL_MouseMotionEvent which(int value) {
        container.putInt(WHICH, value);
        return this;
    }

    public int state() {
        return container.getInt(STATE);
    }

    public SDL_MouseMotionEvent state(int value) {
        container.putInt(STATE, value);
        return this;
    }

    public float x() {
        return container.getFloat(X);
    }

    public SDL_MouseMotionEvent x(float value) {
        container.putFloat(X, value);
        return this;
    }

    public float y() {
        return container.getFloat(Y);
    }

    public SDL_MouseMotionEvent y(float value) {
        container.putFloat(Y, value);
        return this;
    }

    public float xrel() {
        return container.getFloat(XREL);
    }

    public SDL_MouseMotionEvent xrel(float value) {
        container.putFloat(XREL, value);
        return this;
    }

    public float yrel() {
        return container.getFloat(YREL);
    }

    public SDL_MouseMotionEvent yrel(float value) {
        container.putFloat(YREL, value);
        return this;
    }
}
