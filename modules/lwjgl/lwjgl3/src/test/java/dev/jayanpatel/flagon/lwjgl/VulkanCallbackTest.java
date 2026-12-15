package dev.jayanpatel.flagon.lwjgl;

import dev.jayanpatel.flagon.lwjgl.vulkan.Memory;
import org.junit.jupiter.api.Test;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCreateInfoEXT;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VulkanCallbackTest {
    @Test
    void freesCallbacks() {
        VkDebugUtilsMessengerCreateInfoEXT info = VkDebugUtilsMessengerCreateInfoEXT.calloc();
        info.pfnUserCallback((severity, types, data, user) -> 7);
        VkDebugUtilsMessengerCallbackEXT callback = info.pfnUserCallback();
        long handle = Memory.callback(callback);
        assertEquals(7, callback.invoke(0, 0, 0, 0));

        callback.free();
        info.free();
        assertNull(Memory.callback(handle));
    }
}
