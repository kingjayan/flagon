package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.glfw.GLFWVulkan.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import static org.lwjgl.util.vma.Vma.*;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.vkEnumerateInstanceVersion;
import static org.lwjgl.vulkan.VK11.vkGetPhysicalDeviceFeatures2;

import dev.jayanpatel.flagon.platform.Platforms;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.vma.VmaAllocationCreateInfo;
import org.lwjgl.util.vma.VmaAllocationInfo;
import org.lwjgl.util.vma.VmaAllocatorCreateInfo;
import org.lwjgl.util.vma.VmaVulkanFunctions;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkAttachmentDescription;
import org.lwjgl.vulkan.VkAttachmentReference;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorPoolSize;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkFenceCreateInfo;
import org.lwjgl.vulkan.VkFormatProperties;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkMappedMemoryRange;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceLimits;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan13Features;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkSubpassDescription;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

class VulkanTest {
    private FakeDisplayPlatform platform;
    private FakeWebGpu gpu;
    private VkDevice device;
    private VkQueue queue;
    private long pool;

    @BeforeEach
    void setUp() {
        Platforms.reset();
        platform = new FakeDisplayPlatform();
        Platforms.install(platform);
    }

    @AfterEach
    void tearDown() {
        glfwSetErrorCallback(null);
        glfwGetError(null);
        Platforms.reset();
    }

    @Test
    void reportsNoDriverWithoutWebGpu() {
        List<Integer> errors = new ArrayList<>();
        glfwSetErrorCallback((error, description) -> errors.add(error));
        assertFalse(glfwVulkanSupported());
        assertNull(glfwGetRequiredInstanceExtensions());
        long[] surface = {7L};
        assertEquals(VK_ERROR_INITIALIZATION_FAILED, glfwCreateWindowSurface(null, 1L, null,
                surface));
        assertEquals(NULL, surface[0]);
        assertEquals(List.of(GLFW_API_UNAVAILABLE, GLFW_API_UNAVAILABLE), errors);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer instance = stack.mallocPointer(1);
            assertEquals(VK_ERROR_INCOMPATIBLE_DRIVER, vkCreateInstance(VkInstanceCreateInfo
                    .calloc(stack).sType$Default(), null, instance));
            assertEquals(NULL, instance.get(0));
        }
        int[] count = {5};
        assertEquals(VK_SUCCESS, vkEnumerateInstanceExtensionProperties((CharSequence) null,
                count, null));
        assertEquals(0, count[0]);
        assertEquals(VK_ERROR_LAYER_NOT_PRESENT, vkEnumerateInstanceExtensionProperties(
                "VK_LAYER_KHRONOS_validation", count, null));
        int[] version = new int[1];
        assertEquals(VK_SUCCESS, vkEnumerateInstanceVersion(version));
        assertEquals(VK_MAKE_API_VERSION(0, 1, 3, 0), version[0]);
    }

    private VkInstance instance(MemoryStack stack) {
        gpu = new FakeWebGpu();
        platform.webgpu = gpu;
        VkInstanceCreateInfo info = VkInstanceCreateInfo.calloc(stack).sType$Default()
                .pApplicationInfo(VkApplicationInfo.calloc(stack).sType$Default()
                        .apiVersion(VK_MAKE_API_VERSION(0, 1, 3, 0)))
                .ppEnabledExtensionNames(stack.pointers(stack.UTF8(
                        VK_KHR_SURFACE_EXTENSION_NAME)));
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(VK_SUCCESS, vkCreateInstance(info, null, handle));
        VkInstance instance = new VkInstance(handle.get(0), info);
        assertTrue(instance.getCapabilities().Vulkan13);
        assertTrue(instance.getCapabilities().VK_KHR_surface);
        return instance;
    }

    private VkPhysicalDevice physical(MemoryStack stack, VkInstance instance) {
        IntBuffer count = stack.mallocInt(1);
        assertEquals(VK_SUCCESS, vkEnumeratePhysicalDevices(instance, count, null));
        assertEquals(1, count.get(0));
        PointerBuffer devices = stack.mallocPointer(1);
        assertEquals(VK_SUCCESS, vkEnumeratePhysicalDevices(instance, count, devices));
        return new VkPhysicalDevice(devices.get(0), instance);
    }

    private void device(MemoryStack stack, VkPhysicalDevice physical) {
        VkDeviceCreateInfo info = VkDeviceCreateInfo.calloc(stack).sType$Default()
                .pQueueCreateInfos(VkDeviceQueueCreateInfo.calloc(1, stack).sType$Default()
                        .pQueuePriorities(stack.floats(1)))
                .ppEnabledExtensionNames(stack.pointers(stack.UTF8(
                        VK_KHR_SWAPCHAIN_EXTENSION_NAME)));
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(VK_SUCCESS, vkCreateDevice(physical, info, null, handle));
        device = new VkDevice(handle.get(0), physical, info);
        assertTrue(device.getCapabilities().VK_KHR_swapchain);
        vkGetDeviceQueue(device, 0, 0, handle);
        queue = new VkQueue(handle.get(0), device);
        LongBuffer longs = stack.mallocLong(1);
        assertEquals(VK_SUCCESS, vkCreateCommandPool(device, VkCommandPoolCreateInfo
                .calloc(stack).sType$Default(), null, longs));
        pool = longs.get(0);
    }

    @Test
    void describesTheWebGpuDevice() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDevice physical = physical(stack, instance(stack));
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            vkGetPhysicalDeviceProperties(physical, properties);
            assertEquals(VK_MAKE_API_VERSION(0, 1, 3, 0), properties.apiVersion());
            assertEquals("WebGPU (fake)", properties.deviceNameString());
            VkPhysicalDeviceLimits limits = properties.limits();
            assertEquals(8192, limits.maxImageDimension2D());
            assertEquals(3, limits.maxBoundDescriptorSets());
            assertEquals(256, limits.minUniformBufferOffsetAlignment());
            assertEquals(256, limits.maxComputeWorkGroupSize(0));
            assertEquals(64, limits.maxComputeWorkGroupSize(2));

            VkPhysicalDeviceVulkan13Features vulkan13 = VkPhysicalDeviceVulkan13Features
                    .calloc(stack).sType$Default();
            VkPhysicalDeviceFeatures2 features = VkPhysicalDeviceFeatures2.calloc(stack)
                    .sType$Default().pNext(vulkan13);
            vkGetPhysicalDeviceFeatures2(physical, features);
            assertTrue(features.features().samplerAnisotropy());
            assertFalse(features.features().geometryShader());
            assertTrue(vulkan13.dynamicRendering());
            assertTrue(vulkan13.synchronization2());

            VkPhysicalDeviceMemoryProperties memory =
                    VkPhysicalDeviceMemoryProperties.calloc(stack);
            vkGetPhysicalDeviceMemoryProperties(physical, memory);
            assertEquals(5, memory.memoryTypeCount());
            assertEquals(5, memory.memoryTypes().remaining());
            assertEquals(VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT
                    | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, memory.memoryTypes(1)
                    .propertyFlags());

            IntBuffer count = stack.ints(1);
            VkQueueFamilyProperties.Buffer families = VkQueueFamilyProperties.calloc(1, stack);
            vkGetPhysicalDeviceQueueFamilyProperties(physical, count, families);
            assertEquals(VK_QUEUE_GRAPHICS_BIT | VK_QUEUE_COMPUTE_BIT | VK_QUEUE_TRANSFER_BIT,
                    families.get(0).queueFlags());

            VkFormatProperties format = VkFormatProperties.calloc(stack);
            vkGetPhysicalDeviceFormatProperties(physical, VK_FORMAT_R8G8B8A8_UNORM, format);
            assertTrue((format.optimalTilingFeatures()
                    & VK_FORMAT_FEATURE_COLOR_ATTACHMENT_BIT) != 0);
            assertTrue((format.bufferFeatures() & VK_FORMAT_FEATURE_VERTEX_BUFFER_BIT) != 0);
            vkGetPhysicalDeviceFormatProperties(physical, VK_FORMAT_R8G8B8_UNORM, format);
            assertEquals(0, format.optimalTilingFeatures());

            int[] extensions = new int[1];
            vkEnumerateDeviceExtensionProperties(physical, (CharSequence) null, extensions,
                    null);
            VkExtensionProperties.Buffer names = VkExtensionProperties.calloc(extensions[0],
                    stack);
            vkEnumerateDeviceExtensionProperties(physical, (CharSequence) null, extensions,
                    names);
            assertEquals(VK_KHR_SWAPCHAIN_EXTENSION_NAME, names.get(0).extensionNameString());

            PointerBuffer handle = stack.mallocPointer(1);
            assertEquals(VK_ERROR_FEATURE_NOT_PRESENT, vkCreateDevice(physical,
                    VkDeviceCreateInfo.calloc(stack).sType$Default().pEnabledFeatures(
                            VkPhysicalDeviceFeatures.calloc(stack).geometryShader(true)), null,
                    handle));
            assertEquals(VK_ERROR_EXTENSION_NOT_PRESENT, vkCreateDevice(physical,
                    VkDeviceCreateInfo.calloc(stack).sType$Default().ppEnabledExtensionNames(
                            stack.pointers(stack.UTF8("VK_KHR_ray_query"))), null, handle));
        }
    }

    private long[] buffer(MemoryStack stack, long size, int usage, int type) {
        LongBuffer handle = stack.mallocLong(1);
        assertEquals(VK_SUCCESS, vkCreateBuffer(device, VkBufferCreateInfo.calloc(stack)
                .sType$Default().size(size).usage(usage), null, handle));
        long buffer = handle.get(0);
        assertEquals(VK_SUCCESS, vkAllocateMemory(device, VkMemoryAllocateInfo.calloc(stack)
                .sType$Default().allocationSize(Math.max(256, size))
                .memoryTypeIndex(type), null, handle));
        assertEquals(VK_SUCCESS, vkBindBufferMemory(device, buffer, handle.get(0), 0));
        return new long[] {buffer, handle.get(0)};
    }

    private ByteBuffer map(MemoryStack stack, long memory, int size) {
        PointerBuffer data = stack.mallocPointer(1);
        assertEquals(VK_SUCCESS, vkMapMemory(device, memory, 0, size, 0, data));
        return MemoryUtil.memByteBuffer(data.get(0), size);
    }

    private VkCommandBuffer begin(MemoryStack stack) {
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(VK_SUCCESS, vkAllocateCommandBuffers(device, VkCommandBufferAllocateInfo
                .calloc(stack).sType$Default().commandPool(pool).commandBufferCount(1), handle));
        VkCommandBuffer commands = new VkCommandBuffer(handle.get(0), device);
        assertEquals(VK_SUCCESS, vkBeginCommandBuffer(commands, VkCommandBufferBeginInfo
                .calloc(stack).sType$Default()));
        return commands;
    }

    private void submitAndWait(MemoryStack stack, VkCommandBuffer commands) {
        assertEquals(VK_SUCCESS, vkEndCommandBuffer(commands));
        LongBuffer fence = stack.mallocLong(1);
        vkCreateFence(device, VkFenceCreateInfo.calloc(stack).sType$Default(), null, fence);
        assertEquals(VK_SUCCESS, vkQueueSubmit(queue, VkSubmitInfo.calloc(1, stack)
                .sType$Default().pCommandBuffers(stack.pointers(commands)), fence.get(0)));
        assertEquals(VK_NOT_READY, vkGetFenceStatus(device, fence.get(0)));
        assertEquals(VK_SUCCESS, vkWaitForFences(device, fence, true, -1));
        assertEquals(VK_SUCCESS, vkGetFenceStatus(device, fence.get(0)));
    }

    @Test
    void syncsMappedMemoryBothWays() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            device(stack, physical(stack, instance(stack)));
            long[] source = buffer(stack, 16, VK_BUFFER_USAGE_TRANSFER_SRC_BIT, 1);
            long[] target = buffer(stack, 16, VK_BUFFER_USAGE_TRANSFER_DST_BIT, 1);
            ByteBuffer written = map(stack, source[1], 16);
            written.putInt(0, 0x04030201).putInt(12, 7);
            ByteBuffer read = map(stack, target[1], 16);

            VkCommandBuffer commands = begin(stack);
            vkCmdCopyBuffer(commands, source[0], target[0], VkBufferCopy.calloc(1, stack)
                    .size(16));
            submitAndWait(stack, commands);

            assertTrue(gpu.calls.stream().anyMatch(call -> call.startsWith("writeBuffer")
                    && call.endsWith("[1, 2, 3, 4, 0, 0, 0, 0, 0, 0, 0, 0, 7, 0, 0, 0]")));
            assertEquals(0x04030201, read.getInt(0));
            assertEquals(7, read.getInt(12));
        }
    }

    private List<String> writesOf(MemoryStack stack, long[] source, long[] target, long offset) {
        int before = gpu.calls.size();
        VkCommandBuffer commands = begin(stack);
        vkCmdCopyBuffer(commands, source[0], target[0], VkBufferCopy.calloc(1, stack)
                .srcOffset(offset).size(4));
        submitAndWait(stack, commands);
        return gpu.calls.subList(before, gpu.calls.size()).stream()
                .filter(call -> call.startsWith("writeBuffer"))
                .map(call -> call.split(" ")[2]).toList();
    }

    @Test
    void sendsOnlyTheRangesASubmitUses() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            device(stack, physical(stack, instance(stack)));
            long[] source = buffer(stack, 12288, VK_BUFFER_USAGE_TRANSFER_SRC_BIT, 1);
            long[] target = buffer(stack, 16, VK_BUFFER_USAGE_TRANSFER_DST_BIT, 0);
            map(stack, source[1], 12288).putInt(0, 1).putInt(8192, 2);

            assertEquals(List.of("0"), writesOf(stack, source, target, 0));
            assertEquals(List.of(), writesOf(stack, source, target, 0));
            assertEquals(List.of("8192"), writesOf(stack, source, target, 8192));
        }
    }

    @Test
    void sendsFlushedRangesOfNonCoherentMemory() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            device(stack, physical(stack, instance(stack)));
            long[] source = buffer(stack, 16, VK_BUFFER_USAGE_TRANSFER_SRC_BIT, 4);
            long[] target = buffer(stack, 16, VK_BUFFER_USAGE_TRANSFER_DST_BIT, 0);
            map(stack, source[1], 16).putInt(4, 5);
            assertEquals(List.of(), writesOf(stack, source, target, 4));

            assertEquals(VK_SUCCESS, vkFlushMappedMemoryRanges(device, VkMappedMemoryRange
                    .calloc(1, stack).sType$Default().memory(source[1]).offset(4).size(4)));
            assertTrue(gpu.calls.getLast().endsWith(" 4 [5, 0, 0, 0]"));
        }
    }

    @Test
    void allocatesThroughVma() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkInstance instance = instance(stack);
            VkPhysicalDevice physical = physical(stack, instance);
            device(stack, physical);
            PointerBuffer handle = stack.mallocPointer(1);
            assertEquals(VK_SUCCESS, vmaCreateAllocator(VmaAllocatorCreateInfo.calloc(stack)
                    .physicalDevice(physical).device(device).instance(instance)
                    .vulkanApiVersion(VK_MAKE_API_VERSION(0, 1, 3, 0))
                    .pVulkanFunctions(VmaVulkanFunctions.calloc(stack).set(instance, device)),
                    handle));
            long allocator = handle.get(0);

            LongBuffer staging = stack.mallocLong(1);
            PointerBuffer stagingMemory = stack.mallocPointer(1);
            VmaAllocationInfo info = VmaAllocationInfo.calloc(stack);
            assertEquals(VK_SUCCESS, vmaCreateBuffer(allocator, VkBufferCreateInfo.calloc(stack)
                    .sType$Default().size(16).usage(VK_BUFFER_USAGE_TRANSFER_SRC_BIT),
                    VmaAllocationCreateInfo.calloc(stack).usage(VMA_MEMORY_USAGE_AUTO)
                            .flags(VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT
                                    | VMA_ALLOCATION_CREATE_MAPPED_BIT),
                    staging, stagingMemory, info));
            assertEquals(2, info.memoryType());
            assertNotEquals(NULL, info.pMappedData());
            assertEquals(VK_SUCCESS, vmaMapMemory(allocator, stagingMemory.get(0), handle));
            assertEquals(info.pMappedData(), handle.get(0));
            vmaUnmapMemory(allocator, stagingMemory.get(0));
            MemoryUtil.memByteBuffer(info.pMappedData(), 16).putInt(0, 0x04030201);

            LongBuffer target = stack.mallocLong(1);
            PointerBuffer targetMemory = stack.mallocPointer(1);
            assertEquals(VK_SUCCESS, vmaCreateBuffer(allocator, VkBufferCreateInfo.calloc(stack)
                    .sType$Default().size(16).usage(VK_BUFFER_USAGE_TRANSFER_DST_BIT),
                    VmaAllocationCreateInfo.calloc(stack).usage(VMA_MEMORY_USAGE_AUTO),
                    target, targetMemory, info));
            assertEquals(0, info.memoryType());
            assertEquals(NULL, info.pMappedData());

            VkCommandBuffer commands = begin(stack);
            vkCmdCopyBuffer(commands, staging.get(0), target.get(0), VkBufferCopy.calloc(1,
                    stack).size(16));
            submitAndWait(stack, commands);
            assertTrue(gpu.calls.stream().anyMatch(call -> call.startsWith("writeBuffer")
                    && call.endsWith("[1, 2, 3, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]")));

            vmaDestroyBuffer(allocator, staging.get(0), stagingMemory.get(0));
            vmaDestroyBuffer(allocator, target.get(0), targetMemory.get(0));
            vmaDestroyAllocator(allocator);
        }
    }

    private static ByteBuffer spirv(String name) throws IOException {
        try (InputStream in = VulkanTest.class.getResourceAsStream("/spirv/" + name + ".spv")) {
            byte[] code = in.readAllBytes();
            ByteBuffer bytes = MemoryUtil.memAlloc(code.length);
            bytes.put(code).flip();
            return bytes;
        }
    }

    private long module(MemoryStack stack, String name) throws IOException {
        LongBuffer handle = stack.mallocLong(1);
        assertEquals(VK_SUCCESS, vkCreateShaderModule(device, VkShaderModuleCreateInfo
                .calloc(stack).sType$Default().pCode(spirv(name)), null, handle));
        return handle.get(0);
    }

    @Test
    void dispatchesComputeWithPushConstants() throws IOException {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            device(stack, physical(stack, instance(stack)));
            long[] values = buffer(stack, 64, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, 1);
            LongBuffer handle = stack.mallocLong(1);
            vkCreateDescriptorSetLayout(device, VkDescriptorSetLayoutCreateInfo.calloc(stack)
                    .sType$Default().pBindings(VkDescriptorSetLayoutBinding.calloc(1, stack)
                            .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1)
                            .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT)), null, handle);
            long setLayout = handle.get(0);
            vkCreatePipelineLayout(device, VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType$Default().pSetLayouts(stack.longs(setLayout))
                    .pPushConstantRanges(VkPushConstantRange.calloc(1, stack)
                            .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT).size(4)), null, handle);
            long layout = handle.get(0);
            long module = module(stack, "flow.comp");
            assertEquals(VK_SUCCESS, vkCreateComputePipelines(device, VK_NULL_HANDLE,
                    VkComputePipelineCreateInfo.calloc(1, stack).sType$Default().layout(layout)
                            .stage(stage -> stage.sType$Default()
                                    .stage(VK_SHADER_STAGE_COMPUTE_BIT).module(module)
                                    .pName(stack.UTF8("main"))), null, handle));
            long pipeline = handle.get(0);
            assertTrue(gpu.created.values().stream().anyMatch(descriptor -> String.valueOf(
                    descriptor.get("code")).contains("@compute @workgroup_size(64, 1, 1)")));

            vkCreateDescriptorPool(device, VkDescriptorPoolCreateInfo.calloc(stack)
                    .sType$Default().maxSets(1).pPoolSizes(VkDescriptorPoolSize.calloc(1, stack)
                            .type(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1)), null,
                    handle);
            vkAllocateDescriptorSets(device, VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType$Default().descriptorPool(handle.get(0))
                    .pSetLayouts(stack.longs(setLayout)), handle);
            long set = handle.get(0);
            vkUpdateDescriptorSets(device, VkWriteDescriptorSet.calloc(1, stack).sType$Default()
                    .dstSet(set).descriptorCount(1)
                    .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .pBufferInfo(VkDescriptorBufferInfo.calloc(1, stack).buffer(values[0])
                            .range(VK_WHOLE_SIZE)), null);

            VkCommandBuffer commands = begin(stack);
            vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_COMPUTE, pipeline);
            vkCmdBindDescriptorSets(commands, VK_PIPELINE_BIND_POINT_COMPUTE, layout, 0,
                    stack.longs(set), null);
            vkCmdPushConstants(commands, layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, stack.ints(16));
            vkCmdDispatch(commands, 1, 1, 1);
            submitAndWait(stack, commands);

            assertNotNull(gpu.last("beginComputePass"));
            assertTrue(gpu.last("setBindGroup 1").endsWith(" [0]"), "push constants ride a "
                    + "dynamic offset in the group after the sets");
            assertEquals("dispatch 1 1 1", gpu.last("dispatch"));
            assertTrue(gpu.calls.stream().anyMatch(call -> call.startsWith("writeBuffer")
                    && call.contains("[16, 0, 0, 0")));
            assertNotNull(gpu.last("read"), "a storage buffer in host memory reads back");
        }
    }

    @Test
    void drawsIntoARenderPassAndPresents() throws IOException {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkInstance instance = instance(stack);
            VkPhysicalDevice physical = physical(stack, instance);
            device(stack, physical);
            glfwInit();
            glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);
            long window = glfwCreateWindow(640, 360, "vulkan", NULL, NULL);
            assertTrue(glfwVulkanSupported());
            assertEquals(VK_KHR_SURFACE_EXTENSION_NAME, MemoryUtil.memUTF8(
                    glfwGetRequiredInstanceExtensions().get(0)));
            LongBuffer handle = stack.mallocLong(1);
            assertEquals(VK_SUCCESS, glfwCreateWindowSurface(instance, window, null, handle));
            long surface = handle.get(0);
            VkSurfaceCapabilitiesKHR capabilities = VkSurfaceCapabilitiesKHR.calloc(stack);
            vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physical, surface, capabilities);
            assertEquals(640, capabilities.currentExtent().width());
            assertEquals(360, capabilities.currentExtent().height());
            IntBuffer count = stack.mallocInt(1);
            vkGetPhysicalDeviceSurfaceFormatsKHR(physical, surface, count, null);
            VkSurfaceFormatKHR.Buffer formats = VkSurfaceFormatKHR.calloc(count.get(0), stack);
            vkGetPhysicalDeviceSurfaceFormatsKHR(physical, surface, count, formats);
            int format = formats.get(0).format();
            assertEquals(VK_FORMAT_B8G8R8A8_SRGB, format);

            assertEquals(VK_SUCCESS, vkCreateSwapchainKHR(device, VkSwapchainCreateInfoKHR
                    .calloc(stack).sType$Default().surface(surface).minImageCount(2)
                    .imageFormat(format).imageExtent(extent -> extent.set(640, 360))
                    .imageArrayLayers(1).imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT)
                    .presentMode(VK_PRESENT_MODE_FIFO_KHR), null, handle));
            long swapchain = handle.get(0);
            vkGetSwapchainImagesKHR(device, swapchain, count, null);
            assertEquals(2, count.get(0));
            LongBuffer images = stack.mallocLong(2);
            vkGetSwapchainImagesKHR(device, swapchain, count, images);
            vkCreateImageView(device, VkImageViewCreateInfo.calloc(stack).sType$Default()
                    .image(images.get(0)).viewType(VK_IMAGE_VIEW_TYPE_2D).format(format)
                    .subresourceRange(range -> range.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                            .levelCount(1).layerCount(1)), null, handle);
            long view = handle.get(0);

            VkAttachmentDescription.Buffer attachments = VkAttachmentDescription.calloc(1, stack)
                    .format(format).samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR).storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .finalLayout(VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
            vkCreateRenderPass(device, VkRenderPassCreateInfo.calloc(stack).sType$Default()
                    .pAttachments(attachments).pSubpasses(VkSubpassDescription.calloc(1, stack)
                            .colorAttachmentCount(1).pColorAttachments(VkAttachmentReference
                                    .calloc(1, stack))), null, handle);
            long renderPass = handle.get(0);
            vkCreateFramebuffer(device, VkFramebufferCreateInfo.calloc(stack).sType$Default()
                    .renderPass(renderPass).pAttachments(stack.longs(view)).width(640)
                    .height(360).layers(1), null, handle);
            long framebuffer = handle.get(0);
            long pipeline = pipeline(stack, renderPass);

            IntBuffer index = stack.mallocInt(1);
            assertEquals(VK_SUCCESS, vkAcquireNextImageKHR(device, swapchain, -1,
                    VK_NULL_HANDLE, VK_NULL_HANDLE, index));
            assertEquals(0, index.get(0));
            VkCommandBuffer commands = begin(stack);
            vkCmdBeginRenderPass(commands, VkRenderPassBeginInfo.calloc(stack).sType$Default()
                    .renderPass(renderPass).framebuffer(framebuffer)
                    .renderArea(area -> area.extent().set(640, 360))
                    .pClearValues(VkClearValue.calloc(1, stack)), VK_SUBPASS_CONTENTS_INLINE);
            vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            vkCmdSetViewport(commands, 0, VkViewport.calloc(1, stack).y(360).width(640)
                    .height(-360).maxDepth(1));
            vkCmdSetScissor(commands, 0, VkRect2D.calloc(1, stack)
                    .extent(extent -> extent.set(640, 360)));
            vkCmdDraw(commands, 3, 1, 0, 0);
            vkCmdEndRenderPass(commands);
            submitAndWait(stack, commands);

            assertTrue(gpu.last("beginRenderPass").contains("loadOp=clear"));
            assertEquals("setViewport 0.0 0.0 640.0 360.0", gpu.last("setViewport"));
            assertEquals("draw 3 1", gpu.last("draw"));
            assertTrue(gpu.created.values().stream().anyMatch(descriptor -> String.valueOf(
                    descriptor.get("code")).contains("outputs.position = g")),
                    "a negative viewport height draws the unflipped variant");

            assertEquals(VK_SUCCESS, vkQueuePresentKHR(queue, VkPresentInfoKHR.calloc(stack)
                    .sType$Default().swapchainCount(1).pSwapchains(stack.longs(swapchain))
                    .pImageIndices(index)));
            assertNotNull(gpu.last("present"));
            assertEquals(1, platform.presented());
            vkAcquireNextImageKHR(device, swapchain, -1, VK_NULL_HANDLE, VK_NULL_HANDLE, index);
            assertEquals(1, index.get(0));
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    private long pipeline(MemoryStack stack, long renderPass) throws IOException {
        LongBuffer handle = stack.mallocLong(1);
        vkCreatePipelineLayout(device, VkPipelineLayoutCreateInfo.calloc(stack).sType$Default(),
                null, handle);
        long layout = handle.get(0);
        long vertex = module(stack, "triangle.vert");
        assertEquals(VK_SUCCESS, vkCreateGraphicsPipelines(device, VK_NULL_HANDLE,
                VkGraphicsPipelineCreateInfo.calloc(1, stack).sType$Default().pStages(
                        VkPipelineShaderStageCreateInfo.calloc(1, stack).sType$Default()
                                .stage(VK_SHADER_STAGE_VERTEX_BIT).module(vertex)
                                .pName(stack.UTF8("main")))
                        .pInputAssemblyState(VkPipelineInputAssemblyStateCreateInfo
                                .calloc(stack).sType$Default()
                                .topology(VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST))
                        .pDynamicState(VkPipelineDynamicStateCreateInfo.calloc(stack)
                                .sType$Default().pDynamicStates(stack.ints(
                                        VK_DYNAMIC_STATE_VIEWPORT, VK_DYNAMIC_STATE_SCISSOR)))
                        .layout(layout).renderPass(renderPass), null, handle));
        return handle.get(0);
    }
}
