package org.lwjgl.sdl;

// the page has nothing that logs through sdl, so the output function is only kept
public class SDLLog {
    public static final int SDL_LOG_CATEGORY_APPLICATION = 0;
    public static final int SDL_LOG_CATEGORY_ERROR = 1;
    public static final int SDL_LOG_CATEGORY_ASSERT = 2;
    public static final int SDL_LOG_CATEGORY_SYSTEM = 3;
    public static final int SDL_LOG_CATEGORY_AUDIO = 4;
    public static final int SDL_LOG_CATEGORY_VIDEO = 5;
    public static final int SDL_LOG_CATEGORY_RENDER = 6;
    public static final int SDL_LOG_CATEGORY_INPUT = 7;
    public static final int SDL_LOG_CATEGORY_TEST = 8;
    public static final int SDL_LOG_CATEGORY_GPU = 9;
    public static final int SDL_LOG_CATEGORY_RESERVED2 = 10;
    public static final int SDL_LOG_CATEGORY_RESERVED3 = 11;
    public static final int SDL_LOG_CATEGORY_RESERVED4 = 12;
    public static final int SDL_LOG_CATEGORY_RESERVED5 = 13;
    public static final int SDL_LOG_CATEGORY_RESERVED6 = 14;
    public static final int SDL_LOG_CATEGORY_RESERVED7 = 15;
    public static final int SDL_LOG_CATEGORY_RESERVED8 = 16;
    public static final int SDL_LOG_CATEGORY_RESERVED9 = 17;
    public static final int SDL_LOG_CATEGORY_RESERVED10 = 18;
    public static final int SDL_LOG_CATEGORY_CUSTOM = 19;
    public static final int SDL_LOG_PRIORITY_INVALID = 0;
    public static final int SDL_LOG_PRIORITY_TRACE = 1;
    public static final int SDL_LOG_PRIORITY_VERBOSE = 2;
    public static final int SDL_LOG_PRIORITY_DEBUG = 3;
    public static final int SDL_LOG_PRIORITY_INFO = 4;
    public static final int SDL_LOG_PRIORITY_WARN = 5;
    public static final int SDL_LOG_PRIORITY_ERROR = 6;
    public static final int SDL_LOG_PRIORITY_CRITICAL = 7;
    public static final int SDL_LOG_PRIORITY_COUNT = 8;

    private static SDL_LogOutputFunction output;

    private SDLLog() {
    }

    public static void SDL_SetLogPriorities(int priority) {
    }

    public static void SDL_SetLogPriority(int category, int priority) {
    }

    public static void SDL_SetLogOutputFunction(SDL_LogOutputFunctionI callback, long userdata) {
        output = callback == null ? null : SDL_LogOutputFunction.create(callback);
    }
}
