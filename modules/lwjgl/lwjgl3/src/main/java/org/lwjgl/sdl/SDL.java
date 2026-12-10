package org.lwjgl.sdl;

import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;
import org.lwjgl.system.SharedLibrary;

public final class SDL {
    private static final SharedLibrary LIBRARY = new PageLibrary("SDL3");

    private SDL() {
    }

    public static SharedLibrary getLibrary() {
        return LIBRARY;
    }
}
