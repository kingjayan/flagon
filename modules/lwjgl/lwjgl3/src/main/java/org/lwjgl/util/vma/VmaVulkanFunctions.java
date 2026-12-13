package org.lwjgl.util.vma;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Struct;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkInstance;

// vma calls the vulkan facade directly, so the table stays empty
public class VmaVulkanFunctions extends Struct<VmaVulkanFunctions> {
    public static final int SIZEOF = 224;

    public VmaVulkanFunctions(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static VmaVulkanFunctions malloc() {
        return new VmaVulkanFunctions(MemoryUtil.memCalloc(SIZEOF));
    }

    public static VmaVulkanFunctions calloc() {
        return malloc();
    }

    public static VmaVulkanFunctions create() {
        return new VmaVulkanFunctions(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static VmaVulkanFunctions malloc(MemoryStack stack) {
        return new VmaVulkanFunctions(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaVulkanFunctions calloc(MemoryStack stack) {
        return new VmaVulkanFunctions(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaVulkanFunctions create(long address) {
        return new VmaVulkanFunctions(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public VmaVulkanFunctions set(VkInstance instance, VkDevice device) {
        return this;
    }
}
