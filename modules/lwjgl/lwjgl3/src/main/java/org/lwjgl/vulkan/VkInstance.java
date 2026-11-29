package org.lwjgl.vulkan;

import org.lwjgl.system.Pointer;

public class VkInstance implements Pointer {
    private final long handle;

    public VkInstance(long handle, VkInstanceCreateInfo ci) {
        this.handle = handle;
    }

    @Override
    public long address() {
        return handle;
    }
}
