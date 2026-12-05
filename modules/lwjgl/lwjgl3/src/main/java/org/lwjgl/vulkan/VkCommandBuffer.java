package org.lwjgl.vulkan;

import org.lwjgl.system.Pointer;

public class VkCommandBuffer implements Pointer {
    private final long handle;
    private final VkDevice device;

    public VkCommandBuffer(long handle, VkDevice device) {
        this.handle = handle;
        this.device = device;
    }

    public VkDevice getDevice() {
        return device;
    }

    public VKCapabilitiesInstance getCapabilitiesInstance() {
        return device.getCapabilitiesInstance();
    }

    public VKCapabilitiesDevice getCapabilities() {
        return device.getCapabilities();
    }

    @Override
    public long address() {
        return handle;
    }
}
