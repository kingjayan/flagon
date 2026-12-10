package org.lwjgl.sdl;

import java.util.HashMap;
import java.util.Map;

public class SDLInit {
    public static final int SDL_INIT_AUDIO = 16;
    public static final int SDL_INIT_VIDEO = 32;
    public static final int SDL_INIT_JOYSTICK = 0x200;
    public static final int SDL_INIT_HAPTIC = 0x1000;
    public static final int SDL_INIT_GAMEPAD = 0x2000;
    public static final int SDL_INIT_EVENTS = 0x4000;
    public static final int SDL_INIT_SENSOR = 0x8000;
    public static final int SDL_INIT_CAMERA = 0x10000;
    public static final int SDL_APP_CONTINUE = 0;
    public static final int SDL_APP_SUCCESS = 1;
    public static final int SDL_APP_FAILURE = 2;
    public static final String SDL_PROP_APP_METADATA_NAME_STRING = "SDL.app.metadata.name";
    public static final String SDL_PROP_APP_METADATA_VERSION_STRING = "SDL.app.metadata.version";
    public static final String SDL_PROP_APP_METADATA_IDENTIFIER_STRING =
            "SDL.app.metadata.identifier";
    public static final String SDL_PROP_APP_METADATA_CREATOR_STRING = "SDL.app.metadata.creator";
    public static final String SDL_PROP_APP_METADATA_COPYRIGHT_STRING =
            "SDL.app.metadata.copyright";
    public static final String SDL_PROP_APP_METADATA_URL_STRING = "SDL.app.metadata.url";
    public static final String SDL_PROP_APP_METADATA_TYPE_STRING = "SDL.app.metadata.type";

    private static final Map<String, String> METADATA = new HashMap<>();
    private static int started;

    private SDLInit() {
    }

    public static boolean SDL_Init(int flags) {
        return SDL_InitSubSystem(flags);
    }

    public static boolean SDL_InitSubSystem(int flags) {
        started |= flags;
        return true;
    }

    public static void SDL_QuitSubSystem(int flags) {
        started &= ~flags;
    }

    public static int SDL_WasInit(int flags) {
        return flags == 0 ? started : started & flags;
    }

    public static void SDL_Quit() {
        started = 0;
    }

    public static boolean SDL_SetAppMetadata(CharSequence appname, CharSequence appversion,
                                             CharSequence appidentifier) {
        return SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_NAME_STRING, appname)
                && SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_VERSION_STRING, appversion)
                && SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_IDENTIFIER_STRING,
                        appidentifier);
    }

    public static boolean SDL_SetAppMetadataProperty(CharSequence name, CharSequence value) {
        if (value == null) {
            METADATA.remove(name.toString());
        } else {
            METADATA.put(name.toString(), value.toString());
        }
        return true;
    }

    public static String SDL_GetAppMetadataProperty(CharSequence name) {
        return METADATA.get(name.toString());
    }
}
