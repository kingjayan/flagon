package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLKeyboard.*;
import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLScancode.*;
import static org.lwjgl.sdl.SDLVideo.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.input.Scancode;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL;
import org.lwjgl.sdl.SDL_Event;

class SdlTest {

    private FakeDisplayPlatform platform;
    private long window;
    private final SDL_Event event = SDL_Event.malloc();

    @BeforeEach
    void setUp() {
        Platforms.reset();
        platform = new FakeDisplayPlatform();
        Platforms.install(platform);
        window = SDL_CreateWindow("flagon", 854, 480, SDL_WINDOW_OPENGL);
    }

    @AfterEach
    void tearDown() {
        SDL_DestroyWindow(window);
        Platforms.reset();
    }

    @Test
    void sizesTheWindowToTheSurface() {
        IntBuffer width = IntBuffer.allocate(1);
        IntBuffer height = IntBuffer.allocate(1);
        SDL_GetWindowSizeInPixels(window, width, height);

        assertEquals(640, width.get(0));
        assertEquals(360, height.get(0));
    }

    // like 26.3, which opens hidden gl windows beside the game window
    @Test
    void sharesTheSurfaceBetweenWindows() {
        long hidden = SDL_CreateWindow("test", 320, 240, SDL_WINDOW_OPENGL | SDL_WINDOW_HIDDEN);
        long game = SDL_CreateWindow("game", 854, 480, SDL_WINDOW_OPENGL);
        SDL_DestroyWindow(hidden);
        platform.input().pressKey(Scancode.W, 'w');

        assertNotEquals(NULL, hidden);
        assertNotEquals(SDL_GetWindowID(window), SDL_GetWindowID(game));
        assertEquals(1, platform.opened());
        assertTrue(SDL_PollEvent(event));
        assertEquals(game, SDL_GetWindowFromEvent(event));

        SDL_DestroyWindow(game);

        assertFalse(platform.destroyed());
        assertTrue(SDL_GL_SwapWindow(window));
    }

    @Test
    void presentsOnSwap() {
        SDL_GL_SwapWindow(window);

        assertEquals(1, platform.presented());
    }

    @Test
    void matchesTheGlProvider() {
        assertTrue(SDL_GL_LoadLibrary(null));
        assertEquals(GL.getFunctionProvider().getFunctionAddress("glGetError"),
                SDL_GL_GetProcAddress("glGetError"));
    }

    @Test
    void reportsKeysAsScancodesAndKeycodes() {
        platform.input().pressKey(Scancode.W, 'w');

        assertTrue(SDL_PollEvent(event));
        assertEquals(SDL_EVENT_KEY_DOWN, event.type());
        assertEquals(SDL_SCANCODE_W, event.key().scancode());
        assertEquals(SDLK_W, event.key().key());
        assertEquals(window, SDL_GetWindowFromEvent(event));
        assertEquals(1, SDL_GetKeyboardState().get(SDL_SCANCODE_W));
        assertFalse(SDL_PollEvent(event));
    }

    @Test
    void typesOnlyDuringTextInput() {
        platform.input().pressKey(Scancode.A, 'a');
        SDL_PumpEvents();
        SDL_StartTextInput(window);
        platform.input().pressKey(Scancode.B, 'b');

        List<String> seen = new ArrayList<>();
        while (SDL_PollEvent(event)) {
            if (event.type() == SDL_EVENT_TEXT_INPUT) {
                seen.add(event.text().textString());
            }
        }

        assertEquals(List.of("b"), seen);
    }

    @Test
    void holdsModifiers() {
        platform.input().pressKey(Scancode.LEFT_SHIFT, '\0');
        SDL_PumpEvents();

        assertEquals(SDL_KMOD_LSHIFT, SDL_GetModState());
    }

    @Test
    void reportsMouseTopDown() {
        platform.input().moveTo(10, 350);
        platform.input().clickButton(1);
        platform.input().turnWheel(-120);

        assertTrue(SDL_PollEvent(event));
        assertEquals(SDL_EVENT_MOUSE_MOTION, event.type());
        assertEquals(10f, event.motion().x());
        assertEquals(9f, event.motion().y());
        assertEquals(-350f, event.motion().yrel());

        assertTrue(SDL_PollEvent(event));
        assertEquals(SDL_EVENT_MOUSE_BUTTON_DOWN, event.type());
        assertEquals(SDL_BUTTON_RIGHT, event.button().button());

        assertTrue(SDL_PollEvent(event));
        assertEquals(SDL_EVENT_MOUSE_WHEEL, event.type());
        assertEquals(-1f, event.wheel().y());
    }

    @Test
    void reportsFocus() {
        platform.focus(false);

        assertTrue(SDL_PollEvent(event));
        assertEquals(SDL_EVENT_WINDOW_FOCUS_LOST, event.type());
        assertEquals(window, SDL_GetWindowFromEvent(event));
    }

    @Test
    void flushesInput() {
        platform.input().pressKey(Scancode.W, 'w');
        SDL_PumpEvents();

        SDL_FlushEvents(SDL_EVENT_KEY_DOWN, SDL_EVENT_KEY_UP);

        assertFalse(SDL_PollEvent(event));
    }
}
