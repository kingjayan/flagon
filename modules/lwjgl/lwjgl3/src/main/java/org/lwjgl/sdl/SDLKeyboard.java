package org.lwjgl.sdl;

import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLScancode.*;

import dev.jayanpatel.flagon.lwjgl.sdl.SdlKeys;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import org.lwjgl.system.MemoryUtil;

public class SDLKeyboard {
    public static final int SDL_TEXTINPUT_TYPE_TEXT = 0;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_NAME = 1;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_EMAIL = 2;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_USERNAME = 3;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_PASSWORD_HIDDEN = 4;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_PASSWORD_VISIBLE = 5;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER = 6;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER_PASSWORD_HIDDEN = 7;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER_PASSWORD_VISIBLE = 8;
    public static final int SDL_CAPITALIZE_NONE = 0;
    public static final int SDL_CAPITALIZE_SENTENCES = 1;
    public static final int SDL_CAPITALIZE_WORDS = 2;
    public static final int SDL_CAPITALIZE_LETTERS = 3;
    public static final String SDL_PROP_TEXTINPUT_TYPE_NUMBER = "SDL.textinput.type";
    public static final String SDL_PROP_TEXTINPUT_CAPITALIZATION_NUMBER =
            "SDL.textinput.capitalization";
    public static final String SDL_PROP_TEXTINPUT_AUTOCORRECT_BOOLEAN = "SDL.textinput.autocorrect";
    public static final String SDL_PROP_TEXTINPUT_MULTILINE_BOOLEAN = "SDL.textinput.multiline";
    public static final String SDL_PROP_TEXTINPUT_ANDROID_INPUTTYPE_NUMBER =
            "SDL.textinput.android.inputtype";

    private static final ByteBuffer STATE = ByteBuffer.allocateDirect(SDL_SCANCODE_COUNT);
    private static boolean textInput;

    private SDLKeyboard() {
    }

    static void press(int scancode, boolean down) {
        if (scancode != SDL_SCANCODE_UNKNOWN) {
            STATE.put(scancode, (byte) (down ? 1 : 0));
        }
    }

    static void release() {
        for (int at = 0; at < SDL_SCANCODE_COUNT; at++) {
            STATE.put(at, (byte) 0);
        }
        textInput = false;
    }

    public static boolean SDL_HasKeyboard() {
        return true;
    }

    public static long SDL_GetKeyboardFocus() {
        DisplaySurface open = SDLVideo.surface();
        return open != null && open.isFocused() ? SDLVideo.window() : MemoryUtil.NULL;
    }

    public static ByteBuffer SDL_GetKeyboardState() {
        return STATE;
    }

    public static short SDL_GetModState() {
        int mod = held(SDL_SCANCODE_LSHIFT, SDL_KMOD_LSHIFT)
                | held(SDL_SCANCODE_RSHIFT, SDL_KMOD_RSHIFT)
                | held(SDL_SCANCODE_LCTRL, SDL_KMOD_LCTRL)
                | held(SDL_SCANCODE_RCTRL, SDL_KMOD_RCTRL)
                | held(SDL_SCANCODE_LALT, SDL_KMOD_LALT)
                | held(SDL_SCANCODE_RALT, SDL_KMOD_RALT)
                | held(SDL_SCANCODE_LGUI, SDL_KMOD_LGUI)
                | held(SDL_SCANCODE_RGUI, SDL_KMOD_RGUI);
        return (short) mod;
    }

    public static void SDL_SetModState(short modstate) {
    }

    public static int SDL_GetKeyFromScancode(int scancode, short modstate, boolean key_event) {
        return SdlKeys.keycodeOf(scancode);
    }

    public static int SDL_GetScancodeFromKey(int key, ShortBuffer modstate) {
        if (modstate != null) {
            modstate.put(modstate.position(), (short) 0);
        }
        return SdlKeys.scancodeOfKey(key);
    }

    public static String SDL_GetScancodeName(int scancode) {
        return SdlKeys.nameOf(SdlKeys.keycodeOf(scancode));
    }

    public static String SDL_GetKeyName(int key) {
        return SdlKeys.nameOf(key);
    }

    public static boolean SDL_StartTextInput(long window) {
        textInput = true;
        return true;
    }

    public static boolean SDL_TextInputActive(long window) {
        return textInput;
    }

    public static boolean SDL_StopTextInput(long window) {
        textInput = false;
        return true;
    }

    public static boolean SDL_ClearComposition(long window) {
        return true;
    }

    public static boolean SDL_SetTextInputArea(long window, SDL_Rect.Buffer rect, int cursor) {
        return true;
    }

    private static int held(int scancode, int mod) {
        return STATE.get(scancode) != 0 ? mod : 0;
    }
}
