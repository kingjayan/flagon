package dev.jayanpatel.flagon.lwjgl.vulkan;

import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.map;

import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.Blit;
import dev.jayanpatel.flagon.lwjgl.vulkan.CommandBuffer.ClearValue;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Image;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Helpers {
    private static final String BLIT = """
            struct P { rect: vec4<f32> }
            @group(0) @binding(0) var<uniform> p: P;
            @group(0) @binding(1) var t: texture_2d<f32>;
            @group(0) @binding(2) var s: sampler;
            struct V { @builtin(position) position: vec4<f32>, @location(0) uv: vec2<f32> }
            @vertex fn vs(@builtin(vertex_index) i: u32) -> V {
                let corner = vec2<f32>(f32((i << 1u) & 2u), f32(i & 2u));
                var v: V;
                v.position = vec4<f32>(corner * 2.0 - 1.0, 0.0, 1.0);
                v.uv = mix(p.rect.xy, p.rect.zw, vec2<f32>(corner.x, 1.0 - corner.y));
                return v;
            }
            @fragment fn fs(v: V) -> @location(0) vec4<f32> {
                return textureSampleLevel(t, s, v.uv, 0.0);
            }
            """;
    private static final String CLEAR = """
            struct P { color: vec4<u32>, depth: vec4<f32> }
            @group(0) @binding(0) var<uniform> p: P;
            @vertex fn vs(@builtin(vertex_index) i: u32) -> @builtin(position) vec4<f32> {
                let corner = vec2<f32>(f32((i << 1u) & 2u), f32(i & 2u));
                return vec4<f32>(corner * 2.0 - 1.0, p.depth.x, 1.0);
            }
            """;

    private final Device device;
    private final Map<String, Object> pipelines = new HashMap<>();
    private Object blitLayout;
    private Object clearLayout;
    private Object linear;
    private Object nearest;

    Helpers(Device device) {
        this.device = device;
    }

    private Object blitLayout() {
        if (blitLayout == null) {
            blitLayout = device.groupLayout("blit", List.of(
                    map("binding", 0, "visibility", 0x3, "buffer",
                            map("type", "uniform", "hasDynamicOffset", true)),
                    map("binding", 1, "visibility", 0x2, "texture", map("sampleType", "float")),
                    map("binding", 2, "visibility", 0x2, "sampler", map("type", "filtering"))));
            linear = device.gpu.create("Sampler", map("magFilter", "linear",
                    "minFilter", "linear"));
            nearest = device.gpu.create("Sampler", map());
        }
        return blitLayout;
    }

    private Object clearLayout() {
        if (clearLayout == null) {
            clearLayout = device.groupLayout("clear", List.of(map("binding", 0,
                    "visibility", 0x3, "buffer", map("type", "uniform",
                            "hasDynamicOffset", true))));
        }
        return clearLayout;
    }

    byte[] blitParameters(Image source, Blit blit, int layer) {
        int[] from = blit.sourceBox();
        int[] to = blit.targetBox();
        float width = source.levelWidth(blit.source().level());
        float height = source.levelHeight(blit.source().level());
        float u0 = from[0] / width;
        float v0 = from[1] / height;
        float u1 = from[3] / width;
        float v1 = from[4] / height;
        if (to[3] < to[0]) {
            float swap = u0;
            u0 = u1;
            u1 = swap;
        }
        if (to[4] < to[1]) {
            float swap = v0;
            v0 = v1;
            v1 = swap;
        }
        ByteBuffer bytes = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putFloat(u0).putFloat(v0).putFloat(u1).putFloat(v1);
        return bytes.array();
    }

    void blit(Object encoder, Object ring, int offset, Image source, Image target, Blit blit,
              int layer, boolean filter) {
        if (Formats.integer(source.format) || Formats.depth(source.format)) {
            throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_FORMAT_NOT_SUPPORTED,
                    "vkCmdBlitImage reads only float color formats here");
        }
        Object layout = blitLayout();
        String format = target.gpuFormat;
        Object pipeline = pipelines.computeIfAbsent("blit" + format, key -> device.gpu.create(
                "RenderPipeline", map("layout", device.gpu.create("PipelineLayout",
                        map("bindGroupLayouts", List.of(layout))),
                        "vertex", map("module", device.module(BLIT), "entryPoint", "vs"),
                        "fragment", map("module", device.module(BLIT), "entryPoint", "fs",
                                "targets", List.of(map("format", format))))));
        Object from = device.gpu.createView(source.texture, map("dimension", "2d",
                "baseMipLevel", blit.source().level(), "mipLevelCount", 1,
                "baseArrayLayer", blit.source().baseLayer() + layer, "arrayLayerCount", 1));
        Object to = device.gpu.createView(target.texture, map("dimension", "2d",
                "baseMipLevel", blit.target().level(), "mipLevelCount", 1,
                "baseArrayLayer", blit.target().baseLayer() + layer, "arrayLayerCount", 1));
        Object group = device.gpu.create("BindGroup", map("layout", layout, "entries", List.of(
                map("binding", 0, "resource", map("buffer", ring, "offset", 0, "size",
                        Device.SLOT)),
                map("binding", 1, "resource", from),
                map("binding", 2, "resource", filter ? linear : nearest))));
        int[] box = blit.targetBox();
        int x = Math.min(box[0], box[3]);
        int y = Math.min(box[1], box[4]);
        int width = Math.abs(box[3] - box[0]);
        int height = Math.abs(box[4] - box[1]);
        if (width == 0 || height == 0) {
            return;
        }
        Object pass = device.gpu.beginRenderPass(encoder, map("colorAttachments", List.of(
                map("view", to, "loadOp", "load", "storeOp", "store"))));
        device.gpu.setPipeline(pass, pipeline);
        device.gpu.setBindGroup(pass, 0, group, new int[] {offset});
        device.gpu.setViewport(pass, x, y, width, height, 0, 1);
        device.gpu.draw(pass, 3, 1, 0, 0);
        device.gpu.end(pass);
    }

    static byte[] clearParameters(ClearValue value) {
        ByteBuffer bytes = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN);
        for (int at = 0; at < 4; at++) {
            bytes.putInt(at * 4, Float.floatToRawIntBits(value.color()[at]));
        }
        bytes.putFloat(16, value.depth());
        return bytes.array();
    }

    // a clear drawn as a quad over the box, into one color attachment or depth and stencil
    void clear(Object pass, Object ring, int offset, int[] colors, int depthFormat, int samples,
               int aspect, int colorIndex, ClearValue value, int[] box, int targetWidth,
               int targetHeight) {
        boolean color = (aspect & 0x1) != 0;
        boolean depth = (aspect & 0x2) != 0 && depthFormat != 0 && Formats.depth(depthFormat);
        boolean stencil = (aspect & 0x4) != 0 && depthFormat != 0
                && Formats.stencil(depthFormat);
        String key = "clear" + Arrays.toString(colors) + depthFormat + "|" + samples + "|"
                + (color ? colorIndex : -1) + depth + stencil;
        Object layout = clearLayout();
        Object pipeline = pipelines.computeIfAbsent(key, ignored -> {
            List<Object> targets = new ArrayList<>();
            String output = "";
            for (int at = 0; at < colors.length; at++) {
                if (colors[at] == 0) {
                    targets.add(null);
                    continue;
                }
                boolean written = color && at == colorIndex;
                targets.add(map("format", Formats.texture(colors[at]), "writeMask",
                        written ? 0xF : 0));
                if (written) {
                    String name = Formats.texture(colors[at]);
                    String scalar = name.endsWith("uint") ? "u32" : name.endsWith("sint") ? "i32"
                            : "f32";
                    output = "@fragment fn fs() -> @location(" + at + ") vec4<" + scalar
                            + "> { return bitcast<vec4<" + scalar + ">>(p.color); }\n";
                }
            }
            if (output.isEmpty()) {
                output = "@fragment fn fs() {}\n";
            }
            Object module = device.module(CLEAR + output);
            Map<String, Object> descriptor = map("layout", device.gpu.create("PipelineLayout",
                    map("bindGroupLayouts", List.of(layout))),
                    "vertex", map("module", module, "entryPoint", "vs"),
                    "fragment", map("module", module, "entryPoint", "fs", "targets", targets),
                    "multisample", map("count", samples));
            if (depthFormat != 0) {
                Map<String, Object> face = map("compare", "always",
                        "passOp", stencil ? "replace" : "keep");
                Map<String, Object> state = map("format", Formats.texture(depthFormat),
                        "depthWriteEnabled", depth, "depthCompare", "always");
                if (Formats.stencil(depthFormat)) {
                    state.put("stencilFront", face);
                    state.put("stencilBack", face);
                    state.put("stencilWriteMask", 0xFF);
                }
                descriptor.put("depthStencil", state);
            }
            return device.gpu.create("RenderPipeline", descriptor);
        });
        int x = Math.max(0, box[0]);
        int y = Math.max(0, box[1]);
        int width = Math.min(targetWidth - x, box[2]);
        int height = Math.min(targetHeight - y, box[3]);
        if (width <= 0 || height <= 0) {
            return;
        }
        device.gpu.setPipeline(pass, pipeline);
        device.gpu.setBindGroup(pass, 0, device.ringGroup("clear", layout), new int[] {offset});
        device.gpu.setViewport(pass, x, y, width, height, 0, 1);
        device.gpu.setScissor(pass, x, y, width, height);
        if (stencil) {
            device.gpu.setStencilReference(pass, value.stencil());
        }
        device.gpu.draw(pass, 3, 1, 0, 0);
    }
}
