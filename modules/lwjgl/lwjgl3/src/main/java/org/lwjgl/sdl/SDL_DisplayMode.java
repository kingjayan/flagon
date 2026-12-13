package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_DisplayMode extends Struct<SDL_DisplayMode> implements NativeResource {
    public static final int SIZEOF = 40;
    public static final int DISPLAYID = 0;
    public static final int FORMAT = 4;
    public static final int W = 8;
    public static final int H = 12;
    public static final int PIXEL_DENSITY = 16;
    public static final int REFRESH_RATE = 20;
    public static final int REFRESH_RATE_NUMERATOR = 24;
    public static final int REFRESH_RATE_DENOMINATOR = 28;

    public SDL_DisplayMode(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_DisplayMode malloc() {
        return new SDL_DisplayMode(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SDL_DisplayMode calloc() {
        return malloc();
    }

    public static SDL_DisplayMode create() {
        return new SDL_DisplayMode(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SDL_DisplayMode malloc(MemoryStack stack) {
        return new SDL_DisplayMode(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DisplayMode calloc(MemoryStack stack) {
        return new SDL_DisplayMode(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SDL_DisplayMode create(long address) {
        return new SDL_DisplayMode(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int displayID() {
        return container.getInt(DISPLAYID);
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

    public float pixel_density() {
        return container.getFloat(PIXEL_DENSITY);
    }

    public float refresh_rate() {
        return container.getFloat(REFRESH_RATE);
    }

    public int refresh_rate_numerator() {
        return container.getInt(REFRESH_RATE_NUMERATOR);
    }

    public int refresh_rate_denominator() {
        return container.getInt(REFRESH_RATE_DENOMINATOR);
    }

    SDL_DisplayMode fill(int displayID, int format, int w, int h, float refreshRate) {
        container.putInt(DISPLAYID, displayID).putInt(FORMAT, format).putInt(W, w).putInt(H, h)
                .putFloat(PIXEL_DENSITY, 1f).putFloat(REFRESH_RATE, refreshRate)
                .putInt(REFRESH_RATE_NUMERATOR, (int) refreshRate)
                .putInt(REFRESH_RATE_DENOMINATOR, 1);
        return this;
    }
}
