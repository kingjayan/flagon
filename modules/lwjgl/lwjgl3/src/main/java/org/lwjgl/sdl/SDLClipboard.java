package org.lwjgl.sdl;

// the page's own clipboard; the browser's needs a gesture and a promise
public class SDLClipboard {
    private static String text = "";

    private SDLClipboard() {
    }

    public static boolean SDL_SetClipboardText(CharSequence value) {
        text = value == null ? "" : value.toString();
        return true;
    }

    public static String SDL_GetClipboardText() {
        return text;
    }

    public static boolean SDL_HasClipboardText() {
        return !text.isEmpty();
    }
}
