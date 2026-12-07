package org.lwjgl.vulkan;

@FunctionalInterface
public interface VkDebugUtilsMessengerCallbackEXTI {

    int invoke(int messageSeverity, int messageTypes, long pCallbackData, long pUserData);
}
