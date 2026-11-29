package org.lwjgl.vulkan;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.StructBuffer;

public class VkExtensionProperties {
    private final ByteBuffer extensionName = MemoryUtil.memCalloc(VK10.VK_MAX_EXTENSION_NAME_SIZE);

    protected VkExtensionProperties() {
    }

    public static VkExtensionProperties malloc() {
        return new VkExtensionProperties();
    }

    public static VkExtensionProperties calloc() {
        return new VkExtensionProperties();
    }

    public static VkExtensionProperties create() {
        return new VkExtensionProperties();
    }

    public static VkExtensionProperties malloc(MemoryStack stack) {
        return new VkExtensionProperties();
    }

    public static VkExtensionProperties calloc(MemoryStack stack) {
        return new VkExtensionProperties();
    }

    public static Buffer malloc(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer calloc(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer create(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer malloc(int capacity, MemoryStack stack) {
        return new Buffer(capacity);
    }

    public static Buffer calloc(int capacity, MemoryStack stack) {
        return new Buffer(capacity);
    }

    public void free() {
    }

    public ByteBuffer extensionName() {
        return extensionName;
    }

    public String extensionNameString() {
        return Strings.of(extensionName);
    }

    public int specVersion() {
        return 0;
    }

    public static class Buffer extends StructBuffer<VkExtensionProperties, Buffer> {
        Buffer(int capacity) {
            super(capacity, at -> new VkExtensionProperties());
        }
    }
}
