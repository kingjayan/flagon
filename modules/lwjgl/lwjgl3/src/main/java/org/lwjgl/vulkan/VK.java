package org.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;
import org.lwjgl.system.FunctionProvider;

public final class VK {
    private static final FunctionProvider PROVIDER = new PageLibrary("webgpu");

    private VK() {
    }

    public static FunctionProvider getFunctionProvider() {
        return PROVIDER;
    }

    public static void create() {
    }

    public static void create(String libName) {
    }

    public static void destroy() {
    }

    public static int getInstanceVersionSupported() {
        return VK10.VK_API_VERSION_1_0;
    }
}
