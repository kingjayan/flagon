package org.lwjgl.sdl;

import dev.jayanpatel.flagon.lwjgl.sdl.SdlKeys;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.input.InputSource;
import dev.jayanpatel.flagon.platform.input.KeyEvent;
import dev.jayanpatel.flagon.platform.input.MouseEvent;
import java.util.ArrayDeque;
import java.util.function.Consumer;
import org.lwjgl.system.MemoryUtil;

// turns the window's input and state changes into sdl events, in arrival order
public class SDLEvents {
    public static final int SDL_EVENT_FIRST = 0;
    public static final int SDL_EVENT_QUIT = 0x100;
    public static final int SDL_EVENT_TERMINATING = 0x101;
    public static final int SDL_EVENT_LOW_MEMORY = 0x102;
    public static final int SDL_EVENT_WILL_ENTER_BACKGROUND = 0x103;
    public static final int SDL_EVENT_DID_ENTER_BACKGROUND = 0x104;
    public static final int SDL_EVENT_WILL_ENTER_FOREGROUND = 0x105;
    public static final int SDL_EVENT_DID_ENTER_FOREGROUND = 0x106;
    public static final int SDL_EVENT_LOCALE_CHANGED = 0x107;
    public static final int SDL_EVENT_SYSTEM_THEME_CHANGED = 0x108;
    public static final int SDL_EVENT_DISPLAY_ORIENTATION = 0x151;
    public static final int SDL_EVENT_DISPLAY_ADDED = 0x152;
    public static final int SDL_EVENT_DISPLAY_REMOVED = 0x153;
    public static final int SDL_EVENT_DISPLAY_MOVED = 0x154;
    public static final int SDL_EVENT_DISPLAY_DESKTOP_MODE_CHANGED = 0x155;
    public static final int SDL_EVENT_DISPLAY_CURRENT_MODE_CHANGED = 0x156;
    public static final int SDL_EVENT_DISPLAY_CONTENT_SCALE_CHANGED = 0x157;
    public static final int SDL_EVENT_DISPLAY_USABLE_BOUNDS_CHANGED = 0x158;
    public static final int SDL_EVENT_DISPLAY_FIRST = 0x151;
    public static final int SDL_EVENT_DISPLAY_LAST = 0x158;
    public static final int SDL_EVENT_WINDOW_SHOWN = 0x202;
    public static final int SDL_EVENT_WINDOW_HIDDEN = 0x203;
    public static final int SDL_EVENT_WINDOW_EXPOSED = 0x204;
    public static final int SDL_EVENT_WINDOW_MOVED = 0x205;
    public static final int SDL_EVENT_WINDOW_RESIZED = 0x206;
    public static final int SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED = 0x207;
    public static final int SDL_EVENT_WINDOW_METAL_VIEW_RESIZED = 0x208;
    public static final int SDL_EVENT_WINDOW_MINIMIZED = 0x209;
    public static final int SDL_EVENT_WINDOW_MAXIMIZED = 0x20a;
    public static final int SDL_EVENT_WINDOW_RESTORED = 0x20b;
    public static final int SDL_EVENT_WINDOW_MOUSE_ENTER = 0x20c;
    public static final int SDL_EVENT_WINDOW_MOUSE_LEAVE = 0x20d;
    public static final int SDL_EVENT_WINDOW_FOCUS_GAINED = 0x20e;
    public static final int SDL_EVENT_WINDOW_FOCUS_LOST = 0x20f;
    public static final int SDL_EVENT_WINDOW_CLOSE_REQUESTED = 0x210;
    public static final int SDL_EVENT_WINDOW_HIT_TEST = 0x211;
    public static final int SDL_EVENT_WINDOW_ICCPROF_CHANGED = 0x212;
    public static final int SDL_EVENT_WINDOW_DISPLAY_CHANGED = 0x213;
    public static final int SDL_EVENT_WINDOW_DISPLAY_SCALE_CHANGED = 0x214;
    public static final int SDL_EVENT_WINDOW_SAFE_AREA_CHANGED = 0x215;
    public static final int SDL_EVENT_WINDOW_OCCLUDED = 0x216;
    public static final int SDL_EVENT_WINDOW_ENTER_FULLSCREEN = 0x217;
    public static final int SDL_EVENT_WINDOW_LEAVE_FULLSCREEN = 0x218;
    public static final int SDL_EVENT_WINDOW_DESTROYED = 0x219;
    public static final int SDL_EVENT_WINDOW_HDR_STATE_CHANGED = 0x21a;
    public static final int SDL_EVENT_WINDOW_FIRST = 0x202;
    public static final int SDL_EVENT_WINDOW_LAST = 0x21a;
    public static final int SDL_EVENT_KEY_DOWN = 0x300;
    public static final int SDL_EVENT_KEY_UP = 0x301;
    public static final int SDL_EVENT_TEXT_EDITING = 0x302;
    public static final int SDL_EVENT_TEXT_INPUT = 0x303;
    public static final int SDL_EVENT_KEYMAP_CHANGED = 0x304;
    public static final int SDL_EVENT_KEYBOARD_ADDED = 0x305;
    public static final int SDL_EVENT_KEYBOARD_REMOVED = 0x306;
    public static final int SDL_EVENT_TEXT_EDITING_CANDIDATES = 0x307;
    public static final int SDL_EVENT_SCREEN_KEYBOARD_SHOWN = 0x308;
    public static final int SDL_EVENT_SCREEN_KEYBOARD_HIDDEN = 0x309;
    public static final int SDL_EVENT_MOUSE_MOTION = 0x400;
    public static final int SDL_EVENT_MOUSE_BUTTON_DOWN = 0x401;
    public static final int SDL_EVENT_MOUSE_BUTTON_UP = 0x402;
    public static final int SDL_EVENT_MOUSE_WHEEL = 0x403;
    public static final int SDL_EVENT_MOUSE_ADDED = 0x404;
    public static final int SDL_EVENT_MOUSE_REMOVED = 0x405;
    public static final int SDL_EVENT_JOYSTICK_AXIS_MOTION = 0x600;
    public static final int SDL_EVENT_JOYSTICK_BALL_MOTION = 0x601;
    public static final int SDL_EVENT_JOYSTICK_HAT_MOTION = 0x602;
    public static final int SDL_EVENT_JOYSTICK_BUTTON_DOWN = 0x603;
    public static final int SDL_EVENT_JOYSTICK_BUTTON_UP = 0x604;
    public static final int SDL_EVENT_JOYSTICK_ADDED = 0x605;
    public static final int SDL_EVENT_JOYSTICK_REMOVED = 0x606;
    public static final int SDL_EVENT_JOYSTICK_BATTERY_UPDATED = 0x607;
    public static final int SDL_EVENT_JOYSTICK_UPDATE_COMPLETE = 0x608;
    public static final int SDL_EVENT_GAMEPAD_AXIS_MOTION = 0x650;
    public static final int SDL_EVENT_GAMEPAD_BUTTON_DOWN = 0x651;
    public static final int SDL_EVENT_GAMEPAD_BUTTON_UP = 0x652;
    public static final int SDL_EVENT_GAMEPAD_ADDED = 0x653;
    public static final int SDL_EVENT_GAMEPAD_REMOVED = 0x654;
    public static final int SDL_EVENT_GAMEPAD_REMAPPED = 0x655;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_DOWN = 0x656;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_MOTION = 0x657;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_UP = 0x658;
    public static final int SDL_EVENT_GAMEPAD_SENSOR_UPDATE = 0x659;
    public static final int SDL_EVENT_GAMEPAD_UPDATE_COMPLETE = 0x65a;
    public static final int SDL_EVENT_GAMEPAD_STEAM_HANDLE_UPDATED = 0x65b;
    public static final int SDL_EVENT_FINGER_DOWN = 0x700;
    public static final int SDL_EVENT_FINGER_UP = 0x701;
    public static final int SDL_EVENT_FINGER_MOTION = 0x702;
    public static final int SDL_EVENT_FINGER_CANCELED = 0x703;
    public static final int SDL_EVENT_PINCH_BEGIN = 0x710;
    public static final int SDL_EVENT_PINCH_UPDATE = 0x711;
    public static final int SDL_EVENT_PINCH_END = 0x712;
    public static final int SDL_EVENT_CLIPBOARD_UPDATE = 0x900;
    public static final int SDL_EVENT_DROP_FILE = 0x1000;
    public static final int SDL_EVENT_DROP_TEXT = 0x1001;
    public static final int SDL_EVENT_DROP_BEGIN = 0x1002;
    public static final int SDL_EVENT_DROP_COMPLETE = 0x1003;
    public static final int SDL_EVENT_DROP_POSITION = 0x1004;
    public static final int SDL_EVENT_AUDIO_DEVICE_ADDED = 0x1100;
    public static final int SDL_EVENT_AUDIO_DEVICE_REMOVED = 0x1101;
    public static final int SDL_EVENT_AUDIO_DEVICE_FORMAT_CHANGED = 0x1102;
    public static final int SDL_EVENT_SENSOR_UPDATE = 0x1200;
    public static final int SDL_EVENT_PEN_PROXIMITY_IN = 0x1300;
    public static final int SDL_EVENT_PEN_PROXIMITY_OUT = 0x1301;
    public static final int SDL_EVENT_PEN_DOWN = 0x1302;
    public static final int SDL_EVENT_PEN_UP = 0x1303;
    public static final int SDL_EVENT_PEN_BUTTON_DOWN = 0x1304;
    public static final int SDL_EVENT_PEN_BUTTON_UP = 0x1305;
    public static final int SDL_EVENT_PEN_MOTION = 0x1306;
    public static final int SDL_EVENT_PEN_AXIS = 0x1307;
    public static final int SDL_EVENT_CAMERA_DEVICE_ADDED = 0x1400;
    public static final int SDL_EVENT_CAMERA_DEVICE_REMOVED = 0x1401;
    public static final int SDL_EVENT_CAMERA_DEVICE_APPROVED = 0x1402;
    public static final int SDL_EVENT_CAMERA_DEVICE_DENIED = 0x1403;
    public static final int SDL_EVENT_RENDER_TARGETS_RESET = 0x2000;
    public static final int SDL_EVENT_RENDER_DEVICE_RESET = 0x2001;
    public static final int SDL_EVENT_RENDER_DEVICE_LOST = 0x2002;
    public static final int SDL_EVENT_PRIVATE0 = 0x4000;
    public static final int SDL_EVENT_PRIVATE1 = 0x4001;
    public static final int SDL_EVENT_PRIVATE2 = 0x4002;
    public static final int SDL_EVENT_PRIVATE3 = 0x4003;
    public static final int SDL_EVENT_POLL_SENTINEL = 0x7f00;
    public static final int SDL_EVENT_USER = 0x8000;
    public static final int SDL_EVENT_LAST = 0xffff;
    public static final int SDL_EVENT_ENUM_PADDING = 0x7fffffff;
    public static final int SDL_ADDEVENT = 0;
    public static final int SDL_PEEKEVENT = 1;
    public static final int SDL_GETEVENT = 2;

    private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();
    private static int shownWidth;
    private static int shownHeight;
    private static boolean shownFocused;
    private static boolean closeSent;

    private record Pending(int type, long timestamp, Consumer<SDL_Event> fill) {
    }

    private SDLEvents() {
    }

    static void opened(DisplaySurface surface) {
        QUEUE.clear();
        closeSent = false;
        if (surface != null) {
            shownWidth = surface.width();
            shownHeight = surface.height();
            shownFocused = surface.isFocused();
        }
    }

    public static void SDL_PumpEvents() {
        DisplaySurface surface = SDLVideo.surface();
        if (surface == null) {
            return;
        }
        long now = SDLTimer.SDL_GetTicksNS();
        window(surface, now);
        keys(surface.input(), now);
        mouse(surface, now);
    }

    public static boolean SDL_HasEvent(int type) {
        return SDL_HasEvents(type, type);
    }

    public static boolean SDL_HasEvents(int minType, int maxType) {
        for (Pending pending : QUEUE) {
            if (pending.type() >= minType && pending.type() <= maxType) {
                return true;
            }
        }
        return false;
    }

    public static void SDL_FlushEvent(int type) {
        SDL_FlushEvents(type, type);
    }

    public static void SDL_FlushEvents(int minType, int maxType) {
        QUEUE.removeIf(pending -> pending.type() >= minType && pending.type() <= maxType);
    }

    public static boolean SDL_PollEvent(SDL_Event event) {
        if (QUEUE.isEmpty()) {
            SDL_PumpEvents();
        }
        if (event == null) {
            return !QUEUE.isEmpty();
        }
        Pending next = QUEUE.poll();
        if (next == null) {
            return false;
        }
        next.fill().accept(event.clear(next.type(), next.timestamp()));
        return true;
    }

    // a page cannot block for input, so waiting polls once
    public static boolean SDL_WaitEvent(SDL_Event event) {
        return SDL_PollEvent(event);
    }

    public static boolean SDL_WaitEventTimeout(SDL_Event event, int timeoutMS) {
        return SDL_PollEvent(event);
    }

    public static long SDL_GetWindowFromEvent(SDL_Event event) {
        return event.type() >= SDL_EVENT_WINDOW_FIRST
                && event.window().windowID() == SDLVideo.WINDOW_ID
                ? SDLVideo.window() : MemoryUtil.NULL;
    }

    private static void push(int type, long timestamp, Consumer<SDL_Event> fill) {
        QUEUE.add(new Pending(type, timestamp, fill));
    }

    private static void window(DisplaySurface surface, long now) {
        int width = surface.width();
        int height = surface.height();
        if (width != shownWidth || height != shownHeight) {
            shownWidth = width;
            shownHeight = height;
            sized(SDL_EVENT_WINDOW_RESIZED, now, width, height);
            sized(SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED, now, width, height);
        }
        boolean focused = surface.isFocused();
        if (focused != shownFocused) {
            shownFocused = focused;
            sized(focused ? SDL_EVENT_WINDOW_FOCUS_GAINED : SDL_EVENT_WINDOW_FOCUS_LOST, now, 0, 0);
        }
        if (surface.isCloseRequested() && !closeSent) {
            closeSent = true;
            sized(SDL_EVENT_WINDOW_CLOSE_REQUESTED, now, 0, 0);
            push(SDL_EVENT_QUIT, now, event -> {
            });
        }
    }

    private static void sized(int type, long now, int width, int height) {
        push(type, now, event -> event.window().windowID(SDLVideo.WINDOW_ID)
                .data1(width).data2(height));
    }

    private static void keys(InputSource input, long now) {
        KeyEvent key;
        while ((key = input.nextKeyEvent()) != null) {
            int scancode = SdlKeys.scancodeOf(key.key());
            int keycode = SdlKeys.keycodeOf(scancode);
            boolean down = key.isPressed();
            boolean repeat = key.isRepeat();
            SDLKeyboard.press(scancode, down);
            short mod = SDLKeyboard.SDL_GetModState();
            push(down ? SDL_EVENT_KEY_DOWN : SDL_EVENT_KEY_UP, now, event -> event.key()
                    .windowID(SDLVideo.WINDOW_ID).scancode(scancode).key(keycode).mod(mod)
                    .down(down).repeat(repeat));
            char character = key.character();
            if (down && character != KeyEvent.NO_CHARACTER && !Character.isISOControl(character)
                    && SDLKeyboard.SDL_TextInputActive(SDLVideo.window())) {
                String text = String.valueOf(character);
                push(SDL_EVENT_TEXT_INPUT, now, event -> event.text(SDL_TextInputEvent.TEXT, text)
                        .text().windowID(SDLVideo.WINDOW_ID));
            }
        }
    }

    private static void mouse(DisplaySurface surface, long now) {
        InputSource input = surface.input();
        MouseEvent mouse;
        while ((mouse = input.nextMouseEvent()) != null) {
            float x = mouse.x();
            float y = surface.height() - 1 - mouse.y();
            if (mouse.button() != MouseEvent.NO_BUTTON) {
                byte button = SDLMouse.buttonOf(mouse.button());
                boolean down = mouse.isPressed();
                push(down ? SDL_EVENT_MOUSE_BUTTON_DOWN : SDL_EVENT_MOUSE_BUTTON_UP, now,
                        event -> event.button().windowID(SDLVideo.WINDOW_ID).button(button)
                                .down(down).clicks((byte) 1).x(x).y(y));
            }
            if (mouse.deltaX() != 0 || mouse.deltaY() != 0) {
                float xrel = mouse.deltaX();
                float yrel = -mouse.deltaY();
                int state = SDLMouse.buttons(input);
                push(SDL_EVENT_MOUSE_MOTION, now, event -> event.motion()
                        .windowID(SDLVideo.WINDOW_ID).state(state).x(x).y(y).xrel(xrel)
                        .yrel(yrel));
            }
            if (mouse.wheel() != 0) {
                float notches = mouse.wheel() / 120f;
                push(SDL_EVENT_MOUSE_WHEEL, now, event -> event.wheel()
                        .windowID(SDLVideo.WINDOW_ID).y(notches)
                        .integer_y((int) notches).mouse_x(x).mouse_y(y));
            }
        }
    }
}
