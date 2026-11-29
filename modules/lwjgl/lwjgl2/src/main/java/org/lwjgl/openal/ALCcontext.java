package org.lwjgl.openal;

public final class ALCcontext {
    final long handle;
    private final ALCdevice device;
    private boolean alive = true;

    ALCcontext(long handle, ALCdevice device) {
        this.handle = handle;
        this.device = device;
    }

    public ALCdevice device() {
        return device;
    }

    public boolean isValid() {
        return alive;
    }

    void destroy() {
        alive = false;
    }
}
