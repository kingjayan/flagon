package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.lwjgl.glfw.GLFW.GLFW_API_UNAVAILABLE;
import static org.lwjgl.glfw.GLFW.GLFW_NO_ERROR;
import static org.lwjgl.glfw.GLFW.glfwGetError;
import static org.lwjgl.glfw.GLFW.glfwSetErrorCallback;
import static org.lwjgl.glfw.GLFWVulkan.glfwCreateWindowSurface;
import static org.lwjgl.glfw.GLFWVulkan.glfwGetRequiredInstanceExtensions;
import static org.lwjgl.glfw.GLFWVulkan.glfwVulkanSupported;
import static org.lwjgl.system.MemoryUtil.NULL;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.vkEnumerateInstanceVersion;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkInstanceCreateInfo;

class VulkanTest {

    @AfterEach
    void tearDown() {
        glfwSetErrorCallback(null);
        glfwGetError(null);
    }

    @Test
    void reportsNoSurface() {
        List<Integer> errors = new ArrayList<>();
        glfwSetErrorCallback((error, description) -> errors.add(error));

        assertFalse(glfwVulkanSupported());
        assertNull(glfwGetRequiredInstanceExtensions());
        long[] surface = {7L};
        assertEquals(VK_ERROR_INITIALIZATION_FAILED, glfwCreateWindowSurface(null, 1L, null,
                surface));
        assertEquals(NULL, surface[0]);
        assertEquals(List.of(GLFW_API_UNAVAILABLE, GLFW_API_UNAVAILABLE), errors);
        assertEquals(GLFW_API_UNAVAILABLE, glfwGetError(null));
        assertEquals(GLFW_NO_ERROR, glfwGetError(null));
    }

    @Test
    void refusesInstance() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkApplicationInfo app = VkApplicationInfo.calloc(stack).sType$Default()
                    .pApplicationName(stack.UTF8("probe")).apiVersion(VK_API_VERSION_1_0);
            VkInstanceCreateInfo info = VkInstanceCreateInfo.calloc(stack).sType$Default()
                    .pApplicationInfo(app);
            PointerBuffer instance = stack.mallocPointer(1);
            instance.put(0, 9L);

            assertEquals(VK_ERROR_INCOMPATIBLE_DRIVER, vkCreateInstance(info, null, instance));
            assertEquals(NULL, instance.get(0));
            assertEquals("probe", app.pApplicationNameString());
            assertEquals(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO, info.sType());
        }
    }

    @Test
    void listsNothing() {
        int[] count = {5};
        assertEquals(VK_SUCCESS, vkEnumerateInstanceExtensionProperties((CharSequence) null,
                count, null));
        assertEquals(0, count[0]);
        assertEquals(VK_ERROR_LAYER_NOT_PRESENT,
                vkEnumerateInstanceExtensionProperties("VK_LAYER_KHRONOS_validation", count,
                        null));
        assertEquals(VK_SUCCESS, vkEnumerateInstanceLayerProperties(count, null));
        assertEquals(0, count[0]);

        VkExtensionProperties.Buffer none = VkExtensionProperties.calloc(0);
        assertEquals(0, none.remaining());
        assertEquals("", VkExtensionProperties.calloc().extensionNameString());
    }

    @Test
    void reportsVersion() {
        int[] version = new int[1];
        assertEquals(VK_SUCCESS, vkEnumerateInstanceVersion(version));
        assertEquals(VK_API_VERSION_1_0, version[0]);
        assertEquals(VK_API_VERSION_1_0, VK.getInstanceVersionSupported());
        assertEquals(1, VK_API_VERSION_MAJOR(VK_MAKE_API_VERSION(0, 1, 3, 250)));
        assertEquals(3, VK_API_VERSION_MINOR(VK_MAKE_API_VERSION(0, 1, 3, 250)));
        assertEquals(250, VK_API_VERSION_PATCH(VK_MAKE_API_VERSION(0, 1, 3, 250)));
        assertEquals(VK_MAKE_VERSION(1, 2, 3), VK_MAKE_API_VERSION(0, 1, 2, 3));
    }
}
