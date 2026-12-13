package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkExtent3D;
import org.lwjgl.vulkan.VkFormatProperties;
import org.lwjgl.vulkan.VkImageFormatProperties;
import org.lwjgl.vulkan.VkMemoryHeap;
import org.lwjgl.vulkan.VkMemoryType;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceLimits;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan13Features;
import org.lwjgl.vulkan.VkQueueFamilyProperties;

// what the one physical device reports, from the webgpu adapter's limits and features
final class Properties {
    static final int API_VERSION = VK10.VK_MAKE_API_VERSION(0, 1, 3, 0);
    static final int[] MEMORY_TYPES = {0x1, 0x2 | 0x4, 0x1 | 0x2 | 0x4, 0x2 | 0x4 | 0x8,
            0x2 | 0x8};
    static final int[] MEMORY_HEAPS = {0, 1, 0, 1, 1};

    private Properties() {
    }

    static ByteBuffer bytes(long address, int size) {
        return Memory.at(address, size);
    }

    static void name(ByteBuffer bytes, int offset, String text, int max) {
        byte[] encoded = text.getBytes(StandardCharsets.UTF_8);
        int length = Math.min(encoded.length, max - 1);
        for (int at = 0; at < max; at++) {
            bytes.put(offset + at, at < length ? encoded[at] : 0);
        }
    }

    static void properties(WebGpu gpu, VkPhysicalDeviceProperties properties) {
        ByteBuffer bytes = bytes(properties.address(), VkPhysicalDeviceProperties.SIZEOF);
        bytes.putInt(VkPhysicalDeviceProperties.APIVERSION, API_VERSION);
        bytes.putInt(VkPhysicalDeviceProperties.DRIVERVERSION, VK10.VK_MAKE_VERSION(1, 0, 0));
        bytes.putInt(VkPhysicalDeviceProperties.VENDORID, 0);
        bytes.putInt(VkPhysicalDeviceProperties.DEVICEID, 0);
        bytes.putInt(VkPhysicalDeviceProperties.DEVICETYPE,
                VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU);
        String description = gpu.adapterInfo("description");
        if (description == null || description.isEmpty()) {
            description = gpu.adapterInfo("vendor");
        }
        name(bytes, VkPhysicalDeviceProperties.DEVICENAME, description == null
                || description.isEmpty() ? "WebGPU" : "WebGPU (" + description + ")", 256);
        limits(gpu, bytes, VkPhysicalDeviceProperties.LIMITS);
    }

    private static void limits(WebGpu gpu, ByteBuffer bytes, int base) {
        int max2d = (int) gpu.limit("maxTextureDimension2D");
        int samplers = (int) gpu.limit("maxSamplersPerShaderStage");
        int uniforms = (int) gpu.limit("maxUniformBuffersPerShaderStage");
        int storage = (int) gpu.limit("maxStorageBuffersPerShaderStage");
        int textures = (int) gpu.limit("maxSampledTexturesPerShaderStage");
        int images = (int) gpu.limit("maxStorageTexturesPerShaderStage");
        int interStage = (int) gpu.limit("maxInterStageShaderVariables");
        int colors = (int) gpu.limit("maxColorAttachments");
        int[] ints = {
            VkPhysicalDeviceLimits.MAXIMAGEDIMENSION1D, (int) gpu.limit("maxTextureDimension1D"),
            VkPhysicalDeviceLimits.MAXIMAGEDIMENSION2D, max2d,
            VkPhysicalDeviceLimits.MAXIMAGEDIMENSION3D, (int) gpu.limit("maxTextureDimension3D"),
            VkPhysicalDeviceLimits.MAXIMAGEDIMENSIONCUBE, max2d,
            VkPhysicalDeviceLimits.MAXIMAGEARRAYLAYERS, (int) gpu.limit("maxTextureArrayLayers"),
            VkPhysicalDeviceLimits.MAXTEXELBUFFERELEMENTS, 65536,
            VkPhysicalDeviceLimits.MAXUNIFORMBUFFERRANGE,
            (int) Math.min(Integer.MAX_VALUE, gpu.limit("maxUniformBufferBindingSize")),
            VkPhysicalDeviceLimits.MAXSTORAGEBUFFERRANGE,
            (int) Math.min(Integer.MAX_VALUE, gpu.limit("maxStorageBufferBindingSize")),
            VkPhysicalDeviceLimits.MAXPUSHCONSTANTSSIZE, 128,
            VkPhysicalDeviceLimits.MAXMEMORYALLOCATIONCOUNT, 4096,
            VkPhysicalDeviceLimits.MAXSAMPLERALLOCATIONCOUNT, 4000,
            VkPhysicalDeviceLimits.MAXBOUNDDESCRIPTORSETS, (int) gpu.limit("maxBindGroups") - 1,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORSAMPLERS, samplers,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORUNIFORMBUFFERS, uniforms,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORSTORAGEBUFFERS, storage,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORSAMPLEDIMAGES, textures,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORSTORAGEIMAGES, images,
            VkPhysicalDeviceLimits.MAXPERSTAGEDESCRIPTORINPUTATTACHMENTS, Math.min(4, textures),
            VkPhysicalDeviceLimits.MAXPERSTAGERESOURCES,
            samplers + uniforms + storage + textures + images,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETSAMPLERS, samplers,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETUNIFORMBUFFERS, uniforms,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETUNIFORMBUFFERSDYNAMIC,
            (int) gpu.limit("maxDynamicUniformBuffersPerPipelineLayout"),
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETSTORAGEBUFFERS, storage,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETSTORAGEBUFFERSDYNAMIC,
            (int) gpu.limit("maxDynamicStorageBuffersPerPipelineLayout"),
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETSAMPLEDIMAGES, textures,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETSTORAGEIMAGES, images,
            VkPhysicalDeviceLimits.MAXDESCRIPTORSETINPUTATTACHMENTS, Math.min(4, textures),
            VkPhysicalDeviceLimits.MAXVERTEXINPUTATTRIBUTES, (int) gpu.limit("maxVertexAttributes"),
            VkPhysicalDeviceLimits.MAXVERTEXINPUTBINDINGS, (int) gpu.limit("maxVertexBuffers"),
            VkPhysicalDeviceLimits.MAXVERTEXINPUTATTRIBUTEOFFSET, 2047,
            VkPhysicalDeviceLimits.MAXVERTEXINPUTBINDINGSTRIDE,
            (int) gpu.limit("maxVertexBufferArrayStride"),
            VkPhysicalDeviceLimits.MAXVERTEXOUTPUTCOMPONENTS, interStage * 4,
            VkPhysicalDeviceLimits.MAXFRAGMENTINPUTCOMPONENTS, interStage * 4,
            VkPhysicalDeviceLimits.MAXFRAGMENTOUTPUTATTACHMENTS, colors,
            VkPhysicalDeviceLimits.MAXFRAGMENTCOMBINEDOUTPUTRESOURCES, colors + images + storage,
            VkPhysicalDeviceLimits.MAXCOMPUTESHAREDMEMORYSIZE,
            (int) gpu.limit("maxComputeWorkgroupStorageSize"),
            VkPhysicalDeviceLimits.MAXCOMPUTEWORKGROUPINVOCATIONS,
            (int) gpu.limit("maxComputeInvocationsPerWorkgroup"),
            VkPhysicalDeviceLimits.SUBPIXELPRECISIONBITS, 8,
            VkPhysicalDeviceLimits.SUBTEXELPRECISIONBITS, 8,
            VkPhysicalDeviceLimits.MIPMAPPRECISIONBITS, 8,
            VkPhysicalDeviceLimits.MAXDRAWINDEXEDINDEXVALUE, -1,
            VkPhysicalDeviceLimits.MAXDRAWINDIRECTCOUNT, Integer.MAX_VALUE,
            VkPhysicalDeviceLimits.MAXVIEWPORTS, 1,
            VkPhysicalDeviceLimits.MINTEXELOFFSET, -8,
            VkPhysicalDeviceLimits.MAXTEXELOFFSET, 7,
            VkPhysicalDeviceLimits.MINTEXELGATHEROFFSET, -8,
            VkPhysicalDeviceLimits.MAXTEXELGATHEROFFSET, 7,
            VkPhysicalDeviceLimits.SUBPIXELINTERPOLATIONOFFSETBITS, 4,
            VkPhysicalDeviceLimits.MAXFRAMEBUFFERWIDTH, max2d,
            VkPhysicalDeviceLimits.MAXFRAMEBUFFERHEIGHT, max2d,
            VkPhysicalDeviceLimits.MAXFRAMEBUFFERLAYERS, 1,
            VkPhysicalDeviceLimits.FRAMEBUFFERCOLORSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.FRAMEBUFFERDEPTHSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.FRAMEBUFFERSTENCILSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.FRAMEBUFFERNOATTACHMENTSSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.MAXCOLORATTACHMENTS, colors,
            VkPhysicalDeviceLimits.SAMPLEDIMAGECOLORSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.SAMPLEDIMAGEINTEGERSAMPLECOUNTS, 0x1,
            VkPhysicalDeviceLimits.SAMPLEDIMAGEDEPTHSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.SAMPLEDIMAGESTENCILSAMPLECOUNTS, 0x5,
            VkPhysicalDeviceLimits.STORAGEIMAGESAMPLECOUNTS, 0x1,
            VkPhysicalDeviceLimits.MAXSAMPLEMASKWORDS, 1,
            VkPhysicalDeviceLimits.DISCRETEQUEUEPRIORITIES, 2,
            VkPhysicalDeviceLimits.STANDARDSAMPLELOCATIONS, 1,
        };
        for (int at = 0; at < ints.length; at += 2) {
            bytes.putInt(base + ints[at], ints[at + 1]);
        }
        int count = VkPhysicalDeviceLimits.MAXCOMPUTEWORKGROUPCOUNT;
        int size = VkPhysicalDeviceLimits.MAXCOMPUTEWORKGROUPSIZE;
        String[] axes = {"X", "Y", "Z"};
        for (int axis = 0; axis < 3; axis++) {
            bytes.putInt(base + count + axis * 4,
                    (int) gpu.limit("maxComputeWorkgroupsPerDimension"));
            bytes.putInt(base + size + axis * 4,
                    (int) gpu.limit("maxComputeWorkgroupSize" + axes[axis]));
        }
        bytes.putInt(base + VkPhysicalDeviceLimits.MAXVIEWPORTDIMENSIONS, max2d);
        bytes.putInt(base + VkPhysicalDeviceLimits.MAXVIEWPORTDIMENSIONS + 4, max2d);
        bytes.putFloat(base + VkPhysicalDeviceLimits.VIEWPORTBOUNDSRANGE, -2f * max2d);
        bytes.putFloat(base + VkPhysicalDeviceLimits.VIEWPORTBOUNDSRANGE + 4, 2f * max2d - 1);
        bytes.putFloat(base + VkPhysicalDeviceLimits.MAXSAMPLERANISOTROPY, 16);
        bytes.putFloat(base + VkPhysicalDeviceLimits.MININTERPOLATIONOFFSET, -0.5f);
        bytes.putFloat(base + VkPhysicalDeviceLimits.MAXINTERPOLATIONOFFSET, 0.4375f);
        bytes.putFloat(base + VkPhysicalDeviceLimits.TIMESTAMPPERIOD, 1);
        bytes.putFloat(base + VkPhysicalDeviceLimits.POINTSIZERANGE, 1);
        bytes.putFloat(base + VkPhysicalDeviceLimits.POINTSIZERANGE + 4, 1);
        bytes.putFloat(base + VkPhysicalDeviceLimits.LINEWIDTHRANGE, 1);
        bytes.putFloat(base + VkPhysicalDeviceLimits.LINEWIDTHRANGE + 4, 1);
        long[] longs = {
            VkPhysicalDeviceLimits.BUFFERIMAGEGRANULARITY, 1,
            VkPhysicalDeviceLimits.MINMEMORYMAPALIGNMENT, 64,
            VkPhysicalDeviceLimits.MINTEXELBUFFEROFFSETALIGNMENT, 256,
            VkPhysicalDeviceLimits.MINUNIFORMBUFFEROFFSETALIGNMENT,
            (long) gpu.limit("minUniformBufferOffsetAlignment"),
            VkPhysicalDeviceLimits.MINSTORAGEBUFFEROFFSETALIGNMENT,
            (long) gpu.limit("minStorageBufferOffsetAlignment"),
            VkPhysicalDeviceLimits.OPTIMALBUFFERCOPYOFFSETALIGNMENT, 256,
            VkPhysicalDeviceLimits.OPTIMALBUFFERCOPYROWPITCHALIGNMENT, 256,
            VkPhysicalDeviceLimits.NONCOHERENTATOMSIZE, 4,
        };
        for (int at = 0; at < longs.length; at += 2) {
            bytes.putLong(base + (int) longs[at], longs[at + 1]);
        }
    }

    static void features(WebGpu gpu, VkPhysicalDeviceFeatures features) {
        features.robustBufferAccess(true)
                .fullDrawIndexUint32(true)
                .imageCubeArray(true)
                .independentBlend(true)
                .multiDrawIndirect(true)
                .drawIndirectFirstInstance(gpu.hasFeature("indirect-first-instance"))
                .depthClamp(gpu.hasFeature("depth-clip-control"))
                .depthBiasClamp(true)
                .dualSrcBlend(gpu.hasFeature("dual-source-blending"))
                .samplerAnisotropy(true)
                .textureCompressionETC2(gpu.hasFeature("texture-compression-etc2"))
                .textureCompressionASTC_LDR(gpu.hasFeature("texture-compression-astc"))
                .textureCompressionBC(gpu.hasFeature("texture-compression-bc"))
                .occlusionQueryPrecise(true)
                .fragmentStoresAndAtomics(true)
                .shaderImageGatherExtended(true);
    }

    static void features11(VkPhysicalDeviceVulkan11Features features) {
        features.multiview(false);
    }

    static void features12(VkPhysicalDeviceVulkan12Features features) {
        features.hostQueryReset(true)
                .timelineSemaphore(true)
                .uniformBufferStandardLayout(true)
                .scalarBlockLayout(true)
                .separateDepthStencilLayouts(true)
                .imagelessFramebuffer(true);
    }

    static void features13(VkPhysicalDeviceVulkan13Features features) {
        features.robustImageAccess(true)
                .pipelineCreationCacheControl(true)
                .privateData(true)
                .shaderDemoteToHelperInvocation(true)
                .shaderTerminateInvocation(true)
                .synchronization2(true)
                .shaderZeroInitializeWorkgroupMemory(true)
                .dynamicRendering(true)
                .maintenance4(true);
    }

    // sets every feature the chain names that this device has
    static void chain(WebGpu gpu, long next) {
        while (next != MemoryUtil.NULL) {
            int type = bytes(next, 16).getInt(0);
            if (type == VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES) {
                features11(VkPhysicalDeviceVulkan11Features.create(next));
            } else if (type == VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES) {
                features12(VkPhysicalDeviceVulkan12Features.create(next));
            } else if (type == VK13.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES) {
                features13(VkPhysicalDeviceVulkan13Features.create(next));
            } else if (type == VK13.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DYNAMIC_RENDERING_FEATURES
                    || type == VK13.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SYNCHRONIZATION_2_FEATURES
                    || type == VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TIMELINE_SEMAPHORE_FEATURES
                    || type == VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_HOST_QUERY_RESET_FEATURES) {
                bytes(next, 20).putInt(16, 1);
            } else if (type == VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_PROPERTIES) {
                ByteBuffer bytes = bytes(next,
                        org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Properties.SIZEOF);
                bytes.putInt(16, VK12.VK_DRIVER_ID_MESA_LLVMPIPE);
                name(bytes, 20, "Flagon", 256);
            } else if (type == VK11.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MAINTENANCE_3_PROPERTIES) {
                ByteBuffer bytes = bytes(next, 32);
                bytes.putInt(16, 4096);
                bytes.putLong(24, 1L << 30);
            }
            next = bytes(next, 16).getLong(8);
        }
    }

    static void queueFamily(VkQueueFamilyProperties family) {
        ByteBuffer bytes = bytes(family.address(), VkQueueFamilyProperties.SIZEOF);
        bytes.putInt(VkQueueFamilyProperties.QUEUEFLAGS, 0x1 | 0x2 | 0x4);
        bytes.putInt(VkQueueFamilyProperties.QUEUECOUNT, 1);
        bytes.putInt(VkQueueFamilyProperties.TIMESTAMPVALIDBITS, 0);
        int extent = VkQueueFamilyProperties.MINIMAGETRANSFERGRANULARITY;
        bytes.putInt(extent + VkExtent3D.WIDTH, 1);
        bytes.putInt(extent + VkExtent3D.HEIGHT, 1);
        bytes.putInt(extent + VkExtent3D.DEPTH, 1);
    }

    static void memory(VkPhysicalDeviceMemoryProperties properties) {
        ByteBuffer bytes = bytes(properties.address(), VkPhysicalDeviceMemoryProperties.SIZEOF);
        bytes.putInt(VkPhysicalDeviceMemoryProperties.MEMORYTYPECOUNT, MEMORY_TYPES.length);
        for (int at = 0; at < MEMORY_TYPES.length; at++) {
            int base = VkPhysicalDeviceMemoryProperties.MEMORYTYPES + at * VkMemoryType.SIZEOF;
            bytes.putInt(base + VkMemoryType.PROPERTYFLAGS, MEMORY_TYPES[at]);
            bytes.putInt(base + VkMemoryType.HEAPINDEX, MEMORY_HEAPS[at]);
        }
        bytes.putInt(VkPhysicalDeviceMemoryProperties.MEMORYHEAPCOUNT, 2);
        long[] sizes = {1L << 31, 1L << 31};
        for (int at = 0; at < 2; at++) {
            int base = VkPhysicalDeviceMemoryProperties.MEMORYHEAPS + at * VkMemoryHeap.SIZEOF;
            bytes.putLong(base + VkMemoryHeap.SIZE, sizes[at]);
            bytes.putInt(base + VkMemoryHeap.FLAGS, at == 0 ? 0x1 : 0);
        }
    }

    static void format(WebGpu gpu, int format, VkFormatProperties properties) {
        ByteBuffer bytes = bytes(properties.address(), VkFormatProperties.SIZEOF);
        int features = Formats.features(gpu, format);
        int tiling = features & ~Formats.VERTEX;
        bytes.putInt(VkFormatProperties.LINEARTILINGFEATURES, tiling);
        bytes.putInt(VkFormatProperties.OPTIMALTILINGFEATURES, tiling);
        bytes.putInt(VkFormatProperties.BUFFERFEATURES, features & Formats.VERTEX);
    }

    static int imageFormat(WebGpu gpu, int format, int type, int usage, int flags,
                           VkImageFormatProperties properties) {
        int features = Formats.known(format) ? Formats.features(gpu, format) : 0;
        if ((features & Formats.SAMPLED) == 0
                || (usage & 0x8) != 0 && (features & Formats.STORAGE) == 0
                || (usage & 0x10) != 0 && (features & Formats.COLOR) == 0
                || (usage & 0x20) != 0 && (features & Formats.DEPTH) == 0
                || type == 2 && (Formats.depth(format) || Formats.stencil(format))) {
            return VK10.VK_ERROR_FORMAT_NOT_SUPPORTED;
        }
        ByteBuffer bytes = bytes(properties.address(), VkImageFormatProperties.SIZEOF);
        int dimension = (int) gpu.limit(type == 0 ? "maxTextureDimension1D"
                : type == 2 ? "maxTextureDimension3D" : "maxTextureDimension2D");
        int extent = VkImageFormatProperties.MAXEXTENT;
        bytes.putInt(extent + VkExtent3D.WIDTH, dimension);
        bytes.putInt(extent + VkExtent3D.HEIGHT, type == 0 ? 1 : dimension);
        bytes.putInt(extent + VkExtent3D.DEPTH, type == 2 ? dimension : 1);
        bytes.putInt(VkImageFormatProperties.MAXMIPLEVELS,
                32 - Integer.numberOfLeadingZeros(dimension));
        bytes.putInt(VkImageFormatProperties.MAXARRAYLAYERS,
                type == 2 ? 1 : (int) gpu.limit("maxTextureArrayLayers"));
        boolean multisample = type == 1 && (features & (Formats.COLOR | Formats.DEPTH)) != 0
                && (flags & 0x10) == 0;
        bytes.putInt(VkImageFormatProperties.SAMPLECOUNTS, multisample ? 0x5 : 0x1);
        bytes.putLong(VkImageFormatProperties.MAXRESOURCESIZE, 1L << 31);
        return VK10.VK_SUCCESS;
    }
}
