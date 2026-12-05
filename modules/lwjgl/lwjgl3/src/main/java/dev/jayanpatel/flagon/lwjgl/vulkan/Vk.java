package dev.jayanpatel.flagon.lwjgl.vulkan;

import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.get;
import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.map;
import static org.lwjgl.vulkan.VK10.*;

import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Allocation;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Attachment;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Binding;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.BufferObject;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.CommandPool;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Descriptor;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.DescriptorSet;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Event;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Fence;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Framebuffer;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Image;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.ImageView;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Layout;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Pool;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.QueryPool;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.RenderPass;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Semaphore;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.SetLayout;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.ShaderModule;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Subpass;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Surface;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Swapchain;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.ShaderException;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkAcquireNextImageInfoKHR;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkAttachmentDescription;
import org.lwjgl.vulkan.VkAttachmentDescription2;
import org.lwjgl.vulkan.VkAttachmentReference;
import org.lwjgl.vulkan.VkAttachmentReference2;
import org.lwjgl.vulkan.VkBindBufferMemoryInfo;
import org.lwjgl.vulkan.VkBindImageMemoryInfo;
import org.lwjgl.vulkan.VkBindSparseInfo;
import org.lwjgl.vulkan.VkBlitImageInfo2;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkBufferCopy2;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkBufferDeviceAddressInfo;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkBufferImageCopy2;
import org.lwjgl.vulkan.VkBufferMemoryBarrier;
import org.lwjgl.vulkan.VkBufferMemoryRequirementsInfo2;
import org.lwjgl.vulkan.VkBufferViewCreateInfo;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearColorValue;
import org.lwjgl.vulkan.VkClearDepthStencilValue;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkComponentMapping;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkCopyBufferInfo2;
import org.lwjgl.vulkan.VkCopyBufferToImageInfo2;
import org.lwjgl.vulkan.VkCopyDescriptorSet;
import org.lwjgl.vulkan.VkCopyImageInfo2;
import org.lwjgl.vulkan.VkCopyImageToBufferInfo2;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutSupport;
import org.lwjgl.vulkan.VkDescriptorUpdateTemplateCreateInfo;
import org.lwjgl.vulkan.VkDescriptorUpdateTemplateEntry;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceBufferMemoryRequirements;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceGroupPresentCapabilitiesKHR;
import org.lwjgl.vulkan.VkDeviceImageMemoryRequirements;
import org.lwjgl.vulkan.VkDeviceMemoryOpaqueCaptureAddressInfo;
import org.lwjgl.vulkan.VkDeviceQueueInfo2;
import org.lwjgl.vulkan.VkEventCreateInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkExtent2D;
import org.lwjgl.vulkan.VkExtent3D;
import org.lwjgl.vulkan.VkExternalBufferProperties;
import org.lwjgl.vulkan.VkExternalFenceProperties;
import org.lwjgl.vulkan.VkExternalSemaphoreProperties;
import org.lwjgl.vulkan.VkFenceCreateInfo;
import org.lwjgl.vulkan.VkFormatProperties;
import org.lwjgl.vulkan.VkFormatProperties2;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageBlit2;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkImageCopy2;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageFormatProperties;
import org.lwjgl.vulkan.VkImageFormatProperties2;
import org.lwjgl.vulkan.VkImageMemoryBarrier;
import org.lwjgl.vulkan.VkImageMemoryRequirementsInfo2;
import org.lwjgl.vulkan.VkImageResolve;
import org.lwjgl.vulkan.VkImageResolve2;
import org.lwjgl.vulkan.VkImageSparseMemoryRequirementsInfo2;
import org.lwjgl.vulkan.VkImageSubresource;
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkLayerProperties;
import org.lwjgl.vulkan.VkMappedMemoryRange;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryBarrier;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkMemoryRequirements2;
import org.lwjgl.vulkan.VkOffset3D;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceExternalBufferInfo;
import org.lwjgl.vulkan.VkPhysicalDeviceExternalFenceInfo;
import org.lwjgl.vulkan.VkPhysicalDeviceExternalSemaphoreInfo;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceGroupProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceImageFormatInfo2;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceSparseImageFormatInfo2;
import org.lwjgl.vulkan.VkPhysicalDeviceToolProperties;
import org.lwjgl.vulkan.VkPipelineCacheCreateInfo;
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
import org.lwjgl.vulkan.VkPrivateDataSlotCreateInfo;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkQueryPoolCreateInfo;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.lwjgl.vulkan.VkQueueFamilyProperties2;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassAttachmentBeginInfo;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo;
import org.lwjgl.vulkan.VkRenderPassCreateInfo2;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkResolveImageInfo2;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkSamplerYcbcrConversionCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreSignalInfo;
import org.lwjgl.vulkan.VkSemaphoreSubmitInfo;
import org.lwjgl.vulkan.VkSemaphoreTypeCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreWaitInfo;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;
import org.lwjgl.vulkan.VkSparseImageFormatProperties;
import org.lwjgl.vulkan.VkSparseImageFormatProperties2;
import org.lwjgl.vulkan.VkSparseImageMemoryRequirements;
import org.lwjgl.vulkan.VkSparseImageMemoryRequirements2;
import org.lwjgl.vulkan.VkSpecializationInfo;
import org.lwjgl.vulkan.VkSpecializationMapEntry;
import org.lwjgl.vulkan.VkStencilOpState;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.lwjgl.vulkan.VkSubpassBeginInfo;
import org.lwjgl.vulkan.VkSubpassDescription;
import org.lwjgl.vulkan.VkSubpassDescription2;
import org.lwjgl.vulkan.VkSubpassEndInfo;
import org.lwjgl.vulkan.VkSubresourceLayout;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkTimelineSemaphoreSubmitInfo;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

// the vulkan calls: the generated VK10 to VK13 and KHR classes land here
public final class Vk {
    static final Set<String> INSTANCE_EXTENSIONS = Set.of("VK_KHR_surface",
            "VK_KHR_get_physical_device_properties2", "VK_KHR_portability_enumeration");
    static final Set<String> DEVICE_EXTENSIONS = Set.of("VK_KHR_swapchain");

    private static final Map<String, Long> PRIVATE_DATA = new HashMap<>();
    private static boolean warnedSwizzle;

    private Vk() {
    }

    private record Instance(WebGpu gpu) {
    }

    private record Physical(WebGpu gpu) {
    }

    private record DeviceQueue(Device device) {
    }

    // ---- plumbing

    private static WebGpu webgpu() {
        return Platforms.get().webgpu();
    }

    // calls of their own types, as some pause the green thread
    private interface Call {
        int getAsInt();
    }

    private interface Action {
        void run();
    }

    private static int guard(Call call) {
        try {
            return call.getAsInt();
        } catch (VulkanException e) {
            report(e.getMessage());
            return e.result;
        } catch (ShaderException e) {
            report(e.getMessage());
            return VK_ERROR_UNKNOWN;
        }
    }

    private static void guard(Action call) {
        try {
            call.run();
        } catch (VulkanException | ShaderException e) {
            report(e.getMessage());
        }
    }

    private static void report(String message) {
        Platforms.get().console().warn("vulkan: " + message);
    }

    private static Device device(VkDevice device) {
        return get(device.address(), Device.class);
    }

    private static Device device(VkQueue queue) {
        return get(queue.address(), DeviceQueue.class).device();
    }

    private static CommandBuffer commands(VkCommandBuffer buffer) {
        return get(buffer.address(), CommandBuffer.class);
    }

    private static WebGpu gpu(VkPhysicalDevice physical) {
        return get(physical.address(), Physical.class).gpu();
    }

    private static int created(Object object, LongBuffer handle) {
        handle.put(handle.position(), Resources.add(object));
        return VK_SUCCESS;
    }

    private static void destroy(long handle) {
        Resources.remove(handle);
    }

    // the struct in a pNext chain with this type, or 0
    private static long find(long next, int type) {
        while (next != MemoryUtil.NULL) {
            ByteBuffer header = Memory.at(next, 16);
            if (header.getInt(0) == type) {
                return next;
            }
            next = header.getLong(8);
        }
        return MemoryUtil.NULL;
    }

    private static int count(IntBuffer count, int total, Call fill) {
        int at = count.position();
        if (fill == null) {
            count.put(at, total);
            return VK_SUCCESS;
        }
        int written = Math.min(count.get(at), total);
        count.put(at, written);
        fill.getAsInt();
        return written < total ? VK_INCOMPLETE : VK_SUCCESS;
    }

    private static int extensions(Set<String> names, IntBuffer count,
                                  VkExtensionProperties.Buffer properties) {
        List<String> sorted = new ArrayList<>(names);
        java.util.Collections.sort(sorted);
        return count(count, sorted.size(), properties == null ? null : () -> {
            for (int at = 0; at < count.get(count.position()); at++) {
                VkExtensionProperties property = properties.get(properties.position() + at);
                ByteBuffer bytes = Memory.at(property.address(), VkExtensionProperties.SIZEOF);
                Properties.name(bytes, VkExtensionProperties.EXTENSIONNAME, sorted.get(at), 256);
                bytes.putInt(VkExtensionProperties.SPECVERSION, 1);
            }
            return 0;
        });
    }

    // ---- versions

    public static int VK_MAKE_API_VERSION(int variant, int major, int minor, int patch) {
        return (variant << 29) | (major << 22) | (minor << 12) | patch;
    }

    public static int VK_API_VERSION_VARIANT(int version) {
        return version >>> 29;
    }

    public static int VK_API_VERSION_MAJOR(int version) {
        return (version >>> 22) & 0x7F;
    }

    public static int VK_API_VERSION_MINOR(int version) {
        return (version >>> 12) & 0x3FF;
    }

    public static int VK_API_VERSION_PATCH(int version) {
        return version & 0xFFF;
    }

    public static int VK_MAKE_VERSION(int major, int minor, int patch) {
        return (major << 22) | (minor << 12) | patch;
    }

    public static int VK_VERSION_MAJOR(int version) {
        return version >>> 22;
    }

    public static int VK_VERSION_MINOR(int version) {
        return (version >>> 12) & 0x3FF;
    }

    public static int VK_VERSION_PATCH(int version) {
        return version & 0xFFF;
    }

    public static int vkEnumerateInstanceVersion(IntBuffer version) {
        version.put(version.position(), Properties.API_VERSION);
        return VK_SUCCESS;
    }

    // ---- instance

    public static int vkCreateInstance(VkInstanceCreateInfo info, VkAllocationCallbacks allocator,
                                       PointerBuffer instance) {
        instance.put(instance.position(), VK_NULL_HANDLE);
        WebGpu gpu = webgpu();
        if (gpu == null) {
            return VK_ERROR_INCOMPATIBLE_DRIVER;
        }
        if (info.enabledLayerCount() > 0) {
            return VK_ERROR_LAYER_NOT_PRESENT;
        }
        PointerBuffer names = info.ppEnabledExtensionNames();
        for (int at = 0; names != null && at < names.remaining(); at++) {
            if (!INSTANCE_EXTENSIONS.contains(MemoryUtil.memUTF8(names.get(names.position()
                    + at)))) {
                return VK_ERROR_EXTENSION_NOT_PRESENT;
            }
        }
        instance.put(instance.position(), Resources.add(new Instance(gpu)));
        return VK_SUCCESS;
    }

    public static void vkDestroyInstance(VkInstance instance, VkAllocationCallbacks allocator) {
        if (instance != null) {
            destroy(instance.address());
        }
    }

    public static int vkEnumerateInstanceExtensionProperties(CharSequence layer, IntBuffer count,
            VkExtensionProperties.Buffer properties) {
        if (layer != null) {
            count.put(count.position(), 0);
            return VK_ERROR_LAYER_NOT_PRESENT;
        }
        return extensions(webgpu() == null ? Set.of() : INSTANCE_EXTENSIONS, count, properties);
    }

    public static int vkEnumerateInstanceLayerProperties(IntBuffer count,
                                                         VkLayerProperties.Buffer properties) {
        count.put(count.position(), 0);
        return VK_SUCCESS;
    }

    public static long vkGetInstanceProcAddr(VkInstance instance, CharSequence name) {
        return MemoryUtil.NULL;
    }

    public static long vkGetDeviceProcAddr(VkDevice device, CharSequence name) {
        return MemoryUtil.NULL;
    }

    public static int vkEnumeratePhysicalDevices(VkInstance instance, IntBuffer count,
                                                 PointerBuffer devices) {
        Instance owner = get(instance.address(), Instance.class);
        return count(count, 1, devices == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                devices.put(devices.position(), Resources.add(new Physical(owner.gpu())));
            }
            return 0;
        });
    }

    public static int vkEnumeratePhysicalDeviceGroups(VkInstance instance, IntBuffer count,
            VkPhysicalDeviceGroupProperties.Buffer groups) {
        Instance owner = get(instance.address(), Instance.class);
        return count(count, 1, groups == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                VkPhysicalDeviceGroupProperties group = groups.get(groups.position());
                ByteBuffer bytes = Memory.at(group.address(),
                        VkPhysicalDeviceGroupProperties.SIZEOF);
                bytes.putInt(VkPhysicalDeviceGroupProperties.PHYSICALDEVICECOUNT, 1);
                bytes.putLong(VkPhysicalDeviceGroupProperties.PHYSICALDEVICES,
                        Resources.add(new Physical(owner.gpu())));
            }
            return 0;
        });
    }

    // ---- physical device

    public static void vkGetPhysicalDeviceProperties(VkPhysicalDevice physical,
                                                     VkPhysicalDeviceProperties properties) {
        Properties.properties(gpu(physical), properties);
    }

    public static void vkGetPhysicalDeviceProperties2(VkPhysicalDevice physical,
                                                      VkPhysicalDeviceProperties2 properties) {
        Properties.properties(gpu(physical), properties.properties());
        Properties.chain(gpu(physical), properties.pNext());
    }

    public static void vkGetPhysicalDeviceFeatures(VkPhysicalDevice physical,
                                                   VkPhysicalDeviceFeatures features) {
        Properties.features(gpu(physical), features);
    }

    public static void vkGetPhysicalDeviceFeatures2(VkPhysicalDevice physical,
                                                    VkPhysicalDeviceFeatures2 features) {
        Properties.features(gpu(physical), features.features());
        Properties.chain(gpu(physical), features.pNext());
    }

    public static void vkGetPhysicalDeviceQueueFamilyProperties(VkPhysicalDevice physical,
            IntBuffer count, VkQueueFamilyProperties.Buffer properties) {
        count(count, 1, properties == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                Properties.queueFamily(properties.get(properties.position()));
            }
            return 0;
        });
    }

    public static void vkGetPhysicalDeviceQueueFamilyProperties2(VkPhysicalDevice physical,
            IntBuffer count, VkQueueFamilyProperties2.Buffer properties) {
        count(count, 1, properties == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                Properties.queueFamily(properties.get(properties.position())
                        .queueFamilyProperties());
            }
            return 0;
        });
    }

    public static void vkGetPhysicalDeviceMemoryProperties(VkPhysicalDevice physical,
            VkPhysicalDeviceMemoryProperties properties) {
        Properties.memory(properties);
    }

    public static void vkGetPhysicalDeviceMemoryProperties2(VkPhysicalDevice physical,
            VkPhysicalDeviceMemoryProperties2 properties) {
        Properties.memory(properties.memoryProperties());
    }

    public static void vkGetPhysicalDeviceFormatProperties(VkPhysicalDevice physical, int format,
                                                           VkFormatProperties properties) {
        Properties.format(gpu(physical), format, properties);
    }

    public static void vkGetPhysicalDeviceFormatProperties2(VkPhysicalDevice physical, int format,
                                                            VkFormatProperties2 properties) {
        Properties.format(gpu(physical), format, properties.formatProperties());
    }

    public static int vkGetPhysicalDeviceImageFormatProperties(VkPhysicalDevice physical,
            int format, int type, int tiling, int usage, int flags,
            VkImageFormatProperties properties) {
        return Properties.imageFormat(gpu(physical), format, type, usage, flags, properties);
    }

    public static int vkGetPhysicalDeviceImageFormatProperties2(VkPhysicalDevice physical,
            VkPhysicalDeviceImageFormatInfo2 info, VkImageFormatProperties2 properties) {
        return Properties.imageFormat(gpu(physical), info.format(), info.type(), info.usage(),
                info.flags(), properties.imageFormatProperties());
    }

    public static void vkGetPhysicalDeviceSparseImageFormatProperties(VkPhysicalDevice physical,
            int format, int type, int samples, int usage, int tiling, IntBuffer count,
            VkSparseImageFormatProperties.Buffer properties) {
        count.put(count.position(), 0);
    }

    public static void vkGetPhysicalDeviceSparseImageFormatProperties2(VkPhysicalDevice physical,
            VkPhysicalDeviceSparseImageFormatInfo2 info, IntBuffer count,
            VkSparseImageFormatProperties2.Buffer properties) {
        count.put(count.position(), 0);
    }

    public static void vkGetPhysicalDeviceExternalBufferProperties(VkPhysicalDevice physical,
            VkPhysicalDeviceExternalBufferInfo info, VkExternalBufferProperties properties) {
    }

    public static void vkGetPhysicalDeviceExternalFenceProperties(VkPhysicalDevice physical,
            VkPhysicalDeviceExternalFenceInfo info, VkExternalFenceProperties properties) {
    }

    public static void vkGetPhysicalDeviceExternalSemaphoreProperties(VkPhysicalDevice physical,
            VkPhysicalDeviceExternalSemaphoreInfo info,
            VkExternalSemaphoreProperties properties) {
    }

    public static int vkGetPhysicalDeviceToolProperties(VkPhysicalDevice physical,
            IntBuffer count, VkPhysicalDeviceToolProperties.Buffer properties) {
        count.put(count.position(), 0);
        return VK_SUCCESS;
    }

    public static int vkEnumerateDeviceExtensionProperties(VkPhysicalDevice physical,
            CharSequence layer, IntBuffer count, VkExtensionProperties.Buffer properties) {
        if (layer != null) {
            count.put(count.position(), 0);
            return VK_ERROR_LAYER_NOT_PRESENT;
        }
        return extensions(DEVICE_EXTENSIONS, count, properties);
    }

    public static int vkEnumerateDeviceLayerProperties(VkPhysicalDevice physical,
                                                       IntBuffer count,
                                                       VkLayerProperties.Buffer properties) {
        count.put(count.position(), 0);
        return VK_SUCCESS;
    }

    // ---- surfaces

    // a vulkan surface over the window's display; GLFWVulkan makes these
    public static long createSurface(VkInstance instance, DisplaySurface display) {
        get(instance.address(), Instance.class);
        return Resources.add(new Surface(display));
    }

    public static void vkDestroySurfaceKHR(VkInstance instance, long surface,
                                           VkAllocationCallbacks allocator) {
        destroy(surface);
    }

    public static int vkGetPhysicalDeviceSurfaceSupportKHR(VkPhysicalDevice physical, int family,
                                                          long surface, IntBuffer supported) {
        supported.put(supported.position(), family == 0 ? 1 : 0);
        return VK_SUCCESS;
    }

    public static int vkGetPhysicalDeviceSurfaceCapabilitiesKHR(VkPhysicalDevice physical,
            long surface, VkSurfaceCapabilitiesKHR capabilities) {
        Surface target = get(surface, Surface.class);
        int max = (int) gpu(physical).limit("maxTextureDimension2D");
        ByteBuffer bytes = Memory.at(capabilities.address(), VkSurfaceCapabilitiesKHR.SIZEOF);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MINIMAGECOUNT, 2);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MAXIMAGECOUNT, 3);
        bytes.putInt(VkSurfaceCapabilitiesKHR.CURRENTEXTENT, Math.max(1, target.display.width()));
        bytes.putInt(VkSurfaceCapabilitiesKHR.CURRENTEXTENT + 4,
                Math.max(1, target.display.height()));
        bytes.putInt(VkSurfaceCapabilitiesKHR.MINIMAGEEXTENT, 1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MINIMAGEEXTENT + 4, 1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MAXIMAGEEXTENT, max);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MAXIMAGEEXTENT + 4, max);
        bytes.putInt(VkSurfaceCapabilitiesKHR.MAXIMAGEARRAYLAYERS, 1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.SUPPORTEDTRANSFORMS, 0x1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.CURRENTTRANSFORM, 0x1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.SUPPORTEDCOMPOSITEALPHA, 0x1);
        bytes.putInt(VkSurfaceCapabilitiesKHR.SUPPORTEDUSAGEFLAGS, 0x1 | 0x2 | 0x4 | 0x10);
        return VK_SUCCESS;
    }

    public static int vkGetPhysicalDeviceSurfaceFormatsKHR(VkPhysicalDevice physical,
            long surface, IntBuffer count, VkSurfaceFormatKHR.Buffer formats) {
        int[] all = {VK_FORMAT_B8G8R8A8_SRGB, VK_FORMAT_B8G8R8A8_UNORM, VK_FORMAT_R8G8B8A8_SRGB,
            VK_FORMAT_R8G8B8A8_UNORM};
        return count(count, all.length, formats == null ? null : () -> {
            for (int at = 0; at < count.get(count.position()); at++) {
                VkSurfaceFormatKHR format = formats.get(formats.position() + at);
                ByteBuffer bytes = Memory.at(format.address(), VkSurfaceFormatKHR.SIZEOF);
                bytes.putInt(VkSurfaceFormatKHR.FORMAT, all[at]);
                bytes.putInt(VkSurfaceFormatKHR.COLORSPACE, 0);
            }
            return 0;
        });
    }

    public static int vkGetPhysicalDeviceSurfacePresentModesKHR(VkPhysicalDevice physical,
            long surface, IntBuffer count, IntBuffer modes) {
        return count(count, 1, modes == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                modes.put(modes.position(), KHRSurface.VK_PRESENT_MODE_FIFO_KHR);
            }
            return 0;
        });
    }

    public static int vkGetPhysicalDevicePresentRectanglesKHR(VkPhysicalDevice physical,
            long surface, IntBuffer count, VkRect2D.Buffer rects) {
        Surface target = get(surface, Surface.class);
        return count(count, 1, rects == null ? null : () -> {
            if (count.get(count.position()) > 0) {
                VkRect2D rect = rects.get(rects.position());
                rect.offset().set(0, 0);
                rect.extent().set(target.display.width(), target.display.height());
            }
            return 0;
        });
    }

    // ---- device

    public static int vkCreateDevice(VkPhysicalDevice physical, VkDeviceCreateInfo info,
                                     VkAllocationCallbacks allocator, PointerBuffer device) {
        device.put(device.position(), VK_NULL_HANDLE);
        PointerBuffer names = info.ppEnabledExtensionNames();
        for (int at = 0; names != null && at < names.remaining(); at++) {
            if (!DEVICE_EXTENSIONS.contains(MemoryUtil.memUTF8(names.get(names.position()
                    + at)))) {
                return VK_ERROR_EXTENSION_NOT_PRESENT;
            }
        }
        VkPhysicalDeviceFeatures wanted = info.pEnabledFeatures();
        if (wanted == null) {
            long chained = find(info.pNext(),
                    VK11.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2);
            wanted = chained == 0 ? null : VkPhysicalDeviceFeatures2.create(chained).features();
        }
        if (wanted != null) {
            try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
                VkPhysicalDeviceFeatures have = VkPhysicalDeviceFeatures.calloc(stack);
                Properties.features(gpu(physical), have);
                ByteBuffer want = Memory.at(wanted.address(), VkPhysicalDeviceFeatures.SIZEOF);
                ByteBuffer got = Memory.at(have.address(), VkPhysicalDeviceFeatures.SIZEOF);
                for (int at = 0; at < VkPhysicalDeviceFeatures.SIZEOF; at += 4) {
                    if (want.getInt(at) != 0 && got.getInt(at) == 0) {
                        return VK_ERROR_FEATURE_NOT_PRESENT;
                    }
                }
            }
        }
        Device created = new Device(gpu(physical));
        long handle = Resources.add(created);
        device.put(device.position(), handle);
        return VK_SUCCESS;
    }

    public static void vkDestroyDevice(VkDevice device, VkAllocationCallbacks allocator) {
        if (device != null) {
            destroy(device.address());
        }
    }

    public static int vkDeviceWaitIdle(VkDevice device) {
        device(device).queue.waitIdle();
        return VK_SUCCESS;
    }

    public static void vkGetDeviceQueue(VkDevice device, int family, int index,
                                        PointerBuffer queue) {
        Device owner = device(device);
        queue.put(queue.position(), Resources.add(new DeviceQueue(owner)));
    }

    public static void vkGetDeviceQueue2(VkDevice device, VkDeviceQueueInfo2 info,
                                         PointerBuffer queue) {
        vkGetDeviceQueue(device, info.queueFamilyIndex(), info.queueIndex(), queue);
    }

    public static int vkQueueWaitIdle(VkQueue queue) {
        device(queue).queue.waitIdle();
        return VK_SUCCESS;
    }

    // ---- memory

    public static int vkAllocateMemory(VkDevice device, VkMemoryAllocateInfo info,
                                       VkAllocationCallbacks allocator, LongBuffer memory) {
        return guard(() -> {
            int type = info.memoryTypeIndex();
            if (type < 0 || type >= Properties.MEMORY_TYPES.length) {
                return VK_ERROR_OUT_OF_DEVICE_MEMORY;
            }
            boolean host = (Properties.MEMORY_TYPES[type] & 0x2) != 0;
            Allocation allocation = new Allocation(info.allocationSize(), host);
            if (host) {
                device(device).hostMemory.add(allocation);
            }
            return created(allocation, memory);
        });
    }

    public static void vkFreeMemory(VkDevice device, long memory, VkAllocationCallbacks allocator) {
        Allocation allocation = Resources.find(memory, Allocation.class);
        if (allocation != null) {
            device(device).hostMemory.remove(allocation);
            destroy(memory);
        }
    }

    public static int vkMapMemory(VkDevice device, long memory, long offset, long size, int flags,
                                  PointerBuffer data) {
        Allocation allocation = get(memory, Allocation.class);
        if (!allocation.host) {
            return VK_ERROR_MEMORY_MAP_FAILED;
        }
        device(device).queue.complete();
        allocation.mapped = true;
        data.put(data.position(), MemoryUtil.memAddress(allocation.view, 0) + offset);
        return VK_SUCCESS;
    }

    public static void vkUnmapMemory(VkDevice device, long memory) {
        Allocation allocation = get(memory, Allocation.class);
        allocation.mapped = false;
        allocation.touched = true;
    }

    public static int vkFlushMappedMemoryRanges(VkDevice device,
                                                VkMappedMemoryRange.Buffer ranges) {
        for (int at = 0; at < ranges.remaining(); at++) {
            get(ranges.get(ranges.position() + at).memory(), Allocation.class).touched = true;
        }
        return VK_SUCCESS;
    }

    public static int vkInvalidateMappedMemoryRanges(VkDevice device,
                                                     VkMappedMemoryRange.Buffer ranges) {
        device(device).queue.complete();
        return VK_SUCCESS;
    }

    public static void vkGetDeviceMemoryCommitment(VkDevice device, long memory,
                                                   LongBuffer committed) {
        committed.put(committed.position(), get(memory, Allocation.class).size);
    }

    public static long vkGetBufferDeviceAddress(VkDevice device, VkBufferDeviceAddressInfo info) {
        return 0;
    }

    public static long vkGetBufferOpaqueCaptureAddress(VkDevice device,
                                                       VkBufferDeviceAddressInfo info) {
        return 0;
    }

    public static long vkGetDeviceMemoryOpaqueCaptureAddress(VkDevice device,
            VkDeviceMemoryOpaqueCaptureAddressInfo info) {
        return 0;
    }

    public static void vkGetDeviceGroupPeerMemoryFeatures(VkDevice device, int heap, int local,
                                                          int remote, IntBuffer features) {
        features.put(features.position(), 0xF);
    }

    // ---- buffers

    public static int vkCreateBuffer(VkDevice device, VkBufferCreateInfo info,
                                     VkAllocationCallbacks allocator, LongBuffer buffer) {
        return created(new BufferObject(info.size(), info.usage()), buffer);
    }

    public static void vkDestroyBuffer(VkDevice device, long buffer,
                                       VkAllocationCallbacks allocator) {
        BufferObject object = Resources.find(buffer, BufferObject.class);
        if (object != null) {
            if (object.memory != null) {
                object.memory.buffers.remove(object);
            }
            if (object.gpu != null) {
                Object gpuBuffer = object.gpu;
                WebGpu gpu = device(device).gpu;
                gpu.whenDone(() -> gpu.destroy(gpuBuffer));
            }
            destroy(buffer);
        }
    }

    private static void requirements(long size, int types, VkMemoryRequirements requirements) {
        ByteBuffer bytes = Memory.at(requirements.address(), VkMemoryRequirements.SIZEOF);
        bytes.putLong(VkMemoryRequirements.SIZE, (size + 255) & ~255L);
        bytes.putLong(VkMemoryRequirements.ALIGNMENT, 256);
        bytes.putInt(VkMemoryRequirements.MEMORYTYPEBITS, types);
    }

    public static void vkGetBufferMemoryRequirements(VkDevice device, long buffer,
                                                     VkMemoryRequirements requirements) {
        requirements(get(buffer, BufferObject.class).size, 0xF, requirements);
    }

    public static void vkGetBufferMemoryRequirements2(VkDevice device,
            VkBufferMemoryRequirementsInfo2 info, VkMemoryRequirements2 requirements) {
        vkGetBufferMemoryRequirements(device, info.buffer(), requirements.memoryRequirements());
    }

    public static void vkGetDeviceBufferMemoryRequirements(VkDevice device,
            VkDeviceBufferMemoryRequirements info, VkMemoryRequirements2 requirements) {
        requirements(info.pCreateInfo().size(), 0xF, requirements.memoryRequirements());
    }

    public static int vkBindBufferMemory(VkDevice device, long buffer, long memory, long offset) {
        return guard(() -> {
            Device owner = device(device);
            BufferObject object = get(buffer, BufferObject.class);
            Allocation allocation = get(memory, Allocation.class);
            int usage = 0x4 | 0x8;
            int vulkan = object.usage;
            usage |= (vulkan & 0x10) != 0 ? 0x40 : 0;
            usage |= (vulkan & 0x20) != 0 ? 0x80 : 0;
            usage |= (vulkan & 0x40) != 0 ? 0x10 : 0;
            usage |= (vulkan & 0x80) != 0 ? 0x20 : 0;
            usage |= (vulkan & 0x100) != 0 ? 0x100 : 0;
            object.memory = allocation;
            object.offset = offset;
            object.gpu = owner.gpu.create("Buffer", map("size", object.gpuSize(),
                    "usage", usage));
            allocation.buffers.add(object);
            owner.queue.upload(object);
            return VK_SUCCESS;
        });
    }

    public static int vkBindBufferMemory2(VkDevice device, VkBindBufferMemoryInfo.Buffer infos) {
        for (int at = 0; at < infos.remaining(); at++) {
            VkBindBufferMemoryInfo info = infos.get(infos.position() + at);
            int result = vkBindBufferMemory(device, info.buffer(), info.memory(),
                    info.memoryOffset());
            if (result != VK_SUCCESS) {
                return result;
            }
        }
        return VK_SUCCESS;
    }

    public static int vkCreateBufferView(VkDevice device, VkBufferViewCreateInfo info,
                                         VkAllocationCallbacks allocator, LongBuffer view) {
        report("webgpu has no texel buffers; vkCreateBufferView makes an unusable view");
        return created(new Object(), view);
    }

    public static void vkDestroyBufferView(VkDevice device, long view,
                                           VkAllocationCallbacks allocator) {
        destroy(view);
    }

    // ---- images

    public static int vkCreateImage(VkDevice device, VkImageCreateInfo info,
                                    VkAllocationCallbacks allocator, LongBuffer image) {
        return guard(() -> {
            VkExtent3D extent = info.extent();
            Image created = new Image(device(device).gpu, info.imageType(), info.format(),
                    extent.width(), extent.height(), extent.depth(), info.mipLevels(),
                    info.arrayLayers(), info.samples(), info.usage(), info.flags());
            return created(created, image);
        });
    }

    public static void vkDestroyImage(VkDevice device, long image,
                                      VkAllocationCallbacks allocator) {
        Image object = Resources.find(image, Image.class);
        if (object != null) {
            WebGpu gpu = device(device).gpu;
            Object texture = object.texture;
            gpu.whenDone(() -> gpu.destroy(texture));
            destroy(image);
        }
    }

    private static long imageSize(Image image) {
        long total = 0;
        int texel = Math.max(1, Formats.bytes(image.format));
        for (int level = 0; level < image.levels; level++) {
            total += (long) image.levelWidth(level) * image.levelHeight(level)
                    * image.levelDepth(level) * texel;
        }
        return total * Math.max(1, image.layers) * image.samples;
    }

    public static void vkGetImageMemoryRequirements(VkDevice device, long image,
                                                    VkMemoryRequirements requirements) {
        requirements(imageSize(get(image, Image.class)), 0x5, requirements);
    }

    public static void vkGetImageMemoryRequirements2(VkDevice device,
            VkImageMemoryRequirementsInfo2 info, VkMemoryRequirements2 requirements) {
        vkGetImageMemoryRequirements(device, info.image(), requirements.memoryRequirements());
    }

    public static void vkGetDeviceImageMemoryRequirements(VkDevice device,
            VkDeviceImageMemoryRequirements info, VkMemoryRequirements2 requirements) {
        VkImageCreateInfo create = info.pCreateInfo();
        long size = (long) create.extent().width() * create.extent().height()
                * create.extent().depth() * create.arrayLayers()
                * Math.max(1, Formats.known(create.format()) ? Formats.bytes(create.format()) : 4)
                * 2;
        requirements(size, 0x5, requirements.memoryRequirements());
    }

    public static void vkGetImageSparseMemoryRequirements(VkDevice device, long image,
            IntBuffer count, VkSparseImageMemoryRequirements.Buffer requirements) {
        count.put(count.position(), 0);
    }

    public static void vkGetImageSparseMemoryRequirements2(VkDevice device,
            VkImageSparseMemoryRequirementsInfo2 info, IntBuffer count,
            VkSparseImageMemoryRequirements2.Buffer requirements) {
        count.put(count.position(), 0);
    }

    public static void vkGetDeviceImageSparseMemoryRequirements(VkDevice device,
            VkDeviceImageMemoryRequirements info, IntBuffer count,
            VkSparseImageMemoryRequirements2.Buffer requirements) {
        count.put(count.position(), 0);
    }

    public static int vkBindImageMemory(VkDevice device, long image, long memory, long offset) {
        get(image, Image.class);
        return VK_SUCCESS;
    }

    public static int vkBindImageMemory2(VkDevice device, VkBindImageMemoryInfo.Buffer infos) {
        return VK_SUCCESS;
    }

    public static void vkGetImageSubresourceLayout(VkDevice device, long image,
            VkImageSubresource subresource, VkSubresourceLayout layout) {
        Image object = get(image, Image.class);
        int level = subresource.mipLevel();
        long row = (long) object.levelWidth(level) * Math.max(1, Formats.bytes(object.format));
        long slice = row * object.levelHeight(level);
        ByteBuffer bytes = Memory.at(layout.address(), VkSubresourceLayout.SIZEOF);
        bytes.putLong(VkSubresourceLayout.OFFSET, 0);
        bytes.putLong(VkSubresourceLayout.SIZE, slice * object.levelDepth(level));
        bytes.putLong(VkSubresourceLayout.ROWPITCH, row);
        bytes.putLong(VkSubresourceLayout.ARRAYPITCH, slice);
        bytes.putLong(VkSubresourceLayout.DEPTHPITCH, slice);
    }

    public static int vkCreateImageView(VkDevice device, VkImageViewCreateInfo info,
                                        VkAllocationCallbacks allocator, LongBuffer view) {
        return guard(() -> {
            Image image = get(info.image(), Image.class);
            VkComponentMapping components = info.components();
            if (!warnedSwizzle && (swizzled(components.r(), 3) || swizzled(components.g(), 4)
                    || swizzled(components.b(), 5) || swizzled(components.a(), 6))) {
                warnedSwizzle = true;
                report("webgpu has no component swizzles; image views read texels unswizzled");
            }
            VkImageSubresourceRange range = info.subresourceRange();
            ImageView created = new ImageView(device(device).gpu, image, info.viewType(),
                    info.format(), range.aspectMask(), range.baseMipLevel(), range.levelCount(),
                    range.baseArrayLayer(), range.layerCount());
            return created(created, view);
        });
    }

    private static boolean swizzled(int swizzle, int identity) {
        return swizzle != 0 && swizzle != identity;
    }

    public static void vkDestroyImageView(VkDevice device, long view,
                                          VkAllocationCallbacks allocator) {
        destroy(view);
    }

    // ---- samplers

    private static final String[] ADDRESS = {"repeat", "mirror-repeat", "clamp-to-edge",
        "clamp-to-edge", "clamp-to-edge"};

    public static int vkCreateSampler(VkDevice device, VkSamplerCreateInfo info,
                                      VkAllocationCallbacks allocator, LongBuffer sampler) {
        return guard(() -> {
            boolean linear = info.magFilter() == 1 && info.minFilter() == 1
                    && info.mipmapMode() == 1;
            Map<String, Object> descriptor = map(
                    "addressModeU", ADDRESS[Math.min(info.addressModeU(), 4)],
                    "addressModeV", ADDRESS[Math.min(info.addressModeV(), 4)],
                    "addressModeW", ADDRESS[Math.min(info.addressModeW(), 4)],
                    "magFilter", info.magFilter() == 1 ? "linear" : "nearest",
                    "minFilter", info.minFilter() == 1 ? "linear" : "nearest",
                    "mipmapFilter", info.mipmapMode() == 1 ? "linear" : "nearest",
                    "lodMinClamp", (double) Math.max(0, info.minLod()),
                    "lodMaxClamp", (double) Math.max(0, Math.min(32, info.maxLod())),
                    "maxAnisotropy", info.anisotropyEnable() && linear
                            ? Math.max(1, Math.min(16, Math.round(info.maxAnisotropy()))) : 1);
            if (info.compareEnable()) {
                descriptor.put("compare", Pipelines.COMPARES[info.compareOp()]);
            }
            Object created = device(device).gpu.create("Sampler", descriptor);
            return created(new Resources.Sampler(created, info.compareEnable()), sampler);
        });
    }

    public static void vkDestroySampler(VkDevice device, long sampler,
                                        VkAllocationCallbacks allocator) {
        destroy(sampler);
    }

    public static int vkCreateSamplerYcbcrConversion(VkDevice device,
            VkSamplerYcbcrConversionCreateInfo info, VkAllocationCallbacks allocator,
            LongBuffer conversion) {
        return VK_ERROR_FEATURE_NOT_PRESENT;
    }

    public static void vkDestroySamplerYcbcrConversion(VkDevice device, long conversion,
                                                       VkAllocationCallbacks allocator) {
    }

    // ---- shaders

    public static int vkCreateShaderModule(VkDevice device, VkShaderModuleCreateInfo info,
                                           VkAllocationCallbacks allocator, LongBuffer module) {
        return guard(() -> {
            ByteBuffer code = info.pCode();
            int[] words = new int[code.remaining() / 4];
            for (int at = 0; at < words.length; at++) {
                words[at] = code.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        .getInt(code.position() + at * 4);
            }
            return created(new ShaderModule(Module.parse(words)), module);
        });
    }

    public static void vkDestroyShaderModule(VkDevice device, long module,
                                             VkAllocationCallbacks allocator) {
        destroy(module);
    }

    public static int vkCreatePipelineCache(VkDevice device, VkPipelineCacheCreateInfo info,
                                            VkAllocationCallbacks allocator, LongBuffer cache) {
        return created(new Object(), cache);
    }

    public static void vkDestroyPipelineCache(VkDevice device, long cache,
                                              VkAllocationCallbacks allocator) {
        destroy(cache);
    }

    public static int vkGetPipelineCacheData(VkDevice device, long cache, PointerBuffer size,
                                             ByteBuffer data) {
        size.put(size.position(), 0);
        return VK_SUCCESS;
    }

    public static int vkMergePipelineCaches(VkDevice device, long target, LongBuffer sources) {
        return VK_SUCCESS;
    }

    // ---- descriptors

    public static int vkCreateDescriptorSetLayout(VkDevice device,
            VkDescriptorSetLayoutCreateInfo info, VkAllocationCallbacks allocator,
            LongBuffer layout) {
        SetLayout created = new SetLayout();
        VkDescriptorSetLayoutBinding.Buffer bindings = info.pBindings();
        for (int at = 0; bindings != null && at < bindings.remaining(); at++) {
            VkDescriptorSetLayoutBinding binding = bindings.get(bindings.position() + at);
            LongBuffer immutable = binding.pImmutableSamplers();
            created.bindings.put(binding.binding(), new Binding(binding.descriptorType(),
                    binding.descriptorCount(), binding.stageFlags(),
                    immutable == null ? null : CommandBuffer.longs(immutable)));
        }
        return created(created, layout);
    }

    public static void vkDestroyDescriptorSetLayout(VkDevice device, long layout,
                                                    VkAllocationCallbacks allocator) {
        destroy(layout);
    }

    public static void vkGetDescriptorSetLayoutSupport(VkDevice device,
            VkDescriptorSetLayoutCreateInfo info, VkDescriptorSetLayoutSupport support) {
        Memory.at(support.address(), VkDescriptorSetLayoutSupport.SIZEOF)
                .putInt(VkDescriptorSetLayoutSupport.SUPPORTED, 1);
    }

    public static int vkCreateDescriptorPool(VkDevice device, VkDescriptorPoolCreateInfo info,
                                             VkAllocationCallbacks allocator, LongBuffer pool) {
        return created(new Pool(), pool);
    }

    public static void vkDestroyDescriptorPool(VkDevice device, long pool,
                                               VkAllocationCallbacks allocator) {
        Pool object = Resources.find(pool, Pool.class);
        if (object != null) {
            object.sets.forEach(Resources::remove);
            destroy(pool);
        }
    }

    public static int vkResetDescriptorPool(VkDevice device, long pool, int flags) {
        Pool object = get(pool, Pool.class);
        object.sets.forEach(Resources::remove);
        object.sets.clear();
        return VK_SUCCESS;
    }

    public static int vkAllocateDescriptorSets(VkDevice device, VkDescriptorSetAllocateInfo info,
                                               LongBuffer sets) {
        Pool pool = get(info.descriptorPool(), Pool.class);
        LongBuffer layouts = info.pSetLayouts();
        for (int at = 0; at < layouts.remaining(); at++) {
            SetLayout layout = get(layouts.get(layouts.position() + at), SetLayout.class);
            long handle = Resources.add(new DescriptorSet(layout, pool));
            pool.sets.add(handle);
            sets.put(sets.position() + at, handle);
        }
        return VK_SUCCESS;
    }

    public static int vkFreeDescriptorSets(VkDevice device, long pool, LongBuffer sets) {
        Pool object = get(pool, Pool.class);
        for (int at = 0; sets != null && at < sets.remaining(); at++) {
            long handle = sets.get(sets.position() + at);
            object.sets.remove(handle);
            destroy(handle);
        }
        return VK_SUCCESS;
    }

    public static void vkUpdateDescriptorSets(VkDevice device, VkWriteDescriptorSet.Buffer writes,
                                              VkCopyDescriptorSet.Buffer copies) {
        guard(() -> {
            for (int at = 0; writes != null && at < writes.remaining(); at++) {
                VkWriteDescriptorSet write = writes.get(writes.position() + at);
                DescriptorSet set = get(write.dstSet(), DescriptorSet.class);
                VkDescriptorImageInfo.Buffer images = write.pImageInfo();
                VkDescriptorBufferInfo.Buffer buffers = write.pBufferInfo();
                int binding = write.dstBinding();
                int element = write.dstArrayElement();
                for (int index = 0; index < write.descriptorCount(); index++) {
                    while (set.descriptors.containsKey(binding)
                            && element >= set.descriptors.get(binding).length) {
                        element -= set.descriptors.get(binding).length;
                        binding++;
                    }
                    Descriptor descriptor = set.at(binding, element);
                    int type = write.descriptorType();
                    if (images != null && (type <= 4 || type == 10)) {
                        VkDescriptorImageInfo image = images.get(images.position() + index);
                        descriptor.view = image.imageView();
                        if (type <= 1 && set.layout.bindings.get(binding).immutableSamplers
                                == null) {
                            descriptor.sampler = image.sampler();
                        }
                    } else if (buffers != null) {
                        VkDescriptorBufferInfo buffer = buffers.get(buffers.position() + index);
                        descriptor.buffer = buffer.buffer();
                        descriptor.offset = buffer.offset();
                        descriptor.range = buffer.range();
                    }
                    element++;
                }
                set.changed();
            }
            for (int at = 0; copies != null && at < copies.remaining(); at++) {
                VkCopyDescriptorSet copy = copies.get(copies.position() + at);
                DescriptorSet from = get(copy.srcSet(), DescriptorSet.class);
                DescriptorSet to = get(copy.dstSet(), DescriptorSet.class);
                for (int index = 0; index < copy.descriptorCount(); index++) {
                    Descriptor source = from.at(copy.srcBinding(), copy.srcArrayElement() + index);
                    Descriptor target = to.at(copy.dstBinding(), copy.dstArrayElement() + index);
                    target.view = source.view;
                    target.sampler = source.sampler;
                    target.buffer = source.buffer;
                    target.offset = source.offset;
                    target.range = source.range;
                }
                to.changed();
            }
        });
    }

    private record TemplateEntry(int binding, int element, int count, int type, long offset,
                                 long stride) {
    }

    public static int vkCreateDescriptorUpdateTemplate(VkDevice device,
            VkDescriptorUpdateTemplateCreateInfo info, VkAllocationCallbacks allocator,
            LongBuffer template) {
        VkDescriptorUpdateTemplateEntry.Buffer entries = info.pDescriptorUpdateEntries();
        List<TemplateEntry> copied = new ArrayList<>();
        for (int at = 0; at < entries.remaining(); at++) {
            VkDescriptorUpdateTemplateEntry entry = entries.get(entries.position() + at);
            copied.add(new TemplateEntry(entry.dstBinding(), entry.dstArrayElement(),
                    entry.descriptorCount(), entry.descriptorType(), entry.offset(),
                    entry.stride()));
        }
        return created(copied, template);
    }

    public static void vkDestroyDescriptorUpdateTemplate(VkDevice device, long template,
                                                         VkAllocationCallbacks allocator) {
        destroy(template);
    }

    @SuppressWarnings("unchecked")
    public static void vkUpdateDescriptorSetWithTemplate(VkDevice device, long set,
                                                         long template, long data) {
        guard(() -> {
            DescriptorSet target = get(set, DescriptorSet.class);
            List<TemplateEntry> entries = get(template, List.class);
            for (TemplateEntry entry : entries) {
                for (int index = 0; index < entry.count(); index++) {
                    long at = data + entry.offset() + index * entry.stride();
                    ByteBuffer bytes = Memory.at(at, entry.type() == 5 || entry.type() == 4
                            ? 8 : 24);
                    Descriptor descriptor = target.at(entry.binding(), entry.element() + index);
                    if (entry.type() <= 3 || entry.type() == 10) {
                        if (entry.type() <= 1) {
                            descriptor.sampler = bytes.getLong(0);
                        }
                        descriptor.view = bytes.getLong(8);
                    } else if (entry.type() >= 6) {
                        descriptor.buffer = bytes.getLong(0);
                        descriptor.offset = bytes.getLong(8);
                        descriptor.range = bytes.getLong(16);
                    }
                }
            }
            target.changed();
        });
    }

    public static int vkCreatePipelineLayout(VkDevice device, VkPipelineLayoutCreateInfo info,
                                             VkAllocationCallbacks allocator, LongBuffer layout) {
        LongBuffer sets = info.pSetLayouts();
        SetLayout[] layouts = new SetLayout[sets == null ? 0 : sets.remaining()];
        for (int at = 0; at < layouts.length; at++) {
            layouts[at] = get(sets.get(sets.position() + at), SetLayout.class);
        }
        int push = 0;
        VkPushConstantRange.Buffer ranges = info.pPushConstantRanges();
        for (int at = 0; ranges != null && at < ranges.remaining(); at++) {
            VkPushConstantRange range = ranges.get(ranges.position() + at);
            push = Math.max(push, range.offset() + range.size());
        }
        return created(new Layout(layouts, push), layout);
    }

    public static void vkDestroyPipelineLayout(VkDevice device, long layout,
                                               VkAllocationCallbacks allocator) {
        destroy(layout);
    }

    // ---- render passes

    public static int vkCreateRenderPass(VkDevice device, VkRenderPassCreateInfo info,
                                         VkAllocationCallbacks allocator, LongBuffer pass) {
        VkAttachmentDescription.Buffer attachments = info.pAttachments();
        Attachment[] all = new Attachment[attachments == null ? 0 : attachments.remaining()];
        for (int at = 0; at < all.length; at++) {
            VkAttachmentDescription a = attachments.get(attachments.position() + at);
            all[at] = new Attachment(a.format(), a.samples(), a.loadOp(), a.storeOp(),
                    a.stencilLoadOp(), a.stencilStoreOp());
        }
        VkSubpassDescription.Buffer subpasses = info.pSubpasses();
        Subpass[] steps = new Subpass[subpasses.remaining()];
        for (int at = 0; at < steps.length; at++) {
            VkSubpassDescription s = subpasses.get(subpasses.position() + at);
            steps[at] = new Subpass(references(s.pColorAttachments()),
                    references(s.pResolveAttachments()),
                    s.pDepthStencilAttachment() == null ? -1
                            : s.pDepthStencilAttachment().attachment(),
                    references(s.pInputAttachments()), -1);
        }
        return created(new RenderPass(all, steps), pass);
    }

    private static int[] references(VkAttachmentReference.Buffer references) {
        int[] indices = new int[references == null ? 0 : references.remaining()];
        for (int at = 0; at < indices.length; at++) {
            indices[at] = references.get(references.position() + at).attachment();
        }
        return indices;
    }

    private static int[] references(VkAttachmentReference2.Buffer references) {
        int[] indices = new int[references == null ? 0 : references.remaining()];
        for (int at = 0; at < indices.length; at++) {
            indices[at] = references.get(references.position() + at).attachment();
        }
        return indices;
    }

    public static int vkCreateRenderPass2(VkDevice device, VkRenderPassCreateInfo2 info,
                                          VkAllocationCallbacks allocator, LongBuffer pass) {
        VkAttachmentDescription2.Buffer attachments = info.pAttachments();
        Attachment[] all = new Attachment[attachments == null ? 0 : attachments.remaining()];
        for (int at = 0; at < all.length; at++) {
            VkAttachmentDescription2 a = attachments.get(attachments.position() + at);
            all[at] = new Attachment(a.format(), a.samples(), a.loadOp(), a.storeOp(),
                    a.stencilLoadOp(), a.stencilStoreOp());
        }
        VkSubpassDescription2.Buffer subpasses = info.pSubpasses();
        Subpass[] steps = new Subpass[subpasses.remaining()];
        for (int at = 0; at < steps.length; at++) {
            VkSubpassDescription2 s = subpasses.get(subpasses.position() + at);
            steps[at] = new Subpass(references(s.pColorAttachments()),
                    references(s.pResolveAttachments()),
                    s.pDepthStencilAttachment() == null ? -1
                            : s.pDepthStencilAttachment().attachment(),
                    references(s.pInputAttachments()), -1);
        }
        return created(new RenderPass(all, steps), pass);
    }

    public static void vkDestroyRenderPass(VkDevice device, long pass,
                                           VkAllocationCallbacks allocator) {
        destroy(pass);
    }

    public static void vkGetRenderAreaGranularity(VkDevice device, long pass,
                                                  VkExtent2D granularity) {
        granularity.set(1, 1);
    }

    public static int vkCreateFramebuffer(VkDevice device, VkFramebufferCreateInfo info,
                                          VkAllocationCallbacks allocator,
                                          LongBuffer framebuffer) {
        RenderPass pass = get(info.renderPass(), RenderPass.class);
        long[] views = (info.flags() & 0x1) != 0 ? new long[0]
                : CommandBuffer.longs(info.pAttachments());
        return created(new Framebuffer(pass, views == null ? new long[0] : views, info.width(),
                info.height()), framebuffer);
    }

    public static void vkDestroyFramebuffer(VkDevice device, long framebuffer,
                                            VkAllocationCallbacks allocator) {
        destroy(framebuffer);
    }

    // ---- pipelines

    private static Pipelines.Stage stage(VkPipelineShaderStageCreateInfo info) {
        Map<Integer, Integer> specialization = new HashMap<>();
        VkSpecializationInfo constants = info.pSpecializationInfo();
        if (constants != null && constants.pMapEntries() != null) {
            ByteBuffer data = constants.pData();
            VkSpecializationMapEntry.Buffer entries = constants.pMapEntries();
            for (int at = 0; at < entries.remaining(); at++) {
                VkSpecializationMapEntry entry = entries.get(entries.position() + at);
                int offset = data.position() + entry.offset();
                int value = entry.size() >= 4 ? data.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        .getInt(offset) : data.get(offset);
                specialization.put(entry.constantID(), value);
            }
        }
        return new Pipelines.Stage(get(info.module(), ShaderModule.class).module,
                info.pNameString(), specialization);
    }

    public static int vkCreateGraphicsPipelines(VkDevice device, long cache,
            VkGraphicsPipelineCreateInfo.Buffer infos, VkAllocationCallbacks allocator,
            LongBuffer pipelines) {
        int result = VK_SUCCESS;
        for (int at = 0; at < infos.remaining(); at++) {
            VkGraphicsPipelineCreateInfo info = infos.get(infos.position() + at);
            int index = at;
            int outcome = guard(() -> {
                pipelines.put(pipelines.position() + index, Resources.add(graphics(
                        device(device), info)));
                return VK_SUCCESS;
            });
            if (outcome != VK_SUCCESS) {
                pipelines.put(pipelines.position() + index, VK_NULL_HANDLE);
                result = outcome;
            }
        }
        return result;
    }

    private static Pipelines.Graphics graphics(Device device, VkGraphicsPipelineCreateInfo info) {
        Pipelines.Stage vertex = null;
        Pipelines.Stage fragment = null;
        VkPipelineShaderStageCreateInfo.Buffer stages = info.pStages();
        for (int at = 0; at < stages.remaining(); at++) {
            VkPipelineShaderStageCreateInfo stage = stages.get(stages.position() + at);
            if (stage.stage() == VK_SHADER_STAGE_VERTEX_BIT) {
                vertex = stage(stage);
            } else if (stage.stage() == VK_SHADER_STAGE_FRAGMENT_BIT) {
                fragment = stage(stage);
            } else {
                throw new VulkanException(VK_ERROR_FEATURE_NOT_PRESENT, "webgpu runs only "
                        + "vertex, fragment and compute shaders");
            }
        }
        if (vertex == null) {
            throw new VulkanException(VK_ERROR_UNKNOWN, "a graphics pipeline with no vertex "
                    + "shader");
        }
        VkPipelineVertexInputStateCreateInfo input = info.pVertexInputState();
        List<Pipelines.VertexBinding> bindings = new ArrayList<>();
        List<Pipelines.VertexAttribute> attributes = new ArrayList<>();
        if (input != null) {
            VkVertexInputBindingDescription.Buffer b = input.pVertexBindingDescriptions();
            for (int at = 0; b != null && at < b.remaining(); at++) {
                VkVertexInputBindingDescription binding = b.get(b.position() + at);
                bindings.add(new Pipelines.VertexBinding(binding.binding(), binding.stride(),
                        binding.inputRate() == 1));
            }
            VkVertexInputAttributeDescription.Buffer a = input.pVertexAttributeDescriptions();
            for (int at = 0; a != null && at < a.remaining(); at++) {
                VkVertexInputAttributeDescription attribute = a.get(a.position() + at);
                attributes.add(new Pipelines.VertexAttribute(attribute.location(),
                        attribute.binding(), attribute.format(), attribute.offset()));
            }
        }
        Pipelines.Defaults defaults = new Pipelines.Defaults();
        VkPipelineInputAssemblyStateCreateInfo assembly = info.pInputAssemblyState();
        if (assembly != null) {
            defaults.topology = assembly.topology();
            defaults.restart = assembly.primitiveRestartEnable();
            if (defaults.topology > 4) {
                throw new VulkanException(VK_ERROR_FEATURE_NOT_PRESENT, "webgpu has no "
                        + "triangle fans or adjacency topologies");
            }
        }
        VkPipelineRasterizationStateCreateInfo raster = info.pRasterizationState();
        if (raster != null) {
            defaults.depthClamp = raster.depthClampEnable();
            defaults.discard = raster.rasterizerDiscardEnable();
            defaults.cullMode = raster.cullMode();
            defaults.frontFace = raster.frontFace();
            defaults.depthBias = raster.depthBiasEnable();
            defaults.biasConstant = raster.depthBiasConstantFactor();
            defaults.biasClamp = raster.depthBiasClamp();
            defaults.biasSlope = raster.depthBiasSlopeFactor();
            defaults.lineWidth = raster.lineWidth();
        }
        int samples = 1;
        VkPipelineMultisampleStateCreateInfo multisample = info.pMultisampleState();
        if (multisample != null) {
            samples = multisample.rasterizationSamples();
            defaults.alphaToCoverage = multisample.alphaToCoverageEnable();
            IntBuffer mask = multisample.pSampleMask(1);
            if (mask != null) {
                defaults.sampleMask = mask.get(mask.position());
            }
        }
        VkPipelineDepthStencilStateCreateInfo depth = info.pDepthStencilState();
        if (depth != null) {
            defaults.depthTest = depth.depthTestEnable();
            defaults.depthWrite = depth.depthWriteEnable();
            defaults.depthCompare = depth.depthCompareOp();
            defaults.stencilTest = depth.stencilTestEnable();
            defaults.front = face(depth.front());
            defaults.back = face(depth.back());
        }
        VkPipelineColorBlendStateCreateInfo blend = info.pColorBlendState();
        if (blend != null) {
            VkPipelineColorBlendAttachmentState.Buffer states = blend.pAttachments();
            defaults.blends = new Pipelines.Blend[states == null ? 0 : states.remaining()];
            for (int at = 0; at < defaults.blends.length; at++) {
                VkPipelineColorBlendAttachmentState s = states.get(states.position() + at);
                defaults.blends[at] = new Pipelines.Blend(s.blendEnable(),
                        s.srcColorBlendFactor(), s.dstColorBlendFactor(), s.colorBlendOp(),
                        s.srcAlphaBlendFactor(), s.dstAlphaBlendFactor(), s.alphaBlendOp(),
                        s.colorWriteMask());
            }
            for (int at = 0; at < 4; at++) {
                defaults.blendConstants[at] = blend.blendConstants(at);
            }
        }
        VkPipelineViewportStateCreateInfo viewports = info.pViewportState();
        if (viewports != null) {
            VkViewport.Buffer v = viewports.pViewports();
            if (v != null && v.remaining() > 0) {
                VkViewport first = v.get(v.position());
                defaults.viewport = new float[] {first.x(), first.y(), first.width(),
                    first.height(), first.minDepth(), first.maxDepth()};
            }
            VkRect2D.Buffer s = viewports.pScissors();
            if (s != null && s.remaining() > 0) {
                VkRect2D first = s.get(s.position());
                defaults.scissor = new int[] {first.offset().x(), first.offset().y(),
                    first.extent().width(), first.extent().height()};
            }
        }
        Set<Integer> dynamic = new HashSet<>();
        VkPipelineDynamicStateCreateInfo dynamicState = info.pDynamicState();
        if (dynamicState != null) {
            for (int value : CommandBuffer.ints(dynamicState.pDynamicStates())) {
                dynamic.add(value);
            }
        }
        int[] colors;
        int depthFormat;
        long rendering = find(info.pNext(), VK13.VK_STRUCTURE_TYPE_PIPELINE_RENDERING_CREATE_INFO);
        if (info.renderPass() != VK_NULL_HANDLE) {
            RenderPass pass = get(info.renderPass(), RenderPass.class);
            Subpass subpass = pass.subpasses[info.subpass()];
            colors = new int[subpass.colors().length];
            for (int at = 0; at < colors.length; at++) {
                int index = subpass.colors()[at];
                colors[at] = index < 0 ? 0 : pass.attachments[index].format();
            }
            depthFormat = subpass.depth() < 0 ? 0 : pass.attachments[subpass.depth()].format();
        } else if (rendering != MemoryUtil.NULL) {
            VkPipelineRenderingCreateInfo formats = VkPipelineRenderingCreateInfo.create(
                    rendering);
            colors = CommandBuffer.ints(formats.pColorAttachmentFormats());
            depthFormat = formats.depthAttachmentFormat() != 0 ? formats.depthAttachmentFormat()
                    : formats.stencilAttachmentFormat();
        } else {
            colors = new int[0];
            depthFormat = 0;
        }
        Layout layout = get(info.layout(), Layout.class);
        return new Pipelines.Graphics(device, layout, vertex, fragment,
                bindings.toArray(new Pipelines.VertexBinding[0]),
                attributes.toArray(new Pipelines.VertexAttribute[0]), colors, depthFormat,
                samples, dynamic, defaults);
    }

    private static Pipelines.StencilFace face(VkStencilOpState state) {
        return new Pipelines.StencilFace(state.failOp(), state.passOp(), state.depthFailOp(),
                state.compareOp(), state.compareMask(), state.writeMask(), state.reference());
    }

    public static int vkCreateComputePipelines(VkDevice device, long cache,
            VkComputePipelineCreateInfo.Buffer infos, VkAllocationCallbacks allocator,
            LongBuffer pipelines) {
        int result = VK_SUCCESS;
        for (int at = 0; at < infos.remaining(); at++) {
            VkComputePipelineCreateInfo info = infos.get(infos.position() + at);
            int index = at;
            int outcome = guard(() -> {
                pipelines.put(pipelines.position() + index, Resources.add(new Pipelines.Compute(
                        device(device), get(info.layout(), Layout.class), stage(info.stage()))));
                return VK_SUCCESS;
            });
            if (outcome != VK_SUCCESS) {
                pipelines.put(pipelines.position() + index, VK_NULL_HANDLE);
                result = outcome;
            }
        }
        return result;
    }

    public static void vkDestroyPipeline(VkDevice device, long pipeline,
                                         VkAllocationCallbacks allocator) {
        destroy(pipeline);
    }

    // ---- command pools and buffers

    public static int vkCreateCommandPool(VkDevice device, VkCommandPoolCreateInfo info,
                                          VkAllocationCallbacks allocator, LongBuffer pool) {
        return created(new CommandPool(), pool);
    }

    public static void vkDestroyCommandPool(VkDevice device, long pool,
                                            VkAllocationCallbacks allocator) {
        CommandPool object = Resources.find(pool, CommandPool.class);
        if (object != null) {
            object.buffers.forEach(Resources::remove);
            destroy(pool);
        }
    }

    public static int vkResetCommandPool(VkDevice device, long pool, int flags) {
        for (long handle : get(pool, CommandPool.class).buffers) {
            CommandBuffer buffer = Resources.find(handle, CommandBuffer.class);
            if (buffer != null) {
                buffer.reset();
            }
        }
        return VK_SUCCESS;
    }

    public static void vkTrimCommandPool(VkDevice device, long pool, int flags) {
    }

    public static int vkAllocateCommandBuffers(VkDevice device, VkCommandBufferAllocateInfo info,
                                               PointerBuffer buffers) {
        CommandPool pool = get(info.commandPool(), CommandPool.class);
        for (int at = 0; at < info.commandBufferCount(); at++) {
            long handle = Resources.add(new CommandBuffer(device(device), info.level()));
            pool.buffers.add(handle);
            buffers.put(buffers.position() + at, handle);
        }
        return VK_SUCCESS;
    }

    public static void vkFreeCommandBuffers(VkDevice device, long pool, PointerBuffer buffers) {
        CommandPool object = get(pool, CommandPool.class);
        for (int at = 0; buffers != null && at < buffers.remaining(); at++) {
            long handle = buffers.get(buffers.position() + at);
            object.buffers.remove(handle);
            destroy(handle);
        }
    }

    public static int vkBeginCommandBuffer(VkCommandBuffer buffer, VkCommandBufferBeginInfo info) {
        commands(buffer).reset();
        return VK_SUCCESS;
    }

    public static int vkEndCommandBuffer(VkCommandBuffer buffer) {
        return VK_SUCCESS;
    }

    public static int vkResetCommandBuffer(VkCommandBuffer buffer, int flags) {
        commands(buffer).reset();
        return VK_SUCCESS;
    }

    // ---- recorded state

    public static void vkCmdBindPipeline(VkCommandBuffer buffer, int point, long pipeline) {
        commands(buffer).bindPipeline(point, pipeline);
    }

    public static void vkCmdBindDescriptorSets(VkCommandBuffer buffer, int point, long layout,
                                               int first, LongBuffer sets, IntBuffer offsets) {
        commands(buffer).bindDescriptorSets(point, layout, first, sets, offsets);
    }

    public static void vkCmdPushConstants(VkCommandBuffer buffer, long layout, int stages,
                                          int offset, Buffer values) {
        commands(buffer).pushConstants(offset, values);
    }

    public static void vkCmdBindVertexBuffers(VkCommandBuffer buffer, int first,
                                              LongBuffer buffers, LongBuffer offsets) {
        commands(buffer).bindVertexBuffers(first, buffers, offsets, null, null);
    }

    public static void vkCmdBindVertexBuffers2(VkCommandBuffer buffer, int first,
                                               LongBuffer buffers, LongBuffer offsets,
                                               LongBuffer sizes, LongBuffer strides) {
        commands(buffer).bindVertexBuffers(first, buffers, offsets, sizes, strides);
    }

    public static void vkCmdBindIndexBuffer(VkCommandBuffer buffer, long index, long offset,
                                            int type) {
        commands(buffer).bindIndexBuffer(index, offset, type);
    }

    public static void vkCmdSetViewport(VkCommandBuffer buffer, int first,
                                        VkViewport.Buffer viewports) {
        commands(buffer).setViewports(viewports, false);
    }

    public static void vkCmdSetViewportWithCount(VkCommandBuffer buffer,
                                                 VkViewport.Buffer viewports) {
        commands(buffer).setViewports(viewports, true);
    }

    public static void vkCmdSetScissor(VkCommandBuffer buffer, int first,
                                       VkRect2D.Buffer scissors) {
        commands(buffer).setScissors(scissors);
    }

    public static void vkCmdSetScissorWithCount(VkCommandBuffer buffer, VkRect2D.Buffer scissors) {
        commands(buffer).setScissors(scissors);
    }

    public static void vkCmdSetLineWidth(VkCommandBuffer buffer, float width) {
    }

    public static void vkCmdSetDepthBias(VkCommandBuffer buffer, float constant, float clamp,
                                         float slope) {
        commands(buffer).dynamic(replay -> {
            replay.state.biasConstant = constant;
            replay.state.biasClamp = clamp;
            replay.state.biasSlope = slope;
        });
    }

    public static void vkCmdSetBlendConstants(VkCommandBuffer buffer, FloatBuffer constants) {
        float[] values = new float[4];
        for (int at = 0; at < 4; at++) {
            values[at] = constants.get(constants.position() + at);
        }
        commands(buffer).dynamic(replay -> replay.state.blendConstants = values);
    }

    public static void vkCmdSetDepthBounds(VkCommandBuffer buffer, float min, float max) {
    }

    private static Pipelines.StencilFace stencil(Pipelines.StencilFace face, int compareMask,
                                                 int writeMask, int reference) {
        return new Pipelines.StencilFace(face.fail(), face.pass(), face.depthFail(),
                face.compare(), compareMask < 0 ? face.compareMask() : compareMask,
                writeMask < 0 ? face.writeMask() : writeMask,
                reference < 0 ? face.reference() : reference);
    }

    private static void stencils(VkCommandBuffer buffer, int faces, int compareMask,
                                 int writeMask, int reference) {
        commands(buffer).dynamic(replay -> {
            Pipelines.State state = replay.state;
            if (state.front == null) {
                state.front = new Pipelines.StencilFace(0, 0, 0, 7, 0xFF, 0xFF, 0);
                state.back = state.front;
            }
            if ((faces & 1) != 0) {
                state.front = stencil(state.front, compareMask, writeMask, reference);
            }
            if ((faces & 2) != 0) {
                state.back = stencil(state.back, compareMask, writeMask, reference);
            }
        });
    }

    public static void vkCmdSetStencilCompareMask(VkCommandBuffer buffer, int faces, int mask) {
        stencils(buffer, faces, mask & 0xFF, -1, -1);
    }

    public static void vkCmdSetStencilWriteMask(VkCommandBuffer buffer, int faces, int mask) {
        stencils(buffer, faces, -1, mask & 0xFF, -1);
    }

    public static void vkCmdSetStencilReference(VkCommandBuffer buffer, int faces, int reference) {
        stencils(buffer, faces, -1, -1, reference & 0xFF);
    }

    public static void vkCmdSetStencilOp(VkCommandBuffer buffer, int faces, int fail, int pass,
                                         int depthFail, int compare) {
        commands(buffer).dynamic(replay -> {
            Pipelines.State state = replay.state;
            if (state.front == null) {
                state.front = new Pipelines.StencilFace(0, 0, 0, 7, 0xFF, 0xFF, 0);
                state.back = state.front;
            }
            if ((faces & 1) != 0) {
                Pipelines.StencilFace f = state.front;
                state.front = new Pipelines.StencilFace(fail, pass, depthFail, compare,
                        f.compareMask(), f.writeMask(), f.reference());
            }
            if ((faces & 2) != 0) {
                Pipelines.StencilFace b = state.back;
                state.back = new Pipelines.StencilFace(fail, pass, depthFail, compare,
                        b.compareMask(), b.writeMask(), b.reference());
            }
        });
    }

    public static void vkCmdSetCullMode(VkCommandBuffer buffer, int mode) {
        commands(buffer).dynamic(replay -> replay.state.cullMode = mode);
    }

    public static void vkCmdSetFrontFace(VkCommandBuffer buffer, int face) {
        commands(buffer).dynamic(replay -> replay.state.frontFace = face);
    }

    public static void vkCmdSetPrimitiveTopology(VkCommandBuffer buffer, int topology) {
        commands(buffer).dynamic(replay -> replay.state.topology = topology);
    }

    public static void vkCmdSetDepthTestEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.depthTest = enable);
    }

    public static void vkCmdSetDepthWriteEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.depthWrite = enable);
    }

    public static void vkCmdSetDepthCompareOp(VkCommandBuffer buffer, int op) {
        commands(buffer).dynamic(replay -> replay.state.depthCompare = op);
    }

    public static void vkCmdSetDepthBoundsTestEnable(VkCommandBuffer buffer, boolean enable) {
    }

    public static void vkCmdSetStencilTestEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.stencilTest = enable);
    }

    public static void vkCmdSetRasterizerDiscardEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.discard = enable);
    }

    public static void vkCmdSetDepthBiasEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.depthBias = enable);
    }

    public static void vkCmdSetPrimitiveRestartEnable(VkCommandBuffer buffer, boolean enable) {
        commands(buffer).dynamic(replay -> replay.state.restart = enable);
    }

    public static void vkCmdSetDeviceMask(VkCommandBuffer buffer, int mask) {
    }

    // ---- recorded passes and draws

    public static void vkCmdBeginRenderPass(VkCommandBuffer buffer, VkRenderPassBeginInfo info,
                                            int contents) {
        long attachments = find(info.pNext(),
                VK12.VK_STRUCTURE_TYPE_RENDER_PASS_ATTACHMENT_BEGIN_INFO);
        LongBuffer views = attachments == MemoryUtil.NULL ? null
                : VkRenderPassAttachmentBeginInfo.create(attachments).pAttachments();
        commands(buffer).beginRenderPass(info.renderPass(), info.framebuffer(), info.renderArea(),
                info.pClearValues(), views);
    }

    public static void vkCmdBeginRenderPass2(VkCommandBuffer buffer, VkRenderPassBeginInfo info,
                                             VkSubpassBeginInfo begin) {
        vkCmdBeginRenderPass(buffer, info, begin.contents());
    }

    public static void vkCmdNextSubpass(VkCommandBuffer buffer, int contents) {
        commands(buffer).nextSubpass();
    }

    public static void vkCmdNextSubpass2(VkCommandBuffer buffer, VkSubpassBeginInfo begin,
                                         VkSubpassEndInfo end) {
        commands(buffer).nextSubpass();
    }

    public static void vkCmdEndRenderPass(VkCommandBuffer buffer) {
        commands(buffer).endRenderPass();
    }

    public static void vkCmdEndRenderPass2(VkCommandBuffer buffer, VkSubpassEndInfo end) {
        commands(buffer).endRenderPass();
    }

    public static void vkCmdBeginRendering(VkCommandBuffer buffer, VkRenderingInfo info) {
        commands(buffer).beginRendering(info);
    }

    public static void vkCmdEndRendering(VkCommandBuffer buffer) {
        commands(buffer).endRendering();
    }

    public static void vkCmdExecuteCommands(VkCommandBuffer buffer, PointerBuffer buffers) {
        List<CommandBuffer.Command> inner = new ArrayList<>();
        CommandBuffer outer = commands(buffer);
        for (int at = 0; at < buffers.remaining(); at++) {
            CommandBuffer secondary = get(buffers.get(buffers.position() + at),
                    CommandBuffer.class);
            inner.addAll(secondary.commands);
            outer.slots += secondary.slots;
        }
        outer.add(replay -> replay.run(inner));
    }

    public static void vkCmdDraw(VkCommandBuffer buffer, int vertices, int instances, int first,
                                 int firstInstance) {
        commands(buffer).draw(vertices, instances, first, firstInstance);
    }

    public static void vkCmdDrawIndexed(VkCommandBuffer buffer, int indices, int instances,
                                        int first, int base, int firstInstance) {
        commands(buffer).drawIndexed(indices, instances, first, base, firstInstance);
    }

    public static void vkCmdDrawIndirect(VkCommandBuffer buffer, long indirect, long offset,
                                         int count, int stride) {
        commands(buffer).drawIndirect(indirect, offset, count, stride, false);
    }

    public static void vkCmdDrawIndexedIndirect(VkCommandBuffer buffer, long indirect,
                                                long offset, int count, int stride) {
        commands(buffer).drawIndirect(indirect, offset, count, stride, true);
    }

    private static int hostCount(long countBuffer, long countOffset, int max) {
        BufferObject counts = get(countBuffer, BufferObject.class);
        if (counts.memory == null || !counts.memory.host) {
            return max;
        }
        ByteBuffer bytes = counts.memory.view;
        return Math.min(max, bytes.getInt((int) (counts.offset + countOffset)));
    }

    public static void vkCmdDrawIndirectCount(VkCommandBuffer buffer, long indirect, long offset,
                                              long countBuffer, long countOffset, int max,
                                              int stride) {
        commands(buffer).slots++;
        commands(buffer).add(replay -> replay.drawIndirect(indirect, offset,
                hostCount(countBuffer, countOffset, max), stride, false));
    }

    public static void vkCmdDrawIndexedIndirectCount(VkCommandBuffer buffer, long indirect,
                                                     long offset, long countBuffer,
                                                     long countOffset, int max, int stride) {
        commands(buffer).slots++;
        commands(buffer).add(replay -> replay.drawIndirect(indirect, offset,
                hostCount(countBuffer, countOffset, max), stride, true));
    }

    public static void vkCmdDispatch(VkCommandBuffer buffer, int x, int y, int z) {
        commands(buffer).dispatch(x, y, z);
    }

    public static void vkCmdDispatchBase(VkCommandBuffer buffer, int baseX, int baseY, int baseZ,
                                         int x, int y, int z) {
        if (baseX != 0 || baseY != 0 || baseZ != 0) {
            report("webgpu has no dispatch base; vkCmdDispatchBase starts at 0");
        }
        commands(buffer).dispatch(x, y, z);
    }

    public static void vkCmdDispatchIndirect(VkCommandBuffer buffer, long indirect, long offset) {
        commands(buffer).dispatchIndirect(indirect, offset);
    }

    // ---- recorded transfers

    public static void vkCmdCopyBuffer(VkCommandBuffer buffer, long source, long target,
                                       VkBufferCopy.Buffer regions) {
        commands(buffer).copyBuffer(source, target, regions);
    }

    public static void vkCmdCopyBuffer2(VkCommandBuffer buffer, VkCopyBufferInfo2 info) {
        VkBufferCopy2.Buffer regions = info.pRegions();
        long[][] copies = new long[regions.remaining()][];
        for (int at = 0; at < copies.length; at++) {
            VkBufferCopy2 region = regions.get(regions.position() + at);
            copies[at] = new long[] {region.srcOffset(), region.dstOffset(), region.size()};
        }
        long source = info.srcBuffer();
        long target = info.dstBuffer();
        commands(buffer).add(replay -> replay.copyBuffer(source, target, copies));
    }

    public static void vkCmdCopyBufferToImage(VkCommandBuffer buffer, long source, long image,
                                              int layout, VkBufferImageCopy.Buffer regions) {
        commands(buffer).copyBufferToImage(source, image, CommandBuffer.regions(regions));
    }

    private static CommandBuffer.Region[] regions2(VkBufferImageCopy2.Buffer regions) {
        CommandBuffer.Region[] all = new CommandBuffer.Region[regions.remaining()];
        for (int at = 0; at < all.length; at++) {
            VkBufferImageCopy2 region = regions.get(regions.position() + at);
            all[at] = new CommandBuffer.Region(region.bufferOffset(), region.bufferRowLength(),
                    region.bufferImageHeight(),
                    CommandBuffer.Subresource.of(region.imageSubresource()),
                    region.imageOffset().x(), region.imageOffset().y(), region.imageOffset().z(),
                    region.imageExtent().width(), region.imageExtent().height(),
                    region.imageExtent().depth());
        }
        return all;
    }

    public static void vkCmdCopyBufferToImage2(VkCommandBuffer buffer,
                                               VkCopyBufferToImageInfo2 info) {
        commands(buffer).copyBufferToImage(info.srcBuffer(), info.dstImage(),
                regions2(info.pRegions()));
    }

    public static void vkCmdCopyImageToBuffer(VkCommandBuffer buffer, long image, int layout,
                                              long target, VkBufferImageCopy.Buffer regions) {
        commands(buffer).copyImageToBuffer(image, target, CommandBuffer.regions(regions));
    }

    public static void vkCmdCopyImageToBuffer2(VkCommandBuffer buffer,
                                               VkCopyImageToBufferInfo2 info) {
        commands(buffer).copyImageToBuffer(info.srcImage(), info.dstBuffer(),
                regions2(info.pRegions()));
    }

    public static void vkCmdCopyImage(VkCommandBuffer buffer, long source, int sourceLayout,
                                      long target, int targetLayout, VkImageCopy.Buffer regions) {
        commands(buffer).copyImage(source, target, regions);
    }

    public static void vkCmdCopyImage2(VkCommandBuffer buffer, VkCopyImageInfo2 info) {
        VkImageCopy2.Buffer regions = info.pRegions();
        CommandBuffer.ImageCopy[] copies = new CommandBuffer.ImageCopy[regions.remaining()];
        for (int at = 0; at < copies.length; at++) {
            VkImageCopy2 region = regions.get(regions.position() + at);
            copies[at] = new CommandBuffer.ImageCopy(
                    CommandBuffer.Subresource.of(region.srcSubresource()),
                    CommandBuffer.offset(region.srcOffset()),
                    CommandBuffer.Subresource.of(region.dstSubresource()),
                    CommandBuffer.offset(region.dstOffset()), new int[] {
                        region.extent().width(), region.extent().height(),
                        region.extent().depth()});
        }
        long source = info.srcImage();
        long target = info.dstImage();
        commands(buffer).add(replay -> replay.copyImage(source, target, copies));
    }

    public static void vkCmdBlitImage(VkCommandBuffer buffer, long source, int sourceLayout,
                                      long target, int targetLayout, VkImageBlit.Buffer regions,
                                      int filter) {
        commands(buffer).blitImage(source, target, regions, filter);
    }

    public static void vkCmdBlitImage2(VkCommandBuffer buffer, VkBlitImageInfo2 info) {
        VkImageBlit2.Buffer regions = info.pRegions();
        CommandBuffer.Blit[] blits = new CommandBuffer.Blit[regions.remaining()];
        for (int at = 0; at < blits.length; at++) {
            VkImageBlit2 region = regions.get(regions.position() + at);
            VkOffset3D.Buffer from = region.srcOffsets();
            VkOffset3D.Buffer to = region.dstOffsets();
            blits[at] = new CommandBuffer.Blit(
                    CommandBuffer.Subresource.of(region.srcSubresource()), new int[] {
                        from.get(0).x(), from.get(0).y(), from.get(0).z(), from.get(1).x(),
                        from.get(1).y(), from.get(1).z()},
                    CommandBuffer.Subresource.of(region.dstSubresource()), new int[] {
                        to.get(0).x(), to.get(0).y(), to.get(0).z(), to.get(1).x(),
                        to.get(1).y(), to.get(1).z()});
        }
        long source = info.srcImage();
        long target = info.dstImage();
        int filter = info.filter();
        for (CommandBuffer.Blit blit : blits) {
            commands(buffer).slots += Math.max(1, blit.source().layers());
        }
        commands(buffer).add(replay -> replay.blitImage(source, target, blits, filter));
    }

    public static void vkCmdResolveImage(VkCommandBuffer buffer, long source, int sourceLayout,
                                         long target, int targetLayout,
                                         VkImageResolve.Buffer regions) {
        commands(buffer).resolveImage(source, target, regions);
    }

    public static void vkCmdResolveImage2(VkCommandBuffer buffer, VkResolveImageInfo2 info) {
        VkImageResolve2.Buffer regions = info.pRegions();
        CommandBuffer.ImageCopy[] copies = new CommandBuffer.ImageCopy[regions.remaining()];
        for (int at = 0; at < copies.length; at++) {
            VkImageResolve2 region = regions.get(regions.position() + at);
            copies[at] = new CommandBuffer.ImageCopy(
                    CommandBuffer.Subresource.of(region.srcSubresource()),
                    CommandBuffer.offset(region.srcOffset()),
                    CommandBuffer.Subresource.of(region.dstSubresource()),
                    CommandBuffer.offset(region.dstOffset()), new int[] {
                        region.extent().width(), region.extent().height(),
                        region.extent().depth()});
        }
        long source = info.srcImage();
        long target = info.dstImage();
        commands(buffer).add(replay -> replay.resolveImage(source, target, copies));
    }

    public static void vkCmdClearColorImage(VkCommandBuffer buffer, long image, int layout,
                                            VkClearColorValue color,
                                            VkImageSubresourceRange.Buffer ranges) {
        float[] floats = new float[4];
        int[] ints = new int[4];
        for (int at = 0; at < 4; at++) {
            floats[at] = color.float32(at);
            ints[at] = color.int32(at);
        }
        commands(buffer).clearColorImage(image, new CommandBuffer.ClearValue(floats, ints, 0, 0),
                ranges);
    }

    public static void vkCmdClearDepthStencilImage(VkCommandBuffer buffer, long image,
                                                   int layout, VkClearDepthStencilValue value,
                                                   VkImageSubresourceRange.Buffer ranges) {
        commands(buffer).clearColorImage(image, new CommandBuffer.ClearValue(new float[4],
                new int[4], value.depth(), value.stencil()), ranges);
    }

    public static void vkCmdClearAttachments(VkCommandBuffer buffer,
                                             VkClearAttachment.Buffer attachments,
                                             VkClearRect.Buffer rects) {
        commands(buffer).clearAttachments(attachments, rects);
    }

    public static void vkCmdFillBuffer(VkCommandBuffer buffer, long target, long offset,
                                       long size, int data) {
        commands(buffer).fillBuffer(target, offset, size, data);
    }

    public static void vkCmdUpdateBuffer(VkCommandBuffer buffer, long target, long offset,
                                         Buffer data) {
        commands(buffer).updateBuffer(target, offset, data);
    }

    // ---- barriers and events

    public static void vkCmdPipelineBarrier(VkCommandBuffer buffer, int sourceStages,
            int targetStages, int dependencies, VkMemoryBarrier.Buffer memory,
            VkBufferMemoryBarrier.Buffer buffers, VkImageMemoryBarrier.Buffer images) {
    }

    public static void vkCmdPipelineBarrier2(VkCommandBuffer buffer, VkDependencyInfo info) {
    }

    public static void vkCmdSetEvent(VkCommandBuffer buffer, long event, int stages) {
        commands(buffer).add(replay -> get(event, Event.class).set = true);
    }

    public static void vkCmdSetEvent2(VkCommandBuffer buffer, long event, VkDependencyInfo info) {
        vkCmdSetEvent(buffer, event, 0);
    }

    public static void vkCmdResetEvent(VkCommandBuffer buffer, long event, int stages) {
        commands(buffer).add(replay -> get(event, Event.class).set = false);
    }

    public static void vkCmdResetEvent2(VkCommandBuffer buffer, long event, long stages) {
        vkCmdResetEvent(buffer, event, 0);
    }

    public static void vkCmdWaitEvents(VkCommandBuffer buffer, LongBuffer events,
            int sourceStages, int targetStages, VkMemoryBarrier.Buffer memory,
            VkBufferMemoryBarrier.Buffer buffers, VkImageMemoryBarrier.Buffer images) {
    }

    public static void vkCmdWaitEvents2(VkCommandBuffer buffer, LongBuffer events,
                                        VkDependencyInfo.Buffer infos) {
    }

    public static int vkCreateEvent(VkDevice device, VkEventCreateInfo info,
                                    VkAllocationCallbacks allocator, LongBuffer event) {
        return created(new Event(), event);
    }

    public static void vkDestroyEvent(VkDevice device, long event,
                                      VkAllocationCallbacks allocator) {
        destroy(event);
    }

    public static int vkGetEventStatus(VkDevice device, long event) {
        device(device).queue.complete();
        return get(event, Event.class).set ? VK_EVENT_SET : VK_EVENT_RESET;
    }

    public static int vkSetEvent(VkDevice device, long event) {
        get(event, Event.class).set = true;
        return VK_SUCCESS;
    }

    public static int vkResetEvent(VkDevice device, long event) {
        get(event, Event.class).set = false;
        return VK_SUCCESS;
    }

    // ---- queries

    public static int vkCreateQueryPool(VkDevice device, VkQueryPoolCreateInfo info,
                                        VkAllocationCallbacks allocator, LongBuffer pool) {
        if (info.queryType() == VK_QUERY_TYPE_PIPELINE_STATISTICS) {
            return VK_ERROR_FEATURE_NOT_PRESENT;
        }
        return created(new QueryPool(info.queryType(), info.queryCount()), pool);
    }

    public static void vkDestroyQueryPool(VkDevice device, long pool,
                                          VkAllocationCallbacks allocator) {
        destroy(pool);
    }

    public static void vkCmdBeginQuery(VkCommandBuffer buffer, long pool, int query, int flags) {
        commands(buffer).queryInPass(pool);
        commands(buffer).add(replay -> replay.beginQuery(pool, query));
    }

    public static void vkCmdEndQuery(VkCommandBuffer buffer, long pool, int query) {
        commands(buffer).add(replay -> replay.endQuery(pool));
    }

    public static void vkCmdResetQueryPool(VkCommandBuffer buffer, long pool, int first,
                                           int count) {
        commands(buffer).add(replay -> replay.resetQueries(pool, first, count));
    }

    public static void vkResetQueryPool(VkDevice device, long pool, int first, int count) {
        QueryPool object = get(pool, QueryPool.class);
        for (int at = first; at < Math.min(object.count, first + count); at++) {
            object.available[at] = false;
        }
    }

    public static void vkCmdWriteTimestamp(VkCommandBuffer buffer, int stage, long pool,
                                           int query) {
        commands(buffer).add(replay -> replay.timestamp(pool, query));
    }

    public static void vkCmdWriteTimestamp2(VkCommandBuffer buffer, long stage, long pool,
                                            int query) {
        vkCmdWriteTimestamp(buffer, 0, pool, query);
    }

    public static void vkCmdCopyQueryPoolResults(VkCommandBuffer buffer, long pool, int first,
                                                 int count, long target, long offset,
                                                 long stride, int flags) {
        commands(buffer).add(replay -> replay.copyQueryResults(pool, first, count, target,
                offset, stride, flags));
    }

    public static int vkGetQueryPoolResults(VkDevice device, long pool, int first, int count,
                                            Buffer data, long stride, int flags) {
        QueryPool object = get(pool, QueryPool.class);
        Queue queue = device(device).queue;
        if ((flags & VK_QUERY_RESULT_WAIT_BIT) != 0) {
            queue.waitIdle();
        } else {
            queue.complete();
        }
        boolean wide = (flags & VK_QUERY_RESULT_64_BIT) != 0;
        boolean availability = (flags & VK_QUERY_RESULT_WITH_AVAILABILITY_BIT) != 0;
        int result = VK_SUCCESS;
        int each = wide ? 8 : 4;
        int unit = data instanceof ByteBuffer ? 1 : data instanceof LongBuffer ? 8 : 4;
        for (int at = 0; at < count; at++) {
            int query = first + at;
            boolean ready = object.available[query] || object.type != 0;
            if (!ready) {
                result = VK_NOT_READY;
            }
            long base = at * stride;
            if (ready || (flags & VK_QUERY_RESULT_PARTIAL_BIT) != 0) {
                put(data, base, unit, each, object.results[query]);
            }
            if (availability) {
                put(data, base + each, unit, each, ready ? 1 : 0);
            }
        }
        return result;
    }

    private static void put(Buffer data, long byteOffset, int unit, int width, long value) {
        int index = data.position() + (int) (byteOffset / unit);
        if (data instanceof ByteBuffer bytes) {
            bytes.order(java.nio.ByteOrder.LITTLE_ENDIAN);
            if (width == 8) {
                bytes.putLong(index, value);
            } else {
                bytes.putInt(index, (int) value);
            }
        } else if (data instanceof LongBuffer longs) {
            longs.put(index, value);
        } else if (data instanceof IntBuffer ints) {
            ints.put(index, (int) value);
        }
    }

    // ---- synchronization

    public static int vkCreateFence(VkDevice device, VkFenceCreateInfo info,
                                    VkAllocationCallbacks allocator, LongBuffer fence) {
        Fence created = new Fence();
        created.signaled = (info.flags() & VK_FENCE_CREATE_SIGNALED_BIT) != 0;
        return created(created, fence);
    }

    public static void vkDestroyFence(VkDevice device, long fence,
                                      VkAllocationCallbacks allocator) {
        destroy(fence);
    }

    public static int vkResetFences(VkDevice device, LongBuffer fences) {
        for (int at = 0; at < fences.remaining(); at++) {
            get(fences.get(fences.position() + at), Fence.class).signaled = false;
        }
        return VK_SUCCESS;
    }

    public static int vkGetFenceStatus(VkDevice device, long fence) {
        Fence object = get(fence, Fence.class);
        if (!object.signaled && object.pending != null && object.pending.done) {
            device(device).queue.complete();
        }
        return object.signaled ? VK_SUCCESS : VK_NOT_READY;
    }

    public static int vkWaitForFences(VkDevice device, LongBuffer fences, boolean all,
                                      long timeout) {
        Queue queue = device(device).queue;
        boolean waited = false;
        for (int at = 0; at < fences.remaining(); at++) {
            Fence fence = get(fences.get(fences.position() + at), Fence.class);
            if (!fence.signaled && fence.pending != null) {
                if (timeout == 0 && !fence.pending.done) {
                    return VK_TIMEOUT;
                }
                queue.waitFor(fence.pending);
                waited = true;
            }
        }
        if (!waited) {
            queue.complete();
        }
        boolean any = false;
        boolean every = true;
        for (int at = 0; at < fences.remaining(); at++) {
            boolean signaled = get(fences.get(fences.position() + at), Fence.class).signaled;
            any |= signaled;
            every &= signaled;
        }
        return (all ? every : any) ? VK_SUCCESS : VK_TIMEOUT;
    }

    public static int vkCreateSemaphore(VkDevice device, VkSemaphoreCreateInfo info,
                                        VkAllocationCallbacks allocator, LongBuffer semaphore) {
        long type = find(info.pNext(), VK12.VK_STRUCTURE_TYPE_SEMAPHORE_TYPE_CREATE_INFO);
        boolean timeline = false;
        long value = 0;
        if (type != MemoryUtil.NULL) {
            VkSemaphoreTypeCreateInfo typed = VkSemaphoreTypeCreateInfo.create(type);
            timeline = typed.semaphoreType() == VK12.VK_SEMAPHORE_TYPE_TIMELINE;
            value = typed.initialValue();
        }
        return created(new Semaphore(timeline, value), semaphore);
    }

    public static void vkDestroySemaphore(VkDevice device, long semaphore,
                                          VkAllocationCallbacks allocator) {
        destroy(semaphore);
    }

    public static int vkGetSemaphoreCounterValue(VkDevice device, long semaphore,
                                                 LongBuffer value) {
        device(device).queue.complete();
        value.put(value.position(), get(semaphore, Semaphore.class).value);
        return VK_SUCCESS;
    }

    public static int vkSignalSemaphore(VkDevice device, VkSemaphoreSignalInfo info) {
        get(info.semaphore(), Semaphore.class).value = info.value();
        return VK_SUCCESS;
    }

    public static int vkWaitSemaphores(VkDevice device, VkSemaphoreWaitInfo info, long timeout) {
        Queue queue = device(device).queue;
        LongBuffer semaphores = info.pSemaphores();
        LongBuffer values = info.pValues();
        boolean any = (info.flags() & VK12.VK_SEMAPHORE_WAIT_ANY_BIT) != 0;
        for (int round = 0; round < 2; round++) {
            boolean every = true;
            boolean some = false;
            for (int at = 0; at < semaphores.remaining(); at++) {
                boolean reached = get(semaphores.get(semaphores.position() + at),
                        Semaphore.class).value >= values.get(values.position() + at);
                every &= reached;
                some |= reached;
            }
            if (any ? some : every) {
                return VK_SUCCESS;
            }
            if (round == 0) {
                if (timeout == 0) {
                    queue.complete();
                } else {
                    queue.waitIdle();
                }
            }
        }
        return VK_TIMEOUT;
    }

    private static List<Queue.Step> timelineSignals(LongBuffer semaphores, LongBuffer values) {
        List<Queue.Step> signals = new ArrayList<>();
        for (int at = 0; semaphores != null && values != null && at < semaphores.remaining()
                && at < values.remaining(); at++) {
            Semaphore semaphore = Resources.find(semaphores.get(semaphores.position() + at),
                    Semaphore.class);
            long value = values.get(values.position() + at);
            if (semaphore != null && semaphore.timeline) {
                signals.add(() -> semaphore.value = Math.max(semaphore.value, value));
            }
        }
        return signals;
    }

    public static int vkQueueSubmit(VkQueue queue, VkSubmitInfo.Buffer submits, long fence) {
        return guard(() -> {
            Device device = device(queue);
            List<CommandBuffer> buffers = new ArrayList<>();
            List<Queue.Step> signals = new ArrayList<>();
            for (int at = 0; submits != null && at < submits.remaining(); at++) {
                VkSubmitInfo submit = submits.get(submits.position() + at);
                PointerBuffer handles = submit.pCommandBuffers();
                for (int index = 0; handles != null && index < handles.remaining(); index++) {
                    buffers.add(get(handles.get(handles.position() + index),
                            CommandBuffer.class));
                }
                long timeline = find(submit.pNext(),
                        VK12.VK_STRUCTURE_TYPE_TIMELINE_SEMAPHORE_SUBMIT_INFO);
                if (timeline != MemoryUtil.NULL) {
                    signals.addAll(timelineSignals(submit.pSignalSemaphores(),
                            VkTimelineSemaphoreSubmitInfo.create(timeline)
                                    .pSignalSemaphoreValues()));
                }
            }
            device.queue.submit(buffers, fence == VK_NULL_HANDLE ? null
                    : get(fence, Fence.class), signals);
            return VK_SUCCESS;
        });
    }

    public static int vkQueueSubmit2(VkQueue queue, VkSubmitInfo2.Buffer submits, long fence) {
        return guard(() -> {
            Device device = device(queue);
            List<CommandBuffer> buffers = new ArrayList<>();
            List<Queue.Step> signals = new ArrayList<>();
            for (int at = 0; submits != null && at < submits.remaining(); at++) {
                VkSubmitInfo2 submit = submits.get(submits.position() + at);
                VkCommandBufferSubmitInfo.Buffer infos = submit.pCommandBufferInfos();
                for (int index = 0; infos != null && index < infos.remaining(); index++) {
                    buffers.add(get(infos.get(infos.position() + index).commandBuffer(),
                            CommandBuffer.class));
                }
                VkSemaphoreSubmitInfo.Buffer signalInfos = submit.pSignalSemaphoreInfos();
                for (int index = 0; signalInfos != null && index < signalInfos.remaining();
                        index++) {
                    VkSemaphoreSubmitInfo info = signalInfos.get(signalInfos.position() + index);
                    Semaphore semaphore = Resources.find(info.semaphore(), Semaphore.class);
                    long value = info.value();
                    if (semaphore != null && semaphore.timeline) {
                        signals.add(() -> semaphore.value = Math.max(semaphore.value, value));
                    }
                }
            }
            device.queue.submit(buffers, fence == VK_NULL_HANDLE ? null
                    : get(fence, Fence.class), signals);
            return VK_SUCCESS;
        });
    }

    public static int vkQueueBindSparse(VkQueue queue, VkBindSparseInfo.Buffer infos,
                                        long fence) {
        return VK_ERROR_FEATURE_NOT_PRESENT;
    }

    // ---- swapchains

    public static int vkCreateSwapchainKHR(VkDevice device, VkSwapchainCreateInfoKHR info,
                                           VkAllocationCallbacks allocator,
                                           LongBuffer swapchain) {
        return guard(() -> {
            Device owner = device(device);
            Surface surface = get(info.surface(), Surface.class);
            Swapchain old = Resources.find(info.oldSwapchain(), Swapchain.class);
            if (old != null) {
                old.retired = true;
            }
            int width = Math.max(1, info.imageExtent().width());
            int height = Math.max(1, info.imageExtent().height());
            int count = Math.max(2, Math.min(3, info.minImageCount()));
            long[] images = new long[count];
            for (int at = 0; at < count; at++) {
                images[at] = Resources.add(new Image(owner.gpu, 1, info.imageFormat(), width,
                        height, 1, 1, 1, 1, info.imageUsage() | 0x10 | 0x4 | 0x1 | 0x2, 0x8));
            }
            return created(new Swapchain(surface, images, width, height), swapchain);
        });
    }

    public static void vkDestroySwapchainKHR(VkDevice device, long swapchain,
                                             VkAllocationCallbacks allocator) {
        Swapchain object = Resources.find(swapchain, Swapchain.class);
        if (object != null) {
            for (long image : object.images) {
                vkDestroyImage(device, image, allocator);
            }
            destroy(swapchain);
        }
    }

    public static int vkGetSwapchainImagesKHR(VkDevice device, long swapchain, IntBuffer count,
                                              LongBuffer images) {
        Swapchain object = get(swapchain, Swapchain.class);
        return count(count, object.images.length, images == null ? null : () -> {
            for (int at = 0; at < count.get(count.position()); at++) {
                images.put(images.position() + at, object.images[at]);
            }
            return 0;
        });
    }

    private static boolean resized(Swapchain swapchain) {
        DisplaySurface display = swapchain.surface.display;
        return display.width() != swapchain.width || display.height() != swapchain.height;
    }

    public static int vkAcquireNextImageKHR(VkDevice device, long swapchain, long timeout,
                                            long semaphore, long fence, IntBuffer index) {
        Swapchain object = get(swapchain, Swapchain.class);
        if (object.retired) {
            return KHRSwapchain.VK_ERROR_OUT_OF_DATE_KHR;
        }
        index.put(index.position(), object.next);
        object.next = (object.next + 1) % object.images.length;
        if (fence != VK_NULL_HANDLE) {
            device(device).queue.signal(get(fence, Fence.class), List.of());
        }
        return resized(object) ? KHRSwapchain.VK_SUBOPTIMAL_KHR : VK_SUCCESS;
    }

    public static int vkAcquireNextImage2KHR(VkDevice device, VkAcquireNextImageInfoKHR info,
                                             IntBuffer index) {
        return vkAcquireNextImageKHR(device, info.swapchain(), info.timeout(), info.semaphore(),
                info.fence(), index);
    }

    public static int vkQueuePresentKHR(VkQueue queue, VkPresentInfoKHR info) {
        return guard(() -> {
            Device device = device(queue);
            LongBuffer swapchains = info.pSwapchains();
            IntBuffer indices = info.pImageIndices();
            IntBuffer results = info.pResults();
            int result = VK_SUCCESS;
            DisplaySurface shown = null;
            for (int at = 0; at < swapchains.remaining(); at++) {
                Swapchain swapchain = get(swapchains.get(swapchains.position() + at),
                        Swapchain.class);
                Image image = get(swapchain.images[indices.get(indices.position() + at)],
                        Image.class);
                device.gpu.present(image.raw(device.gpu));
                shown = swapchain.surface.display;
                int outcome = resized(swapchain) ? KHRSwapchain.VK_SUBOPTIMAL_KHR : VK_SUCCESS;
                if (results != null) {
                    results.put(results.position() + at, outcome);
                }
                if (outcome != VK_SUCCESS) {
                    result = outcome;
                }
            }
            if (shown != null) {
                shown.present();
            }
            device.queue.complete();
            return result;
        });
    }

    public static int vkGetDeviceGroupPresentCapabilitiesKHR(VkDevice device,
            VkDeviceGroupPresentCapabilitiesKHR capabilities) {
        ByteBuffer bytes = Memory.at(capabilities.address(),
                VkDeviceGroupPresentCapabilitiesKHR.SIZEOF);
        bytes.putInt(VkDeviceGroupPresentCapabilitiesKHR.PRESENTMASK, 1);
        bytes.putInt(VkDeviceGroupPresentCapabilitiesKHR.MODES, 1);
        return VK_SUCCESS;
    }

    public static int vkGetDeviceGroupSurfacePresentModesKHR(VkDevice device, long surface,
                                                             IntBuffer modes) {
        modes.put(modes.position(), 1);
        return VK_SUCCESS;
    }

    // ---- private data

    public static int vkCreatePrivateDataSlot(VkDevice device, VkPrivateDataSlotCreateInfo info,
                                              VkAllocationCallbacks allocator, LongBuffer slot) {
        return created(new Object(), slot);
    }

    public static void vkDestroyPrivateDataSlot(VkDevice device, long slot,
                                                VkAllocationCallbacks allocator) {
        destroy(slot);
    }

    public static int vkSetPrivateData(VkDevice device, int type, long handle, long slot,
                                       long data) {
        PRIVATE_DATA.put(type + ":" + handle + ":" + slot, data);
        return VK_SUCCESS;
    }

    public static void vkGetPrivateData(VkDevice device, int type, long handle, long slot,
                                        LongBuffer data) {
        Long value = PRIVATE_DATA.get(type + ":" + handle + ":" + slot);
        data.put(data.position(), value == null ? 0 : value);
    }
}
