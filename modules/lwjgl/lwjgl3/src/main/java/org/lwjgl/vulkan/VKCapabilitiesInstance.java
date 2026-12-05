package org.lwjgl.vulkan;

import java.util.Set;

public class VKCapabilitiesInstance {
    public final int apiVersion;
    public final boolean Vulkan10;
    public final boolean Vulkan11;
    public final boolean Vulkan12;
    public final boolean Vulkan13;
    public final boolean VK_KHR_surface;

    VKCapabilitiesInstance(int apiVersion, Set<String> extensions) {
        this.apiVersion = apiVersion;
        int minor = VK10.VK_API_VERSION_MINOR(apiVersion);
        Vulkan10 = true;
        Vulkan11 = minor >= 1;
        Vulkan12 = minor >= 2;
        Vulkan13 = minor >= 3;
        VK_KHR_surface = extensions.contains(KHRSurface.VK_KHR_SURFACE_EXTENSION_NAME);
    }
}
