package org.lwjgl.glfw;

import static org.lwjgl.system.MemoryUtil.NULL;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

public final class GLFWVulkan {
    private static final String ABSENT = "Vulkan: the browser has no window surface extension";

    private GLFWVulkan() {
    }

    public static void glfwInitVulkanLoader(long loader) {
    }

    public static boolean glfwVulkanSupported() {
        return false;
    }

    public static PointerBuffer glfwGetRequiredInstanceExtensions() {
        GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
        return null;
    }

    public static long glfwGetInstanceProcAddress(VkInstance instance, ByteBuffer procname) {
        GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
        return NULL;
    }

    public static long glfwGetInstanceProcAddress(VkInstance instance, CharSequence procname) {
        GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
        return NULL;
    }

    public static boolean glfwGetPhysicalDevicePresentationSupport(VkInstance instance,
                                                                  VkPhysicalDevice device,
                                                                  int queuefamily) {
        GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
        return false;
    }

    public static int glfwCreateWindowSurface(VkInstance instance, long window,
                                              VkAllocationCallbacks allocator,
                                              LongBuffer surface) {
        surface.put(surface.position(), NULL);
        GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
        return VK10.VK_ERROR_INITIALIZATION_FAILED;
    }

    public static int glfwCreateWindowSurface(VkInstance instance, long window,
                                              VkAllocationCallbacks allocator,
                                              long[] surface) {
        return glfwCreateWindowSurface(instance, window, allocator, LongBuffer.wrap(surface));
    }
}
