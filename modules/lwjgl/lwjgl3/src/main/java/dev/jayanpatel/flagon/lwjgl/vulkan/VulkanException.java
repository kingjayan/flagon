package dev.jayanpatel.flagon.lwjgl.vulkan;

final class VulkanException extends RuntimeException {
    final int result;

    VulkanException(int result, String message) {
        super(message);
        this.result = result;
    }
}
