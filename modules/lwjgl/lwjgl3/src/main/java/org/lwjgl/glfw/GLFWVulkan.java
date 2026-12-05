package org.lwjgl.glfw;

import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.lwjgl.vulkan.Vk;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

public final class GLFWVulkan {
    private static final String ABSENT = "Vulkan: this page has no WebGPU device";

    private GLFWVulkan() {
    }

    public static void glfwInitVulkanLoader(long loader) {
    }

    public static boolean glfwVulkanSupported() {
        return Platforms.get().webgpu() != null;
    }

    public static PointerBuffer glfwGetRequiredInstanceExtensions() {
        if (!glfwVulkanSupported()) {
            GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
            return null;
        }
        PointerBuffer names = PointerBuffer.allocateDirect(1);
        names.put(0, MemoryUtil.memAddress(MemoryUtil.memUTF8(
                KHRSurface.VK_KHR_SURFACE_EXTENSION_NAME)));
        return names;
    }

    public static long glfwGetInstanceProcAddress(VkInstance instance, ByteBuffer procname) {
        return NULL;
    }

    public static long glfwGetInstanceProcAddress(VkInstance instance, CharSequence procname) {
        return NULL;
    }

    public static boolean glfwGetPhysicalDevicePresentationSupport(VkInstance instance,
                                                                  VkPhysicalDevice device,
                                                                  int queuefamily) {
        return queuefamily == 0;
    }

    public static int glfwCreateWindowSurface(VkInstance instance, long window,
                                              VkAllocationCallbacks allocator,
                                              LongBuffer surface) {
        DisplaySurface display = GLFW.window(window);
        if (instance == null || display == null || !glfwVulkanSupported()) {
            surface.put(surface.position(), NULL);
            GLFW.fail(GLFW.GLFW_API_UNAVAILABLE, ABSENT);
            return VK10.VK_ERROR_INITIALIZATION_FAILED;
        }
        surface.put(surface.position(), Vk.createSurface(instance, display));
        return VK10.VK_SUCCESS;
    }

    public static int glfwCreateWindowSurface(VkInstance instance, long window,
                                              VkAllocationCallbacks allocator,
                                              long[] surface) {
        return glfwCreateWindowSurface(instance, window, allocator, LongBuffer.wrap(surface));
    }
}
