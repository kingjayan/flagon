package org.lwjgl.sdl;

import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.input.InputSource;
import java.nio.FloatBuffer;
import org.lwjgl.system.MemoryUtil;

// cursors are ids; the page keeps the browser's pointer
public class SDLMouse {
    public static final int SDL_SYSTEM_CURSOR_DEFAULT = 0;
    public static final int SDL_SYSTEM_CURSOR_TEXT = 1;
    public static final int SDL_SYSTEM_CURSOR_WAIT = 2;
    public static final int SDL_SYSTEM_CURSOR_CROSSHAIR = 3;
    public static final int SDL_SYSTEM_CURSOR_PROGRESS = 4;
    public static final int SDL_SYSTEM_CURSOR_NWSE_RESIZE = 5;
    public static final int SDL_SYSTEM_CURSOR_NESW_RESIZE = 6;
    public static final int SDL_SYSTEM_CURSOR_EW_RESIZE = 7;
    public static final int SDL_SYSTEM_CURSOR_NS_RESIZE = 8;
    public static final int SDL_SYSTEM_CURSOR_MOVE = 9;
    public static final int SDL_SYSTEM_CURSOR_NOT_ALLOWED = 10;
    public static final int SDL_SYSTEM_CURSOR_POINTER = 11;
    public static final int SDL_SYSTEM_CURSOR_NW_RESIZE = 12;
    public static final int SDL_SYSTEM_CURSOR_N_RESIZE = 13;
    public static final int SDL_SYSTEM_CURSOR_NE_RESIZE = 14;
    public static final int SDL_SYSTEM_CURSOR_E_RESIZE = 15;
    public static final int SDL_SYSTEM_CURSOR_SE_RESIZE = 16;
    public static final int SDL_SYSTEM_CURSOR_S_RESIZE = 17;
    public static final int SDL_SYSTEM_CURSOR_SW_RESIZE = 18;
    public static final int SDL_SYSTEM_CURSOR_W_RESIZE = 19;
    public static final int SDL_SYSTEM_CURSOR_COUNT = 20;
    public static final int SDL_MOUSEWHEEL_NORMAL = 0;
    public static final int SDL_MOUSEWHEEL_FLIPPED = 1;
    public static final int SDL_BUTTON_LEFT = 1;
    public static final int SDL_BUTTON_MIDDLE = 2;
    public static final int SDL_BUTTON_RIGHT = 3;
    public static final int SDL_BUTTON_X1 = 4;
    public static final int SDL_BUTTON_X2 = 5;

    private static final int BUTTONS = 5;
    private static long cursor = SDL_GetDefaultCursor();
    private static boolean cursorVisible = true;

    private SDLMouse() {
    }

    // the page counts left, right, middle from zero
    static byte buttonOf(int button) {
        return (byte) switch (button) {
            case 0 -> SDL_BUTTON_LEFT;
            case 1 -> SDL_BUTTON_RIGHT;
            case 2 -> SDL_BUTTON_MIDDLE;
            default -> button + 1;
        };
    }

    static int buttons(InputSource input) {
        int mask = 0;
        for (int button = 0; button < BUTTONS; button++) {
            if (input.isButtonDown(button)) {
                mask |= 1 << (buttonOf(button) - 1);
            }
        }
        return mask;
    }

    public static boolean SDL_HasMouse() {
        return true;
    }

    public static long SDL_GetMouseFocus() {
        DisplaySurface open = SDLVideo.surface();
        return open != null && open.input().isPointerInside()
                ? SDLVideo.window() : MemoryUtil.NULL;
    }

    public static int SDL_GetMouseState(FloatBuffer x, FloatBuffer y) {
        DisplaySurface open = SDLVideo.surface();
        if (open == null) {
            put(x, 0f);
            put(y, 0f);
            return 0;
        }
        InputSource input = open.input();
        put(x, input.mouseX());
        put(y, open.height() - 1 - input.mouseY());
        return buttons(input);
    }

    public static int SDL_GetGlobalMouseState(FloatBuffer x, FloatBuffer y) {
        return SDL_GetMouseState(x, y);
    }

    // a page cannot move the pointer
    public static void SDL_WarpMouseInWindow(long window, float x, float y) {
    }

    public static boolean SDL_SetWindowRelativeMouseMode(long window, boolean enabled) {
        DisplaySurface open = SDLVideo.surface(window);
        if (open == null) {
            return SDLError.SDL_SetError("no sdl window is open");
        }
        // hosts may refuse without a gesture and lock on the next click
        open.input().setGrabbed(enabled);
        return true;
    }

    public static boolean SDL_GetWindowRelativeMouseMode(long window) {
        DisplaySurface open = SDLVideo.surface(window);
        return open != null && open.input().isGrabbed();
    }

    public static long SDL_CreateSystemCursor(int id) {
        return id + 1L;
    }

    public static boolean SDL_SetCursor(long cursor) {
        SDLMouse.cursor = cursor;
        return true;
    }

    public static long SDL_GetCursor() {
        return cursor;
    }

    public static long SDL_GetDefaultCursor() {
        return SDL_CreateSystemCursor(SDL_SYSTEM_CURSOR_DEFAULT);
    }

    public static void SDL_DestroyCursor(long cursor) {
    }

    public static boolean SDL_ShowCursor() {
        cursorVisible = true;
        return true;
    }

    public static boolean SDL_HideCursor() {
        cursorVisible = false;
        return true;
    }

    public static boolean SDL_CursorVisible() {
        return cursorVisible;
    }

    private static void put(FloatBuffer target, float value) {
        if (target != null) {
            target.put(target.position(), value);
        }
    }
}
