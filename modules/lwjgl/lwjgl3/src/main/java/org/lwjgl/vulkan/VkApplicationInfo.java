package org.lwjgl.vulkan;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;

public class VkApplicationInfo {
    private int sType;
    private long pNext;
    private ByteBuffer pApplicationName;
    private int applicationVersion;
    private ByteBuffer pEngineName;
    private int engineVersion;
    private int apiVersion;

    protected VkApplicationInfo() {
    }

    public static VkApplicationInfo malloc() {
        return new VkApplicationInfo();
    }

    public static VkApplicationInfo calloc() {
        return new VkApplicationInfo();
    }

    public static VkApplicationInfo create() {
        return new VkApplicationInfo();
    }

    public static VkApplicationInfo malloc(MemoryStack stack) {
        return new VkApplicationInfo();
    }

    public static VkApplicationInfo calloc(MemoryStack stack) {
        return new VkApplicationInfo();
    }

    public void free() {
    }

    public int sType() {
        return sType;
    }

    public long pNext() {
        return pNext;
    }

    public ByteBuffer pApplicationName() {
        return pApplicationName;
    }

    public String pApplicationNameString() {
        return Strings.of(pApplicationName);
    }

    public int applicationVersion() {
        return applicationVersion;
    }

    public ByteBuffer pEngineName() {
        return pEngineName;
    }

    public String pEngineNameString() {
        return Strings.of(pEngineName);
    }

    public int engineVersion() {
        return engineVersion;
    }

    public int apiVersion() {
        return apiVersion;
    }

    public VkApplicationInfo sType(int value) {
        sType = value;
        return this;
    }

    public VkApplicationInfo sType$Default() {
        return sType(VK10.VK_STRUCTURE_TYPE_APPLICATION_INFO);
    }

    public VkApplicationInfo pNext(long value) {
        pNext = value;
        return this;
    }

    public VkApplicationInfo pApplicationName(ByteBuffer value) {
        pApplicationName = value;
        return this;
    }

    public VkApplicationInfo applicationVersion(int value) {
        applicationVersion = value;
        return this;
    }

    public VkApplicationInfo pEngineName(ByteBuffer value) {
        pEngineName = value;
        return this;
    }

    public VkApplicationInfo engineVersion(int value) {
        engineVersion = value;
        return this;
    }

    public VkApplicationInfo apiVersion(int value) {
        apiVersion = value;
        return this;
    }
}
