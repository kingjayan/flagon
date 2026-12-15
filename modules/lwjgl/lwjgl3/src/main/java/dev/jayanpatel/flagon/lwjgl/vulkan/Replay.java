package dev.jayanpatel.flagon.lwjgl.vulkan;

import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.get;
import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.map;

import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Blit;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.ClearValue;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Command;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.ImageCopy;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Range;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Region;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Rendering;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Target;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Attachment;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Binding;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.BufferObject;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Descriptor;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.DescriptorSet;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Framebuffer;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Image;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.ImageView;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.QueryPool;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.RenderPass;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.SetLayout;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Subpass;
import dev.jayanpatel.flagon.lwjgl.spirv.Shader;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// one submission's commands, encoded into webgpu
final class Replay {
    private static final int MAP_READ = 0x1;
    private static final int COPY_SRC = 0x4;
    private static final int COPY_DST = 0x8;
    private static final int QUERY_RESOLVE = 0x200;

    final Device device;
    final WebGpu gpu;
    final Queue.Submission submission;
    final Pipelines.State state = new Pipelines.State();
    private Object encoder;
    private Object pass;
    private boolean computing;

    private byte[] arena;
    private int used;
    private int flushed;
    private Object ring;

    private RenderPass renderPass;
    private long[] views;
    private int subpass;
    private ClearValue[] clears;
    private int[] area;
    private int targetWidth;
    private int targetHeight;
    private int[] passColors = new int[0];
    private int passDepth;
    private QueryPool passQueries;
    private int firstQuery = Integer.MAX_VALUE;
    private int lastQuery = -1;

    private Pipelines.Graphics graphics;
    private Pipelines.Compute compute;
    private final long[][] sets = new long[2][8];
    private final int[][][] offsets = new int[2][8][];
    private final byte[] push = new byte[Device.SLOT];
    private final Map<Integer, long[]> vertexBuffers = new HashMap<>();
    private long indexBuffer;
    private long indexOffset;
    private int indexType;

    private Object appliedPipeline;
    // the variant for the state since it last changed
    private Object variant;
    private Pipelines.Graphics variantOf;
    private String variantFormat;
    private final Object[] appliedGroups = new Object[8];
    private final int[][] appliedOffsets = new int[8][];
    private final long[][] appliedVertices = new long[16][];
    private long appliedIndexBuffer;
    private long appliedIndexOffset;
    private String appliedIndexFormat;
    private final float[] viewportBox = new float[6];
    private final float[] appliedViewport = new float[6];
    private final int[] scissorBox = new int[4];
    private final int[] appliedScissor = new int[4];
    private final Set<BufferObject> written = new LinkedHashSet<>();

    Replay(Device device, Queue.Submission submission, int commands) {
        this.device = device;
        this.gpu = device.gpu;
        this.submission = submission;
        long size = (long) (commands + 8) * Device.SLOT;
        ring = device.ring(size);
        arena = new byte[(int) Math.min(size, 1 << 20)];
        encoder = gpu.createEncoder();
    }

    void run(List<Command> commands) {
        for (Command command : commands) {
            command.run(this);
        }
    }

    // ends what is open, queues readbacks of host memory the gpu wrote, and submits
    void finish() {
        endPass();
        for (BufferObject buffer : written) {
            if (buffer.memory == null || !buffer.memory.host) {
                continue;
            }
            long size = buffer.gpuSize();
            Object staging = gpu.create("Buffer", map("size", size, "usage", MAP_READ | COPY_DST));
            gpu.copyBufferToBuffer(encoder, buffer.gpu(), 0, staging, 0, size);
            BufferObject target = buffer;
            submission.completions.add(() -> {
                byte[] data = gpu.read(staging, (int) size);
                int start = (int) target.offset;
                int length = (int) Math.min(target.size, target.memory.size - start);
                if (!target.memory.freed) {
                    target.memory.receive(data, start, length);
                }
                gpu.destroy(staging);
            });
        }
        submitSegment();
    }

    private void submitSegment() {
        if (used > flushed) {
            gpu.writeBuffer(ring, flushed, ByteBuffer.wrap(arena, flushed, used - flushed));
            flushed = used;
        }
        gpu.submit(encoder);
        encoder = null;
    }

    // a queue write that must land between the commands before and after it
    private void queueWrite(Queue.Step write) {
        endPass();
        submitSegment();
        write.run();
        encoder = gpu.createEncoder();
    }

    private int slot(byte[] data) {
        if (used + Device.SLOT > arena.length) {
            arena = Arrays.copyOf(arena, arena.length * 2);
        }
        int offset = used;
        System.arraycopy(data, 0, arena, offset, Math.min(data.length, Device.SLOT));
        used += Device.SLOT;
        return offset;
    }

    private void endPass() {
        if (pass != null) {
            gpu.end(pass);
            pass = null;
            forget();
        }
    }

    private void forget() {
        appliedPipeline = null;
        Arrays.fill(appliedGroups, null);
        Arrays.fill(appliedOffsets, null);
        Arrays.fill(appliedVertices, null);
        appliedIndexFormat = null;
        appliedViewport[2] = -1;
        appliedScissor[2] = -1;
    }

    // ---- binding

    void bindPipeline(int point, long handle) {
        if (point == 1) {
            compute = get(handle, Pipelines.Compute.class);
            return;
        }
        graphics = get(handle, Pipelines.Graphics.class);
        state.apply(graphics);
        restate();
    }

    void restate() {
        variant = null;
    }

    void bindSets(int point, int first, long[] handles, int[] dynamic) {
        int which = point == 1 ? 1 : 0;
        int consumed = 0;
        for (int at = 0; at < handles.length; at++) {
            int index = first + at;
            sets[which][index] = handles[at];
            DescriptorSet set = Resources.find(handles[at], DescriptorSet.class);
            int count = 0;
            if (set != null) {
                for (Binding binding : set.layout.bindings.values()) {
                    if (binding.dynamic()) {
                        count += binding.count;
                    }
                }
            }
            offsets[which][index] = Arrays.copyOfRange(dynamic, Math.min(consumed,
                    dynamic.length), Math.min(consumed + count, dynamic.length));
            consumed += count;
        }
    }

    void push(int offset, byte[] bytes) {
        System.arraycopy(bytes, 0, push, offset, Math.min(bytes.length, push.length - offset));
    }

    void bindVertices(int first, long[] handles, long[] at, long[] sizes, long[] strides) {
        for (int index = 0; index < handles.length; index++) {
            long size = sizes == null ? -1 : sizes[index];
            vertexBuffers.put(first + index, new long[] {handles[index], at[index], size});
            if (strides != null) {
                if (state.strides == null) {
                    state.strides = new HashMap<>();
                }
                state.strides.put(first + index, (int) strides[index]);
                restate();
            }
        }
    }

    void bindIndices(long buffer, long offset, int type) {
        indexBuffer = buffer;
        indexOffset = offset;
        indexType = type;
    }

    // ---- render passes

    void beginRenderPass(long passHandle, long framebufferHandle, int[] box, ClearValue[] values,
                         long[] imageless) {
        renderPass = get(passHandle, RenderPass.class);
        Framebuffer framebuffer = get(framebufferHandle, Framebuffer.class);
        views = imageless != null && imageless.length > 0 ? imageless : framebuffer.views;
        targetWidth = framebuffer.width;
        targetHeight = framebuffer.height;
        clears = values;
        area = box;
        subpass = 0;
        beginSubpass();
    }

    void queries(QueryPool pool) {
        passQueries = pool;
    }

    private void beginSubpass() {
        endPass();
        Subpass current = renderPass.subpasses[subpass];
        List<Object> colors = new ArrayList<>();
        passColors = new int[current.colors().length];
        for (int at = 0; at < current.colors().length; at++) {
            int index = current.colors()[at];
            if (index < 0) {
                colors.add(null);
                continue;
            }
            Attachment attachment = renderPass.attachments[index];
            passColors[at] = attachment.format();
            ImageView view = get(views[index], ImageView.class);
            Map<String, Object> color = map("view", view.attachment(0),
                    "loadOp", load(attachment.loadOp(), renderPass.firstUse(index)),
                    "storeOp", store(attachment.storeOp(), renderPass.lastUse(index)));
            if (color.get("loadOp").equals("clear")) {
                color.put("clearValue", clearColor(attachment.format(), clear(index)));
            }
            int resolve = current.resolves().length > at ? current.resolves()[at] : -1;
            if (resolve >= 0) {
                color.put("resolveTarget", get(views[resolve], ImageView.class).attachment(0));
            }
            colors.add(color);
        }
        Map<String, Object> descriptor = map("colorAttachments", colors);
        passDepth = 0;
        if (current.depth() >= 0) {
            int index = current.depth();
            Attachment attachment = renderPass.attachments[index];
            passDepth = attachment.format();
            ImageView view = get(views[index], ImageView.class);
            Map<String, Object> depth = map("view", view.attachment(0));
            ClearValue value = clear(index);
            if (Formats.depth(attachment.format())) {
                depth.put("depthLoadOp", load(attachment.loadOp(), renderPass.firstUse(index)));
                depth.put("depthStoreOp", store(attachment.storeOp(), renderPass.lastUse(index)));
                depth.put("depthClearValue", value.depth());
            }
            if (Formats.stencil(attachment.format())) {
                depth.put("stencilLoadOp", load(attachment.stencilLoadOp(),
                        renderPass.firstUse(index)));
                depth.put("stencilStoreOp", store(attachment.stencilStoreOp(),
                        renderPass.lastUse(index)));
                depth.put("stencilClearValue", value.stencil());
            }
            descriptor.put("depthStencilAttachment", depth);
        }
        open(descriptor);
    }

    private void open(Map<String, Object> descriptor) {
        if (passQueries != null && passQueries.type == 0) {
            if (passQueries.set == null) {
                passQueries.set = gpu.create("QuerySet", map("type", "occlusion", "count",
                        passQueries.count));
            }
            descriptor.put("occlusionQuerySet", passQueries.set);
        }
        pass = gpu.beginRenderPass(encoder, descriptor);
        computing = false;
        forget();
    }

    private ClearValue clear(int index) {
        return clears != null && index < clears.length ? clears[index]
                : new ClearValue(new float[4], new int[4], 0, 0);
    }

    private String load(int op, int firstUse) {
        if (firstUse != subpass) {
            return "load";
        }
        return op == 0 ? "load" : "clear";
    }

    private String store(int op, int lastUse) {
        if (lastUse != subpass) {
            return "store";
        }
        return op == 0 ? "store" : "discard";
    }

    private static List<Object> clearColor(int format, ClearValue value) {
        if (Formats.integer(format)) {
            int[] ints = value.integers();
            boolean unsigned = Formats.texture(format).endsWith("uint");
            List<Object> list = new ArrayList<>();
            for (int at = 0; at < 4; at++) {
                list.add(unsigned ? (double) Integer.toUnsignedLong(ints[at]) : (double) ints[at]);
            }
            return list;
        }
        float[] color = value.color();
        return List.of((double) color[0], (double) color[1], (double) color[2],
                (double) color[3]);
    }

    void nextSubpass() {
        resolveQueries();
        subpass++;
        beginSubpass();
    }

    void endRenderPass() {
        endPass();
        resolveQueries();
        renderPass = null;
        passQueries = null;
    }

    void beginRendering(Rendering rendering) {
        endPass();
        area = rendering.area();
        targetWidth = 0;
        targetHeight = 0;
        List<Object> colors = new ArrayList<>();
        passColors = new int[rendering.colors().length];
        for (int at = 0; at < rendering.colors().length; at++) {
            Target target = rendering.colors()[at];
            if (target == null) {
                colors.add(null);
                continue;
            }
            ImageView view = get(target.view(), ImageView.class);
            passColors[at] = view.format;
            targetWidth = view.width();
            targetHeight = view.height();
            Map<String, Object> color = map("view", view.attachment(0),
                    "loadOp", target.loadOp() == 1 ? "clear" : "load",
                    "storeOp", target.storeOp() == 1 ? "discard" : "store");
            if (target.loadOp() == 1) {
                color.put("clearValue", clearColor(view.format, target.clear()));
            }
            if (target.resolve() != 0) {
                color.put("resolveTarget", get(target.resolve(), ImageView.class).attachment(0));
            }
            colors.add(color);
        }
        Map<String, Object> descriptor = map("colorAttachments", colors);
        Target depthTarget = rendering.depth() != null ? rendering.depth() : rendering.stencil();
        passDepth = 0;
        if (depthTarget != null) {
            ImageView view = get(depthTarget.view(), ImageView.class);
            passDepth = view.format;
            targetWidth = view.width();
            targetHeight = view.height();
            Map<String, Object> depth = map("view", view.attachment(0));
            if (Formats.depth(view.format)) {
                Target from = rendering.depth() != null ? rendering.depth() : depthTarget;
                depth.put("depthLoadOp", from.loadOp() == 1 ? "clear" : "load");
                depth.put("depthStoreOp", from.storeOp() == 1 ? "discard" : "store");
                depth.put("depthClearValue", from.clear().depth());
            }
            if (Formats.stencil(view.format)) {
                Target from = rendering.stencil() != null ? rendering.stencil() : depthTarget;
                depth.put("stencilLoadOp", from.loadOp() == 1 ? "clear" : "load");
                depth.put("stencilStoreOp", from.storeOp() == 1 ? "discard" : "store");
                depth.put("stencilClearValue", from.clear().stencil());
            }
            descriptor.put("depthStencilAttachment", depth);
        }
        open(descriptor);
    }

    void endRendering() {
        endPass();
        resolveQueries();
        passQueries = null;
    }

    // ---- draws

    private boolean prepareDraw(boolean indexed) {
        if (graphics == null || pass == null || computing) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                    "a draw outside a render pass or without a graphics pipeline");
        }
        if (state.discard || state.cullMode == 3 && state.topology >= 3) {
            return false;
        }
        float[] viewport = state.viewport;
        boolean flip = viewport == null || viewport[3] >= 0;
        if (flip != state.flip) {
            state.flip = flip;
            restate();
        }
        String indexFormat = indexed ? (indexType == 0 ? "uint16" : "uint32") : null;
        String stripFormat = state.topology == 2 || state.topology == 4 ? indexFormat : null;
        if (variant == null || variantOf != graphics || variantFormat != stripFormat) {
            variant = graphics.variant(state, stripFormat);
            variantOf = graphics;
            variantFormat = stripFormat;
        }
        Object pipeline = variant;
        if (pipeline != appliedPipeline) {
            gpu.setPipeline(pass, pipeline);
            appliedPipeline = pipeline;
        }
        bindGroups(graphics.groups, 0);
        for (int slot = 0; slot < graphics.bindings.length; slot++) {
            long[] bound = vertexBuffers.get(graphics.bindings[slot].binding());
            if (bound == null) {
                continue;
            }
            if (!Arrays.equals(bound, appliedVertices[slot])) {
                BufferObject buffer = get(bound[0], BufferObject.class);
                device.queue.sync(buffer, bound[1], bound[2]);
                gpu.setVertexBuffer(pass, slot, buffer.gpu(), bound[1], bound[2]);
                appliedVertices[slot] = bound;
            }
        }
        if (indexed) {
            if (indexBuffer != appliedIndexBuffer || indexOffset != appliedIndexOffset
                    || !indexFormat.equals(appliedIndexFormat)) {
                BufferObject buffer = get(indexBuffer, BufferObject.class);
                device.queue.sync(buffer, indexOffset, -1);
                gpu.setIndexBuffer(pass, buffer.gpu(), indexFormat, indexOffset, -1);
                appliedIndexBuffer = indexBuffer;
                appliedIndexOffset = indexOffset;
                appliedIndexFormat = indexFormat;
            }
        }
        applyViewport();
        gpu.setBlendConstant(pass, state.blendConstants[0], state.blendConstants[1],
                state.blendConstants[2], state.blendConstants[3]);
        if (passDepth != 0 && Formats.stencil(passDepth)) {
            gpu.setStencilReference(pass, state.front.reference());
        }
        return true;
    }

    private void applyViewport() {
        float[] viewport = state.viewport != null ? state.viewport
                : new float[] {0, 0, targetWidth, targetHeight, 0, 1};
        float x = viewport[0];
        float y = viewport[1];
        float width = viewport[2];
        float height = viewport[3];
        if (height < 0) {
            y += height;
            height = -height;
        }
        float left = Math.max(0, x);
        float top = Math.max(0, y);
        float right = Math.min(targetWidth, x + width);
        float bottom = Math.min(targetHeight, y + height);
        float near = Math.max(0, Math.min(1, Math.min(viewport[4], viewport[5])));
        float far = Math.max(0, Math.min(1, Math.max(viewport[4], viewport[5])));
        viewportBox[0] = left;
        viewportBox[1] = top;
        viewportBox[2] = right;
        viewportBox[3] = bottom;
        viewportBox[4] = near;
        viewportBox[5] = far;
        if (!Arrays.equals(viewportBox, appliedViewport) && right > left && bottom > top) {
            gpu.setViewport(pass, left, top, right - left, bottom - top, near, far);
            System.arraycopy(viewportBox, 0, appliedViewport, 0, 6);
        }
        int[] scissor = state.scissor != null ? state.scissor
                : new int[] {0, 0, targetWidth, targetHeight};
        int sx = Math.max(0, Math.min(targetWidth, scissor[0]));
        int sy = Math.max(0, Math.min(targetHeight, scissor[1]));
        int sw = Math.max(0, Math.min(targetWidth - sx, scissor[2] - (sx - scissor[0])));
        int sh = Math.max(0, Math.min(targetHeight - sy, scissor[3] - (sy - scissor[1])));
        scissorBox[0] = sx;
        scissorBox[1] = sy;
        scissorBox[2] = sw;
        scissorBox[3] = sh;
        if (!Arrays.equals(scissorBox, appliedScissor)) {
            gpu.setScissor(pass, sx, sy, sw, sh);
            System.arraycopy(scissorBox, 0, appliedScissor, 0, 4);
        }
    }

    private void bindGroups(Pipelines.Groups groups, int which) {
        for (int index = 0; index < groups.groupLayouts.length; index++) {
            Object group;
            int[] dynamic;
            DescriptorSet set = null;
            if (index == groups.pushGroup && groups.usesPush) {
                group = device.ringGroup("push", groups.groupLayouts[index]);
                dynamic = new int[] {slot(push)};
            } else {
                Map<Integer, Shader.Resource> resources = groups.resources.get(index);
                if (resources.isEmpty()) {
                    group = device.emptyGroup(groups.keys[index], groups.groupLayouts[index]);
                    dynamic = new int[0];
                } else {
                    set = get(sets[which][index], DescriptorSet.class);
                    Object layout = groups.groupLayouts[index];
                    group = set.groups.get(groups.keys[index]);
                    if (group == null) {
                        group = createGroup(set, resources, layout);
                        set.groups.put(groups.keys[index], group);
                    }
                    dynamic = dynamicOffsets(set.layout, resources, offsets[which][index]);
                }
            }
            if (group != appliedGroups[index]
                    || !Arrays.equals(dynamic, appliedOffsets[index])) {
                if (set != null) {
                    useBuffers(set, groups.resources.get(index), dynamic);
                }
                gpu.setBindGroup(pass, index, group, dynamic);
                appliedGroups[index] = group;
                appliedOffsets[index] = dynamic;
            }
        }
    }

    private static int[] dynamicOffsets(SetLayout layout, Map<Integer, Shader.Resource> used,
                                        int[] given) {
        List<Integer> chosen = new ArrayList<>();
        int at = 0;
        for (Map.Entry<Integer, Binding> entry : layout.bindings.entrySet()) {
            Binding binding = entry.getValue();
            if (!binding.dynamic()) {
                continue;
            }
            if (used.containsKey(entry.getKey())) {
                chosen.add(given != null && at < given.length ? given[at] : 0);
            }
            at += binding.count;
        }
        int[] values = new int[chosen.size()];
        for (int index = 0; index < values.length; index++) {
            values[index] = chosen.get(index);
        }
        return values;
    }

    // host writes reach the gpu before it reads or writes a bound buffer
    private void useBuffers(DescriptorSet set, Map<Integer, Shader.Resource> resources,
                            int[] dynamic) {
        int at = 0;
        for (Map.Entry<Integer, Binding> entry : set.layout.bindings.entrySet()) {
            Shader.Resource resource = resources.get(entry.getKey());
            if (resource == null) {
                continue;
            }
            int moved = entry.getValue().dynamic() ? dynamic[at++] : 0;
            Descriptor descriptor = set.at(resource.binding(), 0);
            switch (resource.kind()) {
                case "storage" -> wrote(get(descriptor.buffer, BufferObject.class));
                case "uniform", "read-only-storage" -> device.queue.sync(
                        get(descriptor.buffer, BufferObject.class), descriptor.offset + moved,
                        descriptor.range);
                default -> {
                }
            }
        }
    }

    // finish reads the whole buffer back, so all of it is sent first
    private void wrote(BufferObject buffer) {
        device.queue.sync(buffer, 0, -1);
        written.add(buffer);
    }

    private Object createGroup(DescriptorSet set, Map<Integer, Shader.Resource> resources,
                               Object layout) {
        List<Object> entries = new ArrayList<>();
        for (Shader.Resource resource : resources.values()) {
            int binding = Shader.binding(resource.binding());
            Descriptor descriptor = set.at(resource.binding(), 0);
            switch (resource.kind()) {
                case "uniform", "storage", "read-only-storage" -> {
                    BufferObject buffer = get(descriptor.buffer, BufferObject.class);
                    long size = descriptor.range == -1 ? buffer.size - descriptor.offset
                            : descriptor.range;
                    entries.add(map("binding", binding, "resource", map("buffer", buffer.gpu(),
                            "offset", descriptor.offset, "size", size)));
                }
                case "texture", "storage-texture" -> entries.add(map("binding", binding,
                        "resource", get(descriptor.view, ImageView.class).binding()));
                case "combined" -> {
                    entries.add(map("binding", binding, "resource",
                            get(descriptor.view, ImageView.class).binding()));
                    entries.add(map("binding", binding + 1, "resource",
                            get(descriptor.sampler, Resources.Sampler.class).sampler));
                }
                case "sampler" -> entries.add(map("binding", binding, "resource",
                        get(descriptor.sampler, Resources.Sampler.class).sampler));
                default -> throw new IllegalStateException(resource.kind());
            }
        }
        return gpu.create("BindGroup", map("layout", layout, "entries", entries));
    }

    void draw(int vertices, int instances, int first, int firstInstance) {
        if (prepareDraw(false)) {
            gpu.draw(pass, vertices, instances, first, firstInstance);
        }
    }

    void drawIndexed(int indices, int instances, int first, int base, int firstInstance) {
        if (prepareDraw(true)) {
            gpu.drawIndexed(pass, indices, instances, first, base, firstInstance);
        }
    }

    void drawIndirect(long handle, long offset, int count, int stride, boolean indexed) {
        if (prepareDraw(indexed)) {
            BufferObject buffer = get(handle, BufferObject.class);
            device.queue.sync(buffer, offset, (long) count * Math.max(stride, 20));
            for (int at = 0; at < count; at++) {
                gpu.drawIndirect(pass, buffer.gpu(), offset + (long) at * stride, indexed);
            }
        }
    }

    private void prepareDispatch() {
        if (compute == null) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                    "a dispatch without a compute pipeline");
        }
        if (pass == null || !computing) {
            endPass();
            pass = gpu.beginComputePass(encoder);
            computing = true;
        }
        if (compute.pipeline != appliedPipeline) {
            gpu.setPipeline(pass, compute.pipeline);
            appliedPipeline = compute.pipeline;
        }
        bindGroups(compute.groups, 1);
    }

    void dispatch(int x, int y, int z) {
        prepareDispatch();
        gpu.dispatch(pass, x, y, z);
    }

    void dispatchIndirect(long handle, long offset) {
        prepareDispatch();
        BufferObject buffer = get(handle, BufferObject.class);
        device.queue.sync(buffer, offset, 12);
        gpu.dispatchIndirect(pass, buffer.gpu(), offset);
    }

    // ---- transfers

    private void outsidePasses() {
        if (pass != null && computing) {
            endPass();
        }
        if (pass != null) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                    "a transfer inside a render pass");
        }
    }

    void copyBuffer(long sourceHandle, long targetHandle, long[][] copies) {
        outsidePasses();
        BufferObject source = get(sourceHandle, BufferObject.class);
        BufferObject target = get(targetHandle, BufferObject.class);
        wrote(target);
        for (long[] copy : copies) {
            long size = copy[2];
            if (size % 4 == 0 && copy[0] % 4 == 0 && copy[1] % 4 == 0) {
                device.queue.sync(source, copy[0], size);
                gpu.copyBufferToBuffer(encoder, source.gpu(), copy[0], target.gpu(), copy[1],
                        size);
            } else if (source.memory != null && source.memory.host) {
                byte[] bytes = new byte[(int) size];
                source.memory.view.duplicate().position((int) (source.offset + copy[0])).get(bytes);
                writeUnaligned(target, copy[1], bytes);
            } else {
                throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN, "webgpu copies "
                        + "device buffers only in 4-byte steps");
            }
        }
    }

    // writes bytes at any offset, keeping the 4-byte neighbours the gpu already has
    private void writeUnaligned(BufferObject target, long offset, byte[] bytes) {
        long start = offset & ~3L;
        long end = (offset + bytes.length + 3) & ~3L;
        byte[] padded = new byte[(int) (end - start)];
        if (target.memory != null && target.memory.host) {
            int from = (int) (target.offset + start);
            int length = (int) Math.min(padded.length, target.memory.size - from);
            target.memory.view.duplicate().position(from).get(padded, 0, length);
        }
        System.arraycopy(bytes, 0, padded, (int) (offset - start), bytes.length);
        queueWrite(() -> gpu.writeBuffer(target.gpu(), start, ByteBuffer.wrap(padded)));
    }

    private Map<String, Object> textureCopy(Image image, CommandBuffer.Subresource subresource,
                                            int x, int y, int z) {
        int originZ = image.type == 2 ? z : subresource.baseLayer();
        return map("texture", image.texture, "mipLevel", subresource.level(),
                "origin", List.of(x, y, originZ), "aspect", image.aspect(subresource.aspect()));
    }

    private int copyDepth(Image image, CommandBuffer.Subresource subresource, int depth) {
        return image.type == 2 ? depth : subresource.layers() == -1
                ? image.layers - subresource.baseLayer() : subresource.layers();
    }

    void copyBufferToImage(long bufferHandle, long imageHandle, Region[] regions) {
        outsidePasses();
        BufferObject buffer = get(bufferHandle, BufferObject.class);
        Image image = get(imageHandle, Image.class);
        int format = image.format;
        for (Region region : regions) {
            int blockWidth = Formats.blockWidth(format);
            int blockHeight = Formats.blockHeight(format);
            int texel = Formats.bytes(format);
            if (Formats.depth(format) && region.subresource().aspect() == 0x4) {
                texel = 1;
            } else if (format == 129 || format == 130) {
                texel = 4;
            }
            int rowLength = region.rowLength() == 0 ? region.width() : region.rowLength();
            int imageHeight = region.imageHeight() == 0 ? region.height() : region.imageHeight();
            int bytesPerRow = (rowLength + blockWidth - 1) / blockWidth * texel;
            int rows = (imageHeight + blockHeight - 1) / blockHeight;
            int copyRows = (region.height() + blockHeight - 1) / blockHeight;
            int depth = copyDepth(image, region.subresource(), region.depth());
            Map<String, Object> target = textureCopy(image, region.subresource(), region.x(),
                    region.y(), region.z());
            int rowBytes = (region.width() + blockWidth - 1) / blockWidth * texel;
            int size = bytesPerRow * rows * (depth - 1) + bytesPerRow * (copyRows - 1) + rowBytes;
            if (bytesPerRow % 256 == 0) {
                device.queue.sync(buffer, region.bufferOffset(), size);
                gpu.copy(encoder, "BufferToTexture", map("buffer", buffer.gpu(),
                        "offset", region.bufferOffset(), "bytesPerRow", bytesPerRow,
                        "rowsPerImage", rows), target, region.width(), region.height(), depth);
            } else if (buffer.memory != null && buffer.memory.host) {
                int start = (int) (buffer.offset + region.bufferOffset());
                ByteBuffer data = buffer.memory.view.duplicate().position(start)
                        .limit(start + size);
                queueWrite(() -> gpu.writeTexture(target, data,
                        map("offset", 0, "bytesPerRow", bytesPerRow, "rowsPerImage", rows),
                        region.width(), region.height(), depth));
            } else {
                int aligned = (rowBytes + 255) & ~255;
                Object temp = gpu.create("Buffer", map("size", (long) aligned * copyRows * depth,
                        "usage", COPY_SRC | COPY_DST));
                for (int slice = 0; slice < depth; slice++) {
                    for (int row = 0; row < copyRows; row++) {
                        gpu.copyBufferToBuffer(encoder, buffer.gpu(), region.bufferOffset()
                                + ((long) slice * rows + row) * bytesPerRow, temp,
                                ((long) slice * copyRows + row) * aligned, rowBytes);
                    }
                }
                gpu.copy(encoder, "BufferToTexture", map("buffer", temp, "offset", 0,
                        "bytesPerRow", aligned, "rowsPerImage", copyRows), target,
                        region.width(), region.height(), depth);
                submission.completions.add(() -> gpu.destroy(temp));
            }
        }
    }

    void copyImageToBuffer(long imageHandle, long bufferHandle, Region[] regions) {
        outsidePasses();
        Image image = get(imageHandle, Image.class);
        BufferObject buffer = get(bufferHandle, BufferObject.class);
        wrote(buffer);
        int format = image.format;
        for (Region region : regions) {
            int blockWidth = Formats.blockWidth(format);
            int blockHeight = Formats.blockHeight(format);
            int texel = Formats.bytes(format);
            int rowLength = region.rowLength() == 0 ? region.width() : region.rowLength();
            int imageHeight = region.imageHeight() == 0 ? region.height() : region.imageHeight();
            int bytesPerRow = (rowLength + blockWidth - 1) / blockWidth * texel;
            int rows = (imageHeight + blockHeight - 1) / blockHeight;
            int copyRows = (region.height() + blockHeight - 1) / blockHeight;
            int depth = copyDepth(image, region.subresource(), region.depth());
            Map<String, Object> source = textureCopy(image, region.subresource(), region.x(),
                    region.y(), region.z());
            if (bytesPerRow % 256 == 0) {
                gpu.copy(encoder, "TextureToBuffer", source, map("buffer", buffer.gpu(),
                        "offset", region.bufferOffset(), "bytesPerRow", bytesPerRow,
                        "rowsPerImage", rows), region.width(), region.height(), depth);
            } else {
                int rowBytes = (region.width() + blockWidth - 1) / blockWidth * texel;
                int aligned = (rowBytes + 255) & ~255;
                Object temp = gpu.create("Buffer", map("size", (long) aligned * copyRows * depth,
                        "usage", COPY_SRC | COPY_DST));
                gpu.copy(encoder, "TextureToBuffer", source, map("buffer", temp, "offset", 0,
                        "bytesPerRow", aligned, "rowsPerImage", copyRows), region.width(),
                        region.height(), depth);
                for (int slice = 0; slice < depth; slice++) {
                    for (int row = 0; row < copyRows; row++) {
                        gpu.copyBufferToBuffer(encoder, temp, ((long) slice * copyRows + row)
                                * aligned, buffer.gpu(), region.bufferOffset()
                                + ((long) slice * rows + row) * bytesPerRow,
                                (rowBytes + 3) & ~3);
                    }
                }
                submission.completions.add(() -> gpu.destroy(temp));
            }
        }
    }

    void copyImage(long sourceHandle, long targetHandle, ImageCopy[] copies) {
        outsidePasses();
        Image source = get(sourceHandle, Image.class);
        Image target = get(targetHandle, Image.class);
        for (ImageCopy copy : copies) {
            gpu.copy(encoder, "TextureToTexture",
                    textureCopy(source, copy.source(), copy.sourceOffset()[0],
                            copy.sourceOffset()[1], copy.sourceOffset()[2]),
                    textureCopy(target, copy.target(), copy.targetOffset()[0],
                            copy.targetOffset()[1], copy.targetOffset()[2]),
                    copy.extent()[0], copy.extent()[1],
                    copyDepth(source, copy.source(), copy.extent()[2]));
        }
    }

    void blitImage(long sourceHandle, long targetHandle, Blit[] blits, int filter) {
        outsidePasses();
        Image source = get(sourceHandle, Image.class);
        Image target = get(targetHandle, Image.class);
        for (Blit blit : blits) {
            int layers = blit.source().layers() == -1 ? 1 : blit.source().layers();
            for (int layer = 0; layer < layers; layer++) {
                byte[] parameters = device.helpers.blitParameters(source, blit, layer);
                int offset = slot(parameters);
                device.helpers.blit(encoder, ring, offset, source, target, blit, layer,
                        filter == 1);
            }
        }
    }

    void resolveImage(long sourceHandle, long targetHandle, ImageCopy[] copies) {
        outsidePasses();
        Image source = get(sourceHandle, Image.class);
        Image target = get(targetHandle, Image.class);
        for (ImageCopy copy : copies) {
            Object from = gpu.createView(source.texture, map("dimension", "2d",
                    "baseMipLevel", 0, "mipLevelCount", 1,
                    "baseArrayLayer", copy.source().baseLayer(), "arrayLayerCount", 1));
            Object to = gpu.createView(target.texture, map("dimension", "2d",
                    "baseMipLevel", copy.target().level(), "mipLevelCount", 1,
                    "baseArrayLayer", copy.target().baseLayer(), "arrayLayerCount", 1));
            Object resolving = gpu.beginRenderPass(encoder, map("colorAttachments", List.of(
                    map("view", from, "resolveTarget", to, "loadOp", "load",
                            "storeOp", "store"))));
            gpu.end(resolving);
        }
    }

    void clearImage(long imageHandle, ClearValue value, Range[] ranges) {
        outsidePasses();
        Image image = get(imageHandle, Image.class);
        for (Range range : ranges) {
            int levels = range.levels() == -1 ? image.levels - range.baseLevel() : range.levels();
            int layers = range.layers() == -1 ? image.layers - range.baseLayer() : range.layers();
            for (int level = range.baseLevel(); level < range.baseLevel() + levels; level++) {
                int count = image.type == 2 ? image.levelDepth(level) : layers;
                for (int layer = 0; layer < count; layer++) {
                    Map<String, Object> view = map("dimension", "2d", "baseMipLevel", level,
                            "mipLevelCount", 1);
                    if (image.type == 2) {
                        view.put("dimension", "3d");
                    } else {
                        view.put("baseArrayLayer", range.baseLayer() + layer);
                        view.put("arrayLayerCount", 1);
                    }
                    Object target = gpu.createView(image.texture, view);
                    Map<String, Object> descriptor;
                    if (Formats.depth(image.format) || Formats.stencil(image.format)) {
                        Map<String, Object> depth = map("view", target);
                        if (Formats.depth(image.format)) {
                            boolean clearing = (range.aspect() & 0x2) != 0;
                            depth.put("depthLoadOp", clearing ? "clear" : "load");
                            depth.put("depthStoreOp", "store");
                            depth.put("depthClearValue", value.depth());
                        }
                        if (Formats.stencil(image.format)) {
                            boolean clearing = (range.aspect() & 0x4) != 0;
                            depth.put("stencilLoadOp", clearing ? "clear" : "load");
                            depth.put("stencilStoreOp", "store");
                            depth.put("stencilClearValue", value.stencil());
                        }
                        descriptor = map("colorAttachments", List.of(),
                                "depthStencilAttachment", depth);
                    } else {
                        Map<String, Object> color = map("view", target, "loadOp", "clear",
                                "storeOp", "store", "clearValue", clearColor(image.format, value));
                        if (image.type == 2) {
                            color.put("depthSlice", layer);
                        }
                        descriptor = map("colorAttachments", List.of(color));
                    }
                    gpu.end(gpu.beginRenderPass(encoder, descriptor));
                }
            }
        }
    }

    void clearAttachments(int[] aspects, int[] indices, ClearValue[] values, int[][] boxes) {
        if (pass == null || computing) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN,
                    "vkCmdClearAttachments outside a render pass");
        }
        int samples = 1;
        for (int at = 0; at < aspects.length; at++) {
            for (int[] box : boxes) {
                byte[] parameters = Helpers.clearParameters(values[at]);
                int offset = slot(parameters);
                device.helpers.clear(pass, ring, offset, passColors, passDepth, samples,
                        aspects[at], indices[at], values[at], box, targetWidth, targetHeight);
            }
        }
        forget();
    }

    void fillBuffer(long handle, long offset, long size, int data) {
        outsidePasses();
        BufferObject buffer = get(handle, BufferObject.class);
        wrote(buffer);
        long length = size == -1 ? (buffer.size - offset) & ~3L : size;
        if (data == 0) {
            gpu.clearBuffer(encoder, buffer.gpu(), offset, length);
        } else {
            byte[] bytes = new byte[(int) length];
            for (int at = 0; at + 3 < bytes.length; at += 4) {
                bytes[at] = (byte) data;
                bytes[at + 1] = (byte) (data >>> 8);
                bytes[at + 2] = (byte) (data >>> 16);
                bytes[at + 3] = (byte) (data >>> 24);
            }
            queueWrite(() -> gpu.writeBuffer(buffer.gpu(), offset, ByteBuffer.wrap(bytes)));
        }
    }

    void updateBuffer(long handle, long offset, byte[] bytes) {
        outsidePasses();
        BufferObject buffer = get(handle, BufferObject.class);
        wrote(buffer);
        queueWrite(() -> gpu.writeBuffer(buffer.gpu(), offset, ByteBuffer.wrap(bytes)));
    }

    // ---- queries and events

    void beginQuery(long handle, int query) {
        QueryPool pool = get(handle, QueryPool.class);
        if (pool.type == 0 && pass != null && !computing && pool == passQueries) {
            gpu.beginOcclusionQuery(pass, query);
            firstQuery = Math.min(firstQuery, query);
            lastQuery = Math.max(lastQuery, query);
        }
    }

    void endQuery(long handle) {
        QueryPool pool = get(handle, QueryPool.class);
        if (pool.type == 0 && pass != null && !computing && pool == passQueries) {
            gpu.endOcclusionQuery(pass);
        }
    }

    void resetQueries(long handle, int first, int count) {
        QueryPool pool = get(handle, QueryPool.class);
        for (int at = first; at < Math.min(pool.count, first + count); at++) {
            pool.available[at] = false;
        }
    }

    void timestamp(long handle, int query) {
        QueryPool pool = get(handle, QueryPool.class);
        pool.results[query] = 0;
        pool.available[query] = true;
    }

    private void resolveQueries() {
        if (passQueries == null || lastQuery < 0) {
            return;
        }
        endPass();
        QueryPool pool = passQueries;
        int first = firstQuery;
        int count = lastQuery - firstQuery + 1;
        Object resolved = gpu.create("Buffer", map("size", count * 8L,
                "usage", QUERY_RESOLVE | COPY_SRC));
        Object staging = gpu.create("Buffer", map("size", count * 8L,
                "usage", MAP_READ | COPY_DST));
        gpu.resolveQuerySet(encoder, pool.set, first, count, resolved, 0);
        gpu.copyBufferToBuffer(encoder, resolved, 0, staging, 0, count * 8L);
        submission.completions.add(() -> {
            byte[] data = gpu.read(staging, count * 8);
            for (int at = 0; at < count; at++) {
                long value = 0;
                for (int b = 7; b >= 0; b--) {
                    value = value << 8 | (data[at * 8 + b] & 0xFF);
                }
                pool.results[first + at] = value;
                pool.available[first + at] = true;
            }
            gpu.destroy(resolved);
            gpu.destroy(staging);
        });
        firstQuery = Integer.MAX_VALUE;
        lastQuery = -1;
    }

    void copyQueryResults(long handle, int first, int count, long bufferHandle, long offset,
                          long stride, int flags) {
        outsidePasses();
        QueryPool pool = get(handle, QueryPool.class);
        BufferObject buffer = get(bufferHandle, BufferObject.class);
        wrote(buffer);
        boolean wide = (flags & 0x1) != 0;
        boolean availability = (flags & 0x4) != 0;
        int each = wide ? 8 : 4;
        byte[] bytes = new byte[(int) (stride * (count - 1) + each * (availability ? 2 : 1))];
        for (int at = 0; at < count; at++) {
            long value = pool.results[first + at];
            int base = (int) (at * stride);
            for (int b = 0; b < each; b++) {
                bytes[base + b] = (byte) (value >>> (8 * b));
            }
            if (availability) {
                bytes[base + each] = (byte) (pool.available[first + at] ? 1 : 0);
            }
        }
        writeUnaligned(buffer, offset, bytes);
    }
}
