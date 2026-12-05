package org.lwjgl.vulkan;

import org.lwjgl.system.Pointer;

public class VkDevice implements Pointer {
    private final long handle;
    private final VkPhysicalDevice physicalDevice;
    private final VKCapabilitiesDevice capabilities;

    public VkDevice(long handle, VkPhysicalDevice physicalDevice, VkDeviceCreateInfo ci) {
        this(handle, physicalDevice, ci, physicalDevice.getCapabilities().apiVersion);
    }

    public VkDevice(long handle, VkPhysicalDevice physicalDevice, VkDeviceCreateInfo ci,
                    int apiVersion) {
        this.handle = handle;
        this.physicalDevice = physicalDevice;
        capabilities = new VKCapabilitiesDevice(apiVersion,
                Handles.names(ci == null ? null : ci.ppEnabledExtensionNames()));
    }

    public VkPhysicalDevice getPhysicalDevice() {
        return physicalDevice;
    }

    public VKCapabilitiesInstance getCapabilitiesInstance() {
        return physicalDevice.getCapabilities();
    }

    public VKCapabilitiesDevice getCapabilities() {
        return capabilities;
    }

    @Override
    public long address() {
        return handle;
    }
}
