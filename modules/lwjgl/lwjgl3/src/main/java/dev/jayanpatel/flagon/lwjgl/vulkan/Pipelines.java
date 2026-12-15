package dev.jayanpatel.flagon.lwjgl.vulkan;

import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.map;

import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Binding;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Layout;
import dev.jayanpatel.flagon.lwjgl.spirv.Module;
import dev.jayanpatel.flagon.lwjgl.spirv.Shader;
import dev.jayanpatel.flagon.platform.graphics.StateKey;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// vulkan pipelines: shaders translated for one layout, and webgpu pipelines per dynamic state
final class Pipelines {
    static final String[] BLEND_FACTORS = {"zero", "one", "src", "one-minus-src", "dst",
        "one-minus-dst", "src-alpha", "one-minus-src-alpha", "dst-alpha", "one-minus-dst-alpha",
        "constant", "one-minus-constant", "constant", "one-minus-constant",
        "src-alpha-saturated", "src1", "one-minus-src1", "src1-alpha", "one-minus-src1-alpha"};
    static final String[] BLEND_OPS = {"add", "subtract", "reverse-subtract", "min", "max"};
    static final String[] COMPARES = {"never", "less", "equal", "less-equal", "greater",
        "not-equal", "greater-equal", "always"};
    static final String[] STENCIL_OPS = {"keep", "zero", "replace", "increment-clamp",
        "decrement-clamp", "invert", "increment-wrap", "decrement-wrap"};
    static final String[] TOPOLOGIES = {"point-list", "line-list", "line-strip", "triangle-list",
        "triangle-strip"};

    private Pipelines() {
    }

    record Stage(Module module, String entry, Map<Integer, Integer> specialization) {
    }

    record VertexBinding(int binding, int stride, boolean instanced) {
    }

    record VertexAttribute(int location, int binding, int format, int offset) {
    }

    record Blend(boolean enabled, int srcColor, int dstColor, int colorOp, int srcAlpha,
                 int dstAlpha, int alphaOp, int writeMask) {
    }

    record StencilFace(int fail, int pass, int depthFail, int compare, int compareMask,
                       int writeMask, int reference) {
    }

    // bind group layouts a pipeline derived from its shaders
    static final class Groups {
        final Object layout;
        final Object[] groupLayouts;
        final String[] keys;
        final List<Map<Integer, Shader.Resource>> resources = new ArrayList<>();
        final int pushGroup;
        final boolean usesPush;

        Groups(Device device, Layout vulkan, List<Shader> shaders, int[] visibility) {
            WebGpu gpu = device.gpu;
            pushGroup = vulkan.sets.length;
            List<TreeMap<Integer, Map<String, Object>>> sets = new ArrayList<>();
            int used = 0;
            for (int stage = 0; stage < shaders.size(); stage++) {
                for (Shader.Resource resource : shaders.get(stage).resources()) {
                    while (sets.size() <= resource.set()) {
                        sets.add(new TreeMap<>());
                        resources.add(new TreeMap<>());
                    }
                    used = Math.max(used, resource.set() + 1);
                    resources.get(resource.set()).put(resource.binding(), resource);
                    entries(vulkan, resource, visibility[stage], sets.get(resource.set()));
                }
            }
            usesPush = vulkan.pushSize > 0;
            int count = usesPush ? pushGroup + 1 : used;
            if (count > gpu.limit("maxBindGroups")) {
                throw new VulkanException(org.lwjgl.vulkan.VK10.VK_ERROR_UNKNOWN, "a pipeline "
                        + "needs " + count + " bind groups; this device has "
                        + (int) gpu.limit("maxBindGroups"));
            }
            groupLayouts = new Object[count];
            keys = new String[count];
            for (int at = 0; at < count; at++) {
                List<Object> entries = new ArrayList<>();
                StringBuilder key = new StringBuilder();
                if (at == pushGroup && usesPush) {
                    entries.add(map("binding", 0, "visibility", 0x7, "buffer",
                            map("type", "uniform", "hasDynamicOffset", true)));
                    key.append("push");
                } else if (at < sets.size()) {
                    for (Map<String, Object> entry : sets.get(at).values()) {
                        entries.add(entry);
                        key.append(entry).append(';');
                    }
                }
                keys[at] = key.toString();
                groupLayouts[at] = device.groupLayout(keys[at], entries);
            }
            while (resources.size() < count) {
                resources.add(new TreeMap<>());
            }
            layout = gpu.create("PipelineLayout", map("bindGroupLayouts",
                    List.of(groupLayouts)));
        }

        private static void entries(Layout vulkan, Shader.Resource resource, int visibility,
                                    TreeMap<Integer, Map<String, Object>> entries) {
            int binding = Shader.binding(resource.binding());
            Binding declared = resource.set() < vulkan.sets.length
                    ? vulkan.sets[resource.set()].bindings.get(resource.binding()) : null;
            boolean dynamic = declared != null && declared.dynamic();
            Map<String, Object> entry = entries.get(binding);
            if (entry != null) {
                entry.put("visibility", (Integer) entry.get("visibility") | visibility);
                Map<String, Object> sampler = entries.get(binding + 1);
                if (sampler != null && resource.kind().equals("combined")) {
                    sampler.put("visibility", (Integer) sampler.get("visibility") | visibility);
                }
                return;
            }
            switch (resource.kind()) {
                case "uniform", "storage", "read-only-storage" -> entries.put(binding,
                        map("binding", binding, "visibility", visibility, "buffer",
                                map("type", resource.kind(), "hasDynamicOffset", dynamic)));
                case "texture", "combined" -> {
                    String sample = resource.multisampled() && resource.sampleType()
                            .equals("float") ? "unfilterable-float" : resource.sampleType();
                    entries.put(binding, map("binding", binding, "visibility", visibility,
                            "texture", map("sampleType", sample, "viewDimension",
                                    resource.dimension(), "multisampled",
                                    resource.multisampled())));
                    if (resource.kind().equals("combined")) {
                        entries.put(binding + 1, map("binding", binding + 1, "visibility",
                                visibility, "sampler", map("type", sampler(resource))));
                    }
                }
                case "sampler" -> entries.put(binding, map("binding", binding, "visibility",
                        visibility, "sampler", map("type", sampler(resource))));
                case "storage-texture" -> entries.put(binding, map("binding", binding,
                        "visibility", visibility, "storageTexture", map("access",
                                resource.access(), "format", resource.format(),
                                "viewDimension", resource.dimension())));
                default -> throw new IllegalStateException(resource.kind());
            }
        }

        private static String sampler(Shader.Resource resource) {
            if (resource.comparison()) {
                return "comparison";
            }
            return resource.sampleType() != null && !resource.sampleType().equals("float")
                    ? "non-filtering" : "filtering";
        }
    }

    static Shader translate(Stage stage, int model, Layout layout, boolean flip) {
        return Shader.translate(stage.module(), new Shader.Options(stage.entry(), model,
                layout.sets.length, flip, stage.specialization()));
    }

    // ---- graphics

    static final class Graphics {
        final Device device;
        final Layout layout;
        final Stage vertex;
        final Stage fragment;
        final VertexBinding[] bindings;
        final VertexAttribute[] attributes;
        final int[] colorFormats;
        final int depthFormat;
        final int samples;
        final java.util.Set<Integer> dynamic;
        final Defaults defaults;
        private final Map<Boolean, Shader[]> shaders = new HashMap<>();
        private final Map<Boolean, Object[]> modules = new HashMap<>();
        private final Map<StateKey, Object> variants = new HashMap<>();
        private final StateKey key = new StateKey();
        final Groups groups;

        Graphics(Device device, Layout layout, Stage vertex, Stage fragment,
                 VertexBinding[] bindings, VertexAttribute[] attributes, int[] colorFormats,
                 int depthFormat, int samples, java.util.Set<Integer> dynamic, Defaults defaults) {
            this.device = device;
            this.layout = layout;
            this.vertex = vertex;
            this.fragment = fragment;
            this.bindings = bindings;
            this.attributes = attributes;
            this.colorFormats = colorFormats;
            this.depthFormat = depthFormat;
            this.samples = samples;
            this.dynamic = dynamic;
            this.defaults = defaults;
            Shader[] flipped = shaders(true);
            List<Shader> list = new ArrayList<>(List.of(flipped[0]));
            if (flipped[1] != null) {
                list.add(flipped[1]);
            }
            groups = new Groups(device, layout, list, new int[] {0x1, 0x2});
        }

        Shader[] shaders(boolean flip) {
            return shaders.computeIfAbsent(flip, key -> new Shader[] {
                translate(vertex, Shader.VERTEX, layout, key),
                fragment == null ? null : translate(fragment, Shader.FRAGMENT, layout, key)});
        }

        private Object[] modules(boolean flip) {
            return modules.computeIfAbsent(flip, key -> {
                Shader[] translated = shaders(key);
                return new Object[] {device.module(translated[0].code()),
                    translated[1] == null ? null : device.module(translated[1].code())};
            });
        }

        // the webgpu pipeline for this state, made once
        Object variant(State state, String indexFormat) {
            state.addTo(key.reset(), bindings, indexFormat);
            Object pipeline = variants.get(key);
            if (pipeline == null) {
                pipeline = create(state, indexFormat);
                variants.put(key.keep(), pipeline);
            }
            return pipeline;
        }

        private Object create(State state, String indexFormat) {
            Object[] module = modules(state.flip);
            List<Object> buffers = new ArrayList<>();
            int highestSlot = -1;
            for (int slot = 0; slot < bindings.length; slot++) {
                VertexBinding binding = bindings[slot];
                List<Object> attributeList = new ArrayList<>();
                for (VertexAttribute attribute : attributes) {
                    if (attribute.binding() == binding.binding()) {
                        attributeList.add(map("format", Formats.vertex(attribute.format()),
                                "offset", attribute.offset(),
                                "shaderLocation", attribute.location()));
                    }
                }
                int stride = state.strides != null && state.strides.containsKey(binding.binding())
                        ? state.strides.get(binding.binding()) : binding.stride();
                buffers.add(map("arrayStride", stride, "stepMode",
                        binding.instanced() ? "instance" : "vertex", "attributes",
                        attributeList));
                highestSlot = slot;
            }
            Map<String, Object> descriptor = map("layout", groups.layout,
                    "vertex", map("module", module[0], "entryPoint", "main",
                            "buffers", buffers.subList(0, highestSlot + 1)));
            boolean strip = state.topology == 2 || state.topology == 4;
            Map<String, Object> primitive = map("topology", TOPOLOGIES[Math.min(state.topology, 4)],
                    "frontFace", state.frontFace == 0 ? "ccw" : "cw",
                    "cullMode", state.cullMode == 1 ? "front" : state.cullMode == 2 ? "back"
                            : "none");
            if (strip && indexFormat != null) {
                primitive.put("stripIndexFormat", indexFormat);
            }
            if (defaults.depthClamp && device.gpu.hasFeature("depth-clip-control")) {
                primitive.put("unclippedDepth", true);
            }
            descriptor.put("primitive", primitive);
            if (depthFormat != 0) {
                boolean triangles = state.topology >= 3;
                Map<String, Object> depth = map("format", Formats.texture(depthFormat),
                        "depthWriteEnabled", state.depthTest && state.depthWrite,
                        "depthCompare", state.depthTest ? COMPARES[state.depthCompare]
                                : "always");
                if (Formats.stencil(depthFormat) && state.stencilTest) {
                    depth.put("stencilFront", face(state.front));
                    depth.put("stencilBack", face(state.back));
                    depth.put("stencilReadMask", state.front.compareMask() & 0xFF);
                    depth.put("stencilWriteMask", state.front.writeMask() & 0xFF);
                }
                if (state.depthBias && triangles) {
                    depth.put("depthBias", Math.round(state.biasConstant));
                    depth.put("depthBiasSlopeScale", state.biasSlope);
                    depth.put("depthBiasClamp", state.biasClamp);
                }
                descriptor.put("depthStencil", depth);
            }
            descriptor.put("multisample", map("count", samples,
                    "mask", Integer.toUnsignedLong(defaults.sampleMask), "alphaToCoverageEnabled",
                    defaults.alphaToCoverage));
            if (module[1] != null || colorFormats.length > 0) {
                Shader fragmentShader = shaders(state.flip)[1];
                List<Object> targets = new ArrayList<>();
                for (int at = 0; at < colorFormats.length; at++) {
                    if (colorFormats[at] == 0) {
                        targets.add(null);
                        continue;
                    }
                    Blend blend = at < defaults.blends.length ? defaults.blends[at]
                            : defaults.blends.length > 0 ? defaults.blends[0]
                            : new Blend(false, 1, 0, 0, 1, 0, 0, 0xF);
                    boolean written = fragmentShader != null && contains(fragmentShader.outputs(),
                            at);
                    Map<String, Object> target = map("format", Formats.texture(colorFormats[at]),
                            "writeMask", written ? blend.writeMask() : 0);
                    if (blend.enabled() && written && !Formats.integer(colorFormats[at])) {
                        target.put("blend", map(
                                "color", map("operation", BLEND_OPS[blend.colorOp()],
                                        "srcFactor", factor(blend.colorOp(), blend.srcColor()),
                                        "dstFactor", factor(blend.colorOp(), blend.dstColor())),
                                "alpha", map("operation", BLEND_OPS[blend.alphaOp()],
                                        "srcFactor", factor(blend.alphaOp(), blend.srcAlpha()),
                                        "dstFactor", factor(blend.alphaOp(), blend.dstAlpha()))));
                    }
                    targets.add(target);
                }
                if (module[1] != null) {
                    descriptor.put("fragment", map("module", module[1], "entryPoint", "main",
                            "targets", targets));
                }
            }
            return device.gpu.create("RenderPipeline", descriptor);
        }

        private static String factor(int operation, int factor) {
            return operation >= 3 ? "one" : BLEND_FACTORS[factor];
        }

        private static Map<String, Object> face(StencilFace face) {
            return map("compare", COMPARES[face.compare()], "failOp", STENCIL_OPS[face.fail()],
                    "depthFailOp", STENCIL_OPS[face.depthFail()],
                    "passOp", STENCIL_OPS[face.pass()]);
        }

        private static boolean contains(int[] values, int wanted) {
            for (int value : values) {
                if (value == wanted) {
                    return true;
                }
            }
            return false;
        }
    }

    // a pipeline's fixed state
    static final class Defaults {
        int topology = 3;
        boolean restart;
        boolean depthClamp;
        boolean discard;
        int cullMode;
        int frontFace;
        boolean depthBias;
        float biasConstant;
        float biasClamp;
        float biasSlope;
        float lineWidth = 1;
        int sampleMask = -1;
        boolean alphaToCoverage;
        boolean depthTest;
        boolean depthWrite;
        int depthCompare = 7;
        boolean stencilTest;
        StencilFace front = new StencilFace(0, 0, 0, 7, 0xFF, 0xFF, 0);
        StencilFace back = new StencilFace(0, 0, 0, 7, 0xFF, 0xFF, 0);
        Blend[] blends = new Blend[0];
        float[] blendConstants = new float[4];
        float[] viewport;
        int[] scissor;
    }

    // the state a draw runs with: the pipeline's fixed state with dynamic state over it
    static final class State {
        int topology;
        boolean restart;
        boolean discard;
        int cullMode;
        int frontFace;
        boolean depthBias;
        float biasConstant;
        float biasClamp;
        float biasSlope;
        boolean depthTest;
        boolean depthWrite;
        int depthCompare;
        boolean stencilTest;
        StencilFace front;
        StencilFace back;
        boolean flip = true;
        Map<Integer, Integer> strides;
        float[] viewport;
        int[] scissor;
        float[] blendConstants = new float[4];

        // the pipeline's fixed state, keeping what it lists as dynamic
        void apply(Graphics pipeline) {
            Defaults fixed = pipeline.defaults;
            java.util.Set<Integer> live = pipeline.dynamic;
            if (!live.contains(0) && !live.contains(1000267003)) {
                viewport = fixed.viewport;
            }
            if (!live.contains(1) && !live.contains(1000267004)) {
                scissor = fixed.scissor;
            }
            if (!live.contains(3)) {
                biasConstant = fixed.biasConstant;
                biasClamp = fixed.biasClamp;
                biasSlope = fixed.biasSlope;
            }
            if (!live.contains(1000377002)) {
                depthBias = fixed.depthBias;
            }
            if (!live.contains(4)) {
                blendConstants = fixed.blendConstants;
            }
            if (front == null) {
                front = fixed.front;
                back = fixed.back;
            }
            front = face(front, fixed.front, live);
            back = face(back, fixed.back, live);
            if (!live.contains(1000267000)) {
                cullMode = fixed.cullMode;
            }
            if (!live.contains(1000267001)) {
                frontFace = fixed.frontFace;
            }
            if (!live.contains(1000267002)) {
                topology = fixed.topology;
            }
            if (!live.contains(1000267006)) {
                depthTest = fixed.depthTest;
            }
            if (!live.contains(1000267007)) {
                depthWrite = fixed.depthWrite;
            }
            if (!live.contains(1000267008)) {
                depthCompare = fixed.depthCompare;
            }
            if (!live.contains(1000267010)) {
                stencilTest = fixed.stencilTest;
            }
            if (!live.contains(1000377001)) {
                discard = fixed.discard;
            }
            if (!live.contains(1000377004)) {
                restart = fixed.restart;
            }
            if (!live.contains(1000267005)) {
                strides = null;
            }
        }

        private static StencilFace face(StencilFace now, StencilFace fixed,
                                        java.util.Set<Integer> live) {
            boolean ops = live.contains(1000267011);
            return new StencilFace(ops ? now.fail() : fixed.fail(),
                    ops ? now.pass() : fixed.pass(), ops ? now.depthFail() : fixed.depthFail(),
                    ops ? now.compare() : fixed.compare(),
                    live.contains(6) ? now.compareMask() : fixed.compareMask(),
                    live.contains(7) ? now.writeMask() : fixed.writeMask(),
                    live.contains(8) ? now.reference() : fixed.reference());
        }

        private static void addFace(StateKey key, StencilFace face) {
            key.add(face.fail()).add(face.pass()).add(face.depthFail()).add(face.compare());
        }

        // only what create reads, so unused state makes no new pipeline
        void addTo(StateKey key, VertexBinding[] bindings, String indexFormat) {
            key.add(topology).add(cullMode).add(frontFace).add(flip)
                    .add(indexFormat == null ? 0 : indexFormat.equals("uint16") ? 2 : 4);
            key.add(depthTest);
            if (depthTest) {
                key.add(depthWrite).add(depthCompare);
            }
            boolean bias = depthBias && topology >= 3;
            key.add(bias);
            if (bias) {
                key.add(biasConstant).add(biasClamp).add(biasSlope);
            }
            boolean stencil = stencilTest && front != null && back != null;
            key.add(stencil);
            if (stencil) {
                addFace(key, front);
                addFace(key, back);
                key.add(front.compareMask() & 0xFF).add(front.writeMask() & 0xFF);
            }
            if (strides != null) {
                for (VertexBinding binding : bindings) {
                    key.add(strides.getOrDefault(binding.binding(), -1));
                }
            }
        }
    }

    // ---- compute

    static final class Compute {
        final Object pipeline;
        final Groups groups;
        final Layout layout;

        Compute(Device device, Layout layout, Stage stage) {
            this.layout = layout;
            Shader shader = translate(stage, Shader.COMPUTE, layout, false);
            groups = new Groups(device, layout, List.of(shader), new int[] {0x4});
            pipeline = device.gpu.create("ComputePipeline", map("layout", groups.layout,
                    "compute", map("module", device.module(shader.code()),
                            "entryPoint", "main")));
        }
    }
}
