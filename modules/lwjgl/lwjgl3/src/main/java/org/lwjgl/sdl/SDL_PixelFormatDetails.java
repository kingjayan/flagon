package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class SDL_PixelFormatDetails extends Struct<SDL_PixelFormatDetails>
        implements NativeResource {
    public static final int SIZEOF = 32;
    public static final int FORMAT = 0;
    public static final int BITS_PER_PIXEL = 4;
    public static final int BYTES_PER_PIXEL = 5;
    public static final int RMASK = 8;
    public static final int GMASK = 12;
    public static final int BMASK = 16;
    public static final int AMASK = 20;
    public static final int RBITS = 24;
    public static final int GBITS = 25;
    public static final int BBITS = 26;
    public static final int ABITS = 27;
    public static final int RSHIFT = 28;
    public static final int GSHIFT = 29;
    public static final int BSHIFT = 30;
    public static final int ASHIFT = 31;

    public SDL_PixelFormatDetails(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SDL_PixelFormatDetails create(long address) {
        return new SDL_PixelFormatDetails(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int format() {
        return container.getInt(FORMAT);
    }

    public byte bits_per_pixel() {
        return container.get(BITS_PER_PIXEL);
    }

    public byte bytes_per_pixel() {
        return container.get(BYTES_PER_PIXEL);
    }

    public int Rmask() {
        return container.getInt(RMASK);
    }

    public int Gmask() {
        return container.getInt(GMASK);
    }

    public int Bmask() {
        return container.getInt(BMASK);
    }

    public int Amask() {
        return container.getInt(AMASK);
    }

    public byte Rbits() {
        return container.get(RBITS);
    }

    public byte Gbits() {
        return container.get(GBITS);
    }

    public byte Bbits() {
        return container.get(BBITS);
    }

    public byte Abits() {
        return container.get(ABITS);
    }

    public byte Rshift() {
        return container.get(RSHIFT);
    }

    public byte Gshift() {
        return container.get(GSHIFT);
    }

    public byte Bshift() {
        return container.get(BSHIFT);
    }

    public byte Ashift() {
        return container.get(ASHIFT);
    }

    SDL_PixelFormatDetails fill(int format, int bits, int alphaBits) {
        container.putInt(FORMAT, format).put(BITS_PER_PIXEL, (byte) bits)
                .put(BYTES_PER_PIXEL, (byte) ((bits + 7) / 8))
                .put(RBITS, (byte) 8).put(GBITS, (byte) 8).put(BBITS, (byte) 8)
                .put(ABITS, (byte) alphaBits);
        return this;
    }
}
