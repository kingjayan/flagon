package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkExtent3D;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceLimits;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan13Features;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkViewport;

class VulkanStructTest {
    @Test
    void laysOutLikeC() {
        assertEquals(12, VkExtent3D.SIZEOF);
        assertEquals(16, VkClearValue.SIZEOF);
        assertEquals(72, VkSubmitInfo.SIZEOF);
        assertEquals(48, VkSubmitInfo.PCOMMANDBUFFERS);
        assertEquals(88, VkImageCreateInfo.SIZEOF);
        assertEquals(144, VkGraphicsPipelineCreateInfo.SIZEOF);
        assertEquals(504, VkPhysicalDeviceLimits.SIZEOF);
        assertEquals(824, VkPhysicalDeviceProperties.SIZEOF);
        assertEquals(520, VkPhysicalDeviceMemoryProperties.SIZEOF);
    }

    @Test
    void readsBackWhatItWrites() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkApplicationInfo app = VkApplicationInfo.calloc(stack).sType$Default()
                    .pApplicationName(stack.UTF8("probe")).apiVersion(42);
            assertEquals(0, app.sType());
            assertEquals("probe", app.pApplicationNameString());
            assertNull(app.pEngineNameString());
            assertEquals(42, VkApplicationInfo.create(app.address()).apiVersion());

            VkSubmitInfo submit = VkSubmitInfo.calloc(stack).pCommandBuffers(
                    stack.pointers(1, 2, 3));
            assertEquals(3, submit.commandBufferCount());
            assertEquals(2, submit.pCommandBuffers().get(1));

            VkClearValue clear = VkClearValue.calloc(stack);
            clear.color().float32(0, 0.25f);
            assertEquals(0.25f, clear.depthStencil().depth());
        }
    }

    @Test
    void chainsAndIndexes() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceVulkan13Features vulkan13 = VkPhysicalDeviceVulkan13Features
                    .calloc(stack).sType$Default();
            VkPhysicalDeviceFeatures2 features = VkPhysicalDeviceFeatures2.calloc(stack)
                    .sType$Default().pNext(vulkan13);
            assertEquals(vulkan13.address(), features.pNext());
            VkPhysicalDeviceVulkan13Features.create(features.pNext()).dynamicRendering(true);
            assertEquals(true, vulkan13.dynamicRendering());

            VkViewport.Buffer viewports = VkViewport.calloc(3, stack);
            viewports.get(1).width(5);
            assertEquals(5f, viewports.position(1).width());
            assertEquals(viewports.get(0).address() + VkViewport.SIZEOF,
                    viewports.get(1).address());
            assertEquals(viewports.get(1).address(), viewports.address());
        }
    }
}
