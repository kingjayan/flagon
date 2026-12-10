package org.lwjgl.sdl;

import dev.jayanpatel.flagon.platform.Platforms;

public class SDLTimer {
    public static final int SDL_MS_PER_SECOND = 0x3e8;
    public static final int SDL_US_PER_SECOND = 0xf4240;
    public static final long SDL_NS_PER_SECOND = 0x3b9aca00L;
    public static final int SDL_NS_PER_MS = 0xf4240;
    public static final int SDL_NS_PER_US = 0x3e8;

    private static long started = -1L;

    private SDLTimer() {
    }

    public static long SDL_GetTicks() {
        return SDL_GetTicksNS() / 1_000_000L;
    }

    // counted from the first read, as the page has no sdl init to wait for
    public static long SDL_GetTicksNS() {
        long now = Platforms.get().clock().nanoTime();
        if (started < 0) {
            started = now;
        }
        return now - started;
    }

    public static long SDL_GetPerformanceCounter() {
        return Platforms.get().clock().nanoTime();
    }

    public static long SDL_GetPerformanceFrequency() {
        return 1_000_000_000L;
    }

    public static void SDL_Delay(int ms) {
        SDL_DelayNS(ms * 1_000_000L);
    }

    public static void SDL_DelayNS(long ns) {
        try {
            Thread.sleep(ns / 1_000_000L, (int) (ns % 1_000_000L));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
