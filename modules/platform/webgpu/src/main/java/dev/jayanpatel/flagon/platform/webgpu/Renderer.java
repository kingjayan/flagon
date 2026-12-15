package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.browser.js.JsArrays;
import dev.jayanpatel.flagon.platform.graphics.StateKey;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Attachment;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Buffer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Feedback;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Framebuffer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Handle;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Pointer;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.ProgramObject;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Query;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.SamplerState;
import dev.jayanpatel.flagon.platform.webgpu.GlObjects.Texture;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Program;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Pull;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Type;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

// draws: passes, pipelines, bind groups, vertex input, transform feedback and queries
final class Renderer {
    private static final int CACHE_LIMIT = 4096;
    private static final int QUERY_SLOTS = 256;

    private final WebGpuEsContext gl;
    private final Commands commands;
    private final JSObject device;
    private final Map<StateKey, JSObject> pipelines = recent();
    private final Map<StateKey, Handle> layouts = new HashMap<>();
    private final Map<StateKey, JSObject> groups = recent();
    private final Map<StateKey, Handle> gpuSamplers = new HashMap<>();
    private final Handle[] dummies = new Handle[DIMENSIONS.length * KINDS];
    private JSObject emptyStorage;

    // the dynamic state applied to the open pass
    private int passVersion;
    private boolean passDrawn;
    private final int[] appliedViewport = new int[4];
    private final float[] appliedDepth = new float[2];
    private final int[] appliedScissor = new int[4];
    private final double[] appliedBlend = new double[4];
    private int appliedReference;
    private JSObject appliedPipeline;
    private JSObject appliedGroup;
    private int appliedFirst;
    private int appliedSecond;
    private final JSObject[] appliedVertices = new JSObject[8];
    private final long[] appliedBases = new long[8];
    private JSObject appliedElements;
    private int appliedIndexSize;

    // scratch for the draw being set up, so a draw allocates nothing
    private final StateKey key = new StateKey();
    private final int[] kinds = new int[16];
    private final Slot[] slots = new Slot[16];
    private int slotCount;
    private final List<Buffer> pullBuffers = new ArrayList<>();
    private final int[] extent = new int[2];
    private final int[] scissorBox = new int[4];
    private final double[] blendScratch = new double[4];
    private final int[] outputs = new int[8];
    private final Attachment[] targets = new Attachment[8];
    private int[] sampleKinds = new int[0];
    private Handle[] views = new Handle[0];
    private Handle[] sampling = new Handle[0];
    private Buffer[] blockBuffers = new Buffer[0];
    private long[] blockOffsets = new long[0];

    // the per-draw internal uniform bytes, reused while unchanged
    private final byte[] internal = new byte[Program.INTERNAL_SIZE];
    private final byte[] lastInternal = new byte[Program.INTERNAL_SIZE];
    private int lastInternalAt = -1;
    private int lastInternalEpoch;

    // occlusion queries
    private JSObject querySet;
    private JSObject queryResults;
    private Query occlusion;
    private int openSlot = -1;
    private int nextSlot;
    private final List<Object[]> slotsToResolve = new ArrayList<>();

    Renderer(WebGpuEsContext gl) {
        this.gl = gl;
        this.commands = gl.commands;
        this.device = gl.device;
        commands.passEnding = this::closeSlot;
        for (int at = 0; at < slots.length; at++) {
            slots[at] = new Slot();
        }
    }

    // ---- passes

    private static boolean isScreen(WebGpuEsContext gl, Framebuffer framebuffer) {
        return framebuffer == gl.screen;
    }

    // the attachment a draw buffer writes, or null
    Attachment drawAttachment(Framebuffer framebuffer, int drawBuffer) {
        int buffer = framebuffer.drawBuffers[drawBuffer];
        if (isScreen(gl, framebuffer)) {
            return drawBuffer == 0 && buffer == Gl.BACK_BUFFER ? gl.screen.colors[0] : null;
        }
        if (buffer == Gl.NONE) {
            return null;
        }
        return framebuffer.colors[buffer - Gl.COLOR_ATTACHMENT0];
    }

    private JSObject view(Attachment attachment, String aspect) {
        if (attachment.renderbuffer != null) {
            if (aspect.equals("all")) {
                return attachment.renderbuffer.view;
            }
            return Gpu.createView(attachment.renderbuffer.gpu, null, "2d", 0, 1, 0, 1, aspect);
        }
        Texture texture = attachment.texture;
        gl.allocate(texture);
        return gl.attachmentView(texture, attachment.level, attachment.layer, aspect);
    }

    private JSObject gpuOf(Attachment attachment) {
        if (attachment.renderbuffer != null) {
            return attachment.renderbuffer.gpu;
        }
        gl.allocate(attachment.texture);
        return attachment.texture.gpu;
    }

    private void touch(Attachment attachment) {
        if (attachment == null) {
            return;
        }
        if (attachment.renderbuffer != null) {
            attachment.renderbuffer.lastUse = commands.epoch;
        } else {
            attachment.texture.lastUse = commands.epoch;
        }
    }

    private Attachment depthAttachment(Framebuffer framebuffer) {
        return framebuffer.depth != null ? framebuffer.depth : framebuffer.stencil;
    }

    // the open pass for a framebuffer; clears are load ops when given
    private JSObject pass(Framebuffer framebuffer, int clearMask, float[] color, float depth,
                          int stencil, int onlyBuffer) {
        if (clearMask == 0 && commands.pass != null && commands.passTarget == framebuffer
                && passVersion == framebuffer.version) {
            return commands.pass;
        }
        commands.endPass();
        JSObject descriptor = Gpu.object();
        JSObject colors = Gpu.array();
        int count = 0;
        for (int index = 0; index < 8; index++) {
            if (drawAttachment(framebuffer, index) != null) {
                count = index + 1;
            }
        }
        for (int index = 0; index < count; index++) {
            Attachment attachment = drawAttachment(framebuffer, index);
            if (attachment == null) {
                Gpu.pushNull(colors);
                continue;
            }
            JSObject entry = Gpu.object();
            Gpu.set(entry, "view", view(attachment, "all"));
            if (attachment.texture != null && attachment.texture.target == Gl.TEXTURE_3D) {
                Gpu.set(entry, "depthSlice", attachment.layer);
            }
            boolean clear = (clearMask & Gl.COLOR_BUFFER_BIT) != 0
                    && (onlyBuffer < 0 || onlyBuffer == index);
            Gpu.set(entry, "loadOp", clear ? "clear" : "load");
            Gpu.set(entry, "storeOp", "store");
            if (clear) {
                Gpu.set(entry, "clearValue", clearValue(attachment, color, onlyBuffer >= 0,
                        isScreen(gl, framebuffer)));
            }
            Gpu.push(colors, entry);
            touch(attachment);
        }
        Gpu.set(descriptor, "colorAttachments", colors);
        Attachment depthStencil = depthAttachment(framebuffer);
        if (depthStencil != null) {
            Formats.Format format = depthStencil.format();
            JSObject entry = Gpu.object();
            Gpu.set(entry, "view", view(depthStencil, "all"));
            if (format.depth()) {
                boolean clear = (clearMask & Gl.DEPTH_BUFFER_BIT) != 0;
                Gpu.set(entry, "depthLoadOp", clear ? "clear" : "load");
                Gpu.set(entry, "depthStoreOp", "store");
                Gpu.set(entry, "depthClearValue", depth);
            }
            if (format.stencil()) {
                boolean clear = (clearMask & Gl.STENCIL_BUFFER_BIT) != 0;
                Gpu.set(entry, "stencilLoadOp", clear ? "clear" : "load");
                Gpu.set(entry, "stencilStoreOp", "store");
                Gpu.set(entry, "stencilClearValue", stencil & 255);
            }
            Gpu.set(descriptor, "depthStencilAttachment", entry);
            touch(depthStencil);
        }
        boolean querying = occlusion != null;
        if (querying) {
            if (querySet == null) {
                querySet = Gpu.createOcclusionQuerySet(device, QUERY_SLOTS);
                queryResults = Gpu.createBuffer(device, QUERY_SLOTS * 8L,
                        Gpu.BUFFER_QUERY_RESOLVE | Gpu.BUFFER_COPY_SRC);
            }
            Gpu.set(descriptor, "occlusionQuerySet", querySet);
        }
        JSObject pass = Gpu.beginRenderPass(commands.encoder(), descriptor);
        commands.pass = pass;
        commands.passTarget = framebuffer;
        passVersion = framebuffer.version;
        passDrawn = false;
        appliedViewport[2] = -1;
        appliedScissor[2] = -1;
        appliedBlend[0] = -1;
        appliedReference = -1;
        appliedPipeline = null;
        appliedGroup = null;
        Arrays.fill(appliedVertices, null);
        appliedElements = null;
        if (querying) {
            openSlot = nextSlot++;
            Gpu.beginOcclusionQuery(pass, openSlot);
            occlusion.pending++;
            slotsToResolve.add(new Object[] {occlusion, openSlot});
        }
        return pass;
    }

    private static JSObject clearValue(Attachment attachment, float[] color, boolean bits,
                                       boolean screen) {
        JSObject value = Gpu.object();
        Formats.Format format = attachment.format();
        String[] keys = {"r", "g", "b", "a"};
        for (int index = 0; index < 4; index++) {
            double channel;
            if (bits) {
                int raw = Float.floatToRawIntBits(color[index]);
                channel = format.kind == Formats.SINT ? raw : format.kind == Formats.UINT
                        ? raw & 0xFFFFFFFFL : color[index];
            } else {
                channel = color[index];
            }
            if (screen && index == 3) {
                channel = 1;
            }
            Gpu.set(value, keys[index], channel);
        }
        return value;
    }

    // ---- clears

    private int[] framebufferSize(Framebuffer framebuffer) {
        int[] size = new int[2];
        framebufferSize(framebuffer, size);
        return size;
    }

    private void framebufferSize(Framebuffer framebuffer, int[] into) {
        Attachment sized = null;
        for (int index = 0; index < 8 && sized == null; index++) {
            sized = drawAttachment(framebuffer, index);
        }
        if (sized == null) {
            sized = depthAttachment(framebuffer);
        }
        for (int index = 0; index < framebuffer.colors.length && sized == null; index++) {
            sized = framebuffer.colors[index];
        }
        into[0] = sized == null ? 0 : sized.width();
        into[1] = sized == null ? 0 : sized.height();
    }

    // the scissor rectangle in attachment pixels, or null when nothing is covered
    private int[] scissorRect(int width, int height) {
        int[] rect = new int[4];
        return scissorRect(width, height, rect) ? rect : null;
    }

    private boolean scissorRect(int width, int height, int[] into) {
        int x0 = 0;
        int y0 = 0;
        int x1 = width;
        int y1 = height;
        if (gl.scissorTest) {
            x0 = Math.max(0, gl.scissor[0]);
            y0 = Math.max(0, gl.scissor[1]);
            x1 = (int) Math.min(width, (long) gl.scissor[0] + gl.scissor[2]);
            y1 = (int) Math.min(height, (long) gl.scissor[1] + gl.scissor[3]);
            if (x1 <= x0 || y1 <= y0) {
                return false;
            }
        }
        into[0] = x0;
        into[1] = y0;
        into[2] = x1 - x0;
        into[3] = y1 - y0;
        return true;
    }

    void clearAttachments(Framebuffer framebuffer, int mask, float[] color, float depth,
                          int stencil, boolean whole) {
        Attachment depthStencil = depthAttachment(framebuffer);
        if (depthStencil == null) {
            mask &= Gl.COLOR_BUFFER_BIT;
        } else {
            Formats.Format format = depthStencil.format();
            if (!format.depth()) {
                mask &= ~Gl.DEPTH_BUFFER_BIT;
            }
            if (!format.stencil()) {
                mask &= ~Gl.STENCIL_BUFFER_BIT;
            }
        }
        if (mask == 0) {
            return;
        }
        int[] size = framebufferSize(framebuffer);
        int[] rect = whole ? new int[] {0, 0, size[0], size[1]} : scissorRect(size[0], size[1]);
        if (rect == null) {
            return;
        }
        boolean full = rect[0] == 0 && rect[1] == 0 && rect[2] == size[0] && rect[3] == size[1];
        boolean unmasked = whole || (mask & Gl.COLOR_BUFFER_BIT) == 0
                || gl.colorMask[0] && gl.colorMask[1] && gl.colorMask[2] && gl.colorMask[3];
        unmasked &= whole || (mask & Gl.DEPTH_BUFFER_BIT) == 0 || gl.depthMask;
        unmasked &= whole || (mask & Gl.STENCIL_BUFFER_BIT) == 0
                || (gl.stencilWriteMask[0] & 255) == 255;
        boolean open = commands.pass != null && commands.passTarget == framebuffer
                && passVersion == framebuffer.version;
        if (full && unmasked && (!open || !passDrawn)) {
            pass(framebuffer, mask, color, depth, stencil, -1);
            return;
        }
        clearQuad(framebuffer, mask, color, depth, stencil, -1, null, rect);
    }

    void clearDrawBuffer(Framebuffer framebuffer, int drawBuffer, int[] bits) {
        int[] size = framebufferSize(framebuffer);
        int[] rect = scissorRect(size[0], size[1]);
        if (rect == null) {
            return;
        }
        float[] color = new float[4];
        for (int index = 0; index < 4; index++) {
            color[index] = Float.intBitsToFloat(bits[index]);
        }
        boolean full = rect[0] == 0 && rect[1] == 0 && rect[2] == size[0] && rect[3] == size[1];
        boolean unmasked = gl.colorMask[0] && gl.colorMask[1] && gl.colorMask[2]
                && gl.colorMask[3];
        boolean open = commands.pass != null && commands.passTarget == framebuffer
                && passVersion == framebuffer.version;
        if (full && unmasked && (!open || !passDrawn)) {
            pass(framebuffer, Gl.COLOR_BUFFER_BIT, color, 0, 0, drawBuffer);
            return;
        }
        clearQuad(framebuffer, Gl.COLOR_BUFFER_BIT, color, 0, 0, drawBuffer, bits, rect);
    }

    private void clearQuad(Framebuffer framebuffer, int mask, float[] color, float depth,
                           int stencil, int onlyBuffer, int[] bits, int[] rect) {
        commands.reserve(Blitter.UNIFORM_BYTES + Commands.ALIGNMENT * 2);
        JSObject pass = pass(framebuffer, 0, null, 0, 0, -1);
        List<String> formats = new ArrayList<>();
        List<boolean[]> masks = new ArrayList<>();
        int[][] values = new int[8][];
        int count = 0;
        for (int index = 0; index < 8; index++) {
            if (drawAttachment(framebuffer, index) != null) {
                count = index + 1;
            }
        }
        for (int index = 0; index < count; index++) {
            Attachment attachment = drawAttachment(framebuffer, index);
            if (attachment == null) {
                formats.add(null);
                masks.add(null);
                continue;
            }
            Formats.Format format = attachment.format();
            formats.add(format.gpu);
            boolean cleared = (mask & Gl.COLOR_BUFFER_BIT) != 0
                    && (onlyBuffer < 0 || onlyBuffer == index);
            boolean[] channels = cleared ? gl.colorMask.clone() : new boolean[4];
            if (isScreen(gl, framebuffer)) {
                channels[3] = false;
            }
            masks.add(channels);
            int[] value = new int[4];
            for (int channel = 0; channel < 4; channel++) {
                value[channel] = bits != null ? bits[channel]
                        : format.integer() ? (int) color[channel]
                        : Float.floatToRawIntBits(color[channel]);
            }
            values[index] = value;
        }
        Attachment depthStencil = depthAttachment(framebuffer);
        String depthFormat = depthStencil == null ? null : depthStencil.format().gpu;
        boolean writeDepth = (mask & Gl.DEPTH_BUFFER_BIT) != 0 && gl.depthMask;
        int stencilMask = (mask & Gl.STENCIL_BUFFER_BIT) != 0 ? gl.stencilWriteMask[0] & 255 : 0;
        int samples = samplesOf(framebuffer);
        applyScissor(pass, rect);
        gl.blitter.clear(pass, formats.toArray(new String[0]), masks.toArray(new boolean[0][]),
                values, depthFormat, writeDepth, depth, stencilMask, stencil, samples);
        appliedPipeline = null;
        appliedGroup = null;
        appliedReference = -1;
        passDrawn = true;
    }

    private int samplesOf(Framebuffer framebuffer) {
        for (int index = 0; index < 8; index++) {
            Attachment attachment = drawAttachment(framebuffer, index);
            if (attachment != null) {
                return attachment.samples();
            }
        }
        Attachment depth = depthAttachment(framebuffer);
        return depth == null ? 1 : depth.samples();
    }

    private void applyScissor(JSObject pass, int[] rect) {
        if (!Arrays.equals(rect, appliedScissor)) {
            Gpu.setScissor(pass, rect[0], rect[1], rect[2], rect[3]);
            System.arraycopy(rect, 0, appliedScissor, 0, 4);
        }
    }

    // ---- drawing

    private static boolean triangles(int mode) {
        return mode >= Gl.TRIANGLES;
    }

    void draw(int mode, int first, int count, int indexType, long indexOffset, int instances,
              int start, int end) {
        if (mode < Gl.POINTS || mode > Gl.TRIANGLE_FAN) {
            gl.error(Gl.INVALID_ENUM);
            return;
        }
        if (count < 0 || first < 0 || instances < 0) {
            gl.error(Gl.INVALID_VALUE);
            return;
        }
        boolean indexed = indexType != 0;
        int indexSize = 0;
        if (indexed) {
            indexSize = switch (indexType) {
                case Gl.UNSIGNED_BYTE -> 1;
                case Gl.UNSIGNED_SHORT -> 2;
                case Gl.UNSIGNED_INT -> 4;
                default -> 0;
            };
            if (indexSize == 0) {
                gl.error(Gl.INVALID_ENUM);
                return;
            }
            Buffer elements = gl.vertexArray.elements;
            if (elements == null || indexOffset % indexSize != 0
                    || indexOffset + (long) count * indexSize > elements.size) {
                gl.error(Gl.INVALID_OPERATION);
                return;
            }
        }
        ProgramObject program = gl.program;
        if (program == null || program.linked == null) {
            gl.error(Gl.INVALID_OPERATION);
            return;
        }
        if (gl.status(gl.drawFramebuffer) != Gl.FRAMEBUFFER_COMPLETE) {
            gl.error(Gl.INVALID_FRAMEBUFFER_OPERATION);
            return;
        }
        Feedback feedback = gl.feedback;
        boolean capturing = feedback.active && !feedback.paused;
        if (capturing && (indexed || mode != feedback.mode || program != feedback.program)) {
            gl.error(Gl.INVALID_OPERATION);
            return;
        }
        if (count == 0 || instances == 0) {
            return;
        }
        if (capturing && !capture(program, mode, first, count, instances)) {
            return;
        }
        if (gl.rasterizerDiscard) {
            return;
        }
        if (gl.cull && gl.cullMode == Gl.FRONT_AND_BACK && triangles(mode)) {
            return;
        }
        render(program, mode, first, count, indexed, indexType, indexSize, indexOffset,
                instances);
    }

    // a vertex buffer slot of the direct path
    private static final class Slot {
        Buffer buffer;
        int stride;
        boolean instanced;
        long base;
        int count;
        final int[] locations = new int[16];
        final long[] offsets = new long[16];
        final int[] formats = new int[16];
    }

    private Slot slot(Buffer buffer, int stride, boolean instanced, long offset, int size) {
        Slot found = null;
        for (int at = 0; at < slotCount; at++) {
            Slot slot = slots[at];
            if (slot.buffer == buffer && slot.stride == stride && slot.instanced == instanced
                    && Math.abs(offset - slot.base) + size <= stride) {
                found = slot;
            }
        }
        if (found == null) {
            found = slots[slotCount++];
            found.buffer = buffer;
            found.stride = stride;
            found.instanced = instanced;
            found.base = offset & ~3L;
            found.count = 0;
        }
        return found;
    }

    private void render(ProgramObject program, int mode, int first, int count, boolean indexed,
                        int indexType, int indexSize, long indexOffset, int instances) {
        Program linked = program.linked;
        Framebuffer framebuffer = gl.drawFramebuffer;
        boolean points = mode == Gl.POINTS;
        boolean pulled = mode == Gl.LINE_LOOP || mode == Gl.TRIANGLE_FAN
                || indexType == Gl.UNSIGNED_BYTE || linked.flatVaryings && !points
                || points && (indexed || instances > 1);
        Arrays.fill(kinds, -1);
        slotCount = 0;
        for (int each = 0; each < linked.attributes.size(); each++) {
            Program.Attribute attribute = linked.attributes.get(each);
            for (int column = 0; column < attribute.slots(); column++) {
                int location = attribute.location + column;
                Pointer pointer = gl.vertexArray.pointers[location];
                if (!pointer.enabled) {
                    kinds[location] = Program.ATTRIBUTE_CONSTANT;
                    continue;
                }
                if (pointer.buffer == null || pointer.buffer.gpu == null) {
                    gl.error(Gl.INVALID_OPERATION);
                    return;
                }
                if (pulled) {
                    continue;
                }
                int format = vertexFormat(pointer, attribute.type.base != Type.FLOAT);
                int stride = pointer.effectiveStride();
                if (format < 0 || stride % 4 != 0
                        || pointer.offset % Math.min(4, formatBytes(format)) != 0
                        || pointer.divisor > 1 || points && pointer.divisor > 0) {
                    pulled = true;
                    continue;
                }
                kinds[location] = formatKind(format);
                Slot slot = slot(pointer.buffer, stride, pointer.divisor == 1 || points,
                        pointer.offset, formatBytes(format));
                slot.base = Math.min(slot.base, pointer.offset & ~3L);
                slot.locations[slot.count] = location;
                slot.offsets[slot.count] = pointer.offset;
                slot.formats[slot.count++] = format;
            }
        }
        if (!pulled) {
            for (int index = 0; index < slotCount; index++) {
                Slot slot = slots[index];
                for (int at = 0; at < slot.count; at++) {
                    if (slot.offsets[at] - slot.base + formatBytes(slot.formats[at])
                            > Math.max(slot.stride, 4)) {
                        pulled = true;
                    }
                }
                if (!indexed && !slot.instanced) {
                    long needed = slot.base + (long) (first + count) * slot.stride;
                    if (needed > slot.buffer.size + slot.stride) {
                        pulled = true;
                    }
                }
            }
            if (slotCount > 8) {
                pulled = true;
            }
        }
        if (pulled) {
            for (int location = 0; location < 16; location++) {
                if (kinds[location] != Program.ATTRIBUTE_CONSTANT) {
                    kinds[location] = -1;
                }
            }
            slotCount = 0;
        }
        // the slots of pulled buffers
        pullBuffers.clear();
        if (pulled) {
            for (int each = 0; each < linked.attributes.size(); each++) {
                Program.Attribute attribute = linked.attributes.get(each);
                for (int column = 0; column < attribute.slots(); column++) {
                    Pointer pointer = gl.vertexArray.pointers[attribute.location + column];
                    if (pointer.enabled && !pullBuffers.contains(pointer.buffer)) {
                        pullBuffers.add(pointer.buffer);
                    }
                }
            }
            if (pullBuffers.size() > Pull.SLOTS) {
                gl.error(Gl.INVALID_OPERATION);
                return;
            }
        }
        // viewport and scissor against the framebuffer
        framebufferSize(framebuffer, extent);
        boolean covered = scissorRect(extent[0], extent[1], scissorBox);
        int vx = gl.viewport[0];
        int vy = gl.viewport[1];
        int vw = gl.viewport[2];
        int vh = gl.viewport[3];
        int hx = Math.max(0, vx);
        int hy = Math.max(0, vy);
        int hw = (int) Math.min(extent[0], (long) vx + vw) - hx;
        int hh = (int) Math.min(extent[1], (long) vy + vh) - hy;
        if (!covered || hw <= 0 || hh <= 0 || vw == 0 || vh == 0) {
            return;
        }
        // internal uniforms
        Arrays.fill(internal, (byte) 0);
        putFloat(Program.INTERNAL_VIEWPORT, (float) vw / hw);
        putFloat(Program.INTERNAL_VIEWPORT + 4, (float) vh / hh);
        putFloat(Program.INTERNAL_VIEWPORT + 8, (float) (2.0 * (vx - hx) + vw - hw) / hw);
        putFloat(Program.INTERNAL_VIEWPORT + 12, (float) (2.0 * (vy - hy) + vh - hh) / hh);
        putFloat(Program.INTERNAL_POINT, 1f / vw);
        putFloat(Program.INTERNAL_POINT + 4, 1f / vh);
        putFloat(Program.INTERNAL_POINT + 8, 1);
        putFloat(Program.INTERNAL_POINT + 12, 1024);
        putFloat(Program.INTERNAL_DEPTH, gl.depthNear);
        putFloat(Program.INTERNAL_DEPTH + 4, gl.depthFar);
        putFloat(Program.INTERNAL_DEPTH + 8, gl.depthFar - gl.depthNear);
        putFloat(Program.INTERNAL_DEPTH + 12, gl.depthNear > gl.depthFar ? 1 : 0);
        boolean rotate = pulled && linked.flatVaryings && !points;
        int indexCode = indexed ? (indexSize == 1 ? 1 : indexSize == 2 ? 2 : 3) : 0;
        putInt(Program.INTERNAL_DRAW, pulled ? mode : 0);
        putInt(Program.INTERNAL_DRAW + 4, indexed ? 0 : first);
        putInt(Program.INTERNAL_DRAW + 8, count);
        putInt(Program.INTERNAL_DRAW + 12, indexCode | (rotate ? Pull.ROTATE : 0));
        putInt(Program.INTERNAL_DRAW2, (int) indexOffset);
        putInt(Program.INTERNAL_DRAW2 + 4, instances);
        for (int location = 0; location < 16; location++) {
            for (int component = 0; component < 4; component++) {
                putInt(Program.INTERNAL_CONSTANTS + location * 16 + component * 4,
                        gl.constants[location][component]);
            }
            if (pulled) {
                Pointer pointer = gl.vertexArray.pointers[location];
                int at = Program.INTERNAL_ATTRIBUTES + location * 16;
                if (!pointer.enabled) {
                    putInt(at, Pull.CONSTANT << 8);
                } else {
                    putInt(at, pullBuffers.indexOf(pointer.buffer) | pullFormat(pointer) << 8);
                    putInt(at + 4, (int) pointer.offset);
                    putInt(at + 8, pointer.effectiveStride());
                    putInt(at + 12, pointer.divisor);
                }
            }
        }
        // textures, before the pass so uploads and copies can still be recorded
        int samplers = linked.samplers.size();
        if (sampleKinds.length < samplers) {
            sampleKinds = new int[samplers];
            views = new Handle[samplers];
            sampling = new Handle[samplers];
        }
        for (int index = 0; index < samplers; index++) {
            if (!texture(program, index, sampleKinds, views, sampling, framebuffer)) {
                return;
            }
        }
        // uniform blocks
        int blocks = linked.blocks.size();
        if (blockBuffers.length < blocks) {
            blockBuffers = new Buffer[blocks];
            blockOffsets = new long[blocks];
        }
        for (int index = 0; index < blocks; index++) {
            int binding = program.blockBindings[index];
            Buffer buffer = gl.uniformBindings[binding];
            long offset = gl.uniformOffsets[binding];
            long available = gl.uniformSizes[binding] < 0 || buffer == null
                    ? (buffer == null ? 0 : buffer.size - offset) : gl.uniformSizes[binding];
            if (buffer == null || buffer.gpu == null
                    || Math.min(available, buffer.size - offset)
                    < linked.blocks.get(index).minSize) {
                gl.error(Gl.INVALID_OPERATION);
                return;
            }
            blockBuffers[index] = buffer;
            blockOffsets[index] = offset;
        }
        // arena space for this draw, then the uniform bytes
        commands.reserve(program.uniforms.length + Program.INTERNAL_SIZE
                + Commands.ALIGNMENT * 3);
        if (program.dirty || program.uploadedEpoch != commands.epoch
                || program.uploadedAt < 0) {
            program.uploadedAt = commands.stage(program.uniforms);
            program.uploadedEpoch = commands.epoch;
            program.dirty = false;
        }
        int internalAt;
        if (lastInternalEpoch == commands.epoch && lastInternalAt >= 0
                && Arrays.equals(internal, lastInternal)) {
            internalAt = lastInternalAt;
        } else {
            internalAt = commands.stage(internal);
            System.arraycopy(internal, 0, lastInternal, 0, internal.length);
            lastInternalAt = internalAt;
            lastInternalEpoch = commands.epoch;
        }
        // the pipeline
        for (int index = 0; index < 8; index++) {
            Attachment attachment = drawAttachment(framebuffer, index);
            targets[index] = attachment;
            outputs[index] = -1;
            if (attachment != null) {
                Formats.Format format = attachment.format();
                outputs[index] = format.kind == Formats.SINT ? Type.INT
                        : format.kind == Formats.UINT ? Type.UINT : Type.FLOAT;
            }
        }
        Handle layout = layout(program, sampleKinds, pulled, false);
        String topology = points ? "triangle-strip" : switch (mode) {
            case Gl.LINES -> "line-list";
            case Gl.LINE_STRIP -> pulled ? "line-list" : "line-strip";
            case Gl.LINE_LOOP -> "line-list";
            case Gl.TRIANGLE_STRIP -> pulled ? "triangle-list" : "triangle-strip";
            default -> "triangle-list";
        };
        boolean strip = points || !pulled
                && (mode == Gl.LINE_STRIP || mode == Gl.TRIANGLE_STRIP);
        int stripSize = strip && indexed && !pulled ? indexSize : 0;
        JSObject pipeline = pipeline(program, layout, mode, points, pulled, topology, stripSize,
                framebuffer);
        // the bind group
        JSObject group = group(program, layout, sampleKinds, views, sampling, blockBuffers,
                blockOffsets, pulled ? pullBuffers : null,
                pulled && indexed ? gl.vertexArray.elements : null, null);
        // record
        JSObject pass = pass(framebuffer, 0, null, 0, 0, -1);
        if (pipeline != appliedPipeline) {
            Gpu.setPipeline(pass, pipeline);
            appliedPipeline = pipeline;
        }
        if (group != appliedGroup || program.uploadedAt != appliedFirst
                || internalAt != appliedSecond) {
            Gpu.setBindGroup(pass, group, program.uploadedAt, internalAt);
            appliedGroup = group;
            appliedFirst = program.uploadedAt;
            appliedSecond = internalAt;
        }
        float near = Math.min(gl.depthNear, gl.depthFar);
        float far = Math.max(gl.depthNear, gl.depthFar);
        if (appliedViewport[0] != hx || appliedViewport[1] != hy || appliedViewport[2] != hw
                || appliedViewport[3] != hh || appliedDepth[0] != near
                || appliedDepth[1] != far) {
            Gpu.setViewport(pass, hx, hy, hw, hh, near, far);
            appliedViewport[0] = hx;
            appliedViewport[1] = hy;
            appliedViewport[2] = hw;
            appliedViewport[3] = hh;
            appliedDepth[0] = near;
            appliedDepth[1] = far;
        }
        applyScissor(pass, scissorBox);
        double[] constant = blendConstant();
        if (!Arrays.equals(constant, appliedBlend)) {
            Gpu.setBlendConstant(pass, constant[0], constant[1], constant[2], constant[3]);
            System.arraycopy(constant, 0, appliedBlend, 0, 4);
        }
        int reference = gl.stencilReference[0] & 255;
        if (reference != appliedReference) {
            Gpu.setStencilReference(pass, reference);
            appliedReference = reference;
        }
        for (int index = 0; index < slotCount; index++) {
            Slot slot = slots[index];
            if (appliedVertices[index] != slot.buffer.gpu || appliedBases[index] != slot.base) {
                Gpu.setVertexBuffer(pass, index, slot.buffer.gpu, slot.base);
                appliedVertices[index] = slot.buffer.gpu;
                appliedBases[index] = slot.base;
            }
            slot.buffer.lastUse = commands.epoch;
        }
        for (int index = 0; index < pullBuffers.size(); index++) {
            pullBuffers.get(index).lastUse = commands.epoch;
        }
        for (int index = 0; index < blocks; index++) {
            blockBuffers[index].lastUse = commands.epoch;
        }
        if (indexed) {
            gl.vertexArray.elements.lastUse = commands.epoch;
        }
        if (pulled) {
            int vertices = switch (mode) {
                case Gl.POINTS -> 4;
                case Gl.LINES -> count / 2 * 2;
                case Gl.LINE_STRIP -> Math.max(0, count - 1) * 2;
                case Gl.LINE_LOOP -> count >= 2 ? count * 2 : 0;
                case Gl.TRIANGLES -> count / 3 * 3;
                default -> Math.max(0, count - 2) * 3;
            };
            Gpu.draw(pass, vertices, points ? count * instances : instances, 0, 0);
        } else if (points) {
            Gpu.draw(pass, 4, count, 0, first);
        } else if (indexed) {
            JSObject elements = gl.vertexArray.elements.gpu;
            if (appliedElements != elements || appliedIndexSize != indexSize) {
                Gpu.setIndexBuffer(pass, elements, indexSize == 2 ? "uint16" : "uint32", 0);
                appliedElements = elements;
                appliedIndexSize = indexSize;
            }
            Gpu.drawIndexed(pass, count, instances, (int) (indexOffset / indexSize), 0);
        } else {
            Gpu.draw(pass, count, instances, first, 0);
        }
        passDrawn = true;
    }

    private void putFloat(int at, float value) {
        Formats.putInt(internal, at, Float.floatToRawIntBits(value));
    }

    private void putInt(int at, int value) {
        Formats.putInt(internal, at, value);
    }

    private double[] blendConstant() {
        boolean alphaOnly = gl.blendSourceRgb == Gl.CONSTANT_ALPHA
                || gl.blendSourceRgb == Gl.ONE_MINUS_CONSTANT_ALPHA
                || gl.blendDestinationRgb == Gl.CONSTANT_ALPHA
                || gl.blendDestinationRgb == Gl.ONE_MINUS_CONSTANT_ALPHA;
        float[] color = gl.blendColor;
        for (int index = 0; index < 4; index++) {
            blendScratch[index] = color[alphaOnly ? 3 : index];
        }
        return blendScratch;
    }

    private static final int FLOAT32 = 0;
    private static final int FLOAT16 = 1;
    // sint, uint, snorm and unorm of 8 bits, then of 16 bits
    private static final int SMALL = 2;
    private static final int SINT32 = 10;
    private static final int UINT32 = 11;
    private static final String[] FORMAT_BASES = {"float32", "float16", "sint8", "uint8", "snorm8",
        "unorm8", "sint16", "uint16", "snorm16", "unorm16", "sint32", "uint32"};
    private static final int[] FORMAT_BYTES = {4, 2, 1, 1, 1, 1, 2, 2, 2, 2, 4, 4};
    private static final int PACKED = FORMAT_BASES.length * 4;

    // the webgpu vertex format of a pointer as base * 4 + size - 1, or -1 when it needs pulling
    private static int vertexFormat(Pointer pointer, boolean integerAttribute) {
        int size = pointer.size - 1;
        boolean wide = size == 1 || size == 3;
        switch (pointer.type) {
            case Gl.FLOAT -> {
                return integerAttribute ? -1 : FLOAT32 * 4 + size;
            }
            case Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> {
                return integerAttribute || !wide ? -1 : FLOAT16 * 4 + size;
            }
            case Gl.BYTE, Gl.UNSIGNED_BYTE, Gl.SHORT, Gl.UNSIGNED_SHORT -> {
                if (!wide || integerAttribute != pointer.integer) {
                    return -1;
                }
                boolean signed = pointer.type == Gl.BYTE || pointer.type == Gl.SHORT;
                boolean small = pointer.type == Gl.BYTE || pointer.type == Gl.UNSIGNED_BYTE;
                boolean normalized = !integerAttribute && pointer.normalized;
                return (SMALL + (small ? 0 : 4) + (normalized ? 2 : 0) + (signed ? 0 : 1)) * 4
                        + size;
            }
            case Gl.INT, Gl.UNSIGNED_INT -> {
                if (integerAttribute != pointer.integer
                        || !integerAttribute && pointer.normalized) {
                    return -1;
                }
                return (pointer.type == Gl.INT ? SINT32 : UINT32) * 4 + size;
            }
            case Gl.UNSIGNED_INT_2_10_10_10_REV -> {
                return !integerAttribute && pointer.normalized && !pointer.integer ? PACKED : -1;
            }
            default -> {
                return -1;
            }
        }
    }

    private static String formatName(int format) {
        return format == PACKED ? "unorm10-10-10-2"
                : FORMAT_BASES[format / 4] + (format % 4 == 0 ? "" : "x" + (format % 4 + 1));
    }

    private static int formatBytes(int format) {
        return format == PACKED ? 4 : FORMAT_BYTES[format / 4] * (format % 4 + 1);
    }

    private static int formatKind(int format) {
        return switch (format / 4) {
            case SMALL, SMALL + 4, SINT32 -> Program.ATTRIBUTE_SINT;
            case SMALL + 1, SMALL + 5, UINT32 -> Program.ATTRIBUTE_UINT;
            default -> Program.ATTRIBUTE_FLOAT;
        };
    }

    private static int pullFormat(Pointer pointer) {
        int kind = switch (pointer.type) {
            case Gl.BYTE -> 0;
            case Gl.UNSIGNED_BYTE -> 1;
            case Gl.SHORT -> 2;
            case Gl.UNSIGNED_SHORT -> 3;
            case Gl.INT -> 4;
            case Gl.UNSIGNED_INT -> 5;
            case Gl.HALF_FLOAT, Gl.HALF_FLOAT_OES -> 7;
            case Gl.FIXED -> 8;
            case Gl.INT_2_10_10_10_REV -> 9;
            case Gl.UNSIGNED_INT_2_10_10_10_REV -> 10;
            default -> 6;
        };
        return kind | pointer.size << 4 | (pointer.normalized ? 128 : 0)
                | (pointer.integer ? 256 : 0);
    }

    // ---- textures for sampling

    private static final int KIND_FLOAT = 0;
    private static final int KIND_UNFILTERABLE = 1;
    private static final int KIND_DEPTH = 2;
    private static final int KIND_SINT = 3;
    private static final int KIND_UINT = 4;
    private static final int KINDS = 5;
    static final String[] DIMENSIONS = {"2d", "3d", "cube", "2d-array"};
    private static final SamplerState DEFAULT_SAMPLER = new SamplerState();

    // the dimension a sampler reads with; integer cubes are read as arrays
    private static int dimension(Type sampler) {
        return sampler.dimension == Type.DIM_CUBE && sampler.sampled != Type.FLOAT
                ? Type.DIM_2D_ARRAY : sampler.dimension;
    }

    private static int targetOf(Type sampler) {
        return switch (sampler.dimension) {
            case Type.DIM_3D -> 1;
            case Type.DIM_CUBE -> 2;
            case Type.DIM_2D_ARRAY -> 3;
            default -> 0;
        };
    }

    private boolean filterable(Formats.Format format) {
        if (format.integer() || format.depth()) {
            return false;
        }
        return !format.wideFloat || gl.floatFilterable;
    }

    // picks the view, sampler and binding kind of one sampler uniform
    private boolean texture(ProgramObject program, int index, int[] kinds, Handle[] views,
                            Handle[] sampling, Framebuffer framebuffer) {
        Program.Sampler declared = program.linked.samplers.get(index);
        Type type = declared.type;
        int unit = program.samplerUnits[index];
        Texture texture = gl.textures[unit][targetOf(type)];
        SamplerState state = gl.samplers[unit] != null ? gl.samplers[unit] : texture;
        int dimension = dimension(type);
        boolean usable = texture != null && texture.complete(state) && gl.allocate(texture);
        Formats.Format format = usable ? texture.format : null;
        int kind;
        if (type.sampled == Type.INT) {
            kind = KIND_SINT;
            usable &= format != null && format.kind == Formats.SINT;
        } else if (type.sampled == Type.UINT) {
            kind = KIND_UINT;
            usable &= format != null && format.kind == Formats.UINT;
        } else if (type.shadow) {
            kind = KIND_DEPTH;
            usable &= format != null && format.depth();
        } else if (format != null && format.integer()) {
            kind = KIND_FLOAT;
            usable = false;
        } else if (format != null && (format.depth() || !filterable(format))) {
            kind = KIND_UNFILTERABLE;
        } else {
            kind = KIND_FLOAT;
        }
        if (usable && format != null && format.kind == Formats.STENCIL) {
            usable = false;
        }
        if (!usable) {
            kinds[index] = kind == KIND_UNFILTERABLE ? KIND_FLOAT : kind;
            views[index] = dummy(dimension, kinds[index]);
            sampling[index] = gpuSampler(DEFAULT_SAMPLER, kinds[index] == KIND_DEPTH,
                    kinds[index] == KIND_DEPTH);
            return true;
        }
        int base = Math.min(texture.baseLevel, texture.allocatedLevels - 1);
        int last = Math.max(base, Math.min(texture.lastLevel(), texture.allocatedLevels - 1));
        if (!state.mipmapped()) {
            last = base;
        }
        if (feedbackLoop(framebuffer, texture, base, last)) {
            gl.error(Gl.INVALID_OPERATION);
            return false;
        }
        kinds[index] = kind;
        views[index] = gl.sampleView(texture, dimension, format.depth() && format.stencil(), base,
                last - base + 1);
        sampling[index] = kind == KIND_SINT || kind == KIND_UINT ? null
                : gpuSampler(state, kind == KIND_DEPTH, kind == KIND_UNFILTERABLE);
        texture.lastUse = commands.epoch;
        return true;
    }

    private static boolean feedbackLoop(Framebuffer framebuffer, Texture texture, int base,
                                        int last) {
        if (shows(framebuffer.depth, texture, base, last)
                || shows(framebuffer.stencil, texture, base, last)) {
            return true;
        }
        for (Attachment color : framebuffer.colors) {
            if (shows(color, texture, base, last)) {
                return true;
            }
        }
        return false;
    }

    private static boolean shows(Attachment attachment, Texture texture, int base, int last) {
        return attachment != null && attachment.texture == texture && attachment.level >= base
                && attachment.level <= last;
    }

    private Handle dummy(int shape, int kind) {
        int slot = shape * KINDS + kind;
        if (dummies[slot] != null) {
            return dummies[slot];
        }
        String dimension = DIMENSIONS[shape];
        String format = switch (kind) {
            case KIND_DEPTH -> "depth16unorm";
            case KIND_SINT -> "rgba8sint";
            case KIND_UINT -> "rgba8uint";
            default -> "rgba8unorm";
        };
        int layers = dimension.equals("cube") ? 6 : 1;
        JSObject texture = Gpu.createTexture(device, format, dimension.equals("3d") ? "3d" : "2d",
                1, 1, dimension.equals("2d-array") && kind >= KIND_SINT ? 6 : layers, 1, 1,
                Gpu.TEXTURE_BINDING | Gpu.TEXTURE_COPY_DST);
        if (kind != KIND_DEPTH) {
            int count = dimension.equals("2d-array") && kind >= KIND_SINT ? 6 : layers;
            byte[] texel = new byte[4 * count];
            for (int layer = 0; layer < count; layer++) {
                texel[layer * 4 + 3] = (byte) (kind == KIND_FLOAT ? 255 : 1);
            }
            Gpu.writeTexture(commands.queue, texture, 0, 0, 0, 0, "all",
                    WebGpuEsContext.bytes(texel), 0, 4, 1, 1, 1, count);
        }
        dummies[slot] = new Handle(Gpu.createView(texture, null, dimension, 0, 1, 0,
                dimension.equals("cube") ? 6 : dimension.equals("2d-array") && kind >= KIND_SINT
                        ? 6 : 1, "all"));
        return dummies[slot];
    }

    private static String address(int wrap) {
        return switch (wrap) {
            case Gl.CLAMP_TO_EDGE -> "clamp-to-edge";
            case Gl.MIRRORED_REPEAT -> "mirror-repeat";
            default -> "repeat";
        };
    }

    private static String compare(int function) {
        return switch (function) {
            case Gl.NEVER -> "never";
            case Gl.LESS -> "less";
            case Gl.EQUAL -> "equal";
            case Gl.LEQUAL -> "less-equal";
            case Gl.GREATER -> "greater";
            case Gl.NOTEQUAL -> "not-equal";
            case Gl.GEQUAL -> "greater-equal";
            default -> "always";
        };
    }

    private Handle gpuSampler(SamplerState state, boolean comparison, boolean nearest) {
        key.reset().add(comparison).add(nearest);
        state.addTo(key);
        Handle found = gpuSamplers.get(key);
        if (found != null) {
            return found;
        }
        boolean linearMin = !nearest && (state.minFilter == Gl.LINEAR
                || state.minFilter == Gl.LINEAR_MIPMAP_NEAREST
                || state.minFilter == Gl.LINEAR_MIPMAP_LINEAR);
        boolean linearMag = !nearest && state.magFilter == Gl.LINEAR;
        boolean linearMip = !nearest && (state.minFilter == Gl.NEAREST_MIPMAP_LINEAR
                || state.minFilter == Gl.LINEAR_MIPMAP_LINEAR);
        double lodMin = Math.max(0, state.minLod);
        double lodMax = state.mipmapped() ? Math.max(lodMin, Math.min(32, state.maxLod)) : 0;
        int anisotropy = linearMin && linearMag && linearMip ? Math.max(1,
                (int) state.anisotropy) : 1;
        found = new Handle(Gpu.createSampler(device, address(state.wrapS), address(state.wrapT),
                address(state.wrapR), linearMag ? "linear" : "nearest",
                linearMin ? "linear" : "nearest", linearMip ? "linear" : "nearest", lodMin,
                Math.max(lodMin, lodMax), comparison ? compare(state.compareFunc) : null,
                anisotropy));
        gpuSamplers.put(key.keep(), found);
        return found;
    }

    private static int wrapCode(int wrap) {
        return wrap == Gl.CLAMP_TO_EDGE ? 1 : wrap == Gl.MIRRORED_REPEAT ? 2 : 0;
    }

    // ---- layouts and bind groups

    private Handle layout(ProgramObject program, int[] kinds, boolean pulled, boolean feedback) {
        int samplers = program.linked.samplers.size();
        key.reset().add(program.serial).add(pulled).add(feedback);
        for (int index = 0; index < samplers; index++) {
            key.add(kinds[index]);
        }
        Handle found = layouts.get(key);
        if (found != null) {
            return found;
        }
        Program linked = program.linked;
        int both = feedback ? Gpu.STAGE_COMPUTE : Gpu.STAGE_VERTEX | Gpu.STAGE_FRAGMENT;
        JSObject entries = Gpu.array();
        Gpu.push(entries, bufferEntry(Program.BINDING_UNIFORMS, both, "uniform", true));
        Gpu.push(entries, bufferEntry(Program.BINDING_INTERNAL, both, "uniform", true));
        for (int index = 0; index < linked.blocks.size(); index++) {
            Program.Block block = linked.blocks.get(index);
            int visibility = feedback ? Gpu.STAGE_COMPUTE
                    : (block.vertex ? Gpu.STAGE_VERTEX : 0) | (block.fragment ? Gpu.STAGE_FRAGMENT
                    : 0);
            if (feedback && !block.vertex) {
                continue;
            }
            Gpu.push(entries, bufferEntry(Program.BINDING_BLOCKS + index, visibility, "uniform",
                    false));
        }
        for (int index = 0; index < samplers; index++) {
            Program.Sampler sampler = linked.samplers.get(index);
            int visibility = feedback ? Gpu.STAGE_COMPUTE
                    : (sampler.vertex ? Gpu.STAGE_VERTEX : 0) | (sampler.fragment
                    ? Gpu.STAGE_FRAGMENT : 0);
            if (visibility == 0 || feedback && !sampler.vertex) {
                continue;
            }
            int binding = Program.BINDING_TEXTURES + 2 * index;
            JSObject texture = Gpu.object();
            Gpu.set(texture, "binding", binding);
            Gpu.set(texture, "visibility", visibility);
            JSObject info = Gpu.object();
            Gpu.set(info, "sampleType", switch (kinds[index]) {
                case KIND_UNFILTERABLE -> "unfilterable-float";
                case KIND_DEPTH -> "depth";
                case KIND_SINT -> "sint";
                case KIND_UINT -> "uint";
                default -> "float";
            });
            Gpu.set(info, "viewDimension", DIMENSIONS[dimension(sampler.type)]);
            Gpu.set(texture, "texture", info);
            Gpu.push(entries, texture);
            if (kinds[index] != KIND_SINT && kinds[index] != KIND_UINT) {
                JSObject entry = Gpu.object();
                Gpu.set(entry, "binding", binding + 1);
                Gpu.set(entry, "visibility", visibility);
                JSObject samplerInfo = Gpu.object();
                Gpu.set(samplerInfo, "type", kinds[index] == KIND_DEPTH ? "comparison"
                        : kinds[index] == KIND_UNFILTERABLE ? "non-filtering" : "filtering");
                Gpu.set(entry, "sampler", samplerInfo);
                Gpu.push(entries, entry);
            }
        }
        if (pulled || feedback) {
            int visibility = feedback ? Gpu.STAGE_COMPUTE : Gpu.STAGE_VERTEX;
            for (int slot = 0; slot <= Pull.INDEX_SLOT; slot++) {
                Gpu.push(entries, bufferEntry(Pull.FIRST_BINDING + slot, visibility,
                        "read-only-storage", false));
            }
        }
        if (feedback) {
            int buffers = linked.separateFeedback ? linked.feedback.size() : 1;
            for (int index = 0; index < buffers; index++) {
                Gpu.push(entries, bufferEntry(Program.BINDING_FEEDBACK + index,
                        Gpu.STAGE_COMPUTE, "storage", false));
            }
        }
        JSObject groupLayout = Gpu.createBindGroupLayout(device, entries);
        found = new Handle(Gpu.createPipelineLayout(device, groupLayout));
        Gpu.set(found.gpu, "flagonGroup", groupLayout);
        layouts.put(key.keep(), found);
        return found;
    }

    private static JSObject bufferEntry(int binding, int visibility, String type,
                                        boolean dynamic) {
        JSObject entry = Gpu.object();
        Gpu.set(entry, "binding", binding);
        Gpu.set(entry, "visibility", visibility);
        JSObject info = Gpu.object();
        Gpu.set(info, "type", type);
        Gpu.set(info, "hasDynamicOffset", dynamic);
        Gpu.set(entry, "buffer", info);
        return entry;
    }

    private JSObject emptyStorage() {
        if (emptyStorage == null) {
            emptyStorage = Gpu.createBuffer(device, 16, Gpu.BUFFER_STORAGE);
        }
        return emptyStorage;
    }

    private JSObject group(ProgramObject program, Handle layout, int[] kinds, Handle[] views,
                           Handle[] sampling, Buffer[] blocks, long[] blockOffsets,
                           List<Buffer> pulled, Buffer elements, Feedback feedback) {
        Program linked = program.linked;
        int blockCount = linked.blocks.size();
        int samplers = linked.samplers.size();
        key.reset().add(layout.id).add(commands.arenaGeneration);
        for (int index = 0; index < blockCount; index++) {
            key.add(blocks[index].id).add(blocks[index].version).add(blockOffsets[index]);
        }
        for (int index = 0; index < samplers; index++) {
            key.add(views[index].id).add(Handle.id(sampling[index]));
        }
        if (pulled != null) {
            key.add(pulled.size());
            for (int index = 0; index < pulled.size(); index++) {
                key.add(pulled.get(index).id).add(pulled.get(index).version);
            }
            key.add(elements == null ? 0 : elements.id).add(elements == null ? 0
                    : elements.version);
        }
        if (feedback != null) {
            for (Buffer buffer : feedback.buffers) {
                key.add(buffer == null ? 0 : buffer.id).add(buffer == null ? 0 : buffer.version);
            }
        }
        JSObject found = groups.get(key);
        if (found != null) {
            return found;
        }
        JSObject entries = Gpu.array();
        Gpu.bindBuffer(entries, Program.BINDING_UNIFORMS, commands.arena(), 0,
                Math.max(16, linked.uniformSize));
        Gpu.bindBuffer(entries, Program.BINDING_INTERNAL, commands.arena(), 0,
                Program.INTERNAL_SIZE);
        for (int index = 0; index < blockCount; index++) {
            if (feedback != null && !linked.blocks.get(index).vertex) {
                continue;
            }
            Gpu.bindBuffer(entries, Program.BINDING_BLOCKS + index, blocks[index].gpu,
                    blockOffsets[index], linked.blocks.get(index).size);
        }
        for (int index = 0; index < samplers; index++) {
            Program.Sampler sampler = linked.samplers.get(index);
            if (!sampler.vertex && !sampler.fragment || feedback != null && !sampler.vertex) {
                continue;
            }
            int binding = Program.BINDING_TEXTURES + 2 * index;
            Gpu.bindResource(entries, binding, views[index].gpu);
            if (kinds[index] != KIND_SINT && kinds[index] != KIND_UINT) {
                Gpu.bindResource(entries, binding + 1, sampling[index].gpu);
            }
        }
        if (pulled != null) {
            for (int slot = 0; slot < Pull.SLOTS; slot++) {
                JSObject buffer = slot < pulled.size() ? pulled.get(slot).gpu : emptyStorage();
                Gpu.bindResourceBuffer(entries, Pull.FIRST_BINDING + slot, buffer);
            }
            Gpu.bindResourceBuffer(entries, Pull.FIRST_BINDING + Pull.INDEX_SLOT,
                    elements != null ? elements.gpu : emptyStorage());
        }
        if (feedback != null) {
            int buffers = linked.separateFeedback ? linked.feedback.size() : 1;
            for (int index = 0; index < buffers; index++) {
                Gpu.bindResourceBuffer(entries, Program.BINDING_FEEDBACK + index,
                        feedback.buffers[index].gpu);
            }
        }
        found = Gpu.createBindGroup(device, Gpu.get(layout.gpu, "flagonGroup"), entries);
        groups.put(key.keep(), found);
        return found;
    }

    // ---- pipelines

    private static String blendFactor(int factor) {
        return switch (factor) {
            case Gl.ZERO -> "zero";
            case Gl.SRC_COLOR -> "src";
            case Gl.ONE_MINUS_SRC_COLOR -> "one-minus-src";
            case Gl.SRC_ALPHA -> "src-alpha";
            case Gl.ONE_MINUS_SRC_ALPHA -> "one-minus-src-alpha";
            case Gl.DST_ALPHA -> "dst-alpha";
            case Gl.ONE_MINUS_DST_ALPHA -> "one-minus-dst-alpha";
            case Gl.DST_COLOR -> "dst";
            case Gl.ONE_MINUS_DST_COLOR -> "one-minus-dst";
            case Gl.SRC_ALPHA_SATURATE -> "src-alpha-saturated";
            case Gl.CONSTANT_COLOR, Gl.CONSTANT_ALPHA -> "constant";
            case Gl.ONE_MINUS_CONSTANT_COLOR, Gl.ONE_MINUS_CONSTANT_ALPHA -> "one-minus-constant";
            default -> "one";
        };
    }

    private static String blendOperation(int equation) {
        return switch (equation) {
            case Gl.FUNC_SUBTRACT -> "subtract";
            case Gl.FUNC_REVERSE_SUBTRACT -> "reverse-subtract";
            case Gl.MIN -> "min";
            case Gl.MAX -> "max";
            default -> "add";
        };
    }

    private static String stencilOperation(int operation) {
        return switch (operation) {
            case Gl.ZERO -> "zero";
            case Gl.REPLACE -> "replace";
            case Gl.INCR -> "increment-clamp";
            case Gl.DECR -> "decrement-clamp";
            case Gl.INVERT -> "invert";
            case Gl.INCR_WRAP -> "increment-wrap";
            case Gl.DECR_WRAP -> "decrement-wrap";
            default -> "keep";
        };
    }

    private JSObject blendComponent(int equation, int source, int destination) {
        JSObject component = Gpu.object();
        Gpu.set(component, "operation", blendOperation(equation));
        boolean minMax = equation == Gl.MIN || equation == Gl.MAX;
        Gpu.set(component, "srcFactor", minMax ? "one" : blendFactor(source));
        Gpu.set(component, "dstFactor", minMax ? "one" : blendFactor(destination));
        return component;
    }

    // packs small values of at most 4 bits each, -1 included
    private static int pack(int[] values, int from, int to) {
        int packed = 0;
        for (int at = from; at < to; at++) {
            packed = packed << 4 | values[at] + 1;
        }
        return packed;
    }

    // least recently used goes first once full
    private static <K, V> Map<K, V> recent() {
        return new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > CACHE_LIMIT;
            }
        };
    }

    private JSObject pipeline(ProgramObject program, Handle layout, int mode, boolean points,
                              boolean pulled, String topology, int stripSize,
                              Framebuffer framebuffer) {
        boolean filled = triangles(mode);
        boolean screen = isScreen(gl, framebuffer);
        Attachment depthStencil = depthAttachment(framebuffer);
        Formats.Format depthFormat = depthStencil == null ? null : depthStencil.format();
        int samples = samplesOf(framebuffer);
        // only state the descriptor reads, so unused state makes no new pipeline
        boolean depthOn = depthFormat != null && gl.depthTest && depthFormat.depth();
        boolean stencilOn = depthFormat != null && gl.stencilTest && depthFormat.stencil();
        boolean culled = gl.cull && filled;
        boolean offset = depthFormat != null && gl.polygonOffsetFill && filled;
        boolean covered = samples > 1 && gl.sampleCoverage;
        int flags = (points ? 1 : 0) | (pulled ? 2 : 0) | (screen ? 4 : 0) | (gl.blend ? 8 : 0)
                | (depthOn ? 16 : 0) | (depthOn && gl.depthMask ? 32 : 0) | (stencilOn ? 64 : 0)
                | (culled ? 128 : 0) | (offset ? 256 : 0)
                | (samples > 1 && gl.alphaToCoverage ? 512 : 0) | (covered ? 1024 : 0)
                | (covered && gl.coverageInvert ? 2048 : 0);
        for (int index = 0; index < 4; index++) {
            flags |= gl.colorMask[index] ? 4096 << index : 0;
        }
        key.reset().add(layout.id).add(flags).add(mode).add(stripSize).add(samples)
                .add(pack(kinds, 0, 8)).add(pack(kinds, 8, 16)).add(pack(outputs, 0, 8))
                .add(slotCount);
        for (int index = 0; index < slotCount; index++) {
            Slot slot = slots[index];
            key.add(slot.stride).add(slot.instanced).add(slot.count);
            for (int at = 0; at < slot.count; at++) {
                key.add(slot.locations[at]).add((int) (slot.offsets[at] - slot.base))
                        .add(slot.formats[at]);
            }
        }
        for (Attachment attachment : targets) {
            key.add(attachment == null ? 0 : attachment.format().id);
        }
        key.add(depthFormat == null ? 0 : depthFormat.id);
        if (gl.blend) {
            key.add(gl.blendEquationRgb).add(gl.blendEquationAlpha).add(gl.blendSourceRgb)
                    .add(gl.blendDestinationRgb).add(gl.blendSourceAlpha)
                    .add(gl.blendDestinationAlpha);
        }
        if (depthOn) {
            key.add(gl.depthFunc);
        }
        if (stencilOn) {
            key.add(gl.stencilFunc).add(gl.stencilValueMask[0] & 255)
                    .add(gl.stencilWriteMask[0] & 255).add(gl.stencilFail)
                    .add(gl.stencilDepthFail).add(gl.stencilPass);
        }
        if (culled) {
            key.add(gl.cullMode);
        }
        if (culled || stencilOn) {
            key.add(gl.frontFace);
        }
        if (offset) {
            key.add(Math.round(gl.polygonUnits)).add(gl.polygonFactor);
        }
        if (covered) {
            key.add(Math.round(gl.coverageValue * samples));
        }
        JSObject found = pipelines.get(key);
        if (found != null) {
            return found;
        }
        StateKey kept = key.keep();
        String vertexKey = "v" + Arrays.toString(kinds) + points + pulled;
        JSObject vertexModule = program.modules.get(vertexKey);
        if (vertexModule == null) {
            vertexModule = Gpu.createShaderModule(device,
                    program.linked.vertexModule(kinds, points && !pulled, pulled));
            program.modules.put(vertexKey, vertexModule);
        }
        String fragmentKey = "f" + Arrays.toString(outputs);
        JSObject fragmentModule = program.modules.get(fragmentKey);
        if (fragmentModule == null) {
            fragmentModule = Gpu.createShaderModule(device,
                    program.linked.fragmentModule(outputs));
            program.modules.put(fragmentKey, fragmentModule);
        }
        JSObject descriptor = Gpu.object();
        Gpu.set(descriptor, "layout", layout.gpu);
        JSObject vertex = Gpu.object();
        Gpu.set(vertex, "module", vertexModule);
        Gpu.set(vertex, "entryPoint", "main");
        JSObject buffers = Gpu.array();
        for (int each = 0; each < slotCount; each++) {
            Slot slot = slots[each];
            JSObject buffer = Gpu.object();
            Gpu.set(buffer, "arrayStride", slot.stride);
            Gpu.set(buffer, "stepMode", slot.instanced ? "instance" : "vertex");
            JSObject attributes = Gpu.array();
            for (int index = 0; index < slot.count; index++) {
                JSObject attribute = Gpu.object();
                Gpu.set(attribute, "shaderLocation", slot.locations[index]);
                Gpu.set(attribute, "offset", (int) (slot.offsets[index] - slot.base));
                Gpu.set(attribute, "format", formatName(slot.formats[index]));
                Gpu.push(attributes, attribute);
            }
            Gpu.set(buffer, "attributes", attributes);
            Gpu.push(buffers, buffer);
        }
        Gpu.set(vertex, "buffers", buffers);
        Gpu.set(descriptor, "vertex", vertex);
        JSObject primitive = Gpu.object();
        Gpu.set(primitive, "topology", topology);
        if (stripSize != 0) {
            Gpu.set(primitive, "stripIndexFormat", stripSize == 2 ? "uint16" : "uint32");
        }
        // the y flip turns windings around
        Gpu.set(primitive, "frontFace", gl.frontFace == Gl.CCW ? "cw" : "ccw");
        Gpu.set(primitive, "cullMode", gl.cull && filled
                ? gl.cullMode == Gl.FRONT ? "front" : "back" : "none");
        Gpu.set(descriptor, "primitive", primitive);
        if (depthFormat != null) {
            JSObject state = Gpu.object();
            Gpu.set(state, "format", depthFormat.gpu);
            Gpu.set(state, "depthWriteEnabled", depthOn && gl.depthMask);
            Gpu.set(state, "depthCompare", depthOn ? compare(gl.depthFunc) : "always");
            for (int face = 0; face < 2; face++) {
                JSObject stencil = Gpu.object();
                Gpu.set(stencil, "compare", stencilOn ? compare(gl.stencilFunc[face]) : "always");
                Gpu.set(stencil, "failOp", stencilOn ? stencilOperation(gl.stencilFail[face])
                        : "keep");
                Gpu.set(stencil, "depthFailOp", stencilOn
                        ? stencilOperation(gl.stencilDepthFail[face]) : "keep");
                Gpu.set(stencil, "passOp", stencilOn ? stencilOperation(gl.stencilPass[face])
                        : "keep");
                // front and back swap with the winding
                Gpu.set(state, face == 0 ? "stencilFront" : "stencilBack", stencil);
            }
            Gpu.set(state, "stencilReadMask", stencilOn ? gl.stencilValueMask[0] & 255 : 255);
            Gpu.set(state, "stencilWriteMask", stencilOn ? gl.stencilWriteMask[0] & 255 : 0);
            if (offset) {
                Gpu.set(state, "depthBias", Math.round(gl.polygonUnits));
                Gpu.set(state, "depthBiasSlopeScale", gl.polygonFactor);
            }
            Gpu.set(descriptor, "depthStencil", state);
        }
        JSObject multisample = Gpu.object();
        Gpu.set(multisample, "count", samples);
        if (samples > 1) {
            Gpu.set(multisample, "alphaToCoverageEnabled", gl.alphaToCoverage);
            if (gl.sampleCoverage) {
                int mask = (1 << Math.round(gl.coverageValue * samples)) - 1;
                Gpu.set(multisample, "mask", gl.coverageInvert ? ~mask & 15 : mask);
            }
        }
        Gpu.set(descriptor, "multisample", multisample);
        JSObject fragment = Gpu.object();
        Gpu.set(fragment, "module", fragmentModule);
        Gpu.set(fragment, "entryPoint", "main");
        JSObject colorTargets = Gpu.array();
        int count = 0;
        for (int index = 0; index < targets.length; index++) {
            if (targets[index] != null) {
                count = index + 1;
            }
        }
        for (int index = 0; index < count; index++) {
            Attachment attachment = targets[index];
            if (attachment == null) {
                Gpu.pushNull(colorTargets);
                continue;
            }
            Formats.Format format = attachment.format();
            JSObject target = Gpu.object();
            Gpu.set(target, "format", format.gpu);
            boolean writes = program.linked.fragDataWrites(index);
            int mask = writes ? (gl.colorMask[0] ? 1 : 0) | (gl.colorMask[1] ? 2 : 0)
                    | (gl.colorMask[2] ? 4 : 0) | (gl.colorMask[3] && !screen ? 8 : 0) : 0;
            Gpu.set(target, "writeMask", mask);
            boolean blendable = !format.integer()
                    && (!format.wideFloat || gl.floatBlendable);
            if (gl.blend && blendable && writes) {
                JSObject blend = Gpu.object();
                Gpu.set(blend, "color", blendComponent(gl.blendEquationRgb, gl.blendSourceRgb,
                        gl.blendDestinationRgb));
                Gpu.set(blend, "alpha", blendComponent(gl.blendEquationAlpha,
                        gl.blendSourceAlpha, gl.blendDestinationAlpha));
                Gpu.set(target, "blend", blend);
            }
            Gpu.push(colorTargets, target);
        }
        Gpu.set(fragment, "targets", colorTargets);
        Gpu.set(descriptor, "fragment", fragment);
        found = Gpu.createRenderPipeline(device, descriptor);
        pipelines.put(kept, found);
        return found;
    }

    // ---- transform feedback

    private boolean capture(ProgramObject program, int mode, int first, int count,
                            int instances) {
        Program linked = program.linked;
        Feedback feedback = gl.feedback;
        int per = mode == Gl.TRIANGLES ? 3 : mode == Gl.LINES ? 2 : 1;
        int vertices = count / per * per;
        long captured = (long) vertices * instances;
        int buffers = linked.separateFeedback ? linked.feedback.size() : 1;
        for (int index = 0; index < buffers; index++) {
            Buffer buffer = feedback.buffers[index];
            long space = feedback.sizes[index] < 0 ? buffer.size - feedback.offsets[index]
                    : feedback.sizes[index];
            long stride = linked.feedbackStride(index);
            if ((feedback.written + captured) * stride > space) {
                gl.error(Gl.INVALID_OPERATION);
                return false;
            }
        }
        if (captured == 0) {
            return true;
        }
        int[] kinds = new int[linked.samplers.size()];
        Handle[] views = new Handle[kinds.length];
        Handle[] sampling = new Handle[kinds.length];
        for (int index = 0; index < kinds.length; index++) {
            if (!texture(program, index, kinds, views, sampling, new Framebuffer())) {
                return false;
            }
        }
        Buffer[] blockBuffers = new Buffer[linked.blocks.size()];
        long[] blockOffsets = new long[blockBuffers.length];
        for (int index = 0; index < blockBuffers.length; index++) {
            int binding = program.blockBindings[index];
            blockBuffers[index] = gl.uniformBindings[binding];
            blockOffsets[index] = gl.uniformOffsets[binding];
            if (blockBuffers[index] == null) {
                gl.error(Gl.INVALID_OPERATION);
                return false;
            }
        }
        List<Buffer> pullBuffers = new ArrayList<>();
        for (int location = 0; location < 16; location++) {
            Pointer pointer = gl.vertexArray.pointers[location];
            if (pointer.enabled && pointer.buffer != null
                    && !pullBuffers.contains(pointer.buffer)) {
                pullBuffers.add(pointer.buffer);
            }
        }
        if (pullBuffers.size() > Pull.SLOTS) {
            gl.error(Gl.INVALID_OPERATION);
            return false;
        }
        byte[] data = new byte[Program.INTERNAL_SIZE];
        Formats.putInt(data, Program.INTERNAL_DRAW + 4, first);
        Formats.putInt(data, Program.INTERNAL_DRAW + 8, vertices);
        Formats.putInt(data, Program.INTERNAL_DRAW2 + 4, instances);
        Formats.putInt(data, Program.INTERNAL_DEPTH, Float.floatToRawIntBits(gl.depthNear));
        Formats.putInt(data, Program.INTERNAL_DEPTH + 4, Float.floatToRawIntBits(gl.depthFar));
        Formats.putInt(data, Program.INTERNAL_DEPTH + 8,
                Float.floatToRawIntBits(gl.depthFar - gl.depthNear));
        for (int index = 0; index < buffers; index++) {
            long offset = feedback.offsets[index] + feedback.written
                    * linked.feedbackStride(index);
            Formats.putInt(data, Program.INTERNAL_FEEDBACK + index * 16, (int) (offset / 4));
            Formats.putInt(data, Program.INTERNAL_FEEDBACK + index * 16 + 4,
                    linked.feedbackStride(index) / 4);
        }
        for (int location = 0; location < 16; location++) {
            Pointer pointer = gl.vertexArray.pointers[location];
            int at = Program.INTERNAL_ATTRIBUTES + location * 16;
            for (int component = 0; component < 4; component++) {
                Formats.putInt(data, Program.INTERNAL_CONSTANTS + location * 16 + component * 4,
                        gl.constants[location][component]);
            }
            if (!pointer.enabled || pointer.buffer == null) {
                Formats.putInt(data, at, Pull.CONSTANT << 8);
            } else {
                Formats.putInt(data, at, pullBuffers.indexOf(pointer.buffer)
                        | pullFormat(pointer) << 8);
                Formats.putInt(data, at + 4, (int) pointer.offset);
                Formats.putInt(data, at + 8, pointer.effectiveStride());
                Formats.putInt(data, at + 12, pointer.divisor);
            }
        }
        commands.reserve(program.uniforms.length + data.length + Commands.ALIGNMENT * 3);
        int uniformsAt = commands.stage(program.uniforms);
        int internalAt = commands.stage(data);
        Handle layout = layout(program, kinds, true, true);
        key.reset().add(layout.id);
        JSObject pipeline = pipelines.get(key);
        if (pipeline == null) {
            JSObject module = program.modules.get("feedback");
            if (module == null) {
                module = Gpu.createShaderModule(device, linked.feedbackModule());
                program.modules.put("feedback", module);
            }
            pipeline = Gpu.createComputePipeline(device, layout.gpu, module);
            pipelines.put(key.keep(), pipeline);
        }
        JSObject group = group(program, layout, kinds, views, sampling, blockBuffers, blockOffsets,
                pullBuffers, null, feedback);
        commands.endPass();
        JSObject pass = Gpu.beginComputePass(commands.encoder());
        Gpu.setPipeline(pass, pipeline);
        Gpu.setBindGroup(pass, group, uniformsAt, internalAt);
        Gpu.dispatch(pass, (int) ((captured + 63) / 64));
        Gpu.end(pass);
        for (Buffer buffer : pullBuffers) {
            buffer.lastUse = commands.epoch;
        }
        for (int index = 0; index < buffers; index++) {
            feedback.buffers[index].lastUse = commands.epoch;
            feedback.buffers[index].version++;
        }
        feedback.written += captured;
        Query primitives = gl.queries[1];
        if (primitives != null) {
            primitives.result += captured / per;
        }
        return true;
    }

    // ---- queries

    void queryBegan(Query query) {
        commands.endPass();
        occlusion = query;
        if (nextSlot + 2 >= QUERY_SLOTS) {
            commands.flush();
        }
        if (slotsToResolve.isEmpty()) {
            commands.beforeSubmit(this::resolveQueries);
        }
    }

    void queryEnded(Query query) {
        if (occlusion == query) {
            commands.endPass();
            occlusion = null;
        }
        if (query.pending == 0) {
            query.result = 0;
            query.available = true;
        }
    }

    private void closeSlot() {
        if (openSlot >= 0 && commands.pass != null) {
            Gpu.endOcclusionQuery(commands.pass);
            openSlot = -1;
        }
    }

    private void resolveQueries() {
        if (slotsToResolve.isEmpty() || querySet == null) {
            nextSlot = 0;
            return;
        }
        int used = nextSlot;
        List<Object[]> resolving = new ArrayList<>(slotsToResolve);
        slotsToResolve.clear();
        nextSlot = 0;
        JSObject readable = commands.takeReadback(used * 8L);
        Gpu.resolveQuerySet(commands.encoder(), querySet, 0, used, queryResults, 0);
        Gpu.copyBuffer(commands.encoder(), queryResults, 0, readable, 0, used * 8L);
        commands.afterSubmit(() -> Gpu.readLater(readable, used * 8, result -> {
            byte[] values = result == null ? new byte[used * 8]
                    : JsArrays.bytesOf((Int8Array) result);
            for (Object[] entry : resolving) {
                Query query = (Query) entry[0];
                int slot = (Integer) entry[1];
                boolean passed = false;
                for (int index = 0; index < 8; index++) {
                    passed |= values[slot * 8 + index] != 0;
                }
                query.anyPassed |= passed;
                query.pending--;
                if (query.pending == 0 && !query.active) {
                    query.result = query.anyPassed ? 1 : 0;
                    query.available = true;
                }
            }
            if (result == null) {
                Gpu.destroy(readable);
            } else {
                commands.giveReadback(readable, used * 8L);
            }
        }));
        if (occlusion != null) {
            commands.beforeSubmit(this::resolveQueries);
        }
    }

    // ---- copies

    void copyAttachmentToBuffer(Attachment attachment, int x, int y, int width, int height,
                                JSObject buffer, int row) {
        commands.endPass();
        Formats.Format format = attachment.format();
        Gpu.copyTextureToBuffer(commands.encoder(), gpuOf(attachment), attachment.level, x, y,
                attachment.texture != null && attachment.texture.target != Gl.TEXTURE_3D
                        ? attachment.layer : attachment.texture != null ? attachment.layer : 0,
                format.depth() && format.stencil() ? "depth-only" : "all", buffer, 0, row, width,
                height);
        touch(attachment);
    }

    void copyFromFramebuffer(Attachment source, Texture texture, int level, int layer,
                             int xOffset, int yOffset, int x, int y, int width, int height) {
        int left = Math.max(0, x);
        int bottom = Math.max(0, y);
        int right = Math.min(source.width(), x + width);
        int top = Math.min(source.height(), y + height);
        if (right <= left || top <= bottom) {
            return;
        }
        xOffset += left - x;
        yOffset += bottom - y;
        int copyWidth = right - left;
        int copyHeight = top - bottom;
        Formats.Format sourceFormat = source.format();
        Formats.Format targetFormat = texture.format;
        commands.endPass();
        boolean slice = texture.target == Gl.TEXTURE_3D || texture.target == Gl.TEXTURE_2D_ARRAY
                || texture.target == Gl.TEXTURE_CUBE_MAP;
        int base = targetFormat.base;
        boolean spreads = base == Gl.LUMINANCE || base == Gl.ALPHA
                || base == Gl.LUMINANCE_ALPHA;
        boolean opaque = base == Gl.RGB || base == Gl.LUMINANCE || base == Gl.RED
                || base == Gl.RG;
        if (sourceFormat.gpu.equals(targetFormat.gpu) && !spreads && !opaque) {
            Gpu.copyTexture(commands.encoder(), gpuOf(source), source.level, left, bottom,
                    source.texture != null && source.texture.target != Gl.TEXTURE_3D
                            ? source.layer : 0, texture.gpu, level, xOffset, yOffset,
                    slice ? layer : 0, copyWidth, copyHeight, 1);
        } else {
            int levelWidth = Math.max(1, texture.width >> level);
            int levelHeight = Math.max(1, texture.height >> level);
            JSObject sourceView = source.renderbuffer != null ? source.renderbuffer.view
                    : singleLayerView(source.texture, source.level, source.layer);
            JSObject targetView = texture.target == Gl.TEXTURE_3D
                    ? gl.attachmentView(texture, level, 0, "all")
                    : gl.attachmentView(texture, level, layer, "all");
            int spread = base == Gl.LUMINANCE ? Blitter.SPREAD_LUMINANCE : base == Gl.ALPHA
                    ? Blitter.SPREAD_ALPHA : base == Gl.LUMINANCE_ALPHA
                    ? Blitter.SPREAD_LUMINANCE_ALPHA : Blitter.SPREAD_NONE;
            gl.blitter.blit(sourceFormat.integer() ? (sourceFormat.kind == Formats.SINT
                            ? Blitter.SOURCE_SINT : Blitter.SOURCE_UINT) : Blitter.SOURCE_FLOAT,
                    sourceView, targetFormat.gpu, targetView,
                    texture.target == Gl.TEXTURE_3D ? layer : -1,
                    Blitter.targetRect(xOffset, yOffset, xOffset + copyWidth,
                            yOffset + copyHeight, levelWidth, levelHeight),
                    Blitter.sourceRect(left, bottom, right, top, source.width(), source.height()),
                    0, false, opaque, spread, null);
        }
        touch(source);
        texture.lastUse = commands.epoch;
    }

    // a 2d view of one layer and level, for sampling in internal draws
    private JSObject singleLayerView(Texture texture, int level, int layer) {
        String key = "single" + level + "," + layer;
        JSObject view = texture.views.get(key);
        if (view == null) {
            gl.allocate(texture);
            view = Gpu.createView(texture.gpu, null, "2d", level, 1,
                    texture.target == Gl.TEXTURE_3D ? 0 : layer, 1,
                    texture.format.depth() && texture.format.stencil() ? "depth-only" : "all");
            texture.views.put(key, view);
        }
        return view;
    }

    void mipmaps(Texture texture, int base, int last) {
        commands.endPass();
        boolean volume = texture.target == Gl.TEXTURE_3D;
        for (int level = base + 1; level <= last; level++) {
            if (volume) {
                int depth = Math.max(1, texture.depth >> level);
                JSObject source = Gpu.createView(texture.gpu, null, "3d", level - 1, 1, 0, 1,
                        "all");
                JSObject target = gl.attachmentView(texture, level, 0, "all");
                for (int slice = 0; slice < depth; slice++) {
                    gl.blitter.blitVolume(source, texture.format.gpu, target, slice,
                            (slice + 0.5) / depth, 0);
                }
                continue;
            }
            int layers = texture.target == Gl.TEXTURE_2D ? 1 : texture.depth;
            for (int layer = 0; layer < layers; layer++) {
                JSObject source = singleLayerView(texture, level - 1, layer);
                JSObject target = gl.attachmentView(texture, level, layer, "all");
                gl.blitter.blit(Blitter.SOURCE_FLOAT, source, texture.format.gpu, target, -1,
                        new double[] {-1, 1, 1, -1}, new double[] {0, 0, 1, 1}, 0, true, false,
                        Blitter.SPREAD_NONE, null);
            }
        }
        texture.lastUse = commands.epoch;
    }

    void blitFramebuffer(int[] source, int[] target, int mask, boolean linear) {
        Framebuffer read = gl.readFramebuffer;
        Framebuffer draw = gl.drawFramebuffer;
        int[] size = framebufferSize(draw);
        int[] scissor = gl.scissorTest ? scissorRect(size[0], size[1])
                : new int[] {0, 0, size[0], size[1]};
        if (scissor == null) {
            return;
        }
        boolean flipless = source[2] - source[0] == target[2] - target[0]
                && source[3] - source[1] == target[3] - target[1];
        if ((mask & Gl.COLOR_BUFFER_BIT) != 0) {
            Attachment from = read == gl.screen ? (read.readBuffer == Gl.NONE ? null
                    : gl.screen.colors[0]) : read.readBuffer == Gl.NONE ? null
                    : read.colors[read.readBuffer - Gl.COLOR_ATTACHMENT0];
            if (from != null) {
                Formats.Format fromFormat = from.format();
                if (fromFormat.integer() && linear) {
                    gl.error(Gl.INVALID_OPERATION);
                    return;
                }
                JSObject view = from.renderbuffer != null ? from.renderbuffer.view
                        : singleLayerView(from.texture, from.level, from.layer);
                if (from.samples() > 1) {
                    if (!flipless || source[0] != target[0] || source[1] != target[1]) {
                        gl.error(Gl.INVALID_OPERATION);
                        return;
                    }
                    view = resolved(from);
                }
                for (int index = 0; index < 8; index++) {
                    Attachment to = drawAttachment(draw, index);
                    if (to == null) {
                        continue;
                    }
                    Formats.Format toFormat = to.format();
                    if (toFormat.integer() != fromFormat.integer()
                            || toFormat.integer() && toFormat.kind != fromFormat.kind) {
                        gl.error(Gl.INVALID_OPERATION);
                        return;
                    }
                    if (to.samples() > 1) {
                        gl.error(Gl.INVALID_OPERATION);
                        return;
                    }
                    int sourceKind = fromFormat.kind == Formats.SINT ? Blitter.SOURCE_SINT
                            : fromFormat.kind == Formats.UINT ? Blitter.SOURCE_UINT
                            : Blitter.SOURCE_FLOAT;
                    gl.blitter.blit(sourceKind, view, toFormat.gpu, view(to, "all"),
                            to.texture != null && to.texture.target == Gl.TEXTURE_3D ? to.layer
                                    : -1,
                            Blitter.targetRect(target[0], target[1], target[2], target[3],
                                    to.width(), to.height()),
                            Blitter.sourceRect(source[0], source[1], source[2], source[3],
                                    from.width(), from.height()), 0, linear,
                            draw == gl.screen, Blitter.SPREAD_NONE, scissor);
                    touch(to);
                }
                touch(from);
            }
        }
        if ((mask & (Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT)) != 0) {
            Attachment from = depthAttachment(read);
            Attachment to = depthAttachment(draw);
            if (from == null || to == null) {
                return;
            }
            if (!from.format().gpu.equals(to.format().gpu) || from.samples() > 1
                    || to.samples() > 1) {
                gl.error(Gl.INVALID_OPERATION);
                return;
            }
            boolean whole = flipless && source[0] == 0 && source[1] == 0 && target[0] == 0
                    && target[1] == 0 && source[2] == from.width() && source[3] == from.height()
                    && from.width() == to.width() && from.height() == to.height()
                    && !gl.scissorTest && (mask & (Gl.DEPTH_BUFFER_BIT | Gl.STENCIL_BUFFER_BIT))
                    == ((from.format().depth() ? Gl.DEPTH_BUFFER_BIT : 0)
                    | (from.format().stencil() ? Gl.STENCIL_BUFFER_BIT : 0));
            commands.endPass();
            if (whole) {
                Gpu.copyTexture(commands.encoder(), gpuOf(from), from.level, 0, 0,
                        from.texture != null && from.texture.target != Gl.TEXTURE_3D
                                ? from.layer : 0, gpuOf(to), to.level, 0, 0,
                        to.texture != null && to.texture.target != Gl.TEXTURE_3D ? to.layer : 0,
                        from.width(), from.height(), 1);
            } else {
                Formats.Format format = from.format();
                JSObject depthView = (mask & Gl.DEPTH_BUFFER_BIT) != 0 && format.depth()
                        ? aspectView(from, "depth-only") : null;
                JSObject stencilView = (mask & Gl.STENCIL_BUFFER_BIT) != 0 && format.stencil()
                        ? aspectView(from, "stencil-only") : null;
                gl.blitter.depthStencil(depthView, stencilView, Blitter.SOURCE_DEPTH,
                        to.format().gpu, view(to, "all"),
                        Blitter.targetRect(target[0], target[1], target[2], target[3],
                                to.width(), to.height()),
                        Blitter.sourceRect(source[0], source[1], source[2], source[3],
                                from.width(), from.height()), scissor);
            }
            touch(from);
            touch(to);
        }
    }

    private JSObject aspectView(Attachment attachment, String aspect) {
        if (attachment.renderbuffer != null) {
            return Gpu.createView(attachment.renderbuffer.gpu, null, "2d", 0, 1, 0, 1, aspect);
        }
        return Gpu.createView(attachment.texture.gpu, null, "2d", attachment.level, 1,
                attachment.layer, 1, aspect);
    }

    // a multisampled color attachment resolved into a temporary texture
    private JSObject resolved(Attachment attachment) {
        Formats.Format format = attachment.format();
        JSObject temporary = Gpu.createTexture(device, format.gpu, "2d", attachment.width(),
                attachment.height(), 1, 1, 1, Gpu.TEXTURE_ATTACHMENT | Gpu.TEXTURE_BINDING);
        JSObject temporaryView = Gpu.createView(temporary, null, "2d", 0, 1, 0, 1, "all");
        commands.endPass();
        JSObject descriptor = Gpu.object();
        JSObject colors = Gpu.array();
        JSObject entry = Gpu.object();
        Gpu.set(entry, "view", view(attachment, "all"));
        Gpu.set(entry, "resolveTarget", temporaryView);
        Gpu.set(entry, "loadOp", "load");
        Gpu.set(entry, "storeOp", "store");
        Gpu.push(colors, entry);
        Gpu.set(descriptor, "colorAttachments", colors);
        Gpu.end(Gpu.beginRenderPass(commands.encoder(), descriptor));
        commands.destroyLater(temporary);
        return temporaryView;
    }

    // depth and stencil texels reach their texture through draws
    void writeDepthStencil(Texture texture, int level, int x, int y, int z, int width,
                           int height, Formats.Format format, ByteBuffer source) {
        byte[] texels = new byte[source.remaining()];
        source.duplicate().get(texels);
        int count = width * height;
        byte[] depthBits = new byte[count * 4];
        byte[] stencil = new byte[count];
        for (int index = 0; index < count; index++) {
            int at = index * format.bytes;
            int bits = (texels[at] & 0xFF) | (texels[at + 1] & 0xFF) << 8
                    | (texels[at + 2] & 0xFF) << 16 | texels[at + 3] << 24;
            float depth;
            switch (format.gpu) {
                case "depth24plus-stencil8" -> {
                    depth = (float) ((bits >>> 8) / 16777215.0);
                    stencil[index] = (byte) bits;
                }
                case "depth32float-stencil8" -> {
                    depth = Float.intBitsToFloat(bits);
                    stencil[index] = texels[at + 4];
                }
                default -> depth = Float.intBitsToFloat(bits);
            }
            Formats.putInt(depthBits, index * 4, Float.floatToRawIntBits(depth));
        }
        JSObject depthTexture = Gpu.createTexture(device, "r32uint", "2d", width, height, 1, 1,
                1, Gpu.TEXTURE_BINDING | Gpu.TEXTURE_COPY_DST);
        Gpu.writeTexture(commands.queue, depthTexture, 0, 0, 0, 0, "all",
                WebGpuEsContext.bytes(depthBits), 0, width * 4, height, width, height, 1);
        JSObject stencilView = null;
        if (format.stencil()) {
            JSObject stencilTexture = Gpu.createTexture(device, "r8uint", "2d", width, height, 1,
                    1, 1, Gpu.TEXTURE_BINDING | Gpu.TEXTURE_COPY_DST);
            Gpu.writeTexture(commands.queue, stencilTexture, 0, 0, 0, 0, "all",
                    WebGpuEsContext.bytes(stencil), 0, width, height, width, height, 1);
            stencilView = Gpu.createView(stencilTexture, null, "2d", 0, 1, 0, 1, "all");
            commands.destroyLater(stencilTexture);
        }
        int levelWidth = Math.max(1, texture.width >> level);
        int levelHeight = Math.max(1, texture.height >> level);
        gl.blitter.depthStencil(Gpu.createView(depthTexture, null, "2d", 0, 1, 0, 1, "all"),
                stencilView, Blitter.SOURCE_BITS, format.gpu,
                gl.attachmentView(texture, level, z, "all"),
                Blitter.targetRect(x, y, x + width, y + height, levelWidth, levelHeight),
                new double[] {0, 0, 1, 1}, new int[] {x, y, width, height});
        commands.destroyLater(depthTexture);
        texture.lastUse = commands.epoch;
    }
}
