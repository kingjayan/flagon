package org.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.vulkan.Memory;
import org.lwjgl.system.Callback;

public abstract class VkDebugUtilsMessengerCallbackEXT extends Callback
        implements VkDebugUtilsMessengerCallbackEXTI {
    protected VkDebugUtilsMessengerCallbackEXT() {
    }

    public static VkDebugUtilsMessengerCallbackEXT create(
            VkDebugUtilsMessengerCallbackEXTI delegate) {
        return delegate instanceof VkDebugUtilsMessengerCallbackEXT already ? already
                : new VkDebugUtilsMessengerCallbackEXT() {
            @Override
            public int invoke(int messageSeverity, int messageTypes, long pCallbackData,
                              long pUserData) {
                return delegate.invoke(messageSeverity, messageTypes, pCallbackData, pUserData);
            }
        };
    }

    // the handle a struct holds for the callback
    public static VkDebugUtilsMessengerCallbackEXT create(long functionPointer) {
        Object found = Memory.callback(functionPointer);
        if (!(found instanceof VkDebugUtilsMessengerCallbackEXTI delegate)) {
            throw new IllegalArgumentException("no callback at " + functionPointer);
        }
        VkDebugUtilsMessengerCallbackEXT callback = create(delegate);
        if (callback != found) {
            Memory.adopt(functionPointer, callback);
        }
        return callback;
    }

    public static VkDebugUtilsMessengerCallbackEXT createSafe(long functionPointer) {
        return functionPointer == 0 ? null : create(functionPointer);
    }
}
