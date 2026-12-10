package org.lwjgl.sdl;

import java.nio.IntBuffer;

// a page cannot block on a dialog, so boxes go to stderr and take their first button
public class SDLMessageBox {
    public static final int SDL_MESSAGEBOX_ERROR = 16;
    public static final int SDL_MESSAGEBOX_WARNING = 32;
    public static final int SDL_MESSAGEBOX_INFORMATION = 64;
    public static final int SDL_MESSAGEBOX_BUTTONS_LEFT_TO_RIGHT = 128;
    public static final int SDL_MESSAGEBOX_BUTTONS_RIGHT_TO_LEFT = 0x100;
    public static final int SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT = 1;
    public static final int SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT = 2;
    public static final int SDL_MESSAGEBOX_COLOR_BACKGROUND = 0;
    public static final int SDL_MESSAGEBOX_COLOR_TEXT = 1;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_BORDER = 2;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_BACKGROUND = 3;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_SELECTED = 4;
    public static final int SDL_MESSAGEBOX_COLOR_COUNT = 5;

    private SDLMessageBox() {
    }

    public static boolean SDL_ShowMessageBox(SDL_MessageBoxData data, IntBuffer buttonid) {
        System.err.println(data.titleString() + ": " + data.messageString());
        SDL_MessageBoxButtonData.Buffer buttons = data.buttons();
        if (buttonid != null) {
            buttonid.put(buttonid.position(),
                    buttons.remaining() == 0 ? -1 : buttons.get(0).buttonID());
        }
        return true;
    }

    public static boolean SDL_ShowSimpleMessageBox(int flags, CharSequence title,
                                                   CharSequence message, long window) {
        System.err.println(title + ": " + message);
        return true;
    }
}
