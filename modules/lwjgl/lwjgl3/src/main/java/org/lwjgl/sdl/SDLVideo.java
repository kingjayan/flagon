package org.lwjgl.sdl;

import static org.lwjgl.sdl.SDLPixels.SDL_PIXELFORMAT_XRGB8888;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.GLState;
import dev.jayanpatel.flagon.lwjgl.internal.InputState;
import dev.jayanpatel.flagon.platform.Platform;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.UnsupportedCapabilityException;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryUtil;

// the page is one display holding one window, sized like its canvas
public class SDLVideo {
    public static final String SDL_PROP_GLOBAL_VIDEO_WAYLAND_WL_DISPLAY_POINTER =
            "SDL.video.wayland.wl_display";
    public static final int SDL_SYSTEM_THEME_UNKNOWN = 0;
    public static final int SDL_SYSTEM_THEME_LIGHT = 1;
    public static final int SDL_SYSTEM_THEME_DARK = 2;
    public static final int SDL_ORIENTATION_UNKNOWN = 0;
    public static final int SDL_ORIENTATION_LANDSCAPE = 1;
    public static final int SDL_ORIENTATION_LANDSCAPE_FLIPPED = 2;
    public static final int SDL_ORIENTATION_PORTRAIT = 3;
    public static final int SDL_ORIENTATION_PORTRAIT_FLIPPED = 4;
    public static final long SDL_WINDOW_FULLSCREEN = 1L;
    public static final long SDL_WINDOW_OPENGL = 2L;
    public static final long SDL_WINDOW_OCCLUDED = 4L;
    public static final long SDL_WINDOW_HIDDEN = 8L;
    public static final long SDL_WINDOW_BORDERLESS = 16L;
    public static final long SDL_WINDOW_RESIZABLE = 32L;
    public static final long SDL_WINDOW_MINIMIZED = 64L;
    public static final long SDL_WINDOW_MAXIMIZED = 128L;
    public static final long SDL_WINDOW_MOUSE_GRABBED = 0x100L;
    public static final long SDL_WINDOW_INPUT_FOCUS = 0x200L;
    public static final long SDL_WINDOW_MOUSE_FOCUS = 0x400L;
    public static final long SDL_WINDOW_EXTERNAL = 0x800L;
    public static final long SDL_WINDOW_MODAL = 0x1000L;
    public static final long SDL_WINDOW_HIGH_PIXEL_DENSITY = 0x2000L;
    public static final long SDL_WINDOW_MOUSE_CAPTURE = 0x4000L;
    public static final long SDL_WINDOW_MOUSE_RELATIVE_MODE = 0x8000L;
    public static final long SDL_WINDOW_ALWAYS_ON_TOP = 0x10000L;
    public static final long SDL_WINDOW_UTILITY = 0x20000L;
    public static final long SDL_WINDOW_TOOLTIP = 0x40000L;
    public static final long SDL_WINDOW_POPUP_MENU = 0x80000L;
    public static final long SDL_WINDOW_KEYBOARD_GRABBED = 0x100000L;
    public static final long SDL_WINDOW_FILL_DOCUMENT = 0x200000L;
    public static final long SDL_WINDOW_VULKAN = 0x10000000L;
    public static final long SDL_WINDOW_METAL = 0x20000000L;
    public static final long SDL_WINDOW_TRANSPARENT = 0x40000000L;
    public static final long SDL_WINDOW_NOT_FOCUSABLE = 0x80000000L;
    public static final int SDL_WINDOWPOS_UNDEFINED_MASK = 0x1fff0000;
    public static final int SDL_WINDOWPOS_CENTERED_MASK = 0x2fff0000;
    public static final int SDL_FLASH_CANCEL = 0;
    public static final int SDL_FLASH_BRIEFLY = 1;
    public static final int SDL_FLASH_UNTIL_FOCUSED = 2;
    public static final int SDL_PROGRESS_STATE_INVALID = -1;
    public static final int SDL_PROGRESS_STATE_NONE = 0;
    public static final int SDL_PROGRESS_STATE_INDETERMINATE = 1;
    public static final int SDL_PROGRESS_STATE_NORMAL = 2;
    public static final int SDL_PROGRESS_STATE_PAUSED = 3;
    public static final int SDL_PROGRESS_STATE_ERROR = 4;
    public static final int SDL_GL_RED_SIZE = 0;
    public static final int SDL_GL_GREEN_SIZE = 1;
    public static final int SDL_GL_BLUE_SIZE = 2;
    public static final int SDL_GL_ALPHA_SIZE = 3;
    public static final int SDL_GL_BUFFER_SIZE = 4;
    public static final int SDL_GL_DOUBLEBUFFER = 5;
    public static final int SDL_GL_DEPTH_SIZE = 6;
    public static final int SDL_GL_STENCIL_SIZE = 7;
    public static final int SDL_GL_ACCUM_RED_SIZE = 8;
    public static final int SDL_GL_ACCUM_GREEN_SIZE = 9;
    public static final int SDL_GL_ACCUM_BLUE_SIZE = 10;
    public static final int SDL_GL_ACCUM_ALPHA_SIZE = 11;
    public static final int SDL_GL_STEREO = 12;
    public static final int SDL_GL_MULTISAMPLEBUFFERS = 13;
    public static final int SDL_GL_MULTISAMPLESAMPLES = 14;
    public static final int SDL_GL_ACCELERATED_VISUAL = 15;
    public static final int SDL_GL_RETAINED_BACKING = 16;
    public static final int SDL_GL_CONTEXT_MAJOR_VERSION = 17;
    public static final int SDL_GL_CONTEXT_MINOR_VERSION = 18;
    public static final int SDL_GL_CONTEXT_FLAGS = 19;
    public static final int SDL_GL_CONTEXT_PROFILE_MASK = 20;
    public static final int SDL_GL_SHARE_WITH_CURRENT_CONTEXT = 21;
    public static final int SDL_GL_FRAMEBUFFER_SRGB_CAPABLE = 22;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR = 23;
    public static final int SDL_GL_CONTEXT_RESET_NOTIFICATION = 24;
    public static final int SDL_GL_CONTEXT_NO_ERROR = 25;
    public static final int SDL_GL_FLOATBUFFERS = 26;
    public static final int SDL_GL_EGL_PLATFORM = 27;
    public static final int SDL_GL_CONTEXT_PROFILE_CORE = 1;
    public static final int SDL_GL_CONTEXT_PROFILE_COMPATIBILITY = 2;
    public static final int SDL_GL_CONTEXT_PROFILE_ES = 4;
    public static final int SDL_GL_CONTEXT_DEBUG_FLAG = 1;
    public static final int SDL_GL_CONTEXT_FORWARD_COMPATIBLE_FLAG = 2;
    public static final int SDL_GL_CONTEXT_ROBUST_ACCESS_FLAG = 4;
    public static final int SDL_GL_CONTEXT_RESET_ISOLATION_FLAG = 8;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR_NONE = 0;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR_FLUSH = 1;
    public static final int SDL_GL_CONTEXT_RESET_NO_NOTIFICATION = 0;
    public static final int SDL_GL_CONTEXT_RESET_LOSE_CONTEXT = 1;
    public static final String SDL_PROP_DISPLAY_HDR_ENABLED_BOOLEAN = "SDL.display.HDR_enabled";
    public static final String SDL_PROP_DISPLAY_KMSDRM_PANEL_ORIENTATION_NUMBER =
            "SDL.display.KMSDRM.panel_orientation";
    public static final String SDL_PROP_DISPLAY_WAYLAND_WL_OUTPUT_POINTER =
            "SDL.display.wayland.wl_output";
    public static final String SDL_PROP_DISPLAY_WINDOWS_HMONITOR_POINTER =
            "SDL.display.windows.hmonitor";
    public static final String SDL_PROP_WINDOW_CREATE_ALWAYS_ON_TOP_BOOLEAN =
            "SDL.window.create.always_on_top";
    public static final String SDL_PROP_WINDOW_CREATE_BORDERLESS_BOOLEAN =
            "SDL.window.create.borderless";
    public static final String SDL_PROP_WINDOW_CREATE_CONSTRAIN_POPUP_BOOLEAN =
            "SDL.window.create.constrain_popup";
    public static final String SDL_PROP_WINDOW_CREATE_FOCUSABLE_BOOLEAN =
            "SDL.window.create.focusable";
    public static final String SDL_PROP_WINDOW_CREATE_EXTERNAL_GRAPHICS_CONTEXT_BOOLEAN =
            "SDL.window.create.external_graphics_context";
    public static final String SDL_PROP_WINDOW_CREATE_FLAGS_NUMBER = "SDL.window.create.flags";
    public static final String SDL_PROP_WINDOW_CREATE_FULLSCREEN_BOOLEAN =
            "SDL.window.create.fullscreen";
    public static final String SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER = "SDL.window.create.height";
    public static final String SDL_PROP_WINDOW_CREATE_HIDDEN_BOOLEAN = "SDL.window.create.hidden";
    public static final String SDL_PROP_WINDOW_CREATE_HIGH_PIXEL_DENSITY_BOOLEAN =
            "SDL.window.create.high_pixel_density";
    public static final String SDL_PROP_WINDOW_CREATE_MAXIMIZED_BOOLEAN =
            "SDL.window.create.maximized";
    public static final String SDL_PROP_WINDOW_CREATE_MENU_BOOLEAN = "SDL.window.create.menu";
    public static final String SDL_PROP_WINDOW_CREATE_METAL_BOOLEAN = "SDL.window.create.metal";
    public static final String SDL_PROP_WINDOW_CREATE_MINIMIZED_BOOLEAN =
            "SDL.window.create.minimized";
    public static final String SDL_PROP_WINDOW_CREATE_MODAL_BOOLEAN = "SDL.window.create.modal";
    public static final String SDL_PROP_WINDOW_CREATE_MOUSE_GRABBED_BOOLEAN =
            "SDL.window.create.mouse_grabbed";
    public static final String SDL_PROP_WINDOW_CREATE_OPENGL_BOOLEAN = "SDL.window.create.opengl";
    public static final String SDL_PROP_WINDOW_CREATE_PARENT_POINTER = "SDL.window.create.parent";
    public static final String SDL_PROP_WINDOW_CREATE_RESIZABLE_BOOLEAN =
            "SDL.window.create.resizable";
    public static final String SDL_PROP_WINDOW_CREATE_TITLE_STRING = "SDL.window.create.title";
    public static final String SDL_PROP_WINDOW_CREATE_TRANSPARENT_BOOLEAN =
            "SDL.window.create.transparent";
    public static final String SDL_PROP_WINDOW_CREATE_TOOLTIP_BOOLEAN = "SDL.window.create.tooltip";
    public static final String SDL_PROP_WINDOW_CREATE_UTILITY_BOOLEAN = "SDL.window.create.utility";
    public static final String SDL_PROP_WINDOW_CREATE_VULKAN_BOOLEAN = "SDL.window.create.vulkan";
    public static final String SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER = "SDL.window.create.width";
    public static final String SDL_PROP_WINDOW_CREATE_X_NUMBER = "SDL.window.create.x";
    public static final String SDL_PROP_WINDOW_CREATE_Y_NUMBER = "SDL.window.create.y";
    public static final String SDL_PROP_WINDOW_CREATE_COCOA_WINDOW_POINTER =
            "SDL.window.create.cocoa.window";
    public static final String SDL_PROP_WINDOW_CREATE_COCOA_VIEW_POINTER =
            "SDL.window.create.cocoa.view";
    public static final String SDL_PROP_WINDOW_CREATE_WINDOWSCENE_POINTER =
            "SDL.window.create.uikit.windowscene";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_SURFACE_ROLE_CUSTOM_BOOLEAN =
            "SDL.window.create.wayland.surface_role_custom";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_CREATE_EGL_WINDOW_BOOLEAN =
            "SDL.window.create.wayland.create_egl_window";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_WL_SURFACE_POINTER =
            "SDL.window.create.wayland.wl_surface";
    public static final String SDL_PROP_WINDOW_CREATE_WIN32_HWND_POINTER =
            "SDL.window.create.win32.hwnd";
    public static final String SDL_PROP_WINDOW_CREATE_WIN32_PIXEL_FORMAT_HWND_POINTER =
            "SDL.window.create.win32.pixel_format_hwnd";
    public static final String SDL_PROP_WINDOW_CREATE_X11_WINDOW_NUMBER =
            "SDL.window.create.x11.window";
    public static final String SDL_PROP_WINDOW_CREATE_EMSCRIPTEN_CANVAS_ID_STRING =
            "SDL.window.create.emscripten.canvas_id";
    public static final String SDL_PROP_WINDOW_CREATE_EMSCRIPTEN_KEYBOARD_ELEMENT_STRING =
            "SDL.window.create.emscripten.keyboard_element";
    public static final String SDL_PROP_WINDOW_SHAPE_POINTER = "SDL.window.shape";
    public static final String SDL_PROP_WINDOW_HDR_ENABLED_BOOLEAN = "SDL.window.HDR_enabled";
    public static final String SDL_PROP_WINDOW_SDR_WHITE_LEVEL_FLOAT = "SDL.window.SDR_white_level";
    public static final String SDL_PROP_WINDOW_HDR_HEADROOM_FLOAT = "SDL.window.HDR_headroom";
    public static final String SDL_PROP_WINDOW_ANDROID_WINDOW_POINTER = "SDL.window.android.window";
    public static final String SDL_PROP_WINDOW_ANDROID_SURFACE_POINTER =
            "SDL.window.android.surface";
    public static final String SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER = "SDL.window.uikit.window";
    public static final String SDL_PROP_WINDOW_UIKIT_METAL_VIEW_TAG_NUMBER =
            "SDL.window.uikit.metal_view_tag";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_FRAMEBUFFER_NUMBER =
            "SDL.window.uikit.opengl.framebuffer";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_RENDERBUFFER_NUMBER =
            "SDL.window.uikit.opengl.renderbuffer";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_RESOLVE_FRAMEBUFFER_NUMBER =
            "SDL.window.uikit.opengl.resolve_framebuffer";
    public static final String SDL_PROP_WINDOW_KMSDRM_DEVICE_INDEX_NUMBER =
            "SDL.window.kmsdrm.dev_index";
    public static final String SDL_PROP_WINDOW_KMSDRM_DRM_FD_NUMBER = "SDL.window.kmsdrm.drm_fd";
    public static final String SDL_PROP_WINDOW_KMSDRM_GBM_DEVICE_POINTER =
            "SDL.window.kmsdrm.gbm_dev";
    public static final String SDL_PROP_WINDOW_COCOA_WINDOW_POINTER = "SDL.window.cocoa.window";
    public static final String SDL_PROP_WINDOW_COCOA_METAL_VIEW_TAG_NUMBER =
            "SDL.window.cocoa.metal_view_tag";
    public static final String SDL_PROP_WINDOW_OPENVR_OVERLAY_ID_NUMBER =
            "SDL.window.openvr.overlay_id";
    public static final String SDL_PROP_WINDOW_VIVANTE_DISPLAY_POINTER =
            "SDL.window.vivante.display";
    public static final String SDL_PROP_WINDOW_VIVANTE_WINDOW_POINTER = "SDL.window.vivante.window";
    public static final String SDL_PROP_WINDOW_VIVANTE_SURFACE_POINTER =
            "SDL.window.vivante.surface";
    public static final String SDL_PROP_WINDOW_WIN32_HWND_POINTER = "SDL.window.win32.hwnd";
    public static final String SDL_PROP_WINDOW_WIN32_HDC_POINTER = "SDL.window.win32.hdc";
    public static final String SDL_PROP_WINDOW_WIN32_INSTANCE_POINTER = "SDL.window.win32.instance";
    public static final String SDL_PROP_WINDOW_WAYLAND_DISPLAY_POINTER =
            "SDL.window.wayland.display";
    public static final String SDL_PROP_WINDOW_WAYLAND_SURFACE_POINTER =
            "SDL.window.wayland.surface";
    public static final String SDL_PROP_WINDOW_WAYLAND_VIEWPORT_POINTER =
            "SDL.window.wayland.viewport";
    public static final String SDL_PROP_WINDOW_WAYLAND_EGL_WINDOW_POINTER =
            "SDL.window.wayland.egl_window";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_SURFACE_POINTER =
            "SDL.window.wayland.xdg_surface";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_TOPLEVEL_POINTER =
            "SDL.window.wayland.xdg_toplevel";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_TOPLEVEL_EXPORT_HANDLE_STRING =
            "SDL.window.wayland.xdg_toplevel_export_handle";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_POPUP_POINTER =
            "SDL.window.wayland.xdg_popup";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_POSITIONER_POINTER =
            "SDL.window.wayland.xdg_positioner";
    public static final String SDL_PROP_WINDOW_X11_DISPLAY_POINTER = "SDL.window.x11.display";
    public static final String SDL_PROP_WINDOW_X11_SCREEN_NUMBER = "SDL.window.x11.screen";
    public static final String SDL_PROP_WINDOW_X11_WINDOW_NUMBER = "SDL.window.x11.window";
    public static final String SDL_PROP_WINDOW_EMSCRIPTEN_CANVAS_ID_STRING =
            "SDL.window.emscripten.canvas_id";
    public static final String SDL_PROP_WINDOW_EMSCRIPTEN_KEYBOARD_ELEMENT_STRING =
            "SDL.window.emscripten.keyboard_element";
    public static final int SDL_WINDOW_SURFACE_VSYNC_DISABLED = 0;
    public static final int SDL_WINDOW_SURFACE_VSYNC_ADAPTIVE = -1;
    public static final int SDL_HITTEST_NORMAL = 0;
    public static final int SDL_HITTEST_DRAGGABLE = 1;
    public static final int SDL_HITTEST_RESIZE_TOPLEFT = 2;
    public static final int SDL_HITTEST_RESIZE_TOP = 3;
    public static final int SDL_HITTEST_RESIZE_TOPRIGHT = 4;
    public static final int SDL_HITTEST_RESIZE_RIGHT = 5;
    public static final int SDL_HITTEST_RESIZE_BOTTOMRIGHT = 6;
    public static final int SDL_HITTEST_RESIZE_BOTTOM = 7;
    public static final int SDL_HITTEST_RESIZE_BOTTOMLEFT = 8;
    public static final int SDL_HITTEST_RESIZE_LEFT = 9;

    private static final int DISPLAY_ID = 1;
    private static final float REFRESH_RATE = 60f;
    private static final int DEFAULT_WIDTH = 854;
    private static final int DEFAULT_HEIGHT = 480;
    private static final ByteBuffer CONTEXT = ByteBuffer.allocateDirect(1);
    private static final Map<Integer, Integer> ATTRIBUTES = new HashMap<>();
    private static final SDL_DisplayMode DESKTOP =
            new SDL_DisplayMode(BufferUtils.createByteBuffer(SDL_DisplayMode.SIZEOF));

    // every window shares the page's one surface; the newest takes input
    private static final List<Opened> OPENED = new ArrayList<>();

    private static DisplaySurface surface;
    private static long window;
    private static long current;
    private static long context;
    private static int nextId = 1;
    private static String title = "";
    private static int swapInterval;

    private SDLVideo() {
    }

    static DisplaySurface surface() {
        return surface;
    }

    static long window() {
        return window;
    }

    static int windowID() {
        return SDL_GetWindowID(window);
    }

    public static String SDL_GetCurrentVideoDriver() {
        return "flagon";
    }

    public static IntBuffer SDL_GetDisplays() {
        return BufferUtils.createIntBuffer(1).put(0, DISPLAY_ID);
    }

    public static int SDL_GetPrimaryDisplay() {
        return DISPLAY_ID;
    }

    public static String SDL_GetDisplayName(int displayID) {
        return displayID == DISPLAY_ID ? "page" : null;
    }

    public static boolean SDL_GetDisplayBounds(int displayID, SDL_Rect rect) {
        rect.set(0, 0, width(), height());
        return true;
    }

    public static boolean SDL_GetDisplayUsableBounds(int displayID, SDL_Rect rect) {
        return SDL_GetDisplayBounds(displayID, rect);
    }

    public static PointerBuffer SDL_GetFullscreenDisplayModes(int displayID) {
        PointerBuffer modes = PointerBuffer.allocateDirect(1);
        modes.put(0, desktop().address());
        return modes;
    }

    public static boolean SDL_GetClosestFullscreenDisplayMode(int displayID, int w, int h,
                                                              float refresh_rate,
                                                              boolean include_high_density_modes,
                                                              SDL_DisplayMode closest) {
        closest.fill(DISPLAY_ID, SDL_PIXELFORMAT_XRGB8888, width(), height(), REFRESH_RATE);
        return true;
    }

    public static SDL_DisplayMode SDL_GetDesktopDisplayMode(int displayID) {
        return desktop();
    }

    public static SDL_DisplayMode SDL_GetCurrentDisplayMode(int displayID) {
        return desktop();
    }

    public static int SDL_GetDisplayForWindow(long window) {
        return DISPLAY_ID;
    }

    public static float SDL_GetWindowPixelDensity(long window) {
        return 1f;
    }

    public static float SDL_GetWindowDisplayScale(long window) {
        return 1f;
    }

    public static boolean SDL_SetWindowFullscreenMode(long window, SDL_DisplayMode mode) {
        return true;
    }

    // null is sdl's borderless desktop mode, the only one a page has
    public static SDL_DisplayMode SDL_GetWindowFullscreenMode(long window) {
        return null;
    }

    public static long SDL_CreateWindow(CharSequence title, int w, int h, long flags) {
        if (surface == null && !openSurface(title.toString(), w, h)) {
            return MemoryUtil.NULL;
        }
        if (!OPENED.isEmpty() && (flags & SDL_WINDOW_HIDDEN) == 0) {
            surface.setSize(w, h);
            SDLVideo.title = title.toString();
            surface.setTitle(SDLVideo.title);
        }
        Opened opened = new Opened(nextId++, flags);
        OPENED.add(opened);
        window = opened.address();
        return window;
    }

    private static boolean openSurface(String title, int w, int h) {
        Platform platform = Platforms.get();
        if (!platform.hasDisplay()) {
            return SDLError.SDL_SetError("this host cannot open a display");
        }
        SDLVideo.title = title;
        try {
            surface = platform.display(w, h, title);
        } catch (UnsupportedCapabilityException refused) {
            return SDLError.SDL_SetError(refused.getMessage());
        }
        surface.graphics().viewport(0, 0, surface.width(), surface.height());
        GLState.attach(surface.graphics());
        InputState.attach(surface.input());
        SDLEvents.opened(surface);
        return true;
    }

    public static void SDL_DestroyWindow(long window) {
        Opened closing = opened(window);
        if (closing == null) {
            return;
        }
        OPENED.remove(closing);
        if (current == window) {
            current = MemoryUtil.NULL;
        }
        if (!OPENED.isEmpty()) {
            SDLVideo.window = OPENED.get(OPENED.size() - 1).address();
            return;
        }
        InputState.detach();
        GLState.detach();
        surface.destroy();
        surface = null;
        SDLVideo.window = MemoryUtil.NULL;
        SDLEvents.opened(null);
        SDLKeyboard.release();
    }

    public static int SDL_GetWindowID(long window) {
        Opened opened = opened(window);
        return opened == null ? 0 : opened.id;
    }

    public static long SDL_GetWindowFromID(int id) {
        for (Opened opened : OPENED) {
            if (opened.id == id) {
                return opened.address();
            }
        }
        return MemoryUtil.NULL;
    }

    public static long SDL_GetWindowFlags(long window) {
        Opened opened = opened(window);
        if (opened == null) {
            return 0L;
        }
        long flags = opened.flags & (SDL_WINDOW_OPENGL | SDL_WINDOW_VULKAN) | SDL_WINDOW_RESIZABLE;
        if (opened.hidden) {
            return flags | SDL_WINDOW_HIDDEN;
        }
        DisplaySurface open = surface;
        if (open.isFullscreen()) {
            flags |= SDL_WINDOW_FULLSCREEN;
        }
        if (open.isFocused()) {
            flags |= SDL_WINDOW_INPUT_FOCUS | SDL_WINDOW_MOUSE_FOCUS;
        }
        if (!open.isVisible()) {
            flags |= SDL_WINDOW_HIDDEN;
        }
        if (open.input().isGrabbed()) {
            flags |= SDL_WINDOW_MOUSE_RELATIVE_MODE;
        }
        return flags;
    }

    public static boolean SDL_SetWindowTitle(long window, CharSequence title) {
        DisplaySurface open = surface(window);
        if (open == null) {
            return noWindow();
        }
        SDLVideo.title = title.toString();
        open.setTitle(SDLVideo.title);
        return true;
    }

    public static String SDL_GetWindowTitle(long window) {
        return surface(window) == null ? "" : title;
    }

    public static boolean SDL_SetWindowIcon(long window, SDL_Surface icon) {
        return true;
    }

    public static boolean SDL_SetWindowPosition(long window, int x, int y) {
        return true;
    }

    public static boolean SDL_GetWindowPosition(long window, IntBuffer x, IntBuffer y) {
        put(x, 0);
        put(y, 0);
        return true;
    }

    public static boolean SDL_SetWindowSize(long window, int w, int h) {
        DisplaySurface open = surface(window);
        if (open == null) {
            return noWindow();
        }
        open.setSize(w, h);
        return true;
    }

    public static boolean SDL_GetWindowSize(long window, IntBuffer w, IntBuffer h) {
        DisplaySurface open = surface(window);
        if (open == null) {
            return noWindow();
        }
        put(w, open.width());
        put(h, open.height());
        return true;
    }

    public static boolean SDL_GetWindowSizeInPixels(long window, IntBuffer w, IntBuffer h) {
        return SDL_GetWindowSize(window, w, h);
    }

    public static boolean SDL_SetWindowMinimumSize(long window, int min_w, int min_h) {
        return true;
    }

    public static boolean SDL_SetWindowMaximumSize(long window, int max_w, int max_h) {
        return true;
    }

    public static boolean SDL_SetWindowBordered(long window, boolean bordered) {
        return true;
    }

    public static boolean SDL_SetWindowResizable(long window, boolean resizable) {
        return true;
    }

    public static boolean SDL_ShowWindow(long window) {
        return hide(window, false);
    }

    public static boolean SDL_HideWindow(long window) {
        return hide(window, true);
    }

    private static boolean hide(long window, boolean hidden) {
        Opened opened = opened(window);
        if (opened == null) {
            return noWindow();
        }
        opened.hidden = hidden;
        return true;
    }

    public static boolean SDL_RaiseWindow(long window) {
        return true;
    }

    public static boolean SDL_MaximizeWindow(long window) {
        return true;
    }

    public static boolean SDL_MinimizeWindow(long window) {
        return true;
    }

    public static boolean SDL_RestoreWindow(long window) {
        return true;
    }

    public static boolean SDL_SetWindowFullscreen(long window, boolean fullscreen) {
        DisplaySurface open = surface(window);
        if (open == null) {
            return noWindow();
        }
        // browsers refuse fullscreen outside a gesture
        return open.setFullscreen(fullscreen)
                || SDLError.SDL_SetError("the page refused fullscreen");
    }

    public static boolean SDL_SyncWindow(long window) {
        return true;
    }

    public static boolean SDL_SetWindowMouseGrab(long window, boolean grabbed) {
        return true;
    }

    public static boolean SDL_GL_LoadLibrary(CharSequence path) {
        return true;
    }

    public static long SDL_GL_GetProcAddress(CharSequence proc) {
        return GL.getFunctionProvider().getFunctionAddress(proc);
    }

    public static void SDL_GL_UnloadLibrary() {
    }

    public static void SDL_GL_ResetAttributes() {
        ATTRIBUTES.clear();
    }

    public static boolean SDL_GL_SetAttribute(int attr, int value) {
        ATTRIBUTES.put(attr, value);
        return true;
    }

    public static boolean SDL_GL_GetAttribute(int attr, IntBuffer value) {
        put(value, ATTRIBUTES.getOrDefault(attr, switch (attr) {
            case SDL_GL_RED_SIZE, SDL_GL_GREEN_SIZE, SDL_GL_BLUE_SIZE, SDL_GL_ALPHA_SIZE,
                 SDL_GL_STENCIL_SIZE -> 8;
            case SDL_GL_DEPTH_SIZE -> 24;
            case SDL_GL_DOUBLEBUFFER, SDL_GL_ACCELERATED_VISUAL -> 1;
            default -> 0;
        }));
        return true;
    }

    public static long SDL_GL_CreateContext(long window) {
        if (surface(window) == null) {
            noWindow();
            return MemoryUtil.NULL;
        }
        context = Addresses.of(CONTEXT);
        return context;
    }

    public static boolean SDL_GL_MakeCurrent(long window, long context) {
        current = context == MemoryUtil.NULL ? MemoryUtil.NULL : window;
        return true;
    }

    public static long SDL_GL_GetCurrentWindow() {
        return current == MemoryUtil.NULL ? window : current;
    }

    public static long SDL_GL_GetCurrentContext() {
        return window == MemoryUtil.NULL ? MemoryUtil.NULL : context;
    }

    public static boolean SDL_GL_SetSwapInterval(int interval) {
        swapInterval = interval;
        return true;
    }

    public static boolean SDL_GL_GetSwapInterval(IntBuffer interval) {
        put(interval, swapInterval);
        return true;
    }

    public static boolean SDL_GL_SwapWindow(long window) {
        DisplaySurface open = surface(window);
        if (open == null) {
            return noWindow();
        }
        open.present();
        return true;
    }

    public static boolean SDL_GL_DestroyContext(long context) {
        return true;
    }

    static DisplaySurface surface(long window) {
        return opened(window) == null ? null : surface;
    }

    private static Opened opened(long window) {
        for (Opened opened : OPENED) {
            if (window != MemoryUtil.NULL && opened.address() == window) {
                return opened;
            }
        }
        return null;
    }

    private static SDL_DisplayMode desktop() {
        return DESKTOP.fill(DISPLAY_ID, SDL_PIXELFORMAT_XRGB8888, width(), height(), REFRESH_RATE);
    }

    private static int width() {
        return surface == null ? DEFAULT_WIDTH : surface.width();
    }

    private static int height() {
        return surface == null ? DEFAULT_HEIGHT : surface.height();
    }

    private static boolean noWindow() {
        return SDLError.SDL_SetError("no sdl window is open");
    }

    private static final class Opened {
        private final ByteBuffer handle = ByteBuffer.allocateDirect(1);
        private final int id;
        private final long flags;
        private boolean hidden;

        Opened(int id, long flags) {
            this.id = id;
            this.flags = flags;
            hidden = (flags & SDL_WINDOW_HIDDEN) != 0;
        }

        long address() {
            return Addresses.of(handle);
        }
    }

    private static void put(IntBuffer target, int value) {
        if (target != null) {
            target.put(target.position(), value);
        }
    }
}
