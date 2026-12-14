package org.lwjgl.util.vma;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Struct;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

public class VmaAllocatorCreateInfo extends Struct<VmaAllocatorCreateInfo> {
    public static final int SIZEOF = 88;
    public static final int FLAGS = 0;
    public static final int PHYSICALDEVICE = 8;
    public static final int DEVICE = 16;
    public static final int PREFERREDLARGEHEAPBLOCKSIZE = 24;
    public static final int PALLOCATIONCALLBACKS = 32;
    public static final int PDEVICEMEMORYCALLBACKS = 40;
    public static final int PHEAPSIZELIMIT = 48;
    public static final int PVULKANFUNCTIONS = 56;
    public static final int INSTANCE = 64;
    public static final int VULKANAPIVERSION = 72;
    public static final int PTYPEEXTERNALMEMORYHANDLETYPES = 80;

    // the device object, beside its handle, for the vulkan calls
    private VkDevice deviceObject;

    public VmaAllocatorCreateInfo(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static VmaAllocatorCreateInfo malloc() {
        return new VmaAllocatorCreateInfo(MemoryUtil.memCalloc(SIZEOF));
    }

    public static VmaAllocatorCreateInfo calloc() {
        return malloc();
    }

    public static VmaAllocatorCreateInfo create() {
        return new VmaAllocatorCreateInfo(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static VmaAllocatorCreateInfo malloc(MemoryStack stack) {
        return new VmaAllocatorCreateInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocatorCreateInfo calloc(MemoryStack stack) {
        return new VmaAllocatorCreateInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocatorCreateInfo create(long address) {
        return new VmaAllocatorCreateInfo(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int flags() {
        return container.getInt(FLAGS);
    }

    public long physicalDevice() {
        return container.getLong(PHYSICALDEVICE);
    }

    public long device() {
        return container.getLong(DEVICE);
    }

    public long preferredLargeHeapBlockSize() {
        return container.getLong(PREFERREDLARGEHEAPBLOCKSIZE);
    }

    public VmaVulkanFunctions pVulkanFunctions() {
        long address = container.getLong(PVULKANFUNCTIONS);
        return address == MemoryUtil.NULL ? null : VmaVulkanFunctions.create(address);
    }

    public long instance() {
        return container.getLong(INSTANCE);
    }

    public int vulkanApiVersion() {
        return container.getInt(VULKANAPIVERSION);
    }

    public VmaAllocatorCreateInfo flags(int value) {
        container.putInt(FLAGS, value);
        return this;
    }

    public VmaAllocatorCreateInfo physicalDevice(VkPhysicalDevice value) {
        container.putLong(PHYSICALDEVICE, value.address());
        return this;
    }

    public VmaAllocatorCreateInfo device(VkDevice value) {
        container.putLong(DEVICE, value.address());
        deviceObject = value;
        return this;
    }

    public VmaAllocatorCreateInfo preferredLargeHeapBlockSize(long value) {
        container.putLong(PREFERREDLARGEHEAPBLOCKSIZE, value);
        return this;
    }

    public VmaAllocatorCreateInfo pVulkanFunctions(VmaVulkanFunctions value) {
        container.putLong(PVULKANFUNCTIONS, value == null ? MemoryUtil.NULL : value.address());
        return this;
    }

    public VmaAllocatorCreateInfo instance(VkInstance value) {
        container.putLong(INSTANCE, value.address());
        return this;
    }

    public VmaAllocatorCreateInfo vulkanApiVersion(int value) {
        container.putInt(VULKANAPIVERSION, value);
        return this;
    }

    public VmaAllocatorCreateInfo set(VmaAllocatorCreateInfo src) {
        MemoryUtil.memCopy(src.container, container);
        deviceObject = src.deviceObject;
        return this;
    }

    VkDevice deviceObject() {
        if (deviceObject == null) {
            throw new IllegalStateException("set the device through device(VkDevice)");
        }
        return deviceObject;
    }
}
