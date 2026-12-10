package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;

// sdl's allocations are java buffers here, freed by the collector
public class SDLStdinc {
    public static final float SDL_FLT_EPSILON = 1.1920929E-7f;
    public static final int SDL_INVALID_UNICODE_CODEPOINT = 0xfffd;

    private SDLStdinc() {
    }

    public static void SDL_free(ByteBuffer mem) {
    }

    public static void SDL_free(IntBuffer mem) {
    }

    public static void SDL_free(LongBuffer mem) {
    }

    public static void SDL_free(PointerBuffer mem) {
    }
}
