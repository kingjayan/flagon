package dev.jayanpatel.flagon.sandbox;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.glfw.GLFWVulkan.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.vkEnumerateInstanceVersion;
import static org.lwjgl.vulkan.VK13.*;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkAttachmentDescription;
import org.lwjgl.vulkan.VkAttachmentReference;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorPoolSize;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkFenceCreateInfo;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkQueryPoolCreateInfo;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkSubpassDescription;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

public final class VulkanProgram implements Program {
    private static final int SIZE = 64;
    private static final int SMALL = 16;
    private static final int VALUES = 256;
    private static final long SECONDS = 3;

    private ConsoleSink console;
    private VkDevice device;
    private VkQueue queue;
    private long pool;
    private VkPhysicalDeviceMemoryProperties memory;

    @Override
    public String id() {
        return "vulkan";
    }

    @Override
    public String description() {
        return "draws, computes and presents with vulkan on webgpu, or falls back";
    }

    @Override
    public void run(String[] arguments) {
        console = Platforms.get().console();
        glfwSetErrorCallback((error, description) -> console.info(
                "vulkan: glfw says " + MemoryUtil.memUTF8(description)));
        try {
            boolean supported = glfwVulkanSupported();
            console.info("vulkan: supported " + supported);
            if (supported) {
                draw();
            } else {
                fallBack();
            }
        } finally {
            glfwSetErrorCallback(null);
        }
    }

    private void fallBack() {
        console.info("vulkan: surface extensions " + glfwGetRequiredInstanceExtensions());
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer version = stack.mallocInt(1);
            vkEnumerateInstanceVersion(version);
            console.info("vulkan: instance version " + VK_API_VERSION_MAJOR(version.get(0))
                    + "." + VK_API_VERSION_MINOR(version.get(0)));
            IntBuffer count = stack.mallocInt(1);
            vkEnumerateInstanceExtensionProperties((CharSequence) null, count, null);
            console.info("vulkan: " + count.get(0) + " instance extensions");
            VkInstanceCreateInfo info = VkInstanceCreateInfo.calloc(stack).sType$Default()
                    .pApplicationInfo(VkApplicationInfo.calloc(stack).sType$Default()
                            .pApplicationName(stack.UTF8("probe"))
                            .apiVersion(VK_API_VERSION_1_0));
            PointerBuffer instance = stack.mallocPointer(1);
            int result = vkCreateInstance(info, null, instance);
            console.info("vulkan: create instance "
                    + (result == VK_ERROR_INCOMPATIBLE_DRIVER ? "has no driver" : result));
        }
        console.info("vulkan: falling back to opengl");
    }

    private static void check(int result, String what) {
        if (result != VK_SUCCESS) {
            throw new IllegalStateException(what + " failed with " + result);
        }
    }

    private void draw() {
        glfwInit();
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);
        long window = glfwCreateWindow(640, 400, "Flagon — vulkan", NULL, NULL);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer required = glfwGetRequiredInstanceExtensions();
            VkInstanceCreateInfo instanceInfo = VkInstanceCreateInfo.calloc(stack)
                    .sType$Default()
                    .pApplicationInfo(VkApplicationInfo.calloc(stack).sType$Default()
                            .pApplicationName(stack.UTF8("sandbox"))
                            .apiVersion(VK_API_VERSION_1_3))
                    .ppEnabledExtensionNames(required);
            PointerBuffer handle = stack.mallocPointer(1);
            check(vkCreateInstance(instanceInfo, null, handle), "vkCreateInstance");
            VkInstance instance = new VkInstance(handle.get(0), instanceInfo);

            IntBuffer count = stack.ints(1);
            PointerBuffer physicals = stack.mallocPointer(1);
            check(vkEnumeratePhysicalDevices(instance, count, physicals), "enumerate");
            VkPhysicalDevice physical = new VkPhysicalDevice(physicals.get(0), instance);
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            vkGetPhysicalDeviceProperties(physical, properties);
            console.info("vulkan: device " + (properties.deviceNameString().startsWith("WebGPU")
                    ? "WebGPU" : properties.deviceNameString()) + " "
                    + VK_API_VERSION_MAJOR(properties.apiVersion()) + "."
                    + VK_API_VERSION_MINOR(properties.apiVersion()));
            memory = VkPhysicalDeviceMemoryProperties.calloc(stack);
            vkGetPhysicalDeviceMemoryProperties(physical, memory);

            VkDeviceCreateInfo deviceInfo = VkDeviceCreateInfo.calloc(stack).sType$Default()
                    .pQueueCreateInfos(VkDeviceQueueCreateInfo.calloc(1, stack).sType$Default()
                            .queueFamilyIndex(0).pQueuePriorities(stack.floats(1f)))
                    .ppEnabledExtensionNames(stack.pointers(stack.UTF8(
                            VK_KHR_SWAPCHAIN_EXTENSION_NAME)));
            check(vkCreateDevice(physical, deviceInfo, null, handle), "vkCreateDevice");
            device = new VkDevice(handle.get(0), physical, deviceInfo);
            vkGetDeviceQueue(device, 0, 0, handle);
            queue = new VkQueue(handle.get(0), device);
            LongBuffer longs = stack.mallocLong(1);
            check(vkCreateCommandPool(device, VkCommandPoolCreateInfo.calloc(stack)
                    .sType$Default().flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT),
                    null, longs), "vkCreateCommandPool");
            pool = longs.get(0);

            Scene scene = new Scene();
            console.info("vulkan: compute " + compute());
            console.info("vulkan: scene " + scene.offscreen());
            console.info("vulkan: dynamic rendering " + scene.dynamic());
            console.info("vulkan: blit " + scene.blit());
            console.info("vulkan: clear attachments " + scene.cleared);
            console.info("vulkan: occlusion " + scene.occluded);
            console.info("vulkan: multisample " + scene.multisample());
            console.info("vulkan: presenting");
            scene.present(instance, physical, window);
            vkDeviceWaitIdle(device);
            vkDestroyDevice(device, null);
            vkDestroyInstance(instance, null);
        }
        glfwDestroyWindow(window);
        glfwTerminate();
        console.info("vulkan: done");
    }

    // ---- helpers an lwjgl renderer writes

    private int memoryType(int bits, int flags) {
        for (int at = 0; at < memory.memoryTypeCount(); at++) {
            if ((bits & (1 << at)) != 0
                    && (memory.memoryTypes(at).propertyFlags() & flags) == flags) {
                return at;
            }
        }
        throw new IllegalStateException("no memory type " + flags);
    }

    private long[] buffer(long size, int usage, int flags) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer handle = stack.mallocLong(1);
            check(vkCreateBuffer(device, VkBufferCreateInfo.calloc(stack).sType$Default()
                    .size(size).usage(usage), null, handle), "vkCreateBuffer");
            long buffer = handle.get(0);
            VkMemoryRequirements requirements = VkMemoryRequirements.calloc(stack);
            vkGetBufferMemoryRequirements(device, buffer, requirements);
            check(vkAllocateMemory(device, VkMemoryAllocateInfo.calloc(stack).sType$Default()
                    .allocationSize(requirements.size())
                    .memoryTypeIndex(memoryType(requirements.memoryTypeBits(), flags)), null,
                    handle), "vkAllocateMemory");
            vkBindBufferMemory(device, buffer, handle.get(0), 0);
            return new long[] {buffer, handle.get(0)};
        }
    }

    private ByteBuffer map(long memory, int size) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer data = stack.mallocPointer(1);
            check(vkMapMemory(device, memory, 0, size, 0, data), "vkMapMemory");
            return MemoryUtil.memByteBuffer(data.get(0), size);
        }
    }

    private long[] image(int width, int height, int format, int usage) {
        return image(width, height, format, usage, VK_SAMPLE_COUNT_1_BIT);
    }

    private long[] image(int width, int height, int format, int usage, int samples) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer handle = stack.mallocLong(1);
            check(vkCreateImage(device, VkImageCreateInfo.calloc(stack).sType$Default()
                    .imageType(VK_IMAGE_TYPE_2D).format(format)
                    .extent(extent -> extent.set(width, height, 1)).mipLevels(1).arrayLayers(1)
                    .samples(samples).tiling(VK_IMAGE_TILING_OPTIMAL).usage(usage)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED), null, handle), "vkCreateImage");
            long image = handle.get(0);
            VkMemoryRequirements requirements = VkMemoryRequirements.calloc(stack);
            vkGetImageMemoryRequirements(device, image, requirements);
            check(vkAllocateMemory(device, VkMemoryAllocateInfo.calloc(stack).sType$Default()
                    .allocationSize(requirements.size())
                    .memoryTypeIndex(memoryType(requirements.memoryTypeBits(),
                            VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT)), null, handle),
                    "vkAllocateMemory");
            vkBindImageMemory(device, image, handle.get(0), 0);
            boolean depth = format == VK_FORMAT_D32_SFLOAT;
            check(vkCreateImageView(device, VkImageViewCreateInfo.calloc(stack).sType$Default()
                    .image(image).viewType(VK_IMAGE_VIEW_TYPE_2D).format(format)
                    .subresourceRange(range -> range.aspectMask(depth
                            ? VK_IMAGE_ASPECT_DEPTH_BIT : VK_IMAGE_ASPECT_COLOR_BIT)
                            .levelCount(1).layerCount(1)), null, handle), "vkCreateImageView");
            return new long[] {image, handle.get(0)};
        }
    }

    private VkCommandBuffer begin(MemoryStack stack) {
        PointerBuffer handle = stack.mallocPointer(1);
        check(vkAllocateCommandBuffers(device, VkCommandBufferAllocateInfo.calloc(stack)
                .sType$Default().commandPool(pool).level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                .commandBufferCount(1), handle), "vkAllocateCommandBuffers");
        VkCommandBuffer commands = new VkCommandBuffer(handle.get(0), device);
        vkBeginCommandBuffer(commands, VkCommandBufferBeginInfo.calloc(stack).sType$Default()
                .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT));
        return commands;
    }

    private void submitAndWait(MemoryStack stack, VkCommandBuffer commands) {
        vkEndCommandBuffer(commands);
        LongBuffer fence = stack.mallocLong(1);
        vkCreateFence(device, VkFenceCreateInfo.calloc(stack).sType$Default(), null, fence);
        check(vkQueueSubmit(queue, VkSubmitInfo.calloc(1, stack).sType$Default()
                .pCommandBuffers(stack.pointers(commands)), fence.get(0)), "vkQueueSubmit");
        check(vkWaitForFences(device, fence, true, Long.MAX_VALUE), "vkWaitForFences");
        vkDestroyFence(device, fence.get(0), null);
        vkFreeCommandBuffers(device, pool, commands);
    }

    private long shader(MemoryStack stack, String name) {
        byte[] code;
        try (InputStream in = getClass().getResourceAsStream("vulkan/" + name + ".spv")) {
            code = in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        ByteBuffer bytes = MemoryUtil.memAlloc(code.length);
        bytes.put(code).flip();
        LongBuffer module = stack.mallocLong(1);
        check(vkCreateShaderModule(device, VkShaderModuleCreateInfo.calloc(stack)
                .sType$Default().pCode(bytes), null, module), "vkCreateShaderModule " + name);
        return module.get(0);
    }

    // ---- compute

    private boolean compute() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long[] values = buffer(VALUES * 4, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            ByteBuffer mapped = map(values[1], VALUES * 4);
            for (int at = 0; at < VALUES; at++) {
                mapped.putInt(at * 4, at);
            }
            LongBuffer handle = stack.mallocLong(1);
            check(vkCreateDescriptorSetLayout(device, VkDescriptorSetLayoutCreateInfo
                    .calloc(stack).sType$Default().pBindings(VkDescriptorSetLayoutBinding
                            .calloc(1, stack).binding(0)
                            .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1)
                            .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT)), null, handle), "layout");
            long setLayout = handle.get(0);
            check(vkCreatePipelineLayout(device, VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType$Default().pSetLayouts(stack.longs(setLayout))
                    .pPushConstantRanges(VkPushConstantRange.calloc(1, stack)
                            .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT).size(4)), null, handle),
                    "pipeline layout");
            long layout = handle.get(0);
            check(vkCreateComputePipelines(device, VK_NULL_HANDLE, VkComputePipelineCreateInfo
                    .calloc(1, stack).sType$Default().layout(layout)
                    .stage(stage -> stage.sType$Default().stage(VK_SHADER_STAGE_COMPUTE_BIT)
                            .module(shader(stack, "fill.comp")).pName(stack.UTF8("main"))),
                    null, handle), "vkCreateComputePipelines");
            long pipeline = handle.get(0);
            long set = descriptorSet(stack, setLayout, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER);
            vkUpdateDescriptorSets(device, VkWriteDescriptorSet.calloc(1, stack).sType$Default()
                    .dstSet(set).dstBinding(0).descriptorCount(1)
                    .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .pBufferInfo(VkDescriptorBufferInfo.calloc(1, stack).buffer(values[0])
                            .range(VK_WHOLE_SIZE)), null);
            VkCommandBuffer commands = begin(stack);
            vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_COMPUTE, pipeline);
            vkCmdBindDescriptorSets(commands, VK_PIPELINE_BIND_POINT_COMPUTE, layout, 0,
                    stack.longs(set), null);
            vkCmdPushConstants(commands, layout, VK_SHADER_STAGE_COMPUTE_BIT, 0,
                    stack.ints(VALUES));
            vkCmdDispatch(commands, VALUES / 64, 1, 1);
            submitAndWait(stack, commands);
            for (int at = 0; at < VALUES; at++) {
                if (mapped.getInt(at * 4) != at * 6 + at % 3 + 1) {
                    return false;
                }
            }
            return true;
        }
    }

    private long descriptorSet(MemoryStack stack, long layout, int... types) {
        VkDescriptorPoolSize.Buffer sizes = VkDescriptorPoolSize.calloc(types.length, stack);
        for (int at = 0; at < types.length; at++) {
            sizes.get(at).type(types[at]).descriptorCount(1);
        }
        LongBuffer handle = stack.mallocLong(1);
        check(vkCreateDescriptorPool(device, VkDescriptorPoolCreateInfo.calloc(stack)
                .sType$Default().maxSets(1).pPoolSizes(sizes), null, handle), "pool");
        check(vkAllocateDescriptorSets(device, VkDescriptorSetAllocateInfo.calloc(stack)
                .sType$Default().descriptorPool(handle.get(0))
                .pSetLayouts(stack.longs(layout)), handle), "vkAllocateDescriptorSets");
        return handle.get(0);
    }

    // ---- drawing

    private final class Scene {
        final long[] vertices;
        final long[] indices;
        final long[] frame;
        final long[] texture;
        final long sampler;
        final long setLayout;
        final long layout;
        final long set;
        final long vertexShader;
        final long fragmentShader;
        final long[] color = image(SIZE, SIZE, VK_FORMAT_R8G8B8A8_UNORM,
                VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT);
        final long[] depth = image(SIZE, SIZE, VK_FORMAT_D32_SFLOAT,
                VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT);
        final long[] readback = buffer(SIZE * SIZE * 4, VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
        final ByteBuffer pixels = map(readback[1], SIZE * SIZE * 4);

        Scene() {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                float[] quad = {0, 0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 1, 1, 0, 1, 1};
                vertices = staged(stack, quad.length * 4, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT,
                        bytes -> bytes.asFloatBuffer().put(quad));
                indices = staged(stack, 12, VK_BUFFER_USAGE_INDEX_BUFFER_BIT,
                        bytes -> bytes.asShortBuffer().put(new short[] {0, 1, 2, 2, 1, 3}));
                frame = buffer(16, VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT,
                        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT
                                | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
                map(frame[1], 16).asFloatBuffer().put(new float[] {1, 2, 0, 0});
                texture = texture(stack);
                LongBuffer handle = stack.mallocLong(1);
                check(vkCreateSampler(device, VkSamplerCreateInfo.calloc(stack).sType$Default()
                        .magFilter(VK_FILTER_NEAREST).minFilter(VK_FILTER_NEAREST)
                        .addressModeU(VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                        .addressModeV(VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                        .maxLod(VK_LOD_CLAMP_NONE), null, handle), "vkCreateSampler");
                sampler = handle.get(0);
                VkDescriptorSetLayoutBinding.Buffer bindings =
                        VkDescriptorSetLayoutBinding.calloc(2, stack);
                bindings.get(0).binding(0).descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER)
                        .descriptorCount(1).stageFlags(VK_SHADER_STAGE_VERTEX_BIT);
                bindings.get(1).binding(1)
                        .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                        .descriptorCount(1).stageFlags(VK_SHADER_STAGE_FRAGMENT_BIT);
                check(vkCreateDescriptorSetLayout(device, VkDescriptorSetLayoutCreateInfo
                        .calloc(stack).sType$Default().pBindings(bindings), null, handle),
                        "layout");
                setLayout = handle.get(0);
                check(vkCreatePipelineLayout(device, VkPipelineLayoutCreateInfo.calloc(stack)
                        .sType$Default().pSetLayouts(stack.longs(setLayout))
                        .pPushConstantRanges(VkPushConstantRange.calloc(1, stack)
                                .stageFlags(VK_SHADER_STAGE_VERTEX_BIT
                                        | VK_SHADER_STAGE_FRAGMENT_BIT).size(32)), null,
                        handle), "pipeline layout");
                layout = handle.get(0);
                set = descriptorSet(stack, setLayout, VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER,
                        VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER);
                VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(2, stack);
                writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                        .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER)
                        .pBufferInfo(VkDescriptorBufferInfo.calloc(1, stack).buffer(frame[0])
                                .range(16));
                writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                        .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                        .pImageInfo(VkDescriptorImageInfo.calloc(1, stack).sampler(sampler)
                                .imageView(texture[1])
                                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL));
                vkUpdateDescriptorSets(device, writes, null);
                vertexShader = shader(stack, "scene.vert");
                fragmentShader = shader(stack, "scene.frag");
            }
        }

        private long[] staged(MemoryStack stack, int size, int usage,
                              java.util.function.Consumer<ByteBuffer> fill) {
            long[] staging = buffer(size, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            fill.accept(map(staging[1], size).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            vkUnmapMemory(device, staging[1]);
            long[] target = buffer(size, usage | VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                    VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
            VkCommandBuffer commands = begin(stack);
            vkCmdCopyBuffer(commands, staging[0], target[0], VkBufferCopy.calloc(1, stack)
                    .size(size));
            submitAndWait(stack, commands);
            return target;
        }

        // 2x2 texels: red, green on top; blue, white below
        private long[] texture(MemoryStack stack) {
            long[] staging = buffer(16, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            map(staging[1], 16).asIntBuffer().put(new int[] {0xFF0000FF, 0xFF00FF00,
                0xFFFF0000, 0xFFFFFFFF});
            long[] image = image(2, 2, VK_FORMAT_R8G8B8A8_UNORM,
                    VK_IMAGE_USAGE_SAMPLED_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT);
            VkCommandBuffer commands = begin(stack);
            vkCmdPipelineBarrier(commands, VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,
                    VK_PIPELINE_STAGE_TRANSFER_BIT, 0, null, null,
                    VkImageMemoryBarrier.calloc(1, stack).sType$Default()
                            .oldLayout(VK_IMAGE_LAYOUT_UNDEFINED)
                            .newLayout(VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL).image(image[0])
                            .subresourceRange(range -> range
                                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).levelCount(1)
                                    .layerCount(1)));
            vkCmdCopyBufferToImage(commands, staging[0], image[0],
                    VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VkBufferImageCopy.calloc(1, stack)
                            .imageSubresource(layers -> layers
                                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1))
                            .imageExtent(extent -> extent.set(2, 2, 1)));
            submitAndWait(stack, commands);
            return image;
        }

        long renderPass(MemoryStack stack, int format, boolean withDepth, int finalLayout) {
            VkAttachmentDescription.Buffer attachments =
                    VkAttachmentDescription.calloc(withDepth ? 2 : 1, stack);
            attachments.get(0).format(format).samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR).storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED).finalLayout(finalLayout);
            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS).colorAttachmentCount(1)
                    .pColorAttachments(VkAttachmentReference.calloc(1, stack).attachment(0)
                            .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL));
            if (withDepth) {
                attachments.get(1).format(VK_FORMAT_D32_SFLOAT).samples(VK_SAMPLE_COUNT_1_BIT)
                        .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR)
                        .storeOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                        .stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                        .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                        .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED)
                        .finalLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);
                subpass.pDepthStencilAttachment(VkAttachmentReference.calloc(stack)
                        .attachment(1).layout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL));
            }
            LongBuffer handle = stack.mallocLong(1);
            check(vkCreateRenderPass(device, VkRenderPassCreateInfo.calloc(stack)
                    .sType$Default().pAttachments(attachments).pSubpasses(subpass), null,
                    handle), "vkCreateRenderPass");
            return handle.get(0);
        }

        long pipeline(MemoryStack stack, long renderPass, int dynamicFormat, boolean withDepth) {
            return pipeline(stack, renderPass, dynamicFormat, withDepth, VK_SAMPLE_COUNT_1_BIT);
        }

        long pipeline(MemoryStack stack, long renderPass, int dynamicFormat, boolean withDepth,
                      int samples) {
            VkPipelineShaderStageCreateInfo.Buffer stages =
                    VkPipelineShaderStageCreateInfo.calloc(2, stack);
            stages.get(0).sType$Default().stage(VK_SHADER_STAGE_VERTEX_BIT)
                    .module(vertexShader).pName(stack.UTF8("main"));
            stages.get(1).sType$Default().stage(VK_SHADER_STAGE_FRAGMENT_BIT)
                    .module(fragmentShader).pName(stack.UTF8("main"));
            VkVertexInputAttributeDescription.Buffer attributes =
                    VkVertexInputAttributeDescription.calloc(2, stack);
            attributes.get(0).location(0).binding(0).format(VK_FORMAT_R32G32B32_SFLOAT);
            attributes.get(1).location(1).binding(0).format(VK_FORMAT_R32G32_SFLOAT)
                    .offset(12);
            VkGraphicsPipelineCreateInfo.Buffer info = VkGraphicsPipelineCreateInfo
                    .calloc(1, stack).sType$Default()
                    .pStages(stages)
                    .pVertexInputState(VkPipelineVertexInputStateCreateInfo.calloc(stack)
                            .sType$Default()
                            .pVertexBindingDescriptions(VkVertexInputBindingDescription
                                    .calloc(1, stack).binding(0).stride(20)
                                    .inputRate(VK_VERTEX_INPUT_RATE_VERTEX))
                            .pVertexAttributeDescriptions(attributes))
                    .pInputAssemblyState(VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                            .sType$Default().topology(VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST))
                    .pViewportState(VkPipelineViewportStateCreateInfo.calloc(stack)
                            .sType$Default().viewportCount(1).scissorCount(1))
                    .pRasterizationState(VkPipelineRasterizationStateCreateInfo.calloc(stack)
                            .sType$Default().polygonMode(VK_POLYGON_MODE_FILL)
                            .cullMode(VK_CULL_MODE_NONE).frontFace(VK_FRONT_FACE_CLOCKWISE)
                            .lineWidth(1))
                    .pMultisampleState(VkPipelineMultisampleStateCreateInfo.calloc(stack)
                            .sType$Default().rasterizationSamples(samples))
                    .pColorBlendState(VkPipelineColorBlendStateCreateInfo.calloc(stack)
                            .sType$Default().pAttachments(VkPipelineColorBlendAttachmentState
                                    .calloc(1, stack).colorWriteMask(0xF)))
                    .pDynamicState(VkPipelineDynamicStateCreateInfo.calloc(stack)
                            .sType$Default().pDynamicStates(stack.ints(
                                    VK_DYNAMIC_STATE_VIEWPORT, VK_DYNAMIC_STATE_SCISSOR)))
                    .layout(layout).renderPass(renderPass);
            if (withDepth) {
                info.pDepthStencilState(VkPipelineDepthStencilStateCreateInfo.calloc(stack)
                        .sType$Default().depthTestEnable(true).depthWriteEnable(true)
                        .depthCompareOp(VK_COMPARE_OP_LESS));
            }
            if (renderPass == VK_NULL_HANDLE) {
                info.pNext(VkPipelineRenderingCreateInfo.calloc(stack).sType$Default()
                        .colorAttachmentCount(1).pColorAttachmentFormats(stack.ints(
                                dynamicFormat)));
            }
            LongBuffer handle = stack.mallocLong(1);
            check(vkCreateGraphicsPipelines(device, VK_NULL_HANDLE, info, null, handle),
                    "vkCreateGraphicsPipelines");
            return handle.get(0);
        }

        // the textured quad on the left, yellow on the right, a far magenta behind it and a
        // near cyan over its lower corner
        void scene(MemoryStack stack, VkCommandBuffer commands, long pipeline, int width,
                   int height, boolean withDepth) {
            vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            vkCmdSetViewport(commands, 0, VkViewport.calloc(1, stack).width(width)
                    .height(height).maxDepth(1));
            vkCmdSetScissor(commands, 0, VkRect2D.calloc(1, stack)
                    .extent(extent -> extent.set(width, height)));
            vkCmdBindVertexBuffers(commands, 0, stack.longs(vertices[0]), stack.longs(0));
            vkCmdBindIndexBuffer(commands, indices[0], 0, VK_INDEX_TYPE_UINT16);
            vkCmdBindDescriptorSets(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, layout, 0,
                    stack.longs(set), null);
            quad(stack, commands, -1, -1, 0.5f, 0, 0, 0, 0);
            quad(stack, commands, 0, -1, 0.5f, 1, 1, 0, 1);
            if (withDepth) {
                quad(stack, commands, 0, -1, 0.8f, 1, 0, 1, 1);
                quad(stack, commands, 0.5f, 0, 0.2f, 0, 1, 1, 1);
            }
        }

        private void quad(MemoryStack stack, VkCommandBuffer commands, float x, float y,
                          float z, float red, float green, float blue, float alpha) {
            vkCmdPushConstants(commands, layout, VK_SHADER_STAGE_VERTEX_BIT
                    | VK_SHADER_STAGE_FRAGMENT_BIT, 0, stack.floats(x, y, z, 0, red, green, blue,
                    alpha));
            vkCmdDrawIndexed(commands, 6, 1, 0, 0, 0);
        }

        private void copyOut(MemoryStack stack, VkCommandBuffer commands, long image,
                             int width) {
            vkCmdCopyImageToBuffer(commands, image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    readback[0], VkBufferImageCopy.calloc(1, stack)
                            .imageSubresource(layers -> layers
                                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1))
                            .imageExtent(extent -> extent.set(width, width, 1)));
        }

        private boolean pixel(int x, int y, int width, int red, int green, int blue) {
            int at = (y * width + x) * 4;
            return Math.abs((pixels.get(at) & 0xFF) - red) < 8
                    && Math.abs((pixels.get(at + 1) & 0xFF) - green) < 8
                    && Math.abs((pixels.get(at + 2) & 0xFF) - blue) < 8;
        }

        boolean cleared;
        boolean occluded;

        boolean offscreen() {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                long renderPass = renderPass(stack, VK_FORMAT_R8G8B8A8_UNORM, true,
                        VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
                long pipeline = pipeline(stack, renderPass, 0, true);
                LongBuffer handle = stack.mallocLong(1);
                check(vkCreateFramebuffer(device, VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default().renderPass(renderPass)
                        .pAttachments(stack.longs(color[1], depth[1])).width(SIZE).height(SIZE)
                        .layers(1), null, handle), "vkCreateFramebuffer");
                VkClearValue.Buffer clears = VkClearValue.calloc(2, stack);
                clears.get(0).color().float32(0, 0.1f).float32(1, 0.2f).float32(2, 0.3f)
                        .float32(3, 1);
                clears.get(1).depthStencil().depth(1);
                long framebuffer = handle.get(0);
                check(vkCreateQueryPool(device, VkQueryPoolCreateInfo.calloc(stack)
                        .sType$Default().queryType(VK_QUERY_TYPE_OCCLUSION).queryCount(1), null,
                        handle), "vkCreateQueryPool");
                long queries = handle.get(0);
                VkCommandBuffer commands = begin(stack);
                vkCmdResetQueryPool(commands, queries, 0, 1);
                vkCmdBeginRenderPass(commands, VkRenderPassBeginInfo.calloc(stack)
                        .sType$Default().renderPass(renderPass).framebuffer(framebuffer)
                        .renderArea(area -> area.extent().set(SIZE, SIZE)).pClearValues(clears),
                        VK_SUBPASS_CONTENTS_INLINE);
                vkCmdBeginQuery(commands, queries, 0, 0);
                scene(stack, commands, pipeline, SIZE, SIZE, true);
                vkCmdEndQuery(commands, queries, 0);
                VkClearAttachment.Buffer clear = VkClearAttachment.calloc(1, stack)
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).colorAttachment(0);
                clear.clearValue().color().float32(0, 0).float32(1, 1).float32(2, 0)
                        .float32(3, 1);
                vkCmdClearAttachments(commands, clear, VkClearRect.calloc(1, stack)
                        .rect(rect -> rect.extent().set(4, 4)).layerCount(1));
                vkCmdEndRenderPass(commands);
                copyOut(stack, commands, color[0], SIZE);
                submitAndWait(stack, commands);
                LongBuffer samples = stack.mallocLong(1);
                occluded = vkGetQueryPoolResults(device, queries, 0, 1, samples, 8,
                        VK_QUERY_RESULT_64_BIT | VK_QUERY_RESULT_WAIT_BIT) == VK_SUCCESS
                        && samples.get(0) > 0;
                cleared = pixel(2, 2, SIZE, 0, 255, 0) && pixel(6, 6, SIZE, 255, 0, 0);
                return pixel(8, 8, SIZE, 255, 0, 0) && pixel(24, 8, SIZE, 0, 255, 0)
                        && pixel(8, 56, SIZE, 0, 0, 255) && pixel(24, 56, SIZE, 255, 255, 255)
                        && pixel(40, 16, SIZE, 255, 255, 0) && pixel(56, 56, SIZE, 0, 255, 255);
            }
        }

        boolean dynamic() {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                long pipeline = pipeline(stack, VK_NULL_HANDLE, VK_FORMAT_R8G8B8A8_UNORM, false);
                VkCommandBuffer commands = begin(stack);
                VkRenderingAttachmentInfo.Buffer attachment = VkRenderingAttachmentInfo
                        .calloc(1, stack).sType$Default().imageView(color[1])
                        .imageLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                        .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR)
                        .storeOp(VK_ATTACHMENT_STORE_OP_STORE);
                attachment.clearValue().color().float32(0, 0).float32(1, 0).float32(2, 1)
                        .float32(3, 1);
                vkCmdBeginRendering(commands, VkRenderingInfo.calloc(stack).sType$Default()
                        .renderArea(area -> area.extent().set(SIZE, SIZE)).layerCount(1)
                        .pColorAttachments(attachment));
                vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
                vkCmdSetViewport(commands, 0, VkViewport.calloc(1, stack).width(SIZE)
                        .height(SIZE).maxDepth(1));
                vkCmdSetScissor(commands, 0, VkRect2D.calloc(1, stack)
                        .extent(extent -> extent.set(SIZE, SIZE)));
                vkCmdBindVertexBuffers(commands, 0, stack.longs(vertices[0]), stack.longs(0));
                vkCmdBindIndexBuffer(commands, indices[0], 0, VK_INDEX_TYPE_UINT16);
                vkCmdBindDescriptorSets(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, layout, 0,
                        stack.longs(set), null);
                quad(stack, commands, -1, -1, 0.5f, 1, 1, 0, 1);
                vkCmdEndRendering(commands);
                copyOut(stack, commands, color[0], SIZE);
                submitAndWait(stack, commands);
                return pixel(8, 32, SIZE, 255, 255, 0) && pixel(48, 32, SIZE, 0, 0, 255);
            }
        }

        boolean multisample() {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                long[] many = image(SIZE, SIZE, VK_FORMAT_R8G8B8A8_UNORM,
                        VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT, VK_SAMPLE_COUNT_4_BIT);
                VkAttachmentDescription.Buffer attachments =
                        VkAttachmentDescription.calloc(2, stack);
                attachments.get(0).format(VK_FORMAT_R8G8B8A8_UNORM).samples(VK_SAMPLE_COUNT_4_BIT)
                        .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR)
                        .storeOp(VK_ATTACHMENT_STORE_OP_DONT_CARE)
                        .finalLayout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
                attachments.get(1).format(VK_FORMAT_R8G8B8A8_UNORM).samples(VK_SAMPLE_COUNT_1_BIT)
                        .loadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                        .storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                        .finalLayout(VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
                VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                        .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                        .colorAttachmentCount(1)
                        .pColorAttachments(VkAttachmentReference.calloc(1, stack).attachment(0)
                                .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL))
                        .pResolveAttachments(VkAttachmentReference.calloc(1, stack).attachment(1)
                                .layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL));
                LongBuffer handle = stack.mallocLong(1);
                check(vkCreateRenderPass(device, VkRenderPassCreateInfo.calloc(stack)
                        .sType$Default().pAttachments(attachments).pSubpasses(subpass), null,
                        handle), "vkCreateRenderPass");
                long renderPass = handle.get(0);
                long pipeline = pipeline(stack, renderPass, 0, false, VK_SAMPLE_COUNT_4_BIT);
                check(vkCreateFramebuffer(device, VkFramebufferCreateInfo.calloc(stack)
                        .sType$Default().renderPass(renderPass)
                        .pAttachments(stack.longs(many[1], color[1])).width(SIZE).height(SIZE)
                        .layers(1), null, handle), "vkCreateFramebuffer");
                VkClearValue.Buffer clears = VkClearValue.calloc(2, stack);
                clears.get(0).color().float32(0, 0).float32(1, 0).float32(2, 1).float32(3, 1);
                VkCommandBuffer commands = begin(stack);
                vkCmdBeginRenderPass(commands, VkRenderPassBeginInfo.calloc(stack)
                        .sType$Default().renderPass(renderPass).framebuffer(handle.get(0))
                        .renderArea(area -> area.extent().set(SIZE, SIZE)).pClearValues(clears),
                        VK_SUBPASS_CONTENTS_INLINE);
                vkCmdBindPipeline(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
                vkCmdSetViewport(commands, 0, VkViewport.calloc(1, stack).width(SIZE)
                        .height(SIZE).maxDepth(1));
                vkCmdSetScissor(commands, 0, VkRect2D.calloc(1, stack)
                        .extent(extent -> extent.set(SIZE, SIZE)));
                vkCmdBindVertexBuffers(commands, 0, stack.longs(vertices[0]), stack.longs(0));
                vkCmdBindIndexBuffer(commands, indices[0], 0, VK_INDEX_TYPE_UINT16);
                vkCmdBindDescriptorSets(commands, VK_PIPELINE_BIND_POINT_GRAPHICS, layout, 0,
                        stack.longs(set), null);
                quad(stack, commands, -1, -1, 0.5f, 1, 1, 0, 1);
                vkCmdEndRenderPass(commands);
                copyOut(stack, commands, color[0], SIZE);
                submitAndWait(stack, commands);
                return pixel(8, 32, SIZE, 255, 255, 0) && pixel(48, 32, SIZE, 0, 0, 255);
            }
        }

        boolean blit() {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                long[] small = image(SMALL, SMALL, VK_FORMAT_R8G8B8A8_UNORM,
                        VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT);
                VkCommandBuffer commands = begin(stack);
                VkImageBlit.Buffer region = VkImageBlit.calloc(1, stack)
                        .srcSubresource(layers -> layers.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                                .layerCount(1))
                        .dstSubresource(layers -> layers.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                                .layerCount(1));
                region.srcOffsets(1).set(SIZE, SIZE, 1);
                region.dstOffsets(1).set(SMALL, SMALL, 1);
                vkCmdBlitImage(commands, color[0], VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                        small[0], VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region,
                        VK_FILTER_LINEAR);
                copyOut(stack, commands, small[0], SMALL);
                submitAndWait(stack, commands);
                return pixel(2, 8, SMALL, 255, 255, 0) && pixel(13, 8, SMALL, 0, 0, 255);
            }
        }

        void present(VkInstance instance, VkPhysicalDevice physical, long window) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                LongBuffer handle = stack.mallocLong(1);
                check(glfwCreateWindowSurface(instance, window, null, handle),
                        "glfwCreateWindowSurface");
                long surface = handle.get(0);
                VkSurfaceCapabilitiesKHR capabilities = VkSurfaceCapabilitiesKHR.calloc(stack);
                vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physical, surface, capabilities);
                IntBuffer count = stack.ints(1);
                VkSurfaceFormatKHR.Buffer formats = VkSurfaceFormatKHR.calloc(1, stack);
                vkGetPhysicalDeviceSurfaceFormatsKHR(physical, surface, count, formats);
                int format = formats.get(0).format();
                int width = capabilities.currentExtent().width();
                int height = capabilities.currentExtent().height();
                check(vkCreateSwapchainKHR(device, VkSwapchainCreateInfoKHR.calloc(stack)
                        .sType$Default().surface(surface).minImageCount(2).imageFormat(format)
                        .imageColorSpace(formats.get(0).colorSpace())
                        .imageExtent(extent -> extent.set(width, height)).imageArrayLayers(1)
                        .imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT)
                        .imageSharingMode(VK_SHARING_MODE_EXCLUSIVE)
                        .preTransform(capabilities.currentTransform())
                        .compositeAlpha(VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR)
                        .presentMode(VK_PRESENT_MODE_FIFO_KHR).clipped(true), null, handle),
                        "vkCreateSwapchainKHR");
                long swapchain = handle.get(0);
                vkGetSwapchainImagesKHR(device, swapchain, count, null);
                LongBuffer images = stack.mallocLong(count.get(0));
                vkGetSwapchainImagesKHR(device, swapchain, count, images);
                long renderPass = renderPass(stack, format, false, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
                long pipeline = pipeline(stack, renderPass, 0, false);
                long[] framebuffers = new long[images.remaining()];
                for (int at = 0; at < framebuffers.length; at++) {
                    check(vkCreateImageView(device, VkImageViewCreateInfo.calloc(stack)
                            .sType$Default().image(images.get(at))
                            .viewType(VK_IMAGE_VIEW_TYPE_2D).format(format)
                            .subresourceRange(range -> range
                                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).levelCount(1)
                                    .layerCount(1)), null, handle), "vkCreateImageView");
                    long view = handle.get(0);
                    check(vkCreateFramebuffer(device, VkFramebufferCreateInfo.calloc(stack)
                            .sType$Default().renderPass(renderPass)
                            .pAttachments(stack.longs(view)).width(width).height(height)
                            .layers(1), null, handle), "vkCreateFramebuffer");
                    framebuffers[at] = handle.get(0);
                }
                PointerBuffer buffers = stack.mallocPointer(1);
                vkAllocateCommandBuffers(device, VkCommandBufferAllocateInfo.calloc(stack)
                        .sType$Default().commandPool(pool)
                        .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY).commandBufferCount(1), buffers);
                VkCommandBuffer commands = new VkCommandBuffer(buffers.get(0), device);
                vkCreateFence(device, VkFenceCreateInfo.calloc(stack).sType$Default()
                        .flags(VK_FENCE_CREATE_SIGNALED_BIT), null, handle);
                long fence = handle.get(0);
                IntBuffer index = stack.mallocInt(1);
                long end = System.nanoTime() + SECONDS * 1_000_000_000L;
                int frames = 0;
                VkClearValue.Buffer clears = VkClearValue.calloc(1, stack);
                clears.get(0).color().float32(0, 0.1f).float32(1, 0.2f).float32(2, 0.3f)
                        .float32(3, 1);
                while (System.nanoTime() < end && !glfwWindowShouldClose(window)) {
                    stack.push();
                    vkWaitForFences(device, stack.longs(fence), true, Long.MAX_VALUE);
                    vkResetFences(device, stack.longs(fence));
                    vkAcquireNextImageKHR(device, swapchain, Long.MAX_VALUE, VK_NULL_HANDLE,
                            VK_NULL_HANDLE, index);
                    vkResetCommandBuffer(commands, 0);
                    vkBeginCommandBuffer(commands, VkCommandBufferBeginInfo.calloc(stack)
                            .sType$Default());
                    vkCmdBeginRenderPass(commands, VkRenderPassBeginInfo.calloc(stack)
                            .sType$Default().renderPass(renderPass)
                            .framebuffer(framebuffers[index.get(0)])
                            .renderArea(area -> area.extent().set(width, height))
                            .pClearValues(clears), VK_SUBPASS_CONTENTS_INLINE);
                    scene(stack, commands, pipeline, width, height, false);
                    vkCmdEndRenderPass(commands);
                    vkEndCommandBuffer(commands);
                    vkQueueSubmit(queue, VkSubmitInfo.calloc(1, stack).sType$Default()
                            .pCommandBuffers(stack.pointers(commands)), fence);
                    vkQueuePresentKHR(queue, VkPresentInfoKHR.calloc(stack).sType$Default()
                            .swapchainCount(1).pSwapchains(stack.longs(swapchain))
                            .pImageIndices(index));
                    glfwPollEvents();
                    frames++;
                    stack.pop();
                }
                console.info("vulkan: presented " + (frames > 0));
                vkDeviceWaitIdle(device);
                vkDestroySwapchainKHR(device, swapchain, null);
                vkDestroySurfaceKHR(instance, surface, null);
            }
        }
    }
}
