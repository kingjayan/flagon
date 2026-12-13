package dev.jayanpatel.flagon.platform.webgpu.glsl;

import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Expression;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Statement;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Variable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// a linked vertex and fragment shader: interface locations, uniform layout, reflection,
// and the wgsl modules for each pipeline variant
public final class Program {
    // the internal uniform block, written by the context
    public static final int INTERNAL_VIEWPORT = 0;
    public static final int INTERNAL_POINT = 16;
    public static final int INTERNAL_DEPTH = 32;
    public static final int INTERNAL_DRAW = 48;
    public static final int INTERNAL_DRAW2 = 64;
    public static final int INTERNAL_FEEDBACK = 80;
    public static final int INTERNAL_CONSTANTS = 144;
    public static final int INTERNAL_ATTRIBUTES = 400;
    public static final int INTERNAL_WRAP = 656;
    public static final int INTERNAL_SIZE = 1168;

    public static final int BINDING_UNIFORMS = 0;
    public static final int BINDING_INTERNAL = 1;
    public static final int BINDING_BLOCKS = 2;
    public static final int MAX_BLOCK_BINDINGS = 14;
    public static final int BINDING_TEXTURES = 16;
    public static final int BINDING_FEEDBACK = 90;
    public static final int MAX_FEEDBACK_BUFFERS = 4;

    // attribute kinds of a vertex variant
    public static final int ATTRIBUTE_FLOAT = 0;
    public static final int ATTRIBUTE_SINT = 1;
    public static final int ATTRIBUTE_UINT = 2;
    public static final int ATTRIBUTE_CONSTANT = 3;

    private static final String INTERNAL = """
            struct gpu_Internal {
              viewport: vec4<f32>,
              point: vec4<f32>,
              depth: vec4<f32>,
              draw: vec4<u32>,
              draw2: vec4<u32>,
              feedback: array<vec4<u32>, 4>,
              constants: array<vec4<u32>, 16>,
              attributes: array<vec4<u32>, 16>,
              wrap: array<vec4<i32>, 32>,
            }
            """;

    public static final class Attribute {
        public final String name;
        public final Type type;
        public final int location;

        Attribute(String name, Type type, int location) {
            this.name = name;
            this.type = type;
            this.location = location;
        }

        // locations taken: one per matrix column
        public int slots() {
            return type.isMatrix() ? type.columns : 1;
        }
    }

    // an active uniform as gl reports it
    public static final class Uniform {
        public final String name;
        // scalar, vector, matrix or sampler type of one element
        public final Type type;
        public final int size;
        public final int block;
        public final int offset;
        public final int arrayStride;
        public final int matrixStride;
        public final boolean rowMajor;
        // sampler binding of element 0, or -1
        public final int binding;

        Uniform(String name, Type type, int size, int block, int offset, int arrayStride,
                int matrixStride, boolean rowMajor, int binding) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.block = block;
            this.offset = offset;
            this.arrayStride = arrayStride;
            this.matrixStride = matrixStride;
            this.rowMajor = rowMajor;
            this.binding = binding;
        }
    }

    public static final class Block {
        public final String name;
        public final int size;
        // size without the padding after the last member
        public final int minSize;
        public final List<Integer> uniforms = new ArrayList<>();
        public boolean vertex;
        public boolean fragment;
        // the wgsl binding is BINDING_BLOCKS + index
        public final int index;
        final List<Variable> members;

        Block(String name, int minSize, int index, List<Variable> members) {
            this.name = name;
            this.minSize = minSize;
            this.size = Std140.roundUp(minSize, 16);
            this.index = index;
            this.members = members;
        }
    }

    public static final class Sampler {
        public final String path;
        public final Type type;
        public final int binding;
        public boolean vertex;
        public boolean fragment;

        Sampler(String path, Type type, int binding) {
            this.path = path;
            this.type = type;
            this.binding = binding;
        }
    }

    public static final class Output {
        public final String name;
        public final Type type;
        public final int location;
        // array length, or 1
        public final int count;

        Output(String name, Type type, int location, int count) {
            this.name = name;
            this.type = type;
            this.location = location;
            this.count = count;
        }
    }

    // one varying component group between the stages
    static final class Slot {
        final String root;
        final String path;
        final Type type;
        final int interpolation;
        final int location;

        Slot(String root, String path, Type type, int interpolation, int location) {
            this.root = root;
            this.path = path;
            this.type = type;
            this.interpolation = interpolation;
            this.location = location;
        }
    }

    public static final class Feedback {
        public final String name;
        public final Type type;
        // array length when the whole array is captured, else 1
        public final int size;
        final String path;
        final Variable variable;

        Feedback(String name, Type type, int size, String path, Variable variable) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.path = path;
            this.variable = variable;
        }

        public int components() {
            return type.components() * size;
        }
    }

    public final List<Attribute> attributes = new ArrayList<>();
    public final List<Uniform> uniforms = new ArrayList<>();
    public final List<Block> blocks = new ArrayList<>();
    public final List<Sampler> samplers = new ArrayList<>();
    public final List<Output> outputs = new ArrayList<>();
    public final List<Feedback> feedback = new ArrayList<>();
    public final boolean separateFeedback;
    // bytes of the default uniform block
    public int uniformSize;
    public boolean pointCoord;
    public boolean flatVaryings;
    public boolean writesFragDepth;

    final Ast.Shader vertex;
    final Ast.Shader fragment;
    final List<Slot> varyings = new ArrayList<>();
    private final Map<String, Integer> samplerBindings = new HashMap<>();
    private final Map<String, Integer> blockIndices = new HashMap<>();
    private final List<Variable> defaultUniforms = new ArrayList<>();
    private int pointCoordLocation = -1;
    private final Limits limits;

    private Program(Ast.Shader vertex, Ast.Shader fragment, boolean separateFeedback,
                    Limits limits) {
        this.vertex = vertex;
        this.fragment = fragment;
        this.separateFeedback = separateFeedback;
        this.limits = limits;
    }

    public static Program link(Ast.Shader vertex, Ast.Shader fragment,
                               Map<String, Integer> boundAttributes, List<String> feedback,
                               boolean separateFeedback, Limits limits) {
        if (vertex.version != fragment.version) {
            throw new ShaderError("vertex and fragment shaders use different versions");
        }
        Program program = new Program(vertex, fragment, separateFeedback, limits);
        program.reach(vertex, "vertex");
        program.reach(fragment, "fragment");
        program.linkAttributes(boundAttributes);
        program.linkVaryings();
        program.linkUniforms();
        program.linkBlocks();
        program.linkOutputs();
        program.linkFeedback(feedback);
        return program;
    }

    // ---- reachability and use

    private void reach(Ast.Shader shader, String stage) {
        if (shader.main == null || shader.main.body == null) {
            throw new ShaderError("missing main() in the " + stage + " shader");
        }
        Set<Ast.Function> done = new HashSet<>();
        Set<Ast.Function> active = new HashSet<>();
        visit(shader.main, done, active);
        for (Ast.Function function : done) {
            function.used = true;
            walk(function.body);
        }
        for (Ast.Global global : shader.globals) {
            if (global.initializer != null) {
                walk(global.initializer);
            }
        }
    }

    private static void visit(Ast.Function function, Set<Ast.Function> done,
                              Set<Ast.Function> active) {
        if (function.body == null) {
            throw new ShaderError("function '" + function.signature()
                    + "' is called but has no body");
        }
        if (!active.add(function)) {
            throw new ShaderError("recursive call to '" + function.signature() + "'");
        }
        if (done.add(function)) {
            for (Ast.Function callee : function.calls) {
                visit(callee, done, active);
            }
        }
        active.remove(function);
    }

    private void walk(Statement statement) {
        if (statement == null) {
            return;
        }
        if (statement instanceof Statement.Compound compound) {
            for (Statement inner : compound.statements) {
                walk(inner);
            }
        } else if (statement instanceof Statement.Declaration declaration) {
            for (Expression initializer : declaration.initializers) {
                walk(initializer);
            }
        } else if (statement instanceof Statement.Evaluate evaluate) {
            walk(evaluate.expression);
        } else if (statement instanceof Statement.If branch) {
            walk(branch.condition);
            walk(branch.whenTrue);
            walk(branch.whenFalse);
        } else if (statement instanceof Statement.Loop loop) {
            walk(loop.init);
            if (loop.conditionDeclaration != null) {
                walk(loop.conditionDeclaration);
            }
            walk(loop.condition);
            walk(loop.step);
            walk(loop.body);
        } else if (statement instanceof Statement.Switch choice) {
            walk(choice.selector);
            for (Statement inner : choice.body) {
                walk(inner);
            }
        } else if (statement instanceof Statement.Return ret) {
            walk(ret.value);
        }
    }

    private void walk(Expression expression) {
        if (expression == null) {
            return;
        }
        if (expression instanceof Ast.Name name) {
            name.variable.used = true;
            if (name.variable.block != null) {
                name.variable.block.used = true;
            }
        } else if (expression instanceof Ast.Binary binary) {
            walk(binary.left);
            walk(binary.right);
        } else if (expression instanceof Ast.Unary unary) {
            walk(unary.operand);
        } else if (expression instanceof Ast.Assignment assignment) {
            walk(assignment.target);
            walk(assignment.value);
        } else if (expression instanceof Ast.Conditional conditional) {
            walk(conditional.condition);
            walk(conditional.whenTrue);
            walk(conditional.whenFalse);
        } else if (expression instanceof Ast.Sequence sequence) {
            walk(sequence.first);
            walk(sequence.second);
        } else if (expression instanceof Ast.Call call) {
            for (Expression argument : call.arguments) {
                walk(argument);
            }
        } else if (expression instanceof Ast.Index index) {
            walk(index.base);
            walk(index.index);
        } else if (expression instanceof Ast.Member member) {
            walk(member.base);
        }
    }

    private static List<Variable> globals(Ast.Shader shader, int storage) {
        List<Variable> out = new ArrayList<>();
        for (Ast.Global global : shader.globals) {
            if (global.variable != null && global.variable.storage == storage) {
                out.add(global.variable);
            }
        }
        return out;
    }

    // ---- attributes

    private void linkAttributes(Map<String, Integer> bound) {
        List<Variable> inputs = new ArrayList<>();
        for (Variable input : globals(vertex, Ast.IN)) {
            if (input.used) {
                inputs.add(input);
            }
        }
        boolean[] taken = new boolean[limits.vertexAttributes];
        List<Variable> automatic = new ArrayList<>();
        for (Variable input : inputs) {
            int location = input.location >= 0 ? input.location
                    : bound.getOrDefault(input.name, -1);
            if (location < 0) {
                automatic.add(input);
                continue;
            }
            place(input, location, taken);
        }
        for (Variable input : automatic) {
            int slots = input.type.isMatrix() ? input.type.columns : 1;
            int location = 0;
            while (location + slots <= taken.length && !free(taken, location, slots)) {
                location++;
            }
            place(input, location, taken);
        }
    }

    private static boolean free(boolean[] taken, int location, int slots) {
        for (int slot = location; slot < location + slots; slot++) {
            if (taken[slot]) {
                return false;
            }
        }
        return true;
    }

    private void place(Variable input, int location, boolean[] taken) {
        int slots = input.type.isMatrix() ? input.type.columns : 1;
        if (location + slots > taken.length) {
            throw new ShaderError("too many vertex attributes, or '" + input.name
                    + "' is bound past the last location");
        }
        if (!free(taken, location, slots)) {
            throw new ShaderError("attribute '" + input.name + "' aliases another attribute");
        }
        for (int slot = location; slot < location + slots; slot++) {
            taken[slot] = true;
        }
        attributes.add(new Attribute(input.name, input.type, location));
    }

    // ---- varyings

    private void linkVaryings() {
        Map<String, Variable> outputs = new HashMap<>();
        for (Variable output : globals(vertex, Ast.OUT)) {
            outputs.put(output.name, output);
        }
        int location = 0;
        for (Variable input : globals(fragment, Ast.IN)) {
            Variable output = outputs.get(input.name);
            if (output == null) {
                if (input.used) {
                    throw new ShaderError("varying '" + input.name
                            + "' is used in the fragment shader but not declared in the vertex "
                            + "shader");
                }
                continue;
            }
            if (!output.type.equals(input.type)) {
                throw new ShaderError("varying '" + input.name
                        + "' has different types in the two shaders");
            }
            if (vertex.version == 300 && (output.interpolation == Ast.FLAT)
                    != (input.interpolation == Ast.FLAT)) {
                throw new ShaderError("varying '" + input.name
                        + "' has different interpolation in the two shaders");
            }
            if (!input.used) {
                continue;
            }
            List<String[]> paths = new ArrayList<>();
            List<Type> leaves = new ArrayList<>();
            flatten(input.type, "", paths, leaves);
            for (int index = 0; index < leaves.size(); index++) {
                varyings.add(new Slot(input.name, paths.get(index)[0], leaves.get(index),
                        input.interpolation, location++));
            }
            if (input.interpolation == Ast.FLAT) {
                flatVaryings = true;
            }
        }
        Variable coordinate = fragment.builtin("gl_PointCoord");
        if (coordinate != null && coordinate.used) {
            pointCoord = true;
            pointCoordLocation = location++;
        }
        if (location > limits.varyingVectors + (pointCoord ? 1 : 0)) {
            throw new ShaderError("too many varyings");
        }
    }

    // scalar and vector leaves of a type, with wgsl access paths
    private static void flatten(Type type, String path, List<String[]> paths, List<Type> leaves) {
        if (type.isArray()) {
            for (int index = 0; index < type.length; index++) {
                flatten(type.element, path + "[" + index + "]", paths, leaves);
            }
        } else if (type.isStruct()) {
            for (Type.Field field : type.fields) {
                flatten(field.type(), path + ".f_" + field.name(), paths, leaves);
            }
        } else if (type.isMatrix()) {
            for (int column = 0; column < type.columns; column++) {
                paths.add(new String[] {path + "[" + column + "]"});
                leaves.add(type.column());
            }
        } else {
            paths.add(new String[] {path});
            leaves.add(type);
        }
    }

    // ---- default uniforms

    private void linkUniforms() {
        Map<String, Variable> seen = new LinkedHashMap<>();
        for (Ast.Shader shader : new Ast.Shader[] {vertex, fragment}) {
            for (Variable uniform : globals(shader, Ast.UNIFORM)) {
                if (uniform.block != null) {
                    continue;
                }
                Variable other = seen.get(uniform.name);
                if (other != null) {
                    if (!other.type.equals(uniform.type) || !sameStruct(other.type,
                            uniform.type)) {
                        throw new ShaderError("uniform '" + uniform.name
                                + "' has different types in the two shaders");
                    }
                    other.used |= uniform.used;
                    continue;
                }
                seen.put(uniform.name, uniform);
            }
        }
        List<Type.Field> fields = new ArrayList<>();
        for (Variable uniform : seen.values()) {
            if (!uniform.used) {
                continue;
            }
            defaultUniforms.add(uniform);
            fields.add(new Type.Field(uniform.name, uniform.type));
        }
        Type struct = Type.struct("gpu_Uniforms", fields);
        uniformSize = Std140.size(struct, false);
        for (Type.Field field : fields) {
            int offset = Std140.opaque(field.type()) ? -1
                    : Std140.fieldOffset(struct, field.name(), false);
            expand(field.name(), field.type(), offset, -1, false);
        }
        for (Sampler sampler : samplers) {
            String root = sampler.path.split("[\\[.]")[0];
            sampler.vertex = usedIn(vertex, root);
            sampler.fragment = usedIn(fragment, root);
        }
    }

    private static boolean usedIn(Ast.Shader shader, String name) {
        for (Variable uniform : globals(shader, Ast.UNIFORM)) {
            if (uniform.name.equals(name) && uniform.used) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameStruct(Type a, Type b) {
        Type left = a.isArray() ? a.element : a;
        Type right = b.isArray() ? b.element : b;
        if (!left.isStruct()) {
            return true;
        }
        if (left.fields.size() != right.fields.size()) {
            return false;
        }
        for (int index = 0; index < left.fields.size(); index++) {
            Type.Field x = left.fields.get(index);
            Type.Field y = right.fields.get(index);
            if (!x.name().equals(y.name()) || !x.type().equals(y.type())
                    || !sameStruct(x.type(), y.type())) {
                return false;
            }
        }
        return true;
    }

    // adds reflection entries, and sampler bindings for sampler leaves
    private void expand(String name, Type type, int offset, int block, boolean rowMajor) {
        if (type.isStruct()) {
            for (Type.Field field : type.fields) {
                int fieldOffset = Std140.opaque(field.type()) ? -1
                        : offset + Std140.fieldOffset(type, field.name(), rowMajor);
                expand(name + "." + field.name(), field.type(), fieldOffset, block, rowMajor);
            }
            return;
        }
        if (type.isArray() && type.element.isStruct()) {
            int stride = Std140.stride(type.element, rowMajor);
            for (int index = 0; index < type.length; index++) {
                expand(name + "[" + index + "]", type.element, offset + index * stride, block,
                        rowMajor);
            }
            return;
        }
        Type element = type.isArray() ? type.element : type;
        int size = type.isArray() ? type.length : 1;
        String reported = type.isArray() ? name + "[0]" : name;
        if (element.isSampler()) {
            int binding = samplers.size();
            for (int index = 0; index < size; index++) {
                String path = type.isArray() ? name + "[" + index + "]" : name;
                samplers.add(new Sampler(path, element, samplers.size()));
                samplerBindings.put(path, binding + index);
            }
            uniforms.add(new Uniform(reported, element, size, -1, -1, 0, 0, false, binding));
            return;
        }
        int stride = type.isArray() ? Std140.stride(element, rowMajor) : 0;
        uniforms.add(new Uniform(reported, element, size, block, offset, stride,
                element.isMatrix() ? 16 : 0, rowMajor && element.isMatrix(), -1));
    }

    int samplerBinding(String path) {
        Integer binding = samplerBindings.get(path);
        if (binding == null) {
            throw new IllegalStateException("no sampler " + path);
        }
        return binding;
    }

    String uniformName(String name) {
        return "gpu_u.f_" + name;
    }

    // ---- uniform blocks

    private static Ast.Block[] pairOf(Map<String, Ast.Block[]> byName, String name) {
        Ast.Block[] pair = byName.get(name);
        if (pair == null) {
            pair = new Ast.Block[2];
            byName.put(name, pair);
        }
        return pair;
    }

    private void linkBlocks() {
        Map<String, Ast.Block[]> byName = new LinkedHashMap<>();
        for (Ast.Block block : vertex.blocks) {
            pairOf(byName, block.name)[0] = block;
        }
        for (Ast.Block block : fragment.blocks) {
            pairOf(byName, block.name)[1] = block;
        }
        for (Ast.Block[] pair : byName.values()) {
            Ast.Block block = pair[0] != null ? pair[0] : pair[1];
            if (pair[0] != null && pair[1] != null && !sameBlock(pair[0], pair[1])) {
                throw new ShaderError("uniform block '" + block.name
                        + "' differs between the shaders");
            }
            boolean used = pair[0] != null && pair[0].used || pair[1] != null && pair[1].used;
            if (!used) {
                continue;
            }
            int count = Math.max(block.arraySize, 1);
            int minSize = minSize(block.members);
            int first = blocks.size();
            for (int element = 0; element < count; element++) {
                String name = block.arraySize == 0 ? block.name
                        : block.name + "[" + element + "]";
                Block reflected = new Block(name, minSize, blocks.size(), block.members);
                reflected.vertex = pair[0] != null && pair[0].used;
                reflected.fragment = pair[1] != null && pair[1].used;
                blocks.add(reflected);
                int offset = 0;
                for (Variable member : block.members) {
                    offset = Std140.roundUp(offset, Std140.align(member.type));
                    String prefix = block.instance == null ? "" : block.name + ".";
                    int before = uniforms.size();
                    expand(prefix + member.name, member.type, offset, reflected.index,
                            member.rowMajor);
                    for (int index = before; index < uniforms.size(); index++) {
                        reflected.uniforms.add(index);
                    }
                    offset += Std140.size(member.type, member.rowMajor);
                }
            }
            blockIndices.put(block.name, first);
        }
        if (blocks.size() > MAX_BLOCK_BINDINGS) {
            throw new ShaderError("too many uniform blocks");
        }
    }

    private static boolean sameBlock(Ast.Block a, Ast.Block b) {
        if (a.members.size() != b.members.size() || a.arraySize != b.arraySize
                || (a.instance == null) != (b.instance == null)) {
            return false;
        }
        for (int index = 0; index < a.members.size(); index++) {
            Variable x = a.members.get(index);
            Variable y = b.members.get(index);
            if (!x.name.equals(y.name) || !x.type.equals(y.type) || x.rowMajor != y.rowMajor) {
                return false;
            }
        }
        return true;
    }

    private static int minSize(List<Variable> members) {
        int offset = 0;
        for (Variable member : members) {
            offset = Std140.roundUp(offset, Std140.align(member.type))
                    + Std140.size(member.type, member.rowMajor);
        }
        return offset;
    }

    String blockName(String name, int element) {
        return "gpu_b" + (blockIndices.get(name) + element);
    }

    private String blockDeclarations(Map<String, String> structs) {
        StringBuilder out = new StringBuilder();
        Set<Integer> declared = new HashSet<>();
        for (Block block : blocks) {
            String type = "gpu_block" + blocks.indexOf(firstOf(block));
            if (declared.add(blocks.indexOf(firstOf(block)))) {
                StringBuilder text = new StringBuilder("struct ").append(type).append(" {\n");
                int offset = 0;
                List<Variable> members = block.members;
                for (int index = 0; index < members.size(); index++) {
                    Variable member = members.get(index);
                    offset = Std140.roundUp(offset, Std140.align(member.type));
                    int end = index + 1 < members.size()
                            ? Std140.roundUp(offset + Std140.size(member.type, member.rowMajor),
                            Std140.align(members.get(index + 1).type)) : block.size;
                    text.append("  @align(").append(Std140.align(member.type)).append(") @size(")
                            .append(end - offset).append(") f_").append(member.name)
                            .append(": ").append(Std140.storage(member.type, member.rowMajor,
                                    structs)).append(",\n");
                    offset += Std140.size(member.type, member.rowMajor);
                }
                out.append(text.append("}\n"));
            }
            out.append("@group(0) @binding(").append(BINDING_BLOCKS + block.index)
                    .append(") var<uniform> gpu_b").append(block.index).append(": ").append(type)
                    .append(";\n");
        }
        return out.toString();
    }

    private Block firstOf(Block block) {
        for (Block candidate : blocks) {
            if (candidate.members == block.members) {
                return candidate;
            }
        }
        return block;
    }

    public int blockIndex(String name) {
        for (Block block : blocks) {
            if (block.name.equals(name)) {
                return block.index;
            }
        }
        return -1;
    }

    // ---- fragment outputs

    private void linkOutputs() {
        if (fragment.version == 300) {
            List<Variable> declared = globals(fragment, Ast.OUT);
            for (Variable output : declared) {
                int location = output.location;
                if (location < 0) {
                    if (declared.size() > 1) {
                        throw new ShaderError("fragment output '" + output.name
                                + "' needs a location when there are several outputs");
                    }
                    location = 0;
                }
                Type element = output.type.isArray() ? output.type.element : output.type;
                int count = output.type.isArray() ? output.type.length : 1;
                if (location + count > limits.drawBuffers) {
                    throw new ShaderError("fragment output '" + output.name
                            + "' is past the last draw buffer");
                }
                for (Output other : outputs) {
                    if (location < other.location + other.count
                            && other.location < location + count) {
                        throw new ShaderError("fragment outputs '" + output.name + "' and '"
                                + other.name + "' share a location");
                    }
                }
                outputs.add(new Output(output.name, element, location, count));
            }
        } else {
            Variable color = fragment.builtin("gl_FragColor");
            Variable data = fragment.builtin("gl_FragData");
            if (color.used && data.used) {
                throw new ShaderError("a shader cannot write both gl_FragColor and gl_FragData");
            }
            if (color.used) {
                outputs.add(new Output("gl_FragColor", color.type, 0, 1));
            } else if (data.used) {
                outputs.add(new Output("gl_FragData", data.type.element, 0, data.type.length));
            }
        }
        Variable depth = fragment.builtin(fragment.version == 300 ? "gl_FragDepth"
                : "gl_FragDepthEXT");
        writesFragDepth = depth != null && depth.used;
    }

    // whether the fragment shader has an output for a draw buffer
    public boolean fragDataWrites(int location) {
        for (Output output : outputs) {
            if (location >= output.location && location < output.location + output.count) {
                return true;
            }
        }
        return false;
    }

    public int fragDataLocation(String name) {
        for (Output output : outputs) {
            if (output.name.equals(name)) {
                return output.location;
            }
            if (output.count > 1 && name.startsWith(output.name + "[") && name.endsWith("]")) {
                try {
                    int index = Integer.parseInt(name.substring(output.name.length() + 1,
                            name.length() - 1));
                    return index < output.count ? output.location + index : -1;
                } catch (NumberFormatException invalid) {
                    return -1;
                }
            }
        }
        return -1;
    }

    // ---- transform feedback

    private void linkFeedback(List<String> names) {
        if (names == null) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (!seen.add(name)) {
                throw new ShaderError("transform feedback varying '" + name
                        + "' is listed twice");
            }
            String root = name;
            int element = -1;
            int bracket = name.indexOf('[');
            if (bracket > 0 && name.endsWith("]")) {
                root = name.substring(0, bracket);
                try {
                    element = Integer.parseInt(name.substring(bracket + 1, name.length() - 1));
                } catch (NumberFormatException invalid) {
                    throw new ShaderError("'" + name + "' is not a vertex output");
                }
            }
            Variable variable = null;
            if (root.equals("gl_Position") || root.equals("gl_PointSize")) {
                variable = vertex.builtin(root);
            } else {
                for (Variable output : globals(vertex, Ast.OUT)) {
                    if (output.name.equals(root)) {
                        variable = output;
                    }
                }
            }
            if (variable == null || variable.type.isStruct()
                    || element >= 0 && (!variable.type.isArray()
                    || element >= variable.type.length)) {
                throw new ShaderError("'" + name + "' is not a vertex output");
            }
            Type type = variable.type;
            if (element >= 0) {
                feedback.add(new Feedback(name, type.element, 1, "[" + element + "]", variable));
            } else if (type.isArray()) {
                feedback.add(new Feedback(name, type.element, type.length, "", variable));
            } else {
                feedback.add(new Feedback(name, type, 1, "", variable));
            }
        }
        if (separateFeedback && feedback.size() > MAX_FEEDBACK_BUFFERS) {
            throw new ShaderError("too many separate transform feedback varyings");
        }
        int components = 0;
        for (Feedback item : feedback) {
            components += item.components();
        }
        if (!separateFeedback && components > 64) {
            throw new ShaderError("too many interleaved transform feedback components");
        }
    }

    // ---- wgsl

    // declarations both stages share
    private String header(Writer writer, Ast.Shader shader) {
        StringBuilder out = new StringBuilder("diagnostic(off, derivative_uniformity);\n");
        out.append(INTERNAL);
        List<Type.Field> fields = new ArrayList<>();
        for (Variable uniform : defaultUniforms) {
            fields.add(new Type.Field(uniform.name, uniform.type));
        }
        Type struct = Type.struct("gpu_Uniforms", fields);
        String storage = Std140.storage(struct, false, writer.storageStructs);
        String blocksText = blockDeclarations(writer.storageStructs);
        for (Type type : shader.structs) {
            out.append(Writer.structDeclaration(type));
        }
        Type range = shader.builtin("gl_DepthRange").type;
        out.append(Writer.structDeclaration(range));
        for (Ast.Block block : shader.blocks) {
            if (block.instance != null) {
                List<Type.Field> members = new ArrayList<>();
                for (Variable member : block.members) {
                    members.add(new Type.Field(member.name, member.type));
                }
                out.append(Writer.structDeclaration(Type.struct(block.name, members)));
            }
        }
        out.append("@group(0) @binding(").append(BINDING_UNIFORMS).append(") var<uniform> gpu_u: ")
                .append(storage).append(";\n");
        out.append("@group(0) @binding(").append(BINDING_INTERNAL)
                .append(") var<uniform> gpu_c: gpu_Internal;\n");
        out.append(blocksText);
        for (Sampler sampler : samplers) {
            int binding = BINDING_TEXTURES + 2 * sampler.binding;
            out.append("@group(0) @binding(").append(binding).append(") var gpu_t")
                    .append(sampler.binding).append(": ").append(Writer.textureType(sampler.type))
                    .append(";\n");
            if (sampler.type.sampled == Type.FLOAT) {
                out.append("@group(0) @binding(").append(binding + 1).append(") var gpu_s")
                        .append(sampler.binding).append(": ")
                        .append(Writer.samplerType(sampler.type)).append(";\n");
            }
        }
        return out.toString();
    }

    private static String privates(Writer writer, Ast.Shader shader) {
        StringBuilder out = new StringBuilder();
        for (Variable builtin : shader.builtins) {
            if (builtin.storage == Ast.BUILTIN) {
                out.append("var<private> ").append(writer.name(builtin)).append(": ")
                        .append(Writer.type(builtin.type)).append(";\n");
            }
        }
        for (Ast.Global global : shader.globals) {
            Variable variable = global.variable;
            if (variable != null && variable.storage != Ast.UNIFORM) {
                out.append("var<private> ").append(writer.name(variable)).append(": ")
                        .append(Writer.type(variable.type)).append(";\n");
            }
        }
        return out.toString();
    }

    private static String functions(Writer writer, Ast.Shader shader) {
        StringBuilder out = new StringBuilder();
        for (Ast.Global global : shader.globals) {
            if (global.function != null && global.function.used) {
                out.append(writer.function(global.function));
            }
        }
        return out.toString();
    }

    private static void initialize(Writer writer, Ast.Shader shader) {
        Variable range = shader.builtin("gl_DepthRange");
        writer.line(writer.name(range) + " = " + Writer.type(range.type)
                + "(gpu_c.depth.x, gpu_c.depth.y, gpu_c.depth.z);");
        for (Ast.Global global : shader.globals) {
            if (global.variable != null && global.initializer != null) {
                writer.line(writer.name(global.variable) + " = "
                        + writer.value(global.initializer) + ";");
            }
        }
    }

    private static String assemble(Writer writer, String header, String privates,
                                   String functions, String entry) {
        StringBuilder out = new StringBuilder(header);
        for (String struct : writer.storageStructs.values()) {
            out.append(struct);
        }
        out.append(privates);
        for (String helper : writer.helpers.values()) {
            out.append(helper);
        }
        return out.append(functions).append(entry).toString();
    }

    private static String interpolation(int interpolation, Type type) {
        if (interpolation == Ast.FLAT || type.base != Type.FLOAT) {
            return "@interpolate(flat) ";
        }
        return interpolation == Ast.CENTROID ? "@interpolate(perspective, centroid) " : "";
    }

    // the vertex module; kinds holds an ATTRIBUTE_* per location, or -1
    public String vertexModule(int[] kinds, boolean points, boolean pulled) {
        Writer writer = new Writer(this, vertex, false);
        String header = header(writer, vertex);
        String privates = privates(writer, vertex);
        String functions = functions(writer, vertex);
        StringBuilder declarations = new StringBuilder();
        if (pulled) {
            declarations.append(Pull.bindings());
        }
        StringBuilder inputs = new StringBuilder();
        if (!pulled) {
            for (Attribute attribute : attributes) {
                for (int slot = 0; slot < attribute.slots(); slot++) {
                    int location = attribute.location + slot;
                    int kind = kinds[location];
                    if (kind == ATTRIBUTE_CONSTANT || kind < 0) {
                        continue;
                    }
                    inputs.append("  @location(").append(location).append(") a").append(location)
                            .append(": vec4<").append(inputScalar(attribute.type, kind))
                            .append(">,\n");
                }
            }
        }
        if (!inputs.isEmpty()) {
            declarations.append("struct gpu_VIn {\n").append(inputs).append("}\n");
        }
        declarations.append("struct gpu_VOut {\n  @builtin(position) ");
        if (vertex.builtin("gl_Position").invariant) {
            declarations.append("@invariant ");
        }
        declarations.append("position: vec4<f32>,\n");
        for (Slot slot : varyings) {
            declarations.append("  @location(").append(slot.location).append(") ")
                    .append(interpolation(slot.interpolation, slot.type)).append('v')
                    .append(slot.location).append(": ").append(Writer.type(slot.type))
                    .append(",\n");
        }
        if (pointCoord) {
            declarations.append("  @location(").append(pointCoordLocation)
                    .append(") pc: vec2<f32>,\n");
        }
        declarations.append("}\n");
        String signature = "@vertex fn main(@builtin(vertex_index) gpu_vi: u32, "
                + "@builtin(instance_index) gpu_ii: u32" + (inputs.isEmpty() ? ""
                : ", gpu_in: gpu_VIn") + ") -> gpu_VOut";
        String entry = writer.entry(signature, () -> {
            if (pulled) {
                writer.line("let gpu_at = gpu_locate(gpu_vi, gpu_ii);");
                writer.line(writer.name(vertex.builtin("gl_VertexID")) + " = i32(gpu_at.x);");
                writer.line(writer.name(vertex.builtin("gl_InstanceID")) + " = i32(gpu_at.y);");
                writer.line("let gpu_corner = gpu_at.z;");
            } else if (points) {
                writer.line(writer.name(vertex.builtin("gl_VertexID")) + " = i32(gpu_ii);");
                writer.line(writer.name(vertex.builtin("gl_InstanceID")) + " = 0;");
                writer.line("let gpu_corner = gpu_vi;");
            } else {
                writer.line(writer.name(vertex.builtin("gl_VertexID")) + " = i32(gpu_vi);");
                writer.line(writer.name(vertex.builtin("gl_InstanceID")) + " = i32(gpu_ii);");
            }
            writer.line(writer.name(vertex.builtin("gl_PointSize")) + " = 1.0f;");
            loadAttributes(writer, kinds, pulled ? "gpu_at.x" : null, "gpu_at.y");
            initialize(writer, vertex);
            writer.line("fn_main();");
            writer.line("var gpu_p = " + writer.name(vertex.builtin("gl_Position")) + ";");
            if (points || pulled) {
                if (pulled) {
                    writer.line("if (gpu_c.draw.x == 0u) {");
                }
                writer.line("let gpu_size = clamp(" + writer.name(vertex.builtin("gl_PointSize"))
                        + ", gpu_c.point.z, gpu_c.point.w);");
                writer.line("let gpu_cx = select(-1.0f, 1.0f, (gpu_corner & 1u) != 0u);");
                writer.line("let gpu_cy = select(-1.0f, 1.0f, gpu_corner >= 2u);");
                writer.line("gpu_p = vec4<f32>(gpu_p.xy + vec2<f32>(gpu_cx, gpu_cy) * gpu_size "
                        + "* gpu_c.point.xy * gpu_p.w, gpu_p.zw);");
                if (pointCoord) {
                    writer.line("gpu_pc = vec2<f32>(0.5f + 0.5f * gpu_cx, 0.5f - 0.5f * gpu_cy);");
                }
                if (pulled) {
                    writer.line("}");
                }
            }
            writer.line("gpu_p = vec4<f32>(gpu_p.xy * gpu_c.viewport.xy + gpu_c.viewport.zw "
                    + "* gpu_p.w, gpu_p.zw);");
            writer.line("var gpu_o: gpu_VOut;");
            // gl clip depth runs -w to w, webgpu's 0 to w; a reversed depth range flips it
            writer.line("let gpu_z = (gpu_p.z + gpu_p.w) * 0.5f;");
            writer.line("gpu_o.position = vec4<f32>(gpu_p.x, -gpu_p.y, select(gpu_z, gpu_p.w "
                    + "- gpu_z, gpu_c.depth.w != 0.0f), gpu_p.w);");
            for (Slot slot : varyings) {
                writer.line("gpu_o.v" + slot.location + " = " + "g_" + slot.root + slot.path
                        + ";");
            }
            if (pointCoord) {
                writer.line("gpu_o.pc = gpu_pc;");
            }
            writer.line("return gpu_o;");
        });
        String pointPrivate = pointCoord ? "var<private> gpu_pc: vec2<f32>;\n" : "";
        return assemble(writer, header + declarations, privates + pointPrivate, functions,
                entry);
    }

    private static String inputScalar(Type type, int kind) {
        return kind == ATTRIBUTE_SINT ? "i32" : kind == ATTRIBUTE_UINT ? "u32"
                : type.base == Type.FLOAT ? "f32" : Std140.scalar(type.base);
    }

    // copies attributes into their private variables
    private void loadAttributes(Writer writer, int[] kinds, String pulledVertex,
                                String pulledInstance) {
        for (Attribute attribute : attributes) {
            Variable variable = null;
            for (Variable input : globals(vertex, Ast.IN)) {
                if (input.name.equals(attribute.name)) {
                    variable = input;
                }
            }
            Type column = attribute.type.isMatrix() ? attribute.type.column() : attribute.type;
            List<String> columns = new ArrayList<>();
            for (int slot = 0; slot < attribute.slots(); slot++) {
                int location = attribute.location + slot;
                String raw;
                boolean integer = column.base != Type.FLOAT;
                if (pulledVertex != null) {
                    raw = integer ? "gpu_fetch_i(" + location + "u, " + pulledVertex + ", "
                            + pulledInstance + ")"
                            : "gpu_fetch_f(" + location + "u, " + pulledVertex + ", "
                            + pulledInstance + ")";
                    if (integer && column.base == Type.INT) {
                        raw = "bitcast<vec4<i32>>(" + raw + ")";
                    }
                } else if (kinds[location] == ATTRIBUTE_CONSTANT || kinds[location] < 0) {
                    String bits = "gpu_c.constants[" + location + "]";
                    raw = column.base == Type.UINT ? bits
                            : "bitcast<vec4<" + Std140.scalar(column.base) + ">>(" + bits + ")";
                } else {
                    raw = "gpu_in.a" + location;
                    String scalar = inputScalar(column, kinds[location]);
                    if (!scalar.equals(Std140.scalar(column.base))) {
                        raw = "vec4<" + Std140.scalar(column.base) + ">(" + raw + ")";
                    }
                }
                columns.add(column.rows == 4 ? raw : raw + "." + "xyzw".substring(0, column.rows));
            }
            String value = attribute.type.isMatrix()
                    ? Writer.type(attribute.type) + "(" + String.join(", ", columns) + ")"
                    : columns.get(0);
            writer.line(writer.name(variable) + " = " + value + ";");
        }
    }

    // the fragment module; kinds holds the scalar base each color target takes, or -1
    public String fragmentModule(int[] kinds) {
        Writer writer = new Writer(this, fragment, true);
        String header = header(writer, fragment);
        String privates = privates(writer, fragment);
        String functions = functions(writer, fragment);
        StringBuilder declarations = new StringBuilder("struct gpu_FIn {\n"
                + "  @builtin(position) position: vec4<f32>,\n"
                + "  @builtin(front_facing) front: bool,\n");
        for (Slot slot : varyings) {
            declarations.append("  @location(").append(slot.location).append(") ")
                    .append(interpolation(slot.interpolation, slot.type)).append('v')
                    .append(slot.location).append(": ").append(Writer.type(slot.type))
                    .append(",\n");
        }
        if (pointCoord) {
            declarations.append("  @location(").append(pointCoordLocation)
                    .append(") pc: vec2<f32>,\n");
        }
        declarations.append("}\n");
        StringBuilder results = new StringBuilder();
        List<String> writes = new ArrayList<>();
        for (Output output : outputs) {
            for (int index = 0; index < output.count; index++) {
                int location = output.location + index;
                int kind = location < kinds.length ? kinds[location] : -1;
                if (kind < 0) {
                    continue;
                }
                String scalar = Std140.scalar(kind);
                results.append("  @location(").append(location).append(") o").append(location)
                        .append(": vec4<").append(scalar).append(">,\n");
                String source = privateOutput(writer, output) + (output.count > 1
                        || output.name.equals("gl_FragData") ? "[" + index + "]" : "");
                writes.add("gpu_o.o" + location + " = " + widen(source, output.type, kind)
                        + ";");
            }
        }
        if (writesFragDepth) {
            results.append("  @builtin(frag_depth) depth: f32,\n");
            writes.add("gpu_o.depth = clamp(" + writer.name(fragment.builtin(
                    fragment.version == 300 ? "gl_FragDepth" : "gl_FragDepthEXT"))
                    + ", 0.0f, 1.0f);");
        }
        boolean returns = !results.isEmpty();
        if (returns) {
            declarations.append("struct gpu_FOut {\n").append(results).append("}\n");
        }
        String signature = "@fragment fn main(gpu_in: gpu_FIn)" + (returns ? " -> gpu_FOut" : "");
        String entry = writer.entry(signature, () -> {
            writer.line(writer.name(fragment.builtin("gl_FragCoord")) + " = gpu_in.position;");
            writer.line(writer.name(fragment.builtin("gl_FrontFacing")) + " = gpu_in.front;");
            if (pointCoord) {
                writer.line(writer.name(fragment.builtin("gl_PointCoord")) + " = gpu_in.pc;");
            }
            if (writesFragDepth) {
                writer.line(writer.name(fragment.builtin(fragment.version == 300 ? "gl_FragDepth"
                        : "gl_FragDepthEXT")) + " = gpu_in.position.z;");
            }
            for (Slot slot : varyings) {
                writer.line("g_" + slot.root + slot.path + " = gpu_in.v" + slot.location + ";");
            }
            initialize(writer, fragment);
            writer.line("fn_main();");
            if (returns) {
                writer.line("var gpu_o: gpu_FOut;");
                for (String write : writes) {
                    writer.line(write);
                }
                writer.line("return gpu_o;");
            }
        });
        return assemble(writer, header + declarations, privates, functions, entry);
    }

    private String privateOutput(Writer writer, Output output) {
        if (output.name.startsWith("gl_")) {
            return writer.name(fragment.builtin(output.name));
        }
        return "g_" + output.name;
    }

    // an output value as the vec4 a color target of the given scalar base takes
    private static String widen(String value, Type type, int base) {
        String scalar = Std140.scalar(type.base);
        String zero = Writer.scalar(type.base, 0);
        String one = Writer.scalar(type.base, 1);
        String vector = switch (type.rows) {
            case 1 -> "vec4<" + scalar + ">(" + value + ", " + zero + ", " + zero + ", " + one
                    + ")";
            case 2 -> "vec4<" + scalar + ">(" + value + ", " + zero + ", " + one + ")";
            case 3 -> "vec4<" + scalar + ">(" + value + ", " + one + ")";
            default -> value;
        };
        return type.base == base ? vector : "vec4<" + Std140.scalar(base) + ">(" + vector + ")";
    }

    // a compute module that runs the vertex shader and writes the captured varyings
    public String feedbackModule() {
        Writer writer = new Writer(this, vertex, false);
        String header = header(writer, vertex);
        String privates = privates(writer, vertex);
        String functions = functions(writer, vertex);
        StringBuilder declarations = new StringBuilder(Pull.bindings());
        int buffers = separateFeedback ? feedback.size() : 1;
        for (int buffer = 0; buffer < buffers; buffer++) {
            declarations.append("@group(0) @binding(").append(BINDING_FEEDBACK + buffer)
                    .append(") var<storage, read_write> gpu_f").append(buffer)
                    .append(": array<u32>;\n");
        }
        String signature = "@compute @workgroup_size(64) fn main(@builtin(global_invocation_id) "
                + "gpu_id: vec3<u32>)";
        String entry = writer.entry(signature, () -> {
            writer.line("let gpu_n = gpu_id.x;");
            writer.line("let gpu_count = max(gpu_c.draw.z, 1u);");
            writer.line("if (gpu_n >= gpu_c.draw.z * gpu_c.draw2.y) { return; }");
            writer.line("let gpu_vertex = gpu_c.draw.y + gpu_n % gpu_count;");
            writer.line("let gpu_instance = gpu_n / gpu_count;");
            writer.line(writer.name(vertex.builtin("gl_VertexID")) + " = i32(gpu_vertex);");
            writer.line(writer.name(vertex.builtin("gl_InstanceID")) + " = i32(gpu_instance);");
            writer.line(writer.name(vertex.builtin("gl_PointSize")) + " = 1.0f;");
            loadAttributes(writer, new int[16], "gpu_vertex", "gpu_instance");
            initialize(writer, vertex);
            writer.line("fn_main();");
            int buffer = 0;
            int word = 0;
            for (Feedback item : feedback) {
                if (separateFeedback) {
                    word = 0;
                }
                String target = "gpu_f" + buffer;
                String base = "gpu_c.feedback[" + buffer + "].x + gpu_n * gpu_c.feedback["
                        + buffer + "].y";
                String source = writer.name(item.variable) + item.path;
                for (int element = 0; element < item.size; element++) {
                    String value = item.size > 1 ? source + "[" + element + "]" : source;
                    Type type = item.type;
                    for (int column = 0; column < type.columns; column++) {
                        String vector = type.isMatrix() ? value + "[" + column + "]" : value;
                        for (int row = 0; row < type.rows; row++) {
                            String component = type.rows == 1 ? vector
                                    : vector + "." + "xyzw".charAt(row);
                            String bits = type.base == Type.UINT ? component
                                    : "bitcast<u32>(" + component + ")";
                            writer.line(target + "[" + base + " + " + word + "u] = " + bits
                                    + ";");
                            word++;
                        }
                    }
                }
                if (separateFeedback) {
                    buffer++;
                }
            }
        });
        return assemble(writer, header + declarations, privates, functions, entry);
    }

    // bytes one captured vertex takes in a feedback buffer
    public int feedbackStride(int buffer) {
        if (separateFeedback) {
            return feedback.get(buffer).components() * 4;
        }
        int components = 0;
        for (Feedback item : feedback) {
            components += item.components();
        }
        return components * 4;
    }
}
