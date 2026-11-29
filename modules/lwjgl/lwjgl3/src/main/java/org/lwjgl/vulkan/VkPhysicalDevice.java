package org.lwjgl.vulkan;

import org.lwjgl.system.Pointer;

public class VkPhysicalDevice implements Pointer {
    private final long handle;
    private final VkInstance instance;

    public VkPhysicalDevice(long handle, VkInstance instance) {
        this.handle = handle;
        this.instance = instance;
    }

    public VkInstance getInstance() {
        return instance;
    }

    @Override
    public long address() {
        return handle;
    }
}
