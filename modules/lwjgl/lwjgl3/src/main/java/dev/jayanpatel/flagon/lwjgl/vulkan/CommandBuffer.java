package dev.jayanpatel.flagon.lwjgl.vulkan;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkExtent3D;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkImageResolve;
import org.lwjgl.vulkan.VkImageSubresourceLayers;
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkOffset3D;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkViewport;

final class CommandBuffer {
    interface Command {
        void run(Replay replay);
    }

    record Subresource(int aspect, int level, int baseLayer, int layers) {
        static Subresource of(VkImageSubresourceLayers layers) {
            return new Subresource(layers.aspectMask(), layers.mipLevel(),
                    layers.baseArrayLayer(), layers.layerCount());
        }
    }

    record Range(int aspect, int baseLevel, int levels, int baseLayer, int layers) {
        static Range of(VkImageSubresourceRange range) {
            return new Range(range.aspectMask(), range.baseMipLevel(), range.levelCount(),
                    range.baseArrayLayer(), range.layerCount());
        }
    }

    record Region(long bufferOffset, int rowLength, int imageHeight, Subresource subresource,
                  int x, int y, int z, int width, int height, int depth) {
    }

    record ImageCopy(Subresource source, int[] sourceOffset, Subresource target,
                     int[] targetOffset, int[] extent) {
    }

    record Blit(Subresource source, int[] sourceBox, Subresource target, int[] targetBox) {
    }

    record ClearValue(float[] color, int[] integers, float depth, int stencil) {
        static ClearValue of(VkClearValue value) {
            if (value == null) {
                return new ClearValue(new float[4], new int[4], 0, 0);
            }
            float[] color = new float[4];
            int[] integers = new int[4];
            for (int at = 0; at < 4; at++) {
                color[at] = value.color().float32(at);
                integers[at] = value.color().int32(at);
            }
            return new ClearValue(color, integers, value.depthStencil().depth(),
                    value.depthStencil().stencil());
        }
    }

    record Target(long view, long resolve, int loadOp, int storeOp, ClearValue clear) {
    }

    record Rendering(int[] area, int layers, Target[] colors, Target depth, Target stencil) {
    }

    final Device device;
    final int level;
    final List<Command> commands = new ArrayList<>();
    private long[] passPool;
    // uniform ring slots its replay can take: push constants, blits and clears
    int slots;

    CommandBuffer(Device device, int level) {
        this.device = device;
        this.level = level;
    }

    void reset() {
        commands.clear();
        slots = 0;
    }

    void add(Command command) {
        commands.add(command);
    }

    // ---- state

    void bindPipeline(int point, long pipeline) {
        add(replay -> replay.bindPipeline(point, pipeline));
    }

    void bindDescriptorSets(int point, long layout, int first, LongBuffer sets,
                            IntBuffer offsets) {
        long[] setHandles = longs(sets);
        int[] dynamic = ints(offsets);
        add(replay -> replay.bindSets(point, first, setHandles, dynamic));
    }

    void pushConstants(int offset, Buffer values) {
        byte[] bytes = bytes(values);
        add(replay -> replay.push(offset, bytes));
    }

    void bindVertexBuffers(int first, LongBuffer buffers, LongBuffer offsets, LongBuffer sizes,
                           LongBuffer strides) {
        long[] handles = longs(buffers);
        long[] at = longs(offsets);
        long[] size = longs(sizes);
        long[] stride = longs(strides);
        add(replay -> replay.bindVertices(first, handles, at, size, stride));
    }

    void bindIndexBuffer(long buffer, long offset, int type) {
        add(replay -> replay.bindIndices(buffer, offset, type));
    }

    void setViewports(VkViewport.Buffer viewports, boolean withCount) {
        VkViewport first = viewports.get(viewports.position());
        float[] values = {first.x(), first.y(), first.width(), first.height(), first.minDepth(),
            first.maxDepth()};
        add(replay -> replay.state.viewport = values);
    }

    void setScissors(VkRect2D.Buffer scissors) {
        VkRect2D first = scissors.get(scissors.position());
        int[] values = {first.offset().x(), first.offset().y(), first.extent().width(),
            first.extent().height()};
        add(replay -> replay.state.scissor = values);
    }

    void dynamic(Command command) {
        add(replay -> {
            command.run(replay);
            replay.restate();
        });
    }

    // ---- passes

    void beginRenderPass(long pass, long framebuffer, VkRect2D area, VkClearValue.Buffer clears,
                         LongBuffer attachments) {
        int[] box = {area.offset().x(), area.offset().y(), area.extent().width(),
            area.extent().height()};
        ClearValue[] values = new ClearValue[clears == null ? 0 : clears.remaining()];
        for (int at = 0; at < values.length; at++) {
            values[at] = ClearValue.of(clears.get(clears.position() + at));
        }
        long[] views = longs(attachments);
        long[] pool = {0};
        passPool = pool;
        add(replay -> {
            replay.queries(pool[0] == 0 ? null : Resources.get(pool[0],
                    Resources.QueryPool.class));
            replay.beginRenderPass(pass, framebuffer, box, values, views);
        });
    }

    // an occlusion query pool a pass uses goes into its descriptor
    void queryInPass(long pool) {
        if (passPool != null && passPool[0] == 0) {
            passPool[0] = pool;
        }
    }

    void nextSubpass() {
        add(Replay::nextSubpass);
    }

    void endRenderPass() {
        passPool = null;
        add(Replay::endRenderPass);
    }

    void beginRendering(VkRenderingInfo info) {
        VkRect2D area = info.renderArea();
        int[] box = {area.offset().x(), area.offset().y(), area.extent().width(),
            area.extent().height()};
        VkRenderingAttachmentInfo.Buffer colors = info.pColorAttachments();
        Target[] targets = new Target[colors == null ? 0 : colors.remaining()];
        for (int at = 0; at < targets.length; at++) {
            targets[at] = target(colors.get(colors.position() + at));
        }
        Rendering rendering = new Rendering(box, info.layerCount(), targets,
                target(info.pDepthAttachment()), target(info.pStencilAttachment()));
        long[] pool = {0};
        passPool = pool;
        add(replay -> {
            replay.queries(pool[0] == 0 ? null : Resources.get(pool[0],
                    Resources.QueryPool.class));
            replay.beginRendering(rendering);
        });
    }

    private static Target target(VkRenderingAttachmentInfo info) {
        if (info == null || info.imageView() == 0) {
            return null;
        }
        return new Target(info.imageView(), info.resolveMode() == 0 ? 0
                : info.resolveImageView(), info.loadOp(), info.storeOp(),
                ClearValue.of(info.clearValue()));
    }

    void endRendering() {
        passPool = null;
        add(Replay::endRendering);
    }

    // ---- draws

    void draw(int vertices, int instances, int first, int firstInstance) {
        slots++;
        add(replay -> replay.draw(vertices, instances, first, firstInstance));
    }

    void drawIndexed(int indices, int instances, int first, int base, int firstInstance) {
        slots++;
        add(replay -> replay.drawIndexed(indices, instances, first, base, firstInstance));
    }

    void drawIndirect(long buffer, long offset, int count, int stride, boolean indexed) {
        slots++;
        add(replay -> replay.drawIndirect(buffer, offset, count, stride, indexed));
    }

    void dispatch(int x, int y, int z) {
        slots++;
        add(replay -> replay.dispatch(x, y, z));
    }

    void dispatchIndirect(long buffer, long offset) {
        slots++;
        add(replay -> replay.dispatchIndirect(buffer, offset));
    }

    // ---- transfers

    void copyBuffer(long source, long target, VkBufferCopy.Buffer regions) {
        long[][] copies = new long[regions.remaining()][];
        for (int at = 0; at < copies.length; at++) {
            VkBufferCopy region = regions.get(regions.position() + at);
            copies[at] = new long[] {region.srcOffset(), region.dstOffset(), region.size()};
        }
        add(replay -> replay.copyBuffer(source, target, copies));
    }

    static Region[] regions(VkBufferImageCopy.Buffer regions) {
        Region[] all = new Region[regions.remaining()];
        for (int at = 0; at < all.length; at++) {
            VkBufferImageCopy region = regions.get(regions.position() + at);
            VkOffset3D offset = region.imageOffset();
            VkExtent3D extent = region.imageExtent();
            all[at] = new Region(region.bufferOffset(), region.bufferRowLength(),
                    region.bufferImageHeight(), Subresource.of(region.imageSubresource()),
                    offset.x(), offset.y(), offset.z(), extent.width(), extent.height(),
                    extent.depth());
        }
        return all;
    }

    void copyBufferToImage(long buffer, long image, Region[] regions) {
        add(replay -> replay.copyBufferToImage(buffer, image, regions));
    }

    void copyImageToBuffer(long image, long buffer, Region[] regions) {
        add(replay -> replay.copyImageToBuffer(image, buffer, regions));
    }

    void copyImage(long source, long target, VkImageCopy.Buffer regions) {
        ImageCopy[] copies = new ImageCopy[regions.remaining()];
        for (int at = 0; at < copies.length; at++) {
            VkImageCopy region = regions.get(regions.position() + at);
            copies[at] = new ImageCopy(Subresource.of(region.srcSubresource()),
                    offset(region.srcOffset()), Subresource.of(region.dstSubresource()),
                    offset(region.dstOffset()), new int[] {region.extent().width(),
                        region.extent().height(), region.extent().depth()});
        }
        add(replay -> replay.copyImage(source, target, copies));
    }

    void blitImage(long source, long target, VkImageBlit.Buffer regions, int filter) {
        Blit[] blits = new Blit[regions.remaining()];
        for (int at = 0; at < blits.length; at++) {
            VkImageBlit region = regions.get(regions.position() + at);
            blits[at] = new Blit(Subresource.of(region.srcSubresource()),
                    box(region.srcOffsets()), Subresource.of(region.dstSubresource()),
                    box(region.dstOffsets()));
            slots += Math.max(1, region.srcSubresource().layerCount());
        }
        add(replay -> replay.blitImage(source, target, blits, filter));
    }

    void resolveImage(long source, long target, VkImageResolve.Buffer regions) {
        ImageCopy[] copies = new ImageCopy[regions.remaining()];
        for (int at = 0; at < copies.length; at++) {
            VkImageResolve region = regions.get(regions.position() + at);
            copies[at] = new ImageCopy(Subresource.of(region.srcSubresource()),
                    offset(region.srcOffset()), Subresource.of(region.dstSubresource()),
                    offset(region.dstOffset()), new int[] {region.extent().width(),
                        region.extent().height(), region.extent().depth()});
        }
        add(replay -> replay.resolveImage(source, target, copies));
    }

    static int[] offset(VkOffset3D offset) {
        return new int[] {offset.x(), offset.y(), offset.z()};
    }

    private static int[] box(VkOffset3D.Buffer offsets) {
        VkOffset3D from = offsets.get(0);
        VkOffset3D to = offsets.get(1);
        return new int[] {from.x(), from.y(), from.z(), to.x(), to.y(), to.z()};
    }

    void clearColorImage(long image, ClearValue value, VkImageSubresourceRange.Buffer ranges) {
        Range[] all = ranges(ranges);
        add(replay -> replay.clearImage(image, value, all));
    }

    static Range[] ranges(VkImageSubresourceRange.Buffer ranges) {
        Range[] all = new Range[ranges.remaining()];
        for (int at = 0; at < all.length; at++) {
            all[at] = Range.of(ranges.get(ranges.position() + at));
        }
        return all;
    }

    void clearAttachments(VkClearAttachment.Buffer attachments, VkClearRect.Buffer rects) {
        int count = attachments.remaining();
        int[] aspects = new int[count];
        int[] indices = new int[count];
        ClearValue[] values = new ClearValue[count];
        for (int at = 0; at < count; at++) {
            VkClearAttachment attachment = attachments.get(attachments.position() + at);
            aspects[at] = attachment.aspectMask();
            indices[at] = attachment.colorAttachment();
            values[at] = ClearValue.of(attachment.clearValue());
        }
        int[][] boxes = new int[rects.remaining()][];
        for (int at = 0; at < boxes.length; at++) {
            VkRect2D rect = rects.get(rects.position() + at).rect();
            boxes[at] = new int[] {rect.offset().x(), rect.offset().y(), rect.extent().width(),
                rect.extent().height()};
        }
        slots += count * boxes.length;
        add(replay -> replay.clearAttachments(aspects, indices, values, boxes));
    }

    void fillBuffer(long buffer, long offset, long size, int data) {
        add(replay -> replay.fillBuffer(buffer, offset, size, data));
    }

    void updateBuffer(long buffer, long offset, Buffer data) {
        byte[] bytes = bytes(data);
        add(replay -> replay.updateBuffer(buffer, offset, bytes));
    }

    // ---- copies out of caller buffers

    static long[] longs(LongBuffer buffer) {
        if (buffer == null) {
            return null;
        }
        long[] values = new long[buffer.remaining()];
        for (int at = 0; at < values.length; at++) {
            values[at] = buffer.get(buffer.position() + at);
        }
        return values;
    }

    static int[] ints(IntBuffer buffer) {
        if (buffer == null) {
            return new int[0];
        }
        int[] values = new int[buffer.remaining()];
        for (int at = 0; at < values.length; at++) {
            values[at] = buffer.get(buffer.position() + at);
        }
        return values;
    }

    static byte[] bytes(Buffer values) {
        if (values == null) {
            return new byte[0];
        }
        ByteBuffer out;
        int count = values.remaining();
        int from = values.position();
        if (values instanceof ByteBuffer bytes) {
            byte[] copy = new byte[count];
            for (int at = 0; at < count; at++) {
                copy[at] = bytes.get(from + at);
            }
            return copy;
        }
        if (values instanceof ShortBuffer shorts) {
            out = ByteBuffer.allocate(count * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < count; at++) {
                out.putShort(at * 2, shorts.get(from + at));
            }
        } else if (values instanceof IntBuffer ints) {
            out = ByteBuffer.allocate(count * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < count; at++) {
                out.putInt(at * 4, ints.get(from + at));
            }
        } else if (values instanceof LongBuffer longs) {
            out = ByteBuffer.allocate(count * 8).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < count; at++) {
                out.putLong(at * 8, longs.get(from + at));
            }
        } else if (values instanceof FloatBuffer floats) {
            out = ByteBuffer.allocate(count * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < count; at++) {
                out.putFloat(at * 4, floats.get(from + at));
            }
        } else {
            DoubleBuffer doubles = (DoubleBuffer) values;
            out = ByteBuffer.allocate(count * 8).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < count; at++) {
                out.putDouble(at * 8, doubles.get(from + at));
            }
        }
        return out.array();
    }
}
