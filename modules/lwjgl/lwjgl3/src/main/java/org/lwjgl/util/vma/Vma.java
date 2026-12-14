package org.lwjgl.util.vma;

import static org.lwjgl.vulkan.VK10.VK_ERROR_FEATURE_NOT_PRESENT;
import static org.lwjgl.vulkan.VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
import static org.lwjgl.vulkan.VK10.VK_MEMORY_PROPERTY_HOST_CACHED_BIT;
import static org.lwjgl.vulkan.VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
import static org.lwjgl.vulkan.VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT;
import static org.lwjgl.vulkan.VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
import static org.lwjgl.vulkan.VK10.VK_SUCCESS;
import static org.lwjgl.vulkan.VK10.VK_WHOLE_SIZE;

import dev.jayanpatel.flagon.lwjgl.system.Handles;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkMappedMemoryRange;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;

// vma over the vulkan facade: each allocation is its own device memory
public final class Vma {
    public static final int VMA_ALLOCATOR_CREATE_EXTERNALLY_SYNCHRONIZED_BIT = 1;
    public static final int VMA_ALLOCATOR_CREATE_KHR_DEDICATED_ALLOCATION_BIT = 2;
    public static final int VMA_ALLOCATOR_CREATE_KHR_BIND_MEMORY2_BIT = 4;
    public static final int VMA_ALLOCATOR_CREATE_EXT_MEMORY_BUDGET_BIT = 8;
    public static final int VMA_ALLOCATOR_CREATE_AMD_DEVICE_COHERENT_MEMORY_BIT = 16;
    public static final int VMA_ALLOCATOR_CREATE_BUFFER_DEVICE_ADDRESS_BIT = 32;
    public static final int VMA_ALLOCATOR_CREATE_EXT_MEMORY_PRIORITY_BIT = 64;
    public static final int VMA_ALLOCATOR_CREATE_KHR_MAINTENANCE4_BIT = 128;
    public static final int VMA_ALLOCATOR_CREATE_KHR_MAINTENANCE5_BIT = 256;
    public static final int VMA_ALLOCATOR_CREATE_KHR_EXTERNAL_MEMORY_WIN32_BIT = 512;
    public static final int VMA_MEMORY_USAGE_UNKNOWN = 0;
    public static final int VMA_MEMORY_USAGE_GPU_ONLY = 1;
    public static final int VMA_MEMORY_USAGE_CPU_ONLY = 2;
    public static final int VMA_MEMORY_USAGE_CPU_TO_GPU = 3;
    public static final int VMA_MEMORY_USAGE_GPU_TO_CPU = 4;
    public static final int VMA_MEMORY_USAGE_CPU_COPY = 5;
    public static final int VMA_MEMORY_USAGE_GPU_LAZILY_ALLOCATED = 6;
    public static final int VMA_MEMORY_USAGE_AUTO = 7;
    public static final int VMA_MEMORY_USAGE_AUTO_PREFER_DEVICE = 8;
    public static final int VMA_MEMORY_USAGE_AUTO_PREFER_HOST = 9;
    public static final int VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT = 1;
    public static final int VMA_ALLOCATION_CREATE_NEVER_ALLOCATE_BIT = 2;
    public static final int VMA_ALLOCATION_CREATE_MAPPED_BIT = 4;
    public static final int VMA_ALLOCATION_CREATE_USER_DATA_COPY_STRING_BIT = 32;
    public static final int VMA_ALLOCATION_CREATE_UPPER_ADDRESS_BIT = 64;
    public static final int VMA_ALLOCATION_CREATE_DONT_BIND_BIT = 128;
    public static final int VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT = 256;
    public static final int VMA_ALLOCATION_CREATE_CAN_ALIAS_BIT = 512;
    public static final int VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT = 1024;
    public static final int VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT = 2048;
    public static final int VMA_ALLOCATION_CREATE_HOST_ACCESS_ALLOW_TRANSFER_INSTEAD_BIT = 4096;
    public static final int VMA_ALLOCATION_CREATE_STRATEGY_MIN_MEMORY_BIT = 65536;
    public static final int VMA_ALLOCATION_CREATE_STRATEGY_MIN_TIME_BIT = 131072;
    public static final int VMA_ALLOCATION_CREATE_STRATEGY_MIN_OFFSET_BIT = 262144;
    public static final int VMA_ALLOCATION_CREATE_STRATEGY_BEST_FIT_BIT = 65536;
    public static final int VMA_VMA_ALLOCATION_CREATE_STRATEGY_FIRST_FIT_BIT = 131072;
    public static final int VMA_ALLOCATION_CREATE_STRATEGY_MASK = 458752;
    public static final int VMA_POOL_CREATE_IGNORE_BUFFER_IMAGE_GRANULARITY_BIT = 2;
    public static final int VMA_POOL_CREATE_LINEAR_ALGORITHM_BIT = 4;
    public static final int VMA_POOL_CREATE_ALGORITHM_MASK = 4;
    public static final int VMA_DEFRAGMENTATION_FLAG_ALGORITHM_FAST_BIT = 1;
    public static final int VMA_DEFRAGMENTATION_FLAG_ALGORITHM_BALANCED_BIT = 2;
    public static final int VMA_DEFRAGMENTATION_FLAG_ALGORITHM_FULL_BIT = 4;
    public static final int VMA_DEFRAGMENTATION_FLAG_ALGORITHM_EXTENSIVE_BIT = 8;
    public static final int VMA_DEFRAGMENTATION_FLAG_ALGORITHM_MASK = 15;
    public static final int VMA_DEFRAGMENTATION_MOVE_OPERATION_COPY = 0;
    public static final int VMA_DEFRAGMENTATION_MOVE_OPERATION_IGNORE = 1;
    public static final int VMA_DEFRAGMENTATION_MOVE_OPERATION_DESTROY = 2;
    public static final int VMA_VIRTUAL_BLOCK_CREATE_LINEAR_ALGORITHM_BIT = 1;
    public static final int VMA_VIRTUAL_BLOCK_CREATE_ALGORITHM_MASK = 1;
    public static final int VMA_VIRTUAL_ALLOCATION_CREATE_UPPER_ADDRESS_BIT = 64;
    public static final int VMA_VIRTUAL_ALLOCATION_CREATE_STRATEGY_MIN_MEMORY_BIT = 65536;
    public static final int VMA_VIRTUAL_ALLOCATION_CREATE_STRATEGY_MIN_TIME_BIT = 131072;
    public static final int VMA_VIRTUAL_ALLOCATION_CREATE_STRATEGY_MIN_OFFSET_BIT = 262144;
    public static final int VMA_VIRTUAL_ALLOCATION_CREATE_STRATEGY_MASK = 458752;

    private static final class Allocator {
        final VkDevice device;
        final int[] types;

        Allocator(VkDevice device, int[] types) {
            this.device = device;
            this.types = types;
        }
    }

    private static final class Allocation {
        final long memory;
        final int type;
        final long size;
        final long userData;
        final boolean persistent;
        long mapped;
        int maps;

        Allocation(long memory, int type, long size, long userData, boolean persistent) {
            this.memory = memory;
            this.type = type;
            this.size = size;
            this.userData = userData;
            this.persistent = persistent;
        }
    }

    private Vma() {
    }

    public static int vmaCreateAllocator(VmaAllocatorCreateInfo pCreateInfo,
                                         PointerBuffer pAllocator) {
        VkDevice device = pCreateInfo.deviceObject();
        VkPhysicalDeviceMemoryProperties properties = VkPhysicalDeviceMemoryProperties.create();
        VK10.vkGetPhysicalDeviceMemoryProperties(device.getPhysicalDevice(), properties);
        int[] types = new int[properties.memoryTypeCount()];
        for (int at = 0; at < types.length; at++) {
            types[at] = properties.memoryTypes(at).propertyFlags();
        }
        properties.free();
        pAllocator.put(pAllocator.position(), Handles.add(new Allocator(device, types)));
        return VK_SUCCESS;
    }

    public static void vmaDestroyAllocator(long allocator) {
        Handles.drop(allocator);
    }

    public static void vmaGetMemoryTypeProperties(long allocator, int memoryTypeIndex,
                                                  IntBuffer pFlags) {
        pFlags.put(pFlags.position(), allocator(allocator).types[memoryTypeIndex]);
    }

    public static int vmaFindMemoryTypeIndex(long allocator, int memoryTypeBits,
            VmaAllocationCreateInfo pAllocationCreateInfo, IntBuffer pMemoryTypeIndex) {
        int type = type(allocator(allocator), memoryTypeBits, pAllocationCreateInfo);
        if (type < 0) {
            return VK_ERROR_FEATURE_NOT_PRESENT;
        }
        pMemoryTypeIndex.put(pMemoryTypeIndex.position(), type);
        return VK_SUCCESS;
    }

    public static int vmaCreateBuffer(long allocator, VkBufferCreateInfo pBufferCreateInfo,
            VmaAllocationCreateInfo pAllocationCreateInfo, LongBuffer pBuffer,
            PointerBuffer pAllocation, VmaAllocationInfo pAllocationInfo) {
        Allocator held = allocator(allocator);
        long[] buffer = new long[1];
        int result = VK10.vkCreateBuffer(held.device, pBufferCreateInfo, null, buffer);
        if (result != VK_SUCCESS) {
            return result;
        }
        VkMemoryRequirements requirements = VkMemoryRequirements.create();
        VK10.vkGetBufferMemoryRequirements(held.device, buffer[0], requirements);
        long[] allocation = new long[1];
        result = allocate(held, requirements, pAllocationCreateInfo, allocation);
        requirements.free();
        if (result == VK_SUCCESS) {
            Allocation made = Handles.get(allocation[0], Allocation.class);
            result = VK10.vkBindBufferMemory(held.device, buffer[0], made.memory, 0);
        }
        if (result != VK_SUCCESS) {
            free(held, allocation[0]);
            VK10.vkDestroyBuffer(held.device, buffer[0], null);
            return result;
        }
        pBuffer.put(pBuffer.position(), buffer[0]);
        pAllocation.put(pAllocation.position(), allocation[0]);
        if (pAllocationInfo != null) {
            vmaGetAllocationInfo(allocator, allocation[0], pAllocationInfo);
        }
        return VK_SUCCESS;
    }

    public static void vmaDestroyBuffer(long allocator, long buffer, long allocation) {
        Allocator held = allocator(allocator);
        if (buffer != 0) {
            VK10.vkDestroyBuffer(held.device, buffer, null);
        }
        free(held, allocation);
    }

    public static int vmaCreateImage(long allocator, VkImageCreateInfo pImageCreateInfo,
            VmaAllocationCreateInfo pAllocationCreateInfo, LongBuffer pImage,
            PointerBuffer pAllocation, VmaAllocationInfo pAllocationInfo) {
        Allocator held = allocator(allocator);
        long[] image = new long[1];
        int result = VK10.vkCreateImage(held.device, pImageCreateInfo, null, image);
        if (result != VK_SUCCESS) {
            return result;
        }
        VkMemoryRequirements requirements = VkMemoryRequirements.create();
        VK10.vkGetImageMemoryRequirements(held.device, image[0], requirements);
        long[] allocation = new long[1];
        result = allocate(held, requirements, pAllocationCreateInfo, allocation);
        requirements.free();
        if (result == VK_SUCCESS) {
            Allocation made = Handles.get(allocation[0], Allocation.class);
            result = VK10.vkBindImageMemory(held.device, image[0], made.memory, 0);
        }
        if (result != VK_SUCCESS) {
            free(held, allocation[0]);
            VK10.vkDestroyImage(held.device, image[0], null);
            return result;
        }
        pImage.put(pImage.position(), image[0]);
        pAllocation.put(pAllocation.position(), allocation[0]);
        if (pAllocationInfo != null) {
            vmaGetAllocationInfo(allocator, allocation[0], pAllocationInfo);
        }
        return VK_SUCCESS;
    }

    public static void vmaDestroyImage(long allocator, long image, long allocation) {
        Allocator held = allocator(allocator);
        if (image != 0) {
            VK10.vkDestroyImage(held.device, image, null);
        }
        free(held, allocation);
    }

    public static void vmaGetAllocationInfo(long allocator, long allocation,
                                            VmaAllocationInfo pAllocationInfo) {
        Allocation held = allocation(allocation);
        pAllocationInfo.fill(held.type, held.memory, held.size, held.mapped, held.userData);
    }

    public static int vmaMapMemory(long allocator, long allocation, PointerBuffer ppData) {
        Allocator owner = allocator(allocator);
        Allocation held = allocation(allocation);
        if (held.mapped == 0) {
            int result = map(owner, held);
            if (result != VK_SUCCESS) {
                return result;
            }
        }
        held.maps++;
        ppData.put(ppData.position(), held.mapped);
        return VK_SUCCESS;
    }

    public static void vmaUnmapMemory(long allocator, long allocation) {
        Allocation held = allocation(allocation);
        held.maps--;
        if (held.maps == 0 && !held.persistent) {
            VK10.vkUnmapMemory(allocator(allocator).device, held.memory);
            held.mapped = 0;
        }
    }

    public static void vmaFlushAllocation(long allocator, long allocation, long offset,
                                          long size) {
        VkMappedMemoryRange.Buffer range = VkMappedMemoryRange.calloc(1);
        range.get(0).memory(allocation(allocation).memory).offset(offset).size(size);
        VK10.vkFlushMappedMemoryRanges(allocator(allocator).device, range);
        range.free();
    }

    public static void vmaInvalidateAllocation(long allocator, long allocation, long offset,
                                               long size) {
    }

    private static int allocate(Allocator allocator, VkMemoryRequirements requirements,
                                VmaAllocationCreateInfo info, long[] allocation) {
        int type = type(allocator, requirements.memoryTypeBits(), info);
        if (type < 0) {
            return VK_ERROR_FEATURE_NOT_PRESENT;
        }
        VkMemoryAllocateInfo allocate = VkMemoryAllocateInfo.create()
                .sType(VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                .allocationSize(requirements.size()).memoryTypeIndex(type);
        long[] memory = new long[1];
        int result = VK10.vkAllocateMemory(allocator.device, allocate, null, memory);
        allocate.free();
        if (result != VK_SUCCESS) {
            return result;
        }
        boolean persistent = (info.flags() & VMA_ALLOCATION_CREATE_MAPPED_BIT) != 0;
        Allocation made = new Allocation(memory[0], type, requirements.size(), info.pUserData(),
                persistent);
        if (persistent) {
            result = map(allocator, made);
            if (result != VK_SUCCESS) {
                VK10.vkFreeMemory(allocator.device, memory[0], null);
                return result;
            }
        }
        allocation[0] = Handles.add(made);
        return VK_SUCCESS;
    }

    private static int map(Allocator allocator, Allocation allocation) {
        PointerBuffer data = PointerBuffer.allocateDirect(1);
        int result = VK10.vkMapMemory(allocator.device, allocation.memory, 0, VK_WHOLE_SIZE, 0,
                data);
        if (result == VK_SUCCESS) {
            allocation.mapped = data.get(0);
        }
        return result;
    }

    private static void free(Allocator allocator, long allocation) {
        Allocation held = Handles.get(allocation, Allocation.class);
        if (held == null) {
            return;
        }
        if (held.mapped != 0) {
            VK10.vkUnmapMemory(allocator.device, held.memory);
        }
        VK10.vkFreeMemory(allocator.device, held.memory, null);
        Handles.drop(allocation);
    }

    // the allowed type with every required flag and the fewest preference misses
    private static int type(Allocator allocator, int allowed, VmaAllocationCreateInfo info) {
        if (info.memoryTypeBits() != 0) {
            allowed &= info.memoryTypeBits();
        }
        int required = info.requiredFlags();
        int preferred = info.preferredFlags();
        int avoided = 0;
        int host = info.flags() & (VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT
                | VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT);
        switch (info.usage()) {
            case VMA_MEMORY_USAGE_GPU_ONLY -> preferred |= VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
            case VMA_MEMORY_USAGE_CPU_ONLY -> required |= VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT
                    | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
            case VMA_MEMORY_USAGE_CPU_TO_GPU -> {
                required |= VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT;
                preferred |= VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
            }
            case VMA_MEMORY_USAGE_GPU_TO_CPU -> {
                required |= VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT;
                preferred |= VK_MEMORY_PROPERTY_HOST_CACHED_BIT;
            }
            case VMA_MEMORY_USAGE_CPU_COPY -> avoided |= VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
            case VMA_MEMORY_USAGE_AUTO, VMA_MEMORY_USAGE_AUTO_PREFER_DEVICE,
                 VMA_MEMORY_USAGE_AUTO_PREFER_HOST -> {
                boolean device = info.usage() != VMA_MEMORY_USAGE_AUTO_PREFER_HOST;
                if (host == 0) {
                    if (device) {
                        preferred |= VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
                        avoided |= VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT;
                    }
                } else {
                    required |= VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT;
                    if ((host & VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT) != 0) {
                        preferred |= VK_MEMORY_PROPERTY_HOST_CACHED_BIT;
                    } else {
                        avoided |= VK_MEMORY_PROPERTY_HOST_CACHED_BIT;
                    }
                    if (device) {
                        preferred |= VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT;
                    }
                }
            }
            default -> {
            }
        }
        int best = -1;
        int bestCost = Integer.MAX_VALUE;
        for (int at = 0; at < allocator.types.length; at++) {
            int flags = allocator.types[at];
            if ((allowed & (1 << at)) == 0 || (flags & required) != required) {
                continue;
            }
            int cost = Integer.bitCount(preferred & ~flags) + Integer.bitCount(avoided & flags);
            if (cost < bestCost) {
                best = at;
                bestCost = cost;
            }
        }
        return best;
    }

    private static Allocator allocator(long allocator) {
        Allocator held = Handles.get(allocator, Allocator.class);
        if (held == null) {
            throw new IllegalArgumentException("not a vma allocator: " + allocator);
        }
        return held;
    }

    private static Allocation allocation(long allocation) {
        Allocation held = Handles.get(allocation, Allocation.class);
        if (held == null) {
            throw new IllegalArgumentException("not a vma allocation: " + allocation);
        }
        return held;
    }
}
