package org.lwjgl.sdl;

import org.lwjgl.system.Platform;

public class SDLPlatform {

    private SDLPlatform() {
    }

    public static String SDL_GetPlatform() {
        return Platform.get().getName();
    }
}
