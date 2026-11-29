package dev.jayanpatel.flagon.sandbox;

import static org.lwjgl.glfw.GLFW.glfwSetErrorCallback;
import static org.lwjgl.glfw.GLFWVulkan.glfwGetRequiredInstanceExtensions;
import static org.lwjgl.glfw.GLFWVulkan.glfwVulkanSupported;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.vkEnumerateInstanceVersion;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import java.nio.IntBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkInstanceCreateInfo;

public final class VulkanProbeProgram implements Program {

    @Override
    public String id() {
        return "vulkan";
    }

    @Override
    public String description() {
        return "probes for vulkan the way an lwjgl 3 renderer does, then falls back";
    }

    @Override
    public void run(String[] arguments) {
        ConsoleSink console = Platforms.get().console();
        glfwSetErrorCallback((error, description) -> console.info(
                "vulkan: glfw says " + MemoryUtil.memUTF8(description)));
        console.info("vulkan: supported " + glfwVulkanSupported());
        console.info("vulkan: surface extensions " + glfwGetRequiredInstanceExtensions());

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer version = stack.mallocInt(1);
            vkEnumerateInstanceVersion(version);
            console.info("vulkan: instance version " + VK_API_VERSION_MAJOR(version.get(0))
                    + "." + VK_API_VERSION_MINOR(version.get(0)));

            IntBuffer count = stack.mallocInt(1);
            vkEnumerateInstanceExtensionProperties((CharSequence) null, count, null);
            VkExtensionProperties.Buffer extensions =
                    VkExtensionProperties.malloc(count.get(0), stack);
            vkEnumerateInstanceExtensionProperties((CharSequence) null, count, extensions);
            console.info("vulkan: " + extensions.remaining() + " instance extensions");

            VkInstanceCreateInfo info = VkInstanceCreateInfo.calloc(stack).sType$Default()
                    .pApplicationInfo(VkApplicationInfo.calloc(stack).sType$Default()
                            .pApplicationName(stack.UTF8("probe"))
                            .apiVersion(VK_API_VERSION_1_0));
            PointerBuffer instance = stack.mallocPointer(1);
            int result = vkCreateInstance(info, null, instance);
            console.info("vulkan: create instance "
                    + (result == VK_ERROR_INCOMPATIBLE_DRIVER ? "has no driver" : result));
        } finally {
            glfwSetErrorCallback(null);
        }
        console.info("vulkan: falling back to opengl");
    }
}
