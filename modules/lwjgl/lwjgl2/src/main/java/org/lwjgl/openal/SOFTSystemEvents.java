package org.lwjgl.openal;

import java.nio.IntBuffer;

// no device ever comes or goes in a page, so no event is supported
public class SOFTSystemEvents {
    public static final int ALC_EVENT_TYPE_DEFAULT_DEVICE_CHANGED_SOFT = 0x19d6;
    public static final int ALC_EVENT_TYPE_DEVICE_ADDED_SOFT = 0x19d7;
    public static final int ALC_EVENT_TYPE_DEVICE_REMOVED_SOFT = 0x19d8;
    public static final int ALC_PLAYBACK_DEVICE_SOFT = 0x19d4;
    public static final int ALC_CAPTURE_DEVICE_SOFT = 0x19d5;
    public static final int ALC_EVENT_SUPPORTED_SOFT = 0x19d9;
    public static final int ALC_EVENT_NOT_SUPPORTED_SOFT = 0x19da;

    protected SOFTSystemEvents() {
    }

    public static int alcEventIsSupportedSOFT(int eventType, int deviceType) {
        return ALC_EVENT_NOT_SUPPORTED_SOFT;
    }

    public static boolean alcEventControlSOFT(IntBuffer events, boolean enable) {
        return false;
    }

    public static boolean alcEventControlSOFT(int[] events, boolean enable) {
        return false;
    }

    public static void alcEventCallbackSOFT(SOFTSystemEventProcI callback, long userParam) {
    }
}
