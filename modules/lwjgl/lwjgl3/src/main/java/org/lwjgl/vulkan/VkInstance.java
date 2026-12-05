package org.lwjgl.vulkan;

import org.lwjgl.system.Pointer;

public class VkInstance implements Pointer {
    private final long handle;
    private final VKCapabilitiesInstance capabilities;

    public VkInstance(long handle, VkInstanceCreateInfo ci) {
        this.handle = handle;
        VkApplicationInfo app = ci == null ? null : ci.pApplicationInfo();
        int version = app == null || app.apiVersion() == 0 ? VK10.VK_API_VERSION_1_0
                : app.apiVersion();
        capabilities = new VKCapabilitiesInstance(version,
                Handles.names(ci == null ? null : ci.ppEnabledExtensionNames()));
    }

    public VKCapabilitiesInstance getCapabilities() {
        return capabilities;
    }

    @Override
    public long address() {
        return handle;
    }
}
