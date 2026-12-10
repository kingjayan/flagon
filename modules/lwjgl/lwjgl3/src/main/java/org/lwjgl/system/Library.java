package org.lwjgl.system;

import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;

// the page links lwjgl's libraries into the bundle; only system loads reach the jdk
public final class Library {
    public static final String JNI_LIBRARY_NAME = "lwjgl";

    private Library() {
    }

    public static void initialize() {
    }

    public static void loadSystem(String module, String name) {
        System.loadLibrary(name);
    }

    public static SharedLibrary loadNative(String module, String name) {
        return new PageLibrary(name);
    }

    public static SharedLibrary loadNative(Class<?> context, String module, String name) {
        return new PageLibrary(name);
    }

    public static SharedLibrary loadNative(Class<?> context, String module, String name,
                                           boolean bundledWithLWJGL) {
        return new PageLibrary(name);
    }
}
