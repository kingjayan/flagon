package dev.jayanpatel.flagon.lwjgl.sdl;

import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLScancode.*;

import dev.jayanpatel.flagon.platform.input.Scancode;

// page keys to sdl scancodes, and those to keycodes on a us layout
public final class SdlKeys {
    private static final int[] FROM_PLATFORM = new int[Scancode.COUNT];
    private static final int[] TO_PLATFORM = new int[SDL_SCANCODE_COUNT];
    private static final int[] KEYCODES = new int[SDL_SCANCODE_COUNT];

    static {
        map(Scancode.ESCAPE, SDL_SCANCODE_ESCAPE);
        map(Scancode.NUMBER_1, SDL_SCANCODE_1);
        map(Scancode.NUMBER_2, SDL_SCANCODE_2);
        map(Scancode.NUMBER_3, SDL_SCANCODE_3);
        map(Scancode.NUMBER_4, SDL_SCANCODE_4);
        map(Scancode.NUMBER_5, SDL_SCANCODE_5);
        map(Scancode.NUMBER_6, SDL_SCANCODE_6);
        map(Scancode.NUMBER_7, SDL_SCANCODE_7);
        map(Scancode.NUMBER_8, SDL_SCANCODE_8);
        map(Scancode.NUMBER_9, SDL_SCANCODE_9);
        map(Scancode.NUMBER_0, SDL_SCANCODE_0);
        map(Scancode.MINUS, SDL_SCANCODE_MINUS);
        map(Scancode.EQUALS, SDL_SCANCODE_EQUALS);
        map(Scancode.BACKSPACE, SDL_SCANCODE_BACKSPACE);
        map(Scancode.TAB, SDL_SCANCODE_TAB);
        map(Scancode.Q, SDL_SCANCODE_Q);
        map(Scancode.W, SDL_SCANCODE_W);
        map(Scancode.E, SDL_SCANCODE_E);
        map(Scancode.R, SDL_SCANCODE_R);
        map(Scancode.T, SDL_SCANCODE_T);
        map(Scancode.Y, SDL_SCANCODE_Y);
        map(Scancode.U, SDL_SCANCODE_U);
        map(Scancode.I, SDL_SCANCODE_I);
        map(Scancode.O, SDL_SCANCODE_O);
        map(Scancode.P, SDL_SCANCODE_P);
        map(Scancode.LEFT_BRACKET, SDL_SCANCODE_LEFTBRACKET);
        map(Scancode.RIGHT_BRACKET, SDL_SCANCODE_RIGHTBRACKET);
        map(Scancode.RETURN, SDL_SCANCODE_RETURN);
        map(Scancode.LEFT_CONTROL, SDL_SCANCODE_LCTRL);
        map(Scancode.A, SDL_SCANCODE_A);
        map(Scancode.S, SDL_SCANCODE_S);
        map(Scancode.D, SDL_SCANCODE_D);
        map(Scancode.F, SDL_SCANCODE_F);
        map(Scancode.G, SDL_SCANCODE_G);
        map(Scancode.H, SDL_SCANCODE_H);
        map(Scancode.J, SDL_SCANCODE_J);
        map(Scancode.K, SDL_SCANCODE_K);
        map(Scancode.L, SDL_SCANCODE_L);
        map(Scancode.SEMICOLON, SDL_SCANCODE_SEMICOLON);
        map(Scancode.APOSTROPHE, SDL_SCANCODE_APOSTROPHE);
        map(Scancode.GRAVE, SDL_SCANCODE_GRAVE);
        map(Scancode.LEFT_SHIFT, SDL_SCANCODE_LSHIFT);
        map(Scancode.BACKSLASH, SDL_SCANCODE_BACKSLASH);
        map(Scancode.Z, SDL_SCANCODE_Z);
        map(Scancode.X, SDL_SCANCODE_X);
        map(Scancode.C, SDL_SCANCODE_C);
        map(Scancode.V, SDL_SCANCODE_V);
        map(Scancode.B, SDL_SCANCODE_B);
        map(Scancode.N, SDL_SCANCODE_N);
        map(Scancode.M, SDL_SCANCODE_M);
        map(Scancode.COMMA, SDL_SCANCODE_COMMA);
        map(Scancode.PERIOD, SDL_SCANCODE_PERIOD);
        map(Scancode.SLASH, SDL_SCANCODE_SLASH);
        map(Scancode.RIGHT_SHIFT, SDL_SCANCODE_RSHIFT);
        map(Scancode.NUMPAD_MULTIPLY, SDL_SCANCODE_KP_MULTIPLY);
        map(Scancode.LEFT_ALT, SDL_SCANCODE_LALT);
        map(Scancode.SPACE, SDL_SCANCODE_SPACE);
        map(Scancode.CAPS_LOCK, SDL_SCANCODE_CAPSLOCK);
        map(Scancode.F1, SDL_SCANCODE_F1);
        map(Scancode.F2, SDL_SCANCODE_F2);
        map(Scancode.F3, SDL_SCANCODE_F3);
        map(Scancode.F4, SDL_SCANCODE_F4);
        map(Scancode.F5, SDL_SCANCODE_F5);
        map(Scancode.F6, SDL_SCANCODE_F6);
        map(Scancode.F7, SDL_SCANCODE_F7);
        map(Scancode.F8, SDL_SCANCODE_F8);
        map(Scancode.F9, SDL_SCANCODE_F9);
        map(Scancode.F10, SDL_SCANCODE_F10);
        map(Scancode.NUM_LOCK, SDL_SCANCODE_NUMLOCKCLEAR);
        map(Scancode.SCROLL_LOCK, SDL_SCANCODE_SCROLLLOCK);
        map(Scancode.NUMPAD_7, SDL_SCANCODE_KP_7);
        map(Scancode.NUMPAD_8, SDL_SCANCODE_KP_8);
        map(Scancode.NUMPAD_9, SDL_SCANCODE_KP_9);
        map(Scancode.NUMPAD_SUBTRACT, SDL_SCANCODE_KP_MINUS);
        map(Scancode.NUMPAD_4, SDL_SCANCODE_KP_4);
        map(Scancode.NUMPAD_5, SDL_SCANCODE_KP_5);
        map(Scancode.NUMPAD_6, SDL_SCANCODE_KP_6);
        map(Scancode.NUMPAD_ADD, SDL_SCANCODE_KP_PLUS);
        map(Scancode.NUMPAD_1, SDL_SCANCODE_KP_1);
        map(Scancode.NUMPAD_2, SDL_SCANCODE_KP_2);
        map(Scancode.NUMPAD_3, SDL_SCANCODE_KP_3);
        map(Scancode.NUMPAD_0, SDL_SCANCODE_KP_0);
        map(Scancode.NUMPAD_DECIMAL, SDL_SCANCODE_KP_PERIOD);
        map(Scancode.F11, SDL_SCANCODE_F11);
        map(Scancode.F12, SDL_SCANCODE_F12);
        map(Scancode.F13, SDL_SCANCODE_F13);
        map(Scancode.F14, SDL_SCANCODE_F14);
        map(Scancode.F15, SDL_SCANCODE_F15);
        map(Scancode.NUMPAD_EQUALS, SDL_SCANCODE_KP_EQUALS);
        map(Scancode.NUMPAD_ENTER, SDL_SCANCODE_KP_ENTER);
        map(Scancode.RIGHT_CONTROL, SDL_SCANCODE_RCTRL);
        map(Scancode.NUMPAD_COMMA, SDL_SCANCODE_KP_COMMA);
        map(Scancode.NUMPAD_DIVIDE, SDL_SCANCODE_KP_DIVIDE);
        map(Scancode.PRINT_SCREEN, SDL_SCANCODE_PRINTSCREEN);
        map(Scancode.RIGHT_ALT, SDL_SCANCODE_RALT);
        map(Scancode.PAUSE, SDL_SCANCODE_PAUSE);
        map(Scancode.HOME, SDL_SCANCODE_HOME);
        map(Scancode.UP, SDL_SCANCODE_UP);
        map(Scancode.PAGE_UP, SDL_SCANCODE_PAGEUP);
        map(Scancode.LEFT, SDL_SCANCODE_LEFT);
        map(Scancode.RIGHT, SDL_SCANCODE_RIGHT);
        map(Scancode.END, SDL_SCANCODE_END);
        map(Scancode.DOWN, SDL_SCANCODE_DOWN);
        map(Scancode.PAGE_DOWN, SDL_SCANCODE_PAGEDOWN);
        map(Scancode.INSERT, SDL_SCANCODE_INSERT);
        map(Scancode.DELETE, SDL_SCANCODE_DELETE);
        map(Scancode.LEFT_META, SDL_SCANCODE_LGUI);
        map(Scancode.RIGHT_META, SDL_SCANCODE_RGUI);
        map(Scancode.APPS, SDL_SCANCODE_APPLICATION);

        key(SDL_SCANCODE_UNKNOWN, SDLK_UNKNOWN);
        key(SDL_SCANCODE_A, SDLK_A);
        key(SDL_SCANCODE_B, SDLK_B);
        key(SDL_SCANCODE_C, SDLK_C);
        key(SDL_SCANCODE_D, SDLK_D);
        key(SDL_SCANCODE_E, SDLK_E);
        key(SDL_SCANCODE_F, SDLK_F);
        key(SDL_SCANCODE_G, SDLK_G);
        key(SDL_SCANCODE_H, SDLK_H);
        key(SDL_SCANCODE_I, SDLK_I);
        key(SDL_SCANCODE_J, SDLK_J);
        key(SDL_SCANCODE_K, SDLK_K);
        key(SDL_SCANCODE_L, SDLK_L);
        key(SDL_SCANCODE_M, SDLK_M);
        key(SDL_SCANCODE_N, SDLK_N);
        key(SDL_SCANCODE_O, SDLK_O);
        key(SDL_SCANCODE_P, SDLK_P);
        key(SDL_SCANCODE_Q, SDLK_Q);
        key(SDL_SCANCODE_R, SDLK_R);
        key(SDL_SCANCODE_S, SDLK_S);
        key(SDL_SCANCODE_T, SDLK_T);
        key(SDL_SCANCODE_U, SDLK_U);
        key(SDL_SCANCODE_V, SDLK_V);
        key(SDL_SCANCODE_W, SDLK_W);
        key(SDL_SCANCODE_X, SDLK_X);
        key(SDL_SCANCODE_Y, SDLK_Y);
        key(SDL_SCANCODE_Z, SDLK_Z);
        key(SDL_SCANCODE_1, SDLK_1);
        key(SDL_SCANCODE_2, SDLK_2);
        key(SDL_SCANCODE_3, SDLK_3);
        key(SDL_SCANCODE_4, SDLK_4);
        key(SDL_SCANCODE_5, SDLK_5);
        key(SDL_SCANCODE_6, SDLK_6);
        key(SDL_SCANCODE_7, SDLK_7);
        key(SDL_SCANCODE_8, SDLK_8);
        key(SDL_SCANCODE_9, SDLK_9);
        key(SDL_SCANCODE_0, SDLK_0);
        key(SDL_SCANCODE_RETURN, SDLK_RETURN);
        key(SDL_SCANCODE_ESCAPE, SDLK_ESCAPE);
        key(SDL_SCANCODE_BACKSPACE, SDLK_BACKSPACE);
        key(SDL_SCANCODE_TAB, SDLK_TAB);
        key(SDL_SCANCODE_SPACE, SDLK_SPACE);
        key(SDL_SCANCODE_MINUS, SDLK_MINUS);
        key(SDL_SCANCODE_EQUALS, SDLK_EQUALS);
        key(SDL_SCANCODE_LEFTBRACKET, SDLK_LEFTBRACKET);
        key(SDL_SCANCODE_RIGHTBRACKET, SDLK_RIGHTBRACKET);
        key(SDL_SCANCODE_BACKSLASH, SDLK_BACKSLASH);
        key(SDL_SCANCODE_SEMICOLON, SDLK_SEMICOLON);
        key(SDL_SCANCODE_APOSTROPHE, SDLK_APOSTROPHE);
        key(SDL_SCANCODE_GRAVE, SDLK_GRAVE);
        key(SDL_SCANCODE_COMMA, SDLK_COMMA);
        key(SDL_SCANCODE_PERIOD, SDLK_PERIOD);
        key(SDL_SCANCODE_SLASH, SDLK_SLASH);
        key(SDL_SCANCODE_CAPSLOCK, SDLK_CAPSLOCK);
        key(SDL_SCANCODE_F1, SDLK_F1);
        key(SDL_SCANCODE_F2, SDLK_F2);
        key(SDL_SCANCODE_F3, SDLK_F3);
        key(SDL_SCANCODE_F4, SDLK_F4);
        key(SDL_SCANCODE_F5, SDLK_F5);
        key(SDL_SCANCODE_F6, SDLK_F6);
        key(SDL_SCANCODE_F7, SDLK_F7);
        key(SDL_SCANCODE_F8, SDLK_F8);
        key(SDL_SCANCODE_F9, SDLK_F9);
        key(SDL_SCANCODE_F10, SDLK_F10);
        key(SDL_SCANCODE_F11, SDLK_F11);
        key(SDL_SCANCODE_F12, SDLK_F12);
        key(SDL_SCANCODE_PRINTSCREEN, SDLK_PRINTSCREEN);
        key(SDL_SCANCODE_SCROLLLOCK, SDLK_SCROLLLOCK);
        key(SDL_SCANCODE_PAUSE, SDLK_PAUSE);
        key(SDL_SCANCODE_INSERT, SDLK_INSERT);
        key(SDL_SCANCODE_HOME, SDLK_HOME);
        key(SDL_SCANCODE_PAGEUP, SDLK_PAGEUP);
        key(SDL_SCANCODE_DELETE, SDLK_DELETE);
        key(SDL_SCANCODE_END, SDLK_END);
        key(SDL_SCANCODE_PAGEDOWN, SDLK_PAGEDOWN);
        key(SDL_SCANCODE_RIGHT, SDLK_RIGHT);
        key(SDL_SCANCODE_LEFT, SDLK_LEFT);
        key(SDL_SCANCODE_DOWN, SDLK_DOWN);
        key(SDL_SCANCODE_UP, SDLK_UP);
        key(SDL_SCANCODE_NUMLOCKCLEAR, SDLK_NUMLOCKCLEAR);
        key(SDL_SCANCODE_KP_DIVIDE, SDLK_KP_DIVIDE);
        key(SDL_SCANCODE_KP_MULTIPLY, SDLK_KP_MULTIPLY);
        key(SDL_SCANCODE_KP_MINUS, SDLK_KP_MINUS);
        key(SDL_SCANCODE_KP_PLUS, SDLK_KP_PLUS);
        key(SDL_SCANCODE_KP_ENTER, SDLK_KP_ENTER);
        key(SDL_SCANCODE_KP_1, SDLK_KP_1);
        key(SDL_SCANCODE_KP_2, SDLK_KP_2);
        key(SDL_SCANCODE_KP_3, SDLK_KP_3);
        key(SDL_SCANCODE_KP_4, SDLK_KP_4);
        key(SDL_SCANCODE_KP_5, SDLK_KP_5);
        key(SDL_SCANCODE_KP_6, SDLK_KP_6);
        key(SDL_SCANCODE_KP_7, SDLK_KP_7);
        key(SDL_SCANCODE_KP_8, SDLK_KP_8);
        key(SDL_SCANCODE_KP_9, SDLK_KP_9);
        key(SDL_SCANCODE_KP_0, SDLK_KP_0);
        key(SDL_SCANCODE_KP_PERIOD, SDLK_KP_PERIOD);
        key(SDL_SCANCODE_APPLICATION, SDLK_APPLICATION);
        key(SDL_SCANCODE_POWER, SDLK_POWER);
        key(SDL_SCANCODE_KP_EQUALS, SDLK_KP_EQUALS);
        key(SDL_SCANCODE_F13, SDLK_F13);
        key(SDL_SCANCODE_F14, SDLK_F14);
        key(SDL_SCANCODE_F15, SDLK_F15);
        key(SDL_SCANCODE_F16, SDLK_F16);
        key(SDL_SCANCODE_F17, SDLK_F17);
        key(SDL_SCANCODE_F18, SDLK_F18);
        key(SDL_SCANCODE_F19, SDLK_F19);
        key(SDL_SCANCODE_F20, SDLK_F20);
        key(SDL_SCANCODE_F21, SDLK_F21);
        key(SDL_SCANCODE_F22, SDLK_F22);
        key(SDL_SCANCODE_F23, SDLK_F23);
        key(SDL_SCANCODE_F24, SDLK_F24);
        key(SDL_SCANCODE_EXECUTE, SDLK_EXECUTE);
        key(SDL_SCANCODE_HELP, SDLK_HELP);
        key(SDL_SCANCODE_MENU, SDLK_MENU);
        key(SDL_SCANCODE_SELECT, SDLK_SELECT);
        key(SDL_SCANCODE_STOP, SDLK_STOP);
        key(SDL_SCANCODE_AGAIN, SDLK_AGAIN);
        key(SDL_SCANCODE_UNDO, SDLK_UNDO);
        key(SDL_SCANCODE_CUT, SDLK_CUT);
        key(SDL_SCANCODE_COPY, SDLK_COPY);
        key(SDL_SCANCODE_PASTE, SDLK_PASTE);
        key(SDL_SCANCODE_FIND, SDLK_FIND);
        key(SDL_SCANCODE_MUTE, SDLK_MUTE);
        key(SDL_SCANCODE_VOLUMEUP, SDLK_VOLUMEUP);
        key(SDL_SCANCODE_VOLUMEDOWN, SDLK_VOLUMEDOWN);
        key(SDL_SCANCODE_KP_COMMA, SDLK_KP_COMMA);
        key(SDL_SCANCODE_KP_EQUALSAS400, SDLK_KP_EQUALSAS400);
        key(SDL_SCANCODE_ALTERASE, SDLK_ALTERASE);
        key(SDL_SCANCODE_SYSREQ, SDLK_SYSREQ);
        key(SDL_SCANCODE_CANCEL, SDLK_CANCEL);
        key(SDL_SCANCODE_CLEAR, SDLK_CLEAR);
        key(SDL_SCANCODE_PRIOR, SDLK_PRIOR);
        key(SDL_SCANCODE_RETURN2, SDLK_RETURN2);
        key(SDL_SCANCODE_SEPARATOR, SDLK_SEPARATOR);
        key(SDL_SCANCODE_OUT, SDLK_OUT);
        key(SDL_SCANCODE_OPER, SDLK_OPER);
        key(SDL_SCANCODE_CLEARAGAIN, SDLK_CLEARAGAIN);
        key(SDL_SCANCODE_CRSEL, SDLK_CRSEL);
        key(SDL_SCANCODE_EXSEL, SDLK_EXSEL);
        key(SDL_SCANCODE_KP_00, SDLK_KP_00);
        key(SDL_SCANCODE_KP_000, SDLK_KP_000);
        key(SDL_SCANCODE_THOUSANDSSEPARATOR, SDLK_THOUSANDSSEPARATOR);
        key(SDL_SCANCODE_DECIMALSEPARATOR, SDLK_DECIMALSEPARATOR);
        key(SDL_SCANCODE_CURRENCYUNIT, SDLK_CURRENCYUNIT);
        key(SDL_SCANCODE_CURRENCYSUBUNIT, SDLK_CURRENCYSUBUNIT);
        key(SDL_SCANCODE_KP_LEFTPAREN, SDLK_KP_LEFTPAREN);
        key(SDL_SCANCODE_KP_RIGHTPAREN, SDLK_KP_RIGHTPAREN);
        key(SDL_SCANCODE_KP_LEFTBRACE, SDLK_KP_LEFTBRACE);
        key(SDL_SCANCODE_KP_RIGHTBRACE, SDLK_KP_RIGHTBRACE);
        key(SDL_SCANCODE_KP_TAB, SDLK_KP_TAB);
        key(SDL_SCANCODE_KP_BACKSPACE, SDLK_KP_BACKSPACE);
        key(SDL_SCANCODE_KP_A, SDLK_KP_A);
        key(SDL_SCANCODE_KP_B, SDLK_KP_B);
        key(SDL_SCANCODE_KP_C, SDLK_KP_C);
        key(SDL_SCANCODE_KP_D, SDLK_KP_D);
        key(SDL_SCANCODE_KP_E, SDLK_KP_E);
        key(SDL_SCANCODE_KP_F, SDLK_KP_F);
        key(SDL_SCANCODE_KP_XOR, SDLK_KP_XOR);
        key(SDL_SCANCODE_KP_POWER, SDLK_KP_POWER);
        key(SDL_SCANCODE_KP_PERCENT, SDLK_KP_PERCENT);
        key(SDL_SCANCODE_KP_LESS, SDLK_KP_LESS);
        key(SDL_SCANCODE_KP_GREATER, SDLK_KP_GREATER);
        key(SDL_SCANCODE_KP_AMPERSAND, SDLK_KP_AMPERSAND);
        key(SDL_SCANCODE_KP_DBLAMPERSAND, SDLK_KP_DBLAMPERSAND);
        key(SDL_SCANCODE_KP_VERTICALBAR, SDLK_KP_VERTICALBAR);
        key(SDL_SCANCODE_KP_DBLVERTICALBAR, SDLK_KP_DBLVERTICALBAR);
        key(SDL_SCANCODE_KP_COLON, SDLK_KP_COLON);
        key(SDL_SCANCODE_KP_HASH, SDLK_KP_HASH);
        key(SDL_SCANCODE_KP_SPACE, SDLK_KP_SPACE);
        key(SDL_SCANCODE_KP_AT, SDLK_KP_AT);
        key(SDL_SCANCODE_KP_EXCLAM, SDLK_KP_EXCLAM);
        key(SDL_SCANCODE_KP_MEMSTORE, SDLK_KP_MEMSTORE);
        key(SDL_SCANCODE_KP_MEMRECALL, SDLK_KP_MEMRECALL);
        key(SDL_SCANCODE_KP_MEMCLEAR, SDLK_KP_MEMCLEAR);
        key(SDL_SCANCODE_KP_MEMADD, SDLK_KP_MEMADD);
        key(SDL_SCANCODE_KP_MEMSUBTRACT, SDLK_KP_MEMSUBTRACT);
        key(SDL_SCANCODE_KP_MEMMULTIPLY, SDLK_KP_MEMMULTIPLY);
        key(SDL_SCANCODE_KP_MEMDIVIDE, SDLK_KP_MEMDIVIDE);
        key(SDL_SCANCODE_KP_PLUSMINUS, SDLK_KP_PLUSMINUS);
        key(SDL_SCANCODE_KP_CLEAR, SDLK_KP_CLEAR);
        key(SDL_SCANCODE_KP_CLEARENTRY, SDLK_KP_CLEARENTRY);
        key(SDL_SCANCODE_KP_BINARY, SDLK_KP_BINARY);
        key(SDL_SCANCODE_KP_OCTAL, SDLK_KP_OCTAL);
        key(SDL_SCANCODE_KP_DECIMAL, SDLK_KP_DECIMAL);
        key(SDL_SCANCODE_KP_HEXADECIMAL, SDLK_KP_HEXADECIMAL);
        key(SDL_SCANCODE_LCTRL, SDLK_LCTRL);
        key(SDL_SCANCODE_LSHIFT, SDLK_LSHIFT);
        key(SDL_SCANCODE_LALT, SDLK_LALT);
        key(SDL_SCANCODE_LGUI, SDLK_LGUI);
        key(SDL_SCANCODE_RCTRL, SDLK_RCTRL);
        key(SDL_SCANCODE_RSHIFT, SDLK_RSHIFT);
        key(SDL_SCANCODE_RALT, SDLK_RALT);
        key(SDL_SCANCODE_RGUI, SDLK_RGUI);
        key(SDL_SCANCODE_MODE, SDLK_MODE);
        key(SDL_SCANCODE_SLEEP, SDLK_SLEEP);
        key(SDL_SCANCODE_WAKE, SDLK_WAKE);
        key(SDL_SCANCODE_CHANNEL_INCREMENT, SDLK_CHANNEL_INCREMENT);
        key(SDL_SCANCODE_CHANNEL_DECREMENT, SDLK_CHANNEL_DECREMENT);
        key(SDL_SCANCODE_MEDIA_PLAY, SDLK_MEDIA_PLAY);
        key(SDL_SCANCODE_MEDIA_PAUSE, SDLK_MEDIA_PAUSE);
        key(SDL_SCANCODE_MEDIA_RECORD, SDLK_MEDIA_RECORD);
        key(SDL_SCANCODE_MEDIA_FAST_FORWARD, SDLK_MEDIA_FAST_FORWARD);
        key(SDL_SCANCODE_MEDIA_REWIND, SDLK_MEDIA_REWIND);
        key(SDL_SCANCODE_MEDIA_NEXT_TRACK, SDLK_MEDIA_NEXT_TRACK);
        key(SDL_SCANCODE_MEDIA_PREVIOUS_TRACK, SDLK_MEDIA_PREVIOUS_TRACK);
        key(SDL_SCANCODE_MEDIA_STOP, SDLK_MEDIA_STOP);
        key(SDL_SCANCODE_MEDIA_EJECT, SDLK_MEDIA_EJECT);
        key(SDL_SCANCODE_MEDIA_PLAY_PAUSE, SDLK_MEDIA_PLAY_PAUSE);
        key(SDL_SCANCODE_MEDIA_SELECT, SDLK_MEDIA_SELECT);
        key(SDL_SCANCODE_AC_NEW, SDLK_AC_NEW);
        key(SDL_SCANCODE_AC_OPEN, SDLK_AC_OPEN);
        key(SDL_SCANCODE_AC_CLOSE, SDLK_AC_CLOSE);
        key(SDL_SCANCODE_AC_EXIT, SDLK_AC_EXIT);
        key(SDL_SCANCODE_AC_SAVE, SDLK_AC_SAVE);
        key(SDL_SCANCODE_AC_PRINT, SDLK_AC_PRINT);
        key(SDL_SCANCODE_AC_PROPERTIES, SDLK_AC_PROPERTIES);
        key(SDL_SCANCODE_AC_SEARCH, SDLK_AC_SEARCH);
        key(SDL_SCANCODE_AC_HOME, SDLK_AC_HOME);
        key(SDL_SCANCODE_AC_BACK, SDLK_AC_BACK);
        key(SDL_SCANCODE_AC_FORWARD, SDLK_AC_FORWARD);
        key(SDL_SCANCODE_AC_STOP, SDLK_AC_STOP);
        key(SDL_SCANCODE_AC_REFRESH, SDLK_AC_REFRESH);
        key(SDL_SCANCODE_AC_BOOKMARKS, SDLK_AC_BOOKMARKS);
        key(SDL_SCANCODE_SOFTLEFT, SDLK_SOFTLEFT);
        key(SDL_SCANCODE_SOFTRIGHT, SDLK_SOFTRIGHT);
        key(SDL_SCANCODE_CALL, SDLK_CALL);
        key(SDL_SCANCODE_ENDCALL, SDLK_ENDCALL);
    }

    private SdlKeys() {
    }

    private static void map(int platform, int scancode) {
        FROM_PLATFORM[platform] = scancode;
        TO_PLATFORM[scancode] = platform;
    }

    private static void key(int scancode, int keycode) {
        KEYCODES[scancode] = keycode;
    }

    public static int scancodeOf(int platform) {
        return platform > 0 && platform < FROM_PLATFORM.length
                ? FROM_PLATFORM[platform] : SDL_SCANCODE_UNKNOWN;
    }

    public static int platformOf(int scancode) {
        return scancode > 0 && scancode < TO_PLATFORM.length
                ? TO_PLATFORM[scancode] : Scancode.NONE;
    }

    public static int keycodeOf(int scancode) {
        return scancode > 0 && scancode < KEYCODES.length ? KEYCODES[scancode] : SDLK_UNKNOWN;
    }

    public static int scancodeOfKey(int keycode) {
        for (int scancode = 1; scancode < KEYCODES.length; scancode++) {
            if (KEYCODES[scancode] == keycode) {
                return scancode;
            }
        }
        return SDL_SCANCODE_UNKNOWN;
    }

    public static String nameOf(int keycode) {
        if (keycode > ' ' && keycode < 0x7F) {
            return String.valueOf((char) Character.toUpperCase(keycode));
        }
        return switch (keycode) {
            case SDLK_SPACE -> "Space";
            case SDLK_RETURN -> "Return";
            case SDLK_ESCAPE -> "Escape";
            case SDLK_BACKSPACE -> "Backspace";
            case SDLK_TAB -> "Tab";
            case SDLK_DELETE -> "Delete";
            default -> "";
        };
    }
}
