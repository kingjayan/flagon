package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.sdl.SDL;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLKeycode;
import org.lwjgl.sdl.SDLLog;
import org.lwjgl.sdl.SDLMessageBox;
import org.lwjgl.sdl.SDLMisc;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLPlatform;
import org.lwjgl.sdl.SDLScancode;
import org.lwjgl.sdl.SDLStdinc;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDLTimer;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDLVulkan;
import org.lwjgl.sdl.SDL_DisplayEvent;
import org.lwjgl.sdl.SDL_DisplayMode;
import org.lwjgl.sdl.SDL_DropEvent;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_KeyboardEvent;
import org.lwjgl.sdl.SDL_LogOutputFunction;
import org.lwjgl.sdl.SDL_LogOutputFunctionI;
import org.lwjgl.sdl.SDL_MessageBoxButtonData;
import org.lwjgl.sdl.SDL_MessageBoxData;
import org.lwjgl.sdl.SDL_MouseButtonEvent;
import org.lwjgl.sdl.SDL_MouseMotionEvent;
import org.lwjgl.sdl.SDL_MouseWheelEvent;
import org.lwjgl.sdl.SDL_PixelFormatDetails;
import org.lwjgl.sdl.SDL_Rect;
import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.sdl.SDL_TextEditingEvent;
import org.lwjgl.sdl.SDL_TextInputEvent;
import org.lwjgl.sdl.SDL_WindowEvent;

class SdlSurfaceTest {
    private static final List<Class<?>> CONSTANTS = List.of(SDLEvents.class, SDLHints.class,
            SDLInit.class, SDLKeyboard.class, SDLKeycode.class, SDLLog.class,
            SDLMessageBox.class, SDLMouse.class, SDLPixels.class, SDLScancode.class,
            SDLStdinc.class, SDLSurface.class, SDLTimer.class, SDLVideo.class);

    @Test
    void matchesRealSdl() throws Exception {
        List<Class<?>> ours = new ArrayList<>(CONSTANTS);
        ours.addAll(List.of(SDL.class, SDLClipboard.class, SDLError.class, SDLMisc.class,
                SDLPlatform.class, SDLVulkan.class, SDL_DisplayEvent.class,
                SDL_DisplayMode.class, SDL_DropEvent.class, SDL_Event.class,
                SDL_KeyboardEvent.class, SDL_LogOutputFunction.class,
                SDL_LogOutputFunctionI.class, SDL_MessageBoxButtonData.class,
                SDL_MessageBoxButtonData.Buffer.class, SDL_MessageBoxData.class,
                SDL_MouseButtonEvent.class, SDL_MouseMotionEvent.class,
                SDL_MouseWheelEvent.class, SDL_PixelFormatDetails.class, SDL_Rect.class,
                SDL_Rect.Buffer.class, SDL_Surface.class, SDL_TextEditingEvent.class,
                SDL_TextInputEvent.class, SDL_WindowEvent.class));
        List<String> wrong = new ArrayList<>();
        for (Class<?> type : ours) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.sdl", type), type));
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryConstant() throws Exception {
        List<String> missing = new ArrayList<>();
        for (Class<?> type : CONSTANTS) {
            missing.addAll(RealSurface.missingConstants(
                    RealSurface.parse("flagon.sdl", type), type));
        }
        assertEquals(List.of(), missing);
    }
}
