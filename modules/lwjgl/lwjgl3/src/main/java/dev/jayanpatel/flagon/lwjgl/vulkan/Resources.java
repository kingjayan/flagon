package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.spirv.Module;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.system.MemoryUtil;
import org.teavm.classlib.java.nio.TLinearBuffers;

// the objects behind vulkan handles
final class Resources {
    private static final Map<Long, Object> HANDLES = new HashMap<>();
    private static long next = 0x1000;

    private Resources() {
    }

    static long add(Object object) {
        long handle = next++;
        HANDLES.put(handle, object);
        return handle;
    }

    static <T> T get(long handle, Class<T> type) {
        Object object = HANDLES.get(handle);
        if (!type.isInstance(object)) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN, "handle " + handle
                    + " names no " + type.getSimpleName());
        }
        return type.cast(object);
    }

    static <T> T find(long handle, Class<T> type) {
        Object object = HANDLES.get(handle);
        return type.isInstance(object) ? type.cast(object) : null;
    }

    static Object remove(long handle) {
        return HANDLES.remove(handle);
    }

    static Map<String, Object> map(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int at = 0; at < pairs.length; at += 2) {
            if (pairs[at + 1] != null) {
                map.put((String) pairs[at], pairs[at + 1]);
            }
        }
        return map;
    }

    // ---- memory and buffers

    static final class Allocation {
        static final int PAGE = 4096;
        // minMemoryMapAlignment
        private static final int ALIGNMENT = 64;

        final long size;
        final boolean host;
        final boolean coherent;
        private final ByteBuffer block;
        final ByteBuffer view;
        boolean mapped;
        boolean freed;
        // the last submit before the host unmapped it; -1 before any host write
        private int unmapped = -1;
        private final int[] checked;
        // of each page as the gpu has it, instead of a second copy
        private final long[] hashes;
        final Set<BufferObject> buffers = new LinkedHashSet<>();

        Allocation(long size, int properties) {
            this.size = size;
            host = (properties & 0x2) != 0;
            coherent = (properties & 0x4) != 0;
            if (host) {
                if (size > Integer.MAX_VALUE - ALIGNMENT) {
                    throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_OUT_OF_HOST_MEMORY,
                            "host memory past 2 GiB");
                }
                block = MemoryUtil.memCalloc((int) size + ALIGNMENT);
                int skip = (int) -MemoryUtil.memAddress(block) & ALIGNMENT - 1;
                view = Addresses.slice(block, skip, (int) size).order(ByteOrder.LITTLE_ENDIAN);
            } else {
                block = null;
                view = null;
            }
            int pages = host && coherent ? (int) ((size + PAGE - 1) / PAGE) : 0;
            checked = new int[pages];
            hashes = new long[pages];
            if (pages > 0) {
                Arrays.fill(hashes, hash(0));
                hashes[pages - 1] = hash(pages - 1);
            }
        }

        boolean hostWritten() {
            return mapped || unmapped >= 0;
        }

        void unmap(int submit) {
            mapped = false;
            unmapped = submit;
        }

        void free() {
            freed = true;
            if (host) {
                MemoryUtil.memFree(block);
            }
        }

        // whether the host changed a page since the gpu got it; looks once per submit
        boolean changed(int page, int submit) {
            if (checked[page] == submit || !mapped && checked[page] > unmapped) {
                return false;
            }
            checked[page] = submit;
            long hash = hash(page);
            if (hash == hashes[page]) {
                return false;
            }
            hashes[page] = hash;
            return true;
        }

        // gpu results; pages with unsent host writes stay changed
        void receive(byte[] data, int start, int length) {
            for (int at = start; at < start + length; ) {
                int page = at / PAGE;
                int end = Math.min(start + length, (page + 1) * PAGE);
                boolean sent = coherent && hash(page) == hashes[page];
                view.position(at).put(data, at - start, end - at);
                if (sent) {
                    hashes[page] = hash(page);
                }
                at = end;
            }
            view.position(0);
        }

        // every step is reversible, so a page with one changed word always differs
        private long hash(int page) {
            int at = page * PAGE;
            int end = (int) Math.min(size, at + PAGE);
            long address = MemoryUtil.memAddress(view, 0);
            boolean linear = Addresses.isLinear(address);
            int first = 0;
            int second = 0;
            for (; at + 4 <= end; at += 4) {
                int word = linear ? TLinearBuffers.getInt((int) address + at) : view.getInt(at);
                first = (first ^ word) * 0x9E3779B1;
                second = Integer.rotateLeft(second + word * 0x85EBCA77, 13) * 0xC2B2AE3D;
            }
            for (; at < end; at++) {
                first = (first ^ view.get(at)) * 0x9E3779B1;
            }
            return (long) first << 32 | second & 0xFFFFFFFFL;
        }
    }

    static final class BufferObject {
        final long size;
        final int usage;
        Allocation memory;
        long offset;
        Object gpu;
        int synced;

        BufferObject(long size, int usage) {
            this.size = size;
            this.usage = usage;
        }

        long gpuSize() {
            return Math.max(4, (size + 3) & ~3L);
        }

        Object gpu() {
            if (gpu == null) {
                throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                        "a buffer used before vkBindBufferMemory");
            }
            return gpu;
        }
    }

    // ---- images

    static final class Image {
        final int type;
        final int format;
        final int width;
        final int height;
        final int depth;
        final int levels;
        final int layers;
        final int samples;
        final int usage;
        final String gpuFormat;
        final String sibling;
        Object texture;

        Image(WebGpu gpu, int type, int format, int width, int height, int depth, int levels,
              int layers, int samples, int usage, int flags) {
            this.type = type;
            this.format = format;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.levels = levels;
            this.layers = layers;
            this.samples = samples;
            this.usage = usage;
            gpuFormat = Formats.texture(format);
            sibling = Formats.sibling(gpuFormat);
            int features = Formats.features(gpu, format);
            int gpuUsage = 0x4;
            if (samples == 1 && (features & Formats.TRANSFER) != 0) {
                gpuUsage |= 0x1 | 0x2;
            }
            if ((features & (Formats.COLOR | Formats.DEPTH)) != 0 && type != 2) {
                gpuUsage |= 0x10;
            }
            if ((usage & 0x8) != 0 && samples == 1) {
                gpuUsage |= 0x8;
            }
            List<Object> views = new ArrayList<>();
            if (sibling != null && !Formats.compressed(format)
                    || sibling != null && (flags & 0x8) != 0) {
                views.add(sibling);
            }
            texture = gpu.create("Texture", map("format", gpuFormat,
                    "dimension", type == 0 ? "1d" : type == 2 ? "3d" : "2d",
                    "size", List.of(width, height, type == 2 ? depth : layers),
                    "mipLevelCount", levels, "sampleCount", samples, "usage", gpuUsage,
                    "viewFormats", views));
        }

        String aspect(int vulkanAspect) {
            boolean depthBit = (vulkanAspect & 0x2) != 0;
            boolean stencilBit = (vulkanAspect & 0x4) != 0;
            if (depthBit && stencilBit || !depthBit && !stencilBit) {
                return "all";
            }
            if (depthBit) {
                return Formats.stencil(format) ? "depth-only" : "all";
            }
            return Formats.depth(format) ? "stencil-only" : "all";
        }

        private Object raw;

        // level 0, layer 0 as stored, srgb or not, for presenting
        Object raw(WebGpu gpu) {
            if (raw == null) {
                String linear = gpuFormat.endsWith("-srgb") ? sibling : gpuFormat;
                raw = gpu.createView(texture, map("format", linear, "dimension", "2d",
                        "baseMipLevel", 0, "mipLevelCount", 1, "baseArrayLayer", 0,
                        "arrayLayerCount", 1));
            }
            return raw;
        }

        int levelWidth(int level) {
            return Math.max(1, width >> level);
        }

        int levelHeight(int level) {
            return Math.max(1, height >> level);
        }

        int levelDepth(int level) {
            return type == 2 ? Math.max(1, depth >> level) : 1;
        }
    }

    static final class ImageView {
        final WebGpu gpu;
        final Image image;
        final int viewType;
        final int format;
        final String gpuFormat;
        final int aspect;
        final int baseLevel;
        final int levels;
        final int baseLayer;
        final int layers;
        private final Map<String, Object> views = new HashMap<>();

        ImageView(WebGpu gpu, Image image, int viewType, int format, int aspect, int baseLevel,
                  int levels, int baseLayer, int layers) {
            this.gpu = gpu;
            this.image = image;
            this.viewType = viewType;
            this.format = format == 0 ? image.format : format;
            this.gpuFormat = Formats.texture(this.format);
            this.aspect = aspect;
            this.baseLevel = baseLevel;
            this.levels = levels == -1 ? image.levels - baseLevel : levels;
            this.baseLayer = baseLayer;
            this.layers = layers == -1 ? image.layers - baseLayer : layers;
        }

        private String dimension() {
            return switch (viewType) {
                case 0 -> "1d";
                case 2 -> "3d";
                case 3 -> "cube";
                case 5 -> "2d-array";
                case 6 -> "cube-array";
                default -> "2d";
            };
        }

        // the view descriptors read
        Object binding() {
            return view("binding", gpuFormat, dimension(), baseLevel, levels, baseLayer, layers);
        }

        // one level and layer to draw into
        Object attachment(int layer) {
            return view("attachment" + layer, gpuFormat, image.type == 2 ? "2d" : "2d", baseLevel,
                    1, baseLayer + layer, 1);
        }

        private Object view(String key, String viewFormat, String dimension, int level,
                            int levelCount, int layer, int layerCount) {
            Object view = views.get(key);
            if (view == null) {
                Map<String, Object> descriptor = map("format", viewFormat,
                        "dimension", dimension, "baseMipLevel", level,
                        "mipLevelCount", levelCount, "aspect", image.aspect(aspect));
                if (!dimension.equals("3d")) {
                    descriptor.put("baseArrayLayer", layer);
                    descriptor.put("arrayLayerCount", layerCount);
                }
                view = gpu.createView(image.texture, descriptor);
                views.put(key, view);
            }
            return view;
        }

        int width() {
            return image.levelWidth(baseLevel);
        }

        int height() {
            return image.levelHeight(baseLevel);
        }
    }

    static final class Sampler {
        final Object sampler;
        final boolean compare;

        Sampler(Object sampler, boolean compare) {
            this.sampler = sampler;
            this.compare = compare;
        }
    }

    static final class ShaderModule {
        final Module module;

        ShaderModule(Module module) {
            this.module = module;
        }
    }

    // ---- descriptors

    static final class Binding {
        final int type;
        final int count;
        final int stages;
        final long[] immutableSamplers;

        Binding(int type, int count, int stages, long[] immutableSamplers) {
            this.type = type;
            this.count = count;
            this.stages = stages;
            this.immutableSamplers = immutableSamplers;
        }

        boolean dynamic() {
            return type == 8 || type == 9;
        }
    }

    static final class SetLayout {
        final Map<Integer, Binding> bindings = new java.util.TreeMap<>();
    }

    static final class Descriptor {
        long view;
        long sampler;
        long buffer;
        long offset;
        long range;
    }

    static final class DescriptorSet {
        final SetLayout layout;
        final Map<Integer, Descriptor[]> descriptors = new HashMap<>();
        final Map<String, Object> groups = new HashMap<>();
        final Pool pool;

        DescriptorSet(SetLayout layout, Pool pool) {
            this.layout = layout;
            this.pool = pool;
            for (Map.Entry<Integer, Binding> entry : layout.bindings.entrySet()) {
                Descriptor[] array = new Descriptor[Math.max(1, entry.getValue().count)];
                for (int at = 0; at < array.length; at++) {
                    array[at] = new Descriptor();
                    long[] immutable = entry.getValue().immutableSamplers;
                    if (immutable != null && at < immutable.length) {
                        array[at].sampler = immutable[at];
                    }
                }
                descriptors.put(entry.getKey(), array);
            }
        }

        Descriptor at(int binding, int element) {
            Descriptor[] array = descriptors.get(binding);
            if (array == null || element >= array.length) {
                throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                        "descriptor binding " + binding + "[" + element + "] is not in the layout");
            }
            return array[element];
        }

        void changed() {
            groups.clear();
        }
    }

    static final class Pool {
        final List<Long> sets = new ArrayList<>();
    }

    static final class Layout {
        final SetLayout[] sets;
        final int pushSize;

        Layout(SetLayout[] sets, int pushSize) {
            this.sets = sets;
            this.pushSize = pushSize;
        }
    }

    // ---- render passes

    record Attachment(int format, int samples, int loadOp, int storeOp, int stencilLoadOp,
                      int stencilStoreOp) {
    }

    record Subpass(int[] colors, int[] resolves, int depth, int[] inputs, int depthResolve) {
    }

    static final class RenderPass {
        final Attachment[] attachments;
        final Subpass[] subpasses;

        RenderPass(Attachment[] attachments, Subpass[] subpasses) {
            this.attachments = attachments;
            this.subpasses = subpasses;
        }

        int firstUse(int attachment) {
            for (int at = 0; at < subpasses.length; at++) {
                if (uses(subpasses[at], attachment)) {
                    return at;
                }
            }
            return -1;
        }

        int lastUse(int attachment) {
            for (int at = subpasses.length - 1; at >= 0; at--) {
                if (uses(subpasses[at], attachment)) {
                    return at;
                }
            }
            return -1;
        }

        private static boolean uses(Subpass subpass, int attachment) {
            for (int color : subpass.colors) {
                if (color == attachment) {
                    return true;
                }
            }
            for (int resolve : subpass.resolves) {
                if (resolve == attachment) {
                    return true;
                }
            }
            for (int input : subpass.inputs) {
                if (input == attachment) {
                    return true;
                }
            }
            return subpass.depth == attachment || subpass.depthResolve == attachment;
        }
    }

    static final class Framebuffer {
        final RenderPass pass;
        final long[] views;
        final int width;
        final int height;

        Framebuffer(RenderPass pass, long[] views, int width, int height) {
            this.pass = pass;
            this.views = views;
            this.width = width;
            this.height = height;
        }
    }

    // ---- synchronization and queries

    static final class Fence {
        boolean signaled;
        Queue.Submission pending;
    }

    static final class Semaphore {
        final boolean timeline;
        long value;

        Semaphore(boolean timeline, long value) {
            this.timeline = timeline;
            this.value = value;
        }
    }

    static final class Event {
        boolean set;
    }

    static final class QueryPool {
        final int type;
        final int count;
        final long[] results;
        final boolean[] available;
        Object set;

        QueryPool(int type, int count) {
            this.type = type;
            this.count = count;
            results = new long[count];
            available = new boolean[count];
        }
    }

    static final class CommandPool {
        final List<Long> buffers = new ArrayList<>();
    }

    // ---- presentation

    static final class Surface {
        final DisplaySurface display;

        Surface(DisplaySurface display) {
            this.display = display;
        }
    }

    static final class Swapchain {
        final Surface surface;
        final long[] images;
        final int width;
        final int height;
        int next;
        boolean retired;

        Swapchain(Surface surface, long[] images, int width, int height) {
            this.surface = surface;
            this.images = images;
            this.width = width;
            this.height = height;
        }
    }
}
