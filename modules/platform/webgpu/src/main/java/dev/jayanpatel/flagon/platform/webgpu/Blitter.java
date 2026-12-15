package dev.jayanpatel.flagon.platform.webgpu;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.teavm.jso.JSObject;

// internal draws: copies between textures with scaling and conversion, masked clears,
// depth and stencil writes, mipmaps and buffer patches
final class Blitter {
    // what a blit samples
    static final int SOURCE_FLOAT = 0;
    static final int SOURCE_SINT = 1;
    static final int SOURCE_UINT = 2;
    static final int SOURCE_DEPTH = 3;
    static final int SOURCE_STENCIL = 4;
    static final int SOURCE_VOLUME = 5;
    // r32uint texels holding float depth bits
    static final int SOURCE_BITS = 6;

    // how a float blit spreads the source channels
    static final int SPREAD_NONE = 0;
    static final int SPREAD_LUMINANCE = 1;
    static final int SPREAD_ALPHA = 2;
    static final int SPREAD_LUMINANCE_ALPHA = 3;

    private static final String VERTEX = """
            struct P { rect: vec4<f32>, texels: vec4<f32>, extra: vec4<f32>,
              colors: array<vec4<u32>, 8> }
            @group(0) @binding(0) var<uniform> p: P;
            struct V { @builtin(position) position: vec4<f32>, @location(0) uv: vec2<f32> }
            @vertex fn vs(@builtin(vertex_index) i: u32) -> V {
              let c = vec2<f32>(f32(i & 1u), f32(i >> 1u));
              var v: V;
              v.position = vec4<f32>(mix(p.rect.xy, p.rect.zw, c), 0.0, 1.0);
              v.uv = mix(p.texels.xy, p.texels.zw, c);
              return v;
            }
            """;

    private static final String PATCH = """
            struct P { first: u32, count: u32, start: u32, end: u32, source: u32 }
            @group(0) @binding(0) var<storage, read_write> dst_words: array<u32>;
            @group(0) @binding(1) var<storage, read> src_words: array<u32>;
            @group(0) @binding(2) var<uniform> p: P;
            @compute @workgroup_size(64) fn main(@builtin(global_invocation_id) id: vec3<u32>) {
              if (id.x >= p.count) { return; }
              let word = p.first + id.x;
              var value = dst_words[word];
              for (var b = 0u; b < 4u; b++) {
                let at = word * 4u + b;
                if (at >= p.start && at < p.end) {
                  let copied = at - p.start + p.source;
                  let byte = (src_words[copied >> 2u] >> ((copied & 3u) * 8u)) & 255u;
                  value = (value & ~(255u << (b * 8u))) | (byte << (b * 8u));
                }
              }
              dst_words[word] = value;
            }
            """;

    static final int UNIFORM_BYTES = 48 + 128;

    private final Commands commands;
    private final JSObject device;
    private final Map<String, JSObject> pipelines = new HashMap<>();
    // compiling in the background
    private final Set<String> warming = new HashSet<>();
    private final Map<String, JSObject> layouts = new HashMap<>();
    private final Map<String, JSObject> modules = new HashMap<>();
    private JSObject linear;
    private JSObject nearest;
    // whether the next bind group filters its source
    private boolean filtering;

    Blitter(Commands commands) {
        this.commands = commands;
        this.device = commands.device;
    }

    JSObject linearSampler() {
        if (linear == null) {
            linear = Gpu.createSampler(device, "clamp-to-edge", "clamp-to-edge", "clamp-to-edge",
                    "linear", "linear", "nearest", 0, 32, null, 1);
        }
        return linear;
    }

    JSObject nearestSampler() {
        if (nearest == null) {
            nearest = Gpu.createSampler(device, "clamp-to-edge", "clamp-to-edge",
                    "clamp-to-edge", "nearest", "nearest", "nearest", 0, 32, null, 1);
        }
        return nearest;
    }

    // ---- shader text

    private static String scalar(int kind) {
        return kind == Formats.SINT ? "i32" : kind == Formats.UINT ? "u32" : "f32";
    }

    private static String fragment(int source, int[] outputs, boolean depth) {
        StringBuilder out = new StringBuilder(VERTEX);
        switch (source) {
            case SOURCE_FLOAT -> out.append("@group(0) @binding(1) var t: texture_2d<f32>;\n"
                    + "@group(0) @binding(2) var s: sampler;\n");
            case SOURCE_SINT -> out.append("@group(0) @binding(1) var t: texture_2d<i32>;\n");
            case SOURCE_UINT, SOURCE_STENCIL, SOURCE_BITS ->
                    out.append("@group(0) @binding(1) var t: texture_2d<u32>;\n");
            case SOURCE_DEPTH -> out.append("@group(0) @binding(1) var t: texture_depth_2d;\n");
            case SOURCE_VOLUME -> out.append("@group(0) @binding(1) var t: texture_3d<f32>;\n"
                    + "@group(0) @binding(2) var s: sampler;\n");
            default -> {
            }
        }
        StringBuilder members = new StringBuilder();
        for (int index = 0; index < outputs.length; index++) {
            if (outputs[index] >= 0) {
                members.append("  @location(").append(index).append(") o").append(index)
                        .append(": vec4<").append(scalar(outputs[index])).append(">,\n");
            }
        }
        if (depth) {
            members.append("  @builtin(frag_depth) depth: f32,\n");
        }
        boolean returns = !members.isEmpty();
        if (returns) {
            out.append("struct O {\n").append(members).append("}\n");
            out.append("@fragment fn fs(v: V) -> O {\n  var o: O;\n");
        } else {
            out.append("@fragment fn fs(v: V) {\n");
        }
        String value = switch (source) {
            case SOURCE_FLOAT -> "textureSampleLevel(t, s, v.uv, p.extra.x)";
            case SOURCE_VOLUME -> "textureSampleLevel(t, s, vec3<f32>(v.uv, p.extra.z), "
                    + "p.extra.x)";
            case SOURCE_SINT, SOURCE_UINT, SOURCE_STENCIL, SOURCE_DEPTH, SOURCE_BITS ->
                    "textureLoad(t, vec2<i32>(floor(v.uv * vec2<f32>(textureDimensions(t, "
                            + "i32(p.extra.x))))), i32(p.extra.x))";
            default -> null;
        };
        if (source == SOURCE_STENCIL) {
            out.append("  if ((").append(value).append(".x & u32(p.extra.y)) == 0u) "
                    + "{ discard; }\n");
        }
        for (int index = 0; index < outputs.length; index++) {
            int kind = outputs[index];
            if (kind < 0) {
                continue;
            }
            String target = "o.o" + index;
            String text;
            if (value == null || source == SOURCE_STENCIL || source == SOURCE_DEPTH
                    || source == SOURCE_BITS) {
                // a clear: the value bits wait in the uniform
                text = kind == Formats.SINT ? "bitcast<vec4<i32>>(p.colors[" + index + "])"
                        : kind == Formats.UINT ? "p.colors[" + index + "]"
                        : "bitcast<vec4<f32>>(p.colors[" + index + "])";
            } else {
                text = "vec4<" + scalar(kind) + ">(" + value + ")";
            }
            out.append("  ").append(target).append(" = ").append(text).append(";\n");
            if (kind != Formats.SINT && kind != Formats.UINT && value != null
                    && (source == SOURCE_FLOAT || source == SOURCE_VOLUME)) {
                out.append("  let spread = u32(p.extra.y);\n"
                        + "  if (spread == 1u) { ").append(target).append(" = vec4<f32>(")
                        .append(target).append(".rrr, 1.0); }\n"
                        + "  if (spread == 2u) { ").append(target).append(" = vec4<f32>(0.0, 0.0, "
                        + "0.0, ").append(target).append(".a); }\n"
                        + "  if (spread == 3u) { ").append(target).append(" = vec4<f32>(")
                        .append(target).append(".rrr, ").append(target).append(".a); }\n");
                out.append("  if (p.extra.w != 0.0) { ").append(target).append(".a = 1.0; }\n");
            }
        }
        if (depth) {
            out.append(source == SOURCE_DEPTH ? "  o.depth = " + value + ";\n"
                    : source == SOURCE_BITS ? "  o.depth = bitcast<f32>(" + value + ".x);\n"
                    : "  o.depth = p.extra.y;\n");
        }
        return out.append(returns ? "  return o;\n}\n" : "}\n").toString();
    }

    private JSObject module(String code) {
        JSObject module = modules.get(code);
        if (module == null) {
            module = Gpu.createShaderModule(device, code);
            modules.put(code, module);
        }
        return module;
    }

    private JSObject layout(int source) {
        String key = "layout " + source;
        JSObject found = layouts.get(key);
        if (found != null) {
            return found;
        }
        JSObject entries = Gpu.array();
        JSObject uniform = Gpu.object();
        Gpu.set(uniform, "binding", 0);
        Gpu.set(uniform, "visibility", Gpu.STAGE_VERTEX | Gpu.STAGE_FRAGMENT);
        JSObject buffer = Gpu.object();
        Gpu.set(buffer, "type", "uniform");
        Gpu.set(uniform, "buffer", buffer);
        Gpu.push(entries, uniform);
        if (source >= 0) {
            JSObject texture = Gpu.object();
            Gpu.set(texture, "binding", 1);
            Gpu.set(texture, "visibility", Gpu.STAGE_FRAGMENT);
            JSObject info = Gpu.object();
            Gpu.set(info, "sampleType", switch (source) {
                case SOURCE_SINT -> "sint";
                case SOURCE_UINT, SOURCE_STENCIL, SOURCE_BITS -> "uint";
                case SOURCE_DEPTH -> "depth";
                default -> "float";
            });
            Gpu.set(info, "viewDimension", source == SOURCE_VOLUME ? "3d" : "2d");
            Gpu.set(texture, "texture", info);
            Gpu.push(entries, texture);
            if (source == SOURCE_FLOAT || source == SOURCE_VOLUME) {
                JSObject sampler = Gpu.object();
                Gpu.set(sampler, "binding", 2);
                Gpu.set(sampler, "visibility", Gpu.STAGE_FRAGMENT);
                JSObject samplerInfo = Gpu.object();
                Gpu.set(samplerInfo, "type", "filtering");
                Gpu.set(sampler, "sampler", samplerInfo);
                Gpu.push(entries, sampler);
            }
        }
        found = Gpu.createBindGroupLayout(device, entries);
        layouts.put(key, found);
        return found;
    }

    // compiles a plain blit pipeline in the background before its first use
    void warm(int source, String format) {
        String[] colors = {format};
        String key = key(source, colors, null, null, false, 0, 1);
        if (pipelines.containsKey(key) || !warming.add(key)) {
            return;
        }
        Gpu.createRenderPipelineAsync(device,
                descriptor(source, colors, null, null, false, 0, 1), found -> {
                    warming.remove(key);
                    pipelines.putIfAbsent(key, found);
                });
    }

    // a pipeline for one combination of source, color formats and depth-stencil state
    private JSObject pipeline(int source, String[] colors, boolean[][] masks, String depthFormat,
                              boolean writeDepth, int stencilMask, int samples) {
        String key = key(source, colors, masks, depthFormat, writeDepth, stencilMask, samples);
        JSObject found = pipelines.get(key);
        if (found == null) {
            found = Gpu.createRenderPipeline(device, descriptor(source, colors, masks,
                    depthFormat, writeDepth, stencilMask, samples));
            pipelines.put(key, found);
        }
        return found;
    }

    private static String key(int source, String[] colors, boolean[][] masks, String depthFormat,
                              boolean writeDepth, int stencilMask, int samples) {
        StringBuilder key = new StringBuilder().append(source).append('|').append(depthFormat)
                .append('|').append(writeDepth).append('|').append(stencilMask).append('|')
                .append(samples);
        for (int index = 0; index < colors.length; index++) {
            key.append('|').append(colors[index]);
            if (masks != null && masks[index] != null) {
                for (boolean channel : masks[index]) {
                    key.append(channel ? '1' : '0');
                }
            }
        }
        return key.toString();
    }

    private JSObject descriptor(int source, String[] colors, boolean[][] masks,
                                String depthFormat, boolean writeDepth, int stencilMask,
                                int samples) {
        int[] outputs = new int[colors.length];
        for (int index = 0; index < colors.length; index++) {
            outputs[index] = colors[index] == null ? -1 : kindOf(colors[index]);
        }
        boolean depth = depthFormat != null && writeDepth;
        String code = fragment(source, outputs, depth);
        JSObject module = module(code);
        JSObject descriptor = Gpu.object();
        Gpu.set(descriptor, "layout", Gpu.createPipelineLayout(device, layout(source)));
        JSObject vertex = Gpu.object();
        Gpu.set(vertex, "module", module);
        Gpu.set(vertex, "entryPoint", "vs");
        Gpu.set(descriptor, "vertex", vertex);
        JSObject primitive = Gpu.object();
        Gpu.set(primitive, "topology", "triangle-strip");
        Gpu.set(descriptor, "primitive", primitive);
        JSObject fragment = Gpu.object();
        Gpu.set(fragment, "module", module);
        Gpu.set(fragment, "entryPoint", "fs");
        JSObject targets = Gpu.array();
        for (int index = 0; index < colors.length; index++) {
            if (colors[index] == null) {
                Gpu.pushNull(targets);
                continue;
            }
            JSObject target = Gpu.object();
            Gpu.set(target, "format", colors[index]);
            int mask = 15;
            if (masks != null && masks[index] != null) {
                mask = (masks[index][0] ? 1 : 0) | (masks[index][1] ? 2 : 0)
                        | (masks[index][2] ? 4 : 0) | (masks[index][3] ? 8 : 0);
            }
            Gpu.set(target, "writeMask", mask);
            Gpu.push(targets, target);
        }
        Gpu.set(fragment, "targets", targets);
        Gpu.set(descriptor, "fragment", fragment);
        if (depthFormat != null) {
            JSObject state = Gpu.object();
            Gpu.set(state, "format", depthFormat);
            Gpu.set(state, "depthWriteEnabled", writeDepth);
            Gpu.set(state, "depthCompare", "always");
            if (stencilMask != 0) {
                JSObject face = Gpu.object();
                Gpu.set(face, "compare", "always");
                Gpu.set(face, "passOp", "replace");
                Gpu.set(face, "failOp", "keep");
                Gpu.set(face, "depthFailOp", "replace");
                Gpu.set(state, "stencilFront", face);
                Gpu.set(state, "stencilBack", face);
                Gpu.set(state, "stencilWriteMask", stencilMask);
            }
            Gpu.set(descriptor, "depthStencil", state);
        }
        JSObject multisample = Gpu.object();
        Gpu.set(multisample, "count", samples);
        Gpu.set(descriptor, "multisample", multisample);
        return descriptor;
    }

    static int kindOf(String format) {
        if (format.contains("sint")) {
            return Formats.SINT;
        }
        if (format.contains("uint")) {
            return Formats.UINT;
        }
        return Formats.FLOAT;
    }

    // the uniform block of one internal draw
    private int uniforms(double[] target, double[] source, double[] extra, int[][] colors) {
        byte[] bytes = new byte[UNIFORM_BYTES];
        for (int index = 0; index < 4; index++) {
            Formats.putInt(bytes, index * 4, Float.floatToRawIntBits((float) target[index]));
            Formats.putInt(bytes, 16 + index * 4,
                    Float.floatToRawIntBits((float) source[index]));
            Formats.putInt(bytes, 32 + index * 4, Float.floatToRawIntBits((float) extra[index]));
        }
        if (colors != null) {
            for (int attachment = 0; attachment < colors.length; attachment++) {
                if (colors[attachment] == null) {
                    continue;
                }
                for (int index = 0; index < 4; index++) {
                    Formats.putInt(bytes, 48 + attachment * 16 + index * 4,
                            colors[attachment][index]);
                }
            }
        }
        return commands.stage(bytes);
    }

    private JSObject group(int source, int offset, JSObject view) {
        JSObject entries = Gpu.array();
        Gpu.bindBuffer(entries, 0, commands.arena(), offset, UNIFORM_BYTES);
        if (view != null) {
            Gpu.bindResource(entries, 1, view);
            if (source == SOURCE_FLOAT || source == SOURCE_VOLUME) {
                Gpu.bindResource(entries, 2, filtering ? linearSampler() : nearestSampler());
            }
        }
        return Gpu.createBindGroup(device, layout(view == null ? -1 : source), entries);
    }

    // target and source rectangles in pixels; rows count from the top of storage
    static double[] targetRect(double x0, double y0, double x1, double y1, int width,
                               int height) {
        return new double[] {2 * x0 / width - 1, 1 - 2 * y0 / height, 2 * x1 / width - 1,
            1 - 2 * y1 / height};
    }

    static double[] sourceRect(double x0, double y0, double x1, double y1, int width,
                               int height) {
        return new double[] {x0 / width, y0 / height, x1 / width, y1 / height};
    }

    // draws a source view into a fresh pass on one color target
    void blit(int source, JSObject view, String format, JSObject targetView, int slice,
              double[] target, double[] sourceRect, double level, boolean filter,
              boolean opaque, int spread, int[] scissor) {
        commands.reserve(UNIFORM_BYTES * 2 + Commands.ALIGNMENT * 2);
        int offset = uniforms(target, sourceRect, new double[] {level, spread, 0,
            opaque ? 1 : 0}, null);
        filtering = filter;
        JSObject group = group(source, offset, view);
        commands.endPass();
        JSObject pass = colorPass(targetView, slice);
        Gpu.setPipeline(pass, pipeline(source, new String[] {format}, null, null, false, 0, 1));
        Gpu.setBindGroup0(pass, group);
        if (scissor != null) {
            Gpu.setScissor(pass, scissor[0], scissor[1], scissor[2], scissor[3]);
        }
        Gpu.draw(pass, 4, 1, 0, 0);
        Gpu.end(pass);
    }

    // one slice of a volume into a 2d view of the next level
    void blitVolume(JSObject view, String format, JSObject targetView, int slice, double depth,
                    double level) {
        commands.reserve(UNIFORM_BYTES + Commands.ALIGNMENT * 2);
        int offset = uniforms(new double[] {-1, 1, 1, -1}, new double[] {0, 0, 1, 1},
                new double[] {level, 0, depth, 0}, null);
        filtering = true;
        JSObject group = group(SOURCE_VOLUME, offset, view);
        commands.endPass();
        JSObject pass = colorPass(targetView, slice);
        Gpu.setPipeline(pass, pipeline(SOURCE_VOLUME, new String[] {format}, null, null, false,
                0, 1));
        Gpu.setBindGroup0(pass, group);
        Gpu.draw(pass, 4, 1, 0, 0);
        Gpu.end(pass);
    }

    private JSObject colorPass(JSObject view, int slice) {
        JSObject descriptor = Gpu.object();
        JSObject attachments = Gpu.array();
        JSObject attachment = Gpu.object();
        Gpu.set(attachment, "view", view);
        if (slice >= 0) {
            Gpu.set(attachment, "depthSlice", slice);
        }
        Gpu.set(attachment, "loadOp", "load");
        Gpu.set(attachment, "storeOp", "store");
        Gpu.push(attachments, attachment);
        Gpu.set(descriptor, "colorAttachments", attachments);
        return Gpu.beginRenderPass(commands.encoder(), descriptor);
    }

    // writes depth, and stencil bit by bit, from a source view into a depth-stencil view
    void depthStencil(JSObject depthView, JSObject stencilView, int sourceKind,
                      String targetFormat, JSObject targetView, double[] target,
                      double[] sourceRect, int[] scissor) {
        commands.endPass();
        int passes = (depthView != null ? 1 : 0) + (stencilView != null ? 9 : 0);
        commands.reserve(passes * (UNIFORM_BYTES + Commands.ALIGNMENT) + Commands.ALIGNMENT);
        JSObject descriptor = Gpu.object();
        Gpu.set(descriptor, "colorAttachments", Gpu.array());
        JSObject attachment = Gpu.object();
        Gpu.set(attachment, "view", targetView);
        if (!targetFormat.equals("stencil8")) {
            Gpu.set(attachment, "depthLoadOp", "load");
            Gpu.set(attachment, "depthStoreOp", "store");
        }
        if (targetFormat.contains("stencil")) {
            Gpu.set(attachment, "stencilLoadOp", "load");
            Gpu.set(attachment, "stencilStoreOp", "store");
        }
        Gpu.set(descriptor, "depthStencilAttachment", attachment);
        filtering = false;
        JSObject pass = Gpu.beginRenderPass(commands.encoder(), descriptor);
        if (scissor != null) {
            Gpu.setScissor(pass, scissor[0], scissor[1], scissor[2], scissor[3]);
        }
        if (depthView != null) {
            int offset = uniforms(target, sourceRect, new double[4], null);
            Gpu.setPipeline(pass, pipeline(sourceKind, new String[0], null, targetFormat, true,
                    0, 1));
            Gpu.setBindGroup0(pass, group(sourceKind, offset, depthView));
            Gpu.draw(pass, 4, 1, 0, 0);
        }
        if (stencilView != null) {
            // clear the covered stencil, then set each bit where the source has it
            int clear = uniforms(target, sourceRect, new double[4], null);
            Gpu.setPipeline(pass, pipeline(-1, new String[0], null, targetFormat, false, 255, 1));
            Gpu.setBindGroup0(pass, group(-1, clear, null));
            Gpu.setStencilReference(pass, 0);
            Gpu.draw(pass, 4, 1, 0, 0);
            Gpu.setStencilReference(pass, 255);
            for (int bit = 0; bit < 8; bit++) {
                int offset = uniforms(target, sourceRect, new double[] {0, 1 << bit, 0, 0},
                        null);
                Gpu.setPipeline(pass, pipeline(SOURCE_STENCIL, new String[0], null,
                        targetFormat, false, 1 << bit, 1));
                Gpu.setBindGroup0(pass, group(SOURCE_STENCIL, offset, stencilView));
                Gpu.draw(pass, 4, 1, 0, 0);
            }
        }
        Gpu.end(pass);
    }

    // a clear inside the open pass, honoring scissor and write masks
    void clear(JSObject pass, String[] colors, boolean[][] masks, int[][] values,
               String depthFormat, boolean depth, double depthValue, int stencilMask,
               int stencilValue, int samples) {
        int offset = uniforms(new double[] {-1, 1, 1, -1}, new double[4],
                new double[] {0, depthValue, 0, 0}, values);
        Gpu.setPipeline(pass, pipeline(-1, colors, masks, depthFormat, depth, stencilMask,
                samples));
        Gpu.setBindGroup0(pass, group(-1, offset, null));
        if (stencilMask != 0) {
            Gpu.setStencilReference(pass, stencilValue);
        }
        Gpu.draw(pass, 4, 1, 0, 0);
    }

    // copies bytes between buffers at any alignment
    void patch(JSObject target, long targetOffset, JSObject source, long sourceOffset,
               int size) {
        commands.reserve(64 + Commands.ALIGNMENT * 2);
        long first = targetOffset >> 2;
        long last = (targetOffset + size + 3) >> 2;
        byte[] bytes = new byte[32];
        Formats.putInt(bytes, 0, (int) first);
        Formats.putInt(bytes, 4, (int) (last - first));
        Formats.putInt(bytes, 8, (int) targetOffset);
        Formats.putInt(bytes, 12, (int) (targetOffset + size));
        Formats.putInt(bytes, 16, (int) sourceOffset);
        int offset = commands.stage(bytes);
        JSObject pipeline = pipelines.get("patch");
        if (pipeline == null) {
            pipeline = Gpu.createComputePipeline(device, Gpu.auto(),
                    module(PATCH));
            pipelines.put("patch", pipeline);
        }
        JSObject entries = Gpu.array();
        Gpu.bindResourceBuffer(entries, 0, target);
        Gpu.bindResourceBuffer(entries, 1, source);
        Gpu.bindBuffer(entries, 2, commands.arena(), offset, 32);
        JSObject group = Gpu.createBindGroup(device, Gpu.groupLayout(pipeline), entries);
        commands.endPass();
        JSObject pass = Gpu.beginComputePass(commands.encoder());
        Gpu.setPipeline(pass, pipeline);
        Gpu.setBindGroup0(pass, group);
        Gpu.dispatch(pass, (int) ((last - first + 63) / 64));
        Gpu.end(pass);
    }
}
