package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_MouseWheelEvent extends Struct<SDL_MouseWheelEvent> implements NativeResource {
    public static final int SIZEOF = 56;
    public static final int TYPE = 0;
    public static final int TIMESTAMP = 8;
    public static final int WINDOWID = 16;
    public static final int WHICH = 20;
    public static final int X = 24;
    public static final int Y = 28;
    public static final int DIRECTION = 32;
    public static final int MOUSE_X = 36;
    public static final int MOUSE_Y = 40;
    public static final int INTEGER_X = 44;
    public static final int INTEGER_Y = 48;

    public SDL_MouseWheelEvent(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_MouseWheelEvent malloc() {
        return new SDL_MouseWheelEvent(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_MouseWheelEvent calloc() {
        return malloc();
    }

    public static SDL_MouseWheelEvent create() {
        return new SDL_MouseWheelEvent(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_MouseWheelEvent malloc(MemoryStack stack) {
        return new SDL_MouseWheelEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseWheelEvent calloc(MemoryStack stack) {
        return new SDL_MouseWheelEvent(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MouseWheelEvent create(long address) {
        return new SDL_MouseWheelEvent(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int type() {
        return container.getInt(TYPE);
    }

    public SDL_MouseWheelEvent type(int value) {
        container.putInt(TYPE, value);
        return this;
    }

    public long timestamp() {
        return container.getLong(TIMESTAMP);
    }

    public SDL_MouseWheelEvent timestamp(long value) {
        container.putLong(TIMESTAMP, value);
        return this;
    }

    public int windowID() {
        return container.getInt(WINDOWID);
    }

    public SDL_MouseWheelEvent windowID(int value) {
        container.putInt(WINDOWID, value);
        return this;
    }

    public int which() {
        return container.getInt(WHICH);
    }

    public SDL_MouseWheelEvent which(int value) {
        container.putInt(WHICH, value);
        return this;
    }

    public float x() {
        return container.getFloat(X);
    }

    public SDL_MouseWheelEvent x(float value) {
        container.putFloat(X, value);
        return this;
    }

    public float y() {
        return container.getFloat(Y);
    }

    public SDL_MouseWheelEvent y(float value) {
        container.putFloat(Y, value);
        return this;
    }

    public int direction() {
        return container.getInt(DIRECTION);
    }

    public SDL_MouseWheelEvent direction(int value) {
        container.putInt(DIRECTION, value);
        return this;
    }

    public float mouse_x() {
        return container.getFloat(MOUSE_X);
    }

    public SDL_MouseWheelEvent mouse_x(float value) {
        container.putFloat(MOUSE_X, value);
        return this;
    }

    public float mouse_y() {
        return container.getFloat(MOUSE_Y);
    }

    public SDL_MouseWheelEvent mouse_y(float value) {
        container.putFloat(MOUSE_Y, value);
        return this;
    }

    public int integer_x() {
        return container.getInt(INTEGER_X);
    }

    public SDL_MouseWheelEvent integer_x(int value) {
        container.putInt(INTEGER_X, value);
        return this;
    }

    public int integer_y() {
        return container.getInt(INTEGER_Y);
    }

    public SDL_MouseWheelEvent integer_y(int value) {
        container.putInt(INTEGER_Y, value);
        return this;
    }
}
