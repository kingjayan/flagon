package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_MessageBoxData extends Struct<SDL_MessageBoxData> implements NativeResource {
    public static final int SIZEOF = 56;
    public static final int FLAGS = 0;
    public static final int WINDOW = 8;
    public static final int TITLE = 16;
    public static final int MESSAGE = 24;
    public static final int NUMBUTTONS = 32;
    public static final int BUTTONS = 40;

    public SDL_MessageBoxData(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_MessageBoxData malloc() {
        return new SDL_MessageBoxData(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_MessageBoxData calloc() {
        return malloc();
    }

    public static SDL_MessageBoxData create() {
        return new SDL_MessageBoxData(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_MessageBoxData malloc(MemoryStack stack) {
        return new SDL_MessageBoxData(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MessageBoxData calloc(MemoryStack stack) {
        return new SDL_MessageBoxData(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_MessageBoxData create(long address) {
        return new SDL_MessageBoxData(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int flags() {
        return container.getInt(FLAGS);
    }

    public SDL_MessageBoxData flags(int value) {
        container.putInt(FLAGS, value);
        return this;
    }

    public long window() {
        return container.getLong(WINDOW);
    }

    public SDL_MessageBoxData window(long value) {
        container.putLong(WINDOW, value);
        return this;
    }

    public String titleString() {
        return MemoryUtil.memUTF8Safe(container.getLong(TITLE));
    }

    public SDL_MessageBoxData title(ByteBuffer value) {
        container.putLong(TITLE, MemoryUtil.memAddress(value));
        keep(TITLE, value);
        return this;
    }

    public String messageString() {
        return MemoryUtil.memUTF8Safe(container.getLong(MESSAGE));
    }

    public SDL_MessageBoxData message(ByteBuffer value) {
        container.putLong(MESSAGE, MemoryUtil.memAddress(value));
        keep(MESSAGE, value);
        return this;
    }

    public int numbuttons() {
        return container.getInt(NUMBUTTONS);
    }

    public SDL_MessageBoxButtonData.Buffer buttons() {
        return SDL_MessageBoxButtonData.create(container.getLong(BUTTONS), numbuttons());
    }

    public SDL_MessageBoxData buttons(SDL_MessageBoxButtonData.Buffer value) {
        container.putLong(BUTTONS, value.address());
        keep(BUTTONS, value);
        container.putInt(NUMBUTTONS, value.remaining());
        return this;
    }
}
