package org.lwjgl.sdl;

import dev.jayanpatel.flagon.lwjgl.vulkan.Vk;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

public class SDLVulkan {
    private static final String ABSENT = "Vulkan: this page has no WebGPU device";

    private SDLVulkan() {
    }

    public static boolean SDL_Vulkan_LoadLibrary(CharSequence path) {
        return Platforms.get().webgpu() != null || SDLError.SDL_SetError(ABSENT);
    }

    public static long SDL_Vulkan_GetVkGetInstanceProcAddr() {
        return MemoryUtil.NULL;
    }

    public static void SDL_Vulkan_UnloadLibrary() {
    }

    public static PointerBuffer SDL_Vulkan_GetInstanceExtensions() {
        if (Platforms.get().webgpu() == null) {
            SDLError.SDL_SetError(ABSENT);
            return null;
        }
        PointerBuffer names = PointerBuffer.allocateDirect(1);
        names.put(0, MemoryUtil.memAddress(MemoryUtil.memUTF8(
                KHRSurface.VK_KHR_SURFACE_EXTENSION_NAME)));
        return names;
    }

    public static boolean SDL_Vulkan_CreateSurface(long window, VkInstance instance,
                                                   VkAllocationCallbacks allocator,
                                                   LongBuffer surface) {
        DisplaySurface display = SDLVideo.surface(window);
        if (instance == null || display == null || Platforms.get().webgpu() == null) {
            surface.put(surface.position(), MemoryUtil.NULL);
            return SDLError.SDL_SetError(ABSENT);
        }
        surface.put(surface.position(), Vk.createSurface(instance, display));
        return true;
    }

    public static void SDL_Vulkan_DestroySurface(VkInstance instance, long surface,
                                                 VkAllocationCallbacks allocator) {
        KHRSurface.vkDestroySurfaceKHR(instance, surface, allocator);
    }

    public static boolean SDL_Vulkan_GetPresentationSupport(VkInstance instance,
                                                            VkPhysicalDevice physicalDevice,
                                                            int queueFamilyIndex) {
        return queueFamilyIndex == 0;
    }
}
