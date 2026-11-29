package org.lwjgl.openal;

public final class ALCdevice {
    final long handle;
    private final String specifier;
    private boolean open = true;

    ALCdevice(long handle, String specifier) {
        this.handle = handle;
        this.specifier = specifier;
    }

    public String specifier() {
        return specifier;
    }

    public boolean isValid() {
        return open;
    }

    void close() {
        open = false;
    }
}
