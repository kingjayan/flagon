package org.lwjgl.vulkan;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;

public class VkInstanceCreateInfo {
    private int sType;
    private long pNext;
    private int flags;
    private VkApplicationInfo pApplicationInfo;
    private PointerBuffer ppEnabledLayerNames;
    private PointerBuffer ppEnabledExtensionNames;

    protected VkInstanceCreateInfo() {
    }

    public static VkInstanceCreateInfo malloc() {
        return new VkInstanceCreateInfo();
    }

    public static VkInstanceCreateInfo calloc() {
        return new VkInstanceCreateInfo();
    }

    public static VkInstanceCreateInfo create() {
        return new VkInstanceCreateInfo();
    }

    public static VkInstanceCreateInfo malloc(MemoryStack stack) {
        return new VkInstanceCreateInfo();
    }

    public static VkInstanceCreateInfo calloc(MemoryStack stack) {
        return new VkInstanceCreateInfo();
    }

    public void free() {
    }

    public int sType() {
        return sType;
    }

    public long pNext() {
        return pNext;
    }

    public int flags() {
        return flags;
    }

    public VkApplicationInfo pApplicationInfo() {
        return pApplicationInfo;
    }

    public int enabledLayerCount() {
        return ppEnabledLayerNames == null ? 0 : ppEnabledLayerNames.remaining();
    }

    public PointerBuffer ppEnabledLayerNames() {
        return ppEnabledLayerNames;
    }

    public int enabledExtensionCount() {
        return ppEnabledExtensionNames == null ? 0 : ppEnabledExtensionNames.remaining();
    }

    public PointerBuffer ppEnabledExtensionNames() {
        return ppEnabledExtensionNames;
    }

    public VkInstanceCreateInfo sType(int value) {
        sType = value;
        return this;
    }

    public VkInstanceCreateInfo sType$Default() {
        return sType(VK10.VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO);
    }

    public VkInstanceCreateInfo pNext(long value) {
        pNext = value;
        return this;
    }

    public VkInstanceCreateInfo flags(int value) {
        flags = value;
        return this;
    }

    public VkInstanceCreateInfo pApplicationInfo(VkApplicationInfo value) {
        pApplicationInfo = value;
        return this;
    }

    public VkInstanceCreateInfo ppEnabledLayerNames(PointerBuffer value) {
        ppEnabledLayerNames = value;
        return this;
    }

    public VkInstanceCreateInfo ppEnabledExtensionNames(PointerBuffer value) {
        ppEnabledExtensionNames = value;
        return this;
    }
}
