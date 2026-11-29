package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkLayerProperties;
import org.lwjgl.vulkan.VkPhysicalDevice;

class VulkanSurfaceTest {

    @Test
    void matchesRealVulkan() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : List.of(VK.class, VK10.class, VK11.class, VK12.class, VK13.class,
                VkAllocationCallbacks.class, VkApplicationInfo.class, VkInstanceCreateInfo.class,
                VkExtensionProperties.class, VkExtensionProperties.Buffer.class,
                VkLayerProperties.class, VkLayerProperties.Buffer.class, VkInstance.class,
                VkPhysicalDevice.class)) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.vulkan", ours), ours));
        }
        wrong.addAll(RealSurface.strays(
                RealSurface.parse("flagon.glfw", GLFWVulkan.class), GLFWVulkan.class));
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryCoreConstant() throws Exception {
        List<String> missing = new ArrayList<>();
        for (Class<?> ours : List.of(VK10.class, VK11.class, VK12.class, VK13.class)) {
            missing.addAll(RealSurface.missingConstants(
                    RealSurface.parse("flagon.vulkan", ours), ours));
        }
        assertEquals(List.of(), missing);
    }
}
