package org.lwjgl.vulkan;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.StructBuffer;

public class VkLayerProperties {
    private final ByteBuffer layerName = MemoryUtil.memCalloc(VK10.VK_MAX_EXTENSION_NAME_SIZE);
    private final ByteBuffer description = MemoryUtil.memCalloc(VK10.VK_MAX_DESCRIPTION_SIZE);

    protected VkLayerProperties() {
    }

    public static VkLayerProperties malloc() {
        return new VkLayerProperties();
    }

    public static VkLayerProperties calloc() {
        return new VkLayerProperties();
    }

    public static VkLayerProperties create() {
        return new VkLayerProperties();
    }

    public static VkLayerProperties malloc(MemoryStack stack) {
        return new VkLayerProperties();
    }

    public static VkLayerProperties calloc(MemoryStack stack) {
        return new VkLayerProperties();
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

    public ByteBuffer layerName() {
        return layerName;
    }

    public String layerNameString() {
        return Strings.of(layerName);
    }

    public int specVersion() {
        return 0;
    }

    public int implementationVersion() {
        return 0;
    }

    public ByteBuffer description() {
        return description;
    }

    public String descriptionString() {
        return Strings.of(description);
    }

    public static class Buffer extends StructBuffer<VkLayerProperties, Buffer> {
        Buffer(int capacity) {
            super(capacity, at -> new VkLayerProperties());
        }
    }
}
