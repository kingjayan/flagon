package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_Surface extends Struct<SDL_Surface> implements NativeResource {
    public static final int SIZEOF = 48;
    public static final int FLAGS = 0;
    public static final int FORMAT = 4;
    public static final int W = 8;
    public static final int H = 12;
    public static final int PITCH = 16;
    public static final int PIXELS = 24;
    public static final int REFCOUNT = 32;

    private ByteBuffer pixels;

    public SDL_Surface(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_Surface malloc() {
        return new SDL_Surface(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_Surface calloc() {
        return malloc();
    }

    public static SDL_Surface create() {
        return new SDL_Surface(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_Surface malloc(MemoryStack stack) {
        return new SDL_Surface(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Surface calloc(MemoryStack stack) {
        return new SDL_Surface(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_Surface create(long address) {
        return new SDL_Surface(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int flags() {
        return container.getInt(FLAGS);
    }

    public int format() {
        return container.getInt(FORMAT);
    }

    public int w() {
        return container.getInt(W);
    }

    public int h() {
        return container.getInt(H);
    }

    public int pitch() {
        return container.getInt(PITCH);
    }

    public int refcount() {
        return container.getInt(REFCOUNT);
    }

    // the page's surfaces keep their pixels in java
    SDL_Surface pixels(int format, int w, int h, int pitch, ByteBuffer pixels) {
        container.putInt(FORMAT, format).putInt(W, w).putInt(H, h).putInt(PITCH, pitch)
                .putInt(REFCOUNT, 1);
        keep(PIXELS, pixels);
        this.pixels = pixels;
        return this;
    }

    public ByteBuffer pixels() {
        return pixels;
    }
}
