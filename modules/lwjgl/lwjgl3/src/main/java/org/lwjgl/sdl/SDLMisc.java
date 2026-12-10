package org.lwjgl.sdl;

public class SDLMisc {

    private SDLMisc() {
    }

    public static boolean SDL_OpenURL(CharSequence url) {
        return SDLError.SDL_SetError("this page cannot open " + url);
    }
}
