package org.lwjgl.sdl;

public class SDLError {
    private static String error = "";

    private SDLError() {
    }

    public static boolean SDL_SetError(CharSequence message) {
        error = message.toString();
        return false;
    }

    public static String SDL_GetError() {
        return error;
    }

    public static boolean SDL_ClearError() {
        error = "";
        return true;
    }
}
