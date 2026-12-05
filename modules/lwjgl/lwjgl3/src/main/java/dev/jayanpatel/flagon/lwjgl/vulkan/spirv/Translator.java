package dev.jayanpatel.flagon.lwjgl.vulkan.spirv;

import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module.Block;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module.EntryPoint;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module.Function;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module.Instruction;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// spir-v to wgsl for one entry point. structured control flow becomes if, switch and loop;
// every ssa value is a function variable, so scopes never matter
final class Translator {
    private static final String[] VECTOR = {"x", "y", "z", "w"};

    private final Module m;
    private final Shader.Options options;
    private EntryPoint entry;
    private final StringBuilder declarations = new StringBuilder();
    private final StringBuilder structs = new StringBuilder();
    private final StringBuilder functions = new StringBuilder();
    private final Set<Integer> declaredStructs = new HashSet<>();
    private final Map<String, String> wrappers = new LinkedHashMap<>();
    private final Map<Integer, String> exprs = new HashMap<>();
    private final Map<Integer, Ptr> pointers = new HashMap<>();
    private final Set<Integer> comparisons = new HashSet<>();
    private final Set<Long> atomicMembers = new HashSet<>();
    private final Set<Integer> atomicArrays = new HashSet<>();
    private final Set<Integer> atomicVariables = new HashSet<>();
    private final List<Shader.Resource> resources = new ArrayList<>();
    private final Set<Integer> outputs = new java.util.TreeSet<>();
    private final Set<Integer> helpers = new HashSet<>();
    private boolean usesFragCoord;
    private int fragCoord = -1;

    // per function
    private StringBuilder body;
    private Function function;
    private final Deque<Construct> constructs = new ArrayDeque<>();
    private int indent;

    private record Ptr(String expr, int pointee, int storage, int padded, boolean atomic) {
    }

    private record Construct(int merge, int continueTarget, int header, boolean loop,
                             boolean switched) {
    }

    Translator(Module module, Shader.Options options) {
        this.m = module;
        this.options = options;
    }

    Shader translate() {
        for (EntryPoint candidate : m.entryPoints) {
            if (candidate.name.equals(options.entryPoint()) && candidate.model == options.stage()) {
                entry = candidate;
            }
        }
        if (entry == null) {
            throw new ShaderException("spir-v has no " + stageName() + " entry point named "
                    + options.entryPoint());
        }
        List<Integer> reachable = reachable();
        findAtomics(reachable);
        findComparisons(reachable);
        declareGlobals(reachable);
        for (int id : reachable) {
            function(m.functions.get(id));
        }
        String wrapper = wrapper();
        StringBuilder code = new StringBuilder("diagnostic(off, derivative_uniformity);\n\n");
        for (String declaration : wrappers.values()) {
            code.append(declaration);
        }
        code.append(structs).append(declarations).append(functions).append(helperFunctions())
                .append(wrapper);
        int[] written = outputs.stream().mapToInt(Integer::intValue).toArray();
        return new Shader(code.toString(), List.copyOf(resources), written, workgroupSize());
    }

    private String stageName() {
        return switch (options.stage()) {
            case Op.VERTEX -> "vertex";
            case Op.FRAGMENT -> "fragment";
            default -> "compute";
        };
    }

    // ---- analysis

    private List<Integer> reachable() {
        List<Integer> order = new ArrayList<>();
        Deque<Integer> pending = new ArrayDeque<>(List.of(entry.function));
        while (!pending.isEmpty()) {
            int id = pending.poll();
            if (order.contains(id)) {
                continue;
            }
            order.add(id);
            for (Block block : m.functions.get(id).blocks.values()) {
                for (Instruction instruction : block.body) {
                    if (instruction.opcode == Op.FUNCTION_CALL) {
                        pending.add(instruction.word(2));
                    }
                }
            }
        }
        return order;
    }

    private void findAtomics(List<Integer> reachable) {
        Map<Integer, Instruction> chains = new HashMap<>();
        for (int id : reachable) {
            for (Block block : m.functions.get(id).blocks.values()) {
                for (Instruction instruction : block.body) {
                    if (instruction.opcode == Op.ACCESS_CHAIN
                            || instruction.opcode == Op.IN_BOUNDS_ACCESS_CHAIN) {
                        chains.put(instruction.word(1), instruction);
                    }
                }
            }
        }
        for (int id : reachable) {
            for (Block block : m.functions.get(id).blocks.values()) {
                for (Instruction instruction : block.body) {
                    int op = instruction.opcode;
                    if (op >= Op.ATOMIC_LOAD && op <= Op.ATOMIC_XOR) {
                        int pointer = op == Op.ATOMIC_STORE ? instruction.word(0)
                                : instruction.word(2);
                        markAtomic(pointer, chains);
                    }
                }
            }
        }
    }

    private void markAtomic(int pointer, Map<Integer, Instruction> chains) {
        Instruction chain = chains.get(pointer);
        if (chain == null) {
            atomicVariables.add(pointer);
            return;
        }
        int type = pointee(m.resultTypes.get(chain.word(2)));
        for (int at = 3; at < chain.count(); at++) {
            Type container = m.type(type);
            if (at == chain.count() - 1) {
                if (container.is(Op.TYPE_STRUCT)) {
                    atomicMembers.add(Module.key(type, constantInt(chain.word(at))));
                } else {
                    atomicArrays.add(type);
                }
            }
            type = element(type, chain.word(at));
        }
    }

    private void findComparisons(List<Integer> reachable) {
        Map<Integer, Integer> sources = new HashMap<>();
        for (int id : reachable) {
            for (Block block : m.functions.get(id).blocks.values()) {
                for (Instruction instruction : block.body) {
                    switch (instruction.opcode) {
                        case Op.LOAD -> sources.put(instruction.word(1), instruction.word(2));
                        case Op.SAMPLED_IMAGE -> {
                            sources.put(instruction.word(1), instruction.word(3));
                            sources.put(-instruction.word(1), instruction.word(2));
                        }
                        case Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD,
                             Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD,
                             Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD, Op.IMAGE_DREF_GATHER -> {
                            int image = instruction.word(2);
                            Integer sampler = sources.get(image);
                            while (sampler != null && sources.containsKey(sampler)) {
                                sampler = sources.get(sampler);
                            }
                            comparisons.add(sampler == null ? image : sampler);
                            Integer texture = sources.get(-image);
                            while (texture != null && sources.containsKey(texture)) {
                                texture = sources.get(texture);
                            }
                            if (texture != null) {
                                comparisons.add(texture);
                            }
                        }
                        default -> {
                        }
                    }
                }
            }
        }
    }

    // ---- types

    private int pointee(int pointerType) {
        Type type = m.type(pointerType);
        return type.is(Op.TYPE_POINTER) ? type.word(2) : pointerType;
    }

    private int element(int type, int indexId) {
        Type container = m.type(type);
        return switch (container.opcode) {
            case Op.TYPE_STRUCT -> container.word(1 + constantInt(indexId));
            case Op.TYPE_VECTOR, Op.TYPE_MATRIX, Op.TYPE_ARRAY, Op.TYPE_RUNTIME_ARRAY ->
                    container.word(1);
            default -> throw new ShaderException("spir-v indexes into a type " + container.opcode);
        };
    }

    private int elementAt(int type, int literal) {
        Type container = m.type(type);
        return container.is(Op.TYPE_STRUCT) ? container.word(1 + literal) : container.word(1);
    }

    private int scalar(int type) {
        Type t = m.type(type);
        return t.is(Op.TYPE_VECTOR) ? t.word(1) : t.is(Op.TYPE_MATRIX) ? scalar(t.word(1)) : type;
    }

    private int components(int type) {
        Type t = m.type(type);
        return t.is(Op.TYPE_VECTOR) ? t.word(2) : 1;
    }

    private boolean isFloat(int type) {
        return m.type(scalar(type)).is(Op.TYPE_FLOAT);
    }

    private boolean isSigned(int type) {
        Type t = m.type(scalar(type));
        return t.is(Op.TYPE_INT) && t.word(2) == 1;
    }

    private boolean isInt(int type) {
        return m.type(scalar(type)).is(Op.TYPE_INT);
    }

    // the same shape with a signed or unsigned scalar
    private String retyped(int type, boolean signed) {
        String scalar = signed ? "i32" : "u32";
        int count = components(type);
        return count == 1 ? scalar : "vec" + count + "<" + scalar + ">";
    }

    private String typeName(int id) {
        Type type = m.type(id);
        return switch (type.opcode) {
            case Op.TYPE_VOID -> "void";
            case Op.TYPE_BOOL -> "bool";
            case Op.TYPE_INT -> {
                if (type.word(1) != 32) {
                    throw new ShaderException("wgsl has no " + type.word(1) + "-bit integers");
                }
                yield type.word(2) == 1 ? "i32" : "u32";
            }
            case Op.TYPE_FLOAT -> {
                if (type.word(1) != 32) {
                    throw new ShaderException("this webgpu device runs only 32-bit floats");
                }
                yield "f32";
            }
            case Op.TYPE_VECTOR -> "vec" + type.word(2) + "<" + typeName(type.word(1)) + ">";
            case Op.TYPE_MATRIX -> "mat" + type.word(2) + "x" + components(type.word(1)) + "<"
                    + typeName(scalar(type.word(1))) + ">";
            case Op.TYPE_ARRAY -> "array<" + elementName(id, type.word(1)) + ", "
                    + constantInt(type.word(2)) + ">";
            case Op.TYPE_RUNTIME_ARRAY -> "array<" + elementName(id, type.word(1)) + ">";
            case Op.TYPE_STRUCT -> struct(id);
            case Op.TYPE_IMAGE -> imageType(type, false);
            case Op.TYPE_SAMPLER -> "sampler";
            default -> throw new ShaderException("wgsl has no type for spir-v type "
                    + type.opcode);
        };
    }

    private String elementName(int array, int element) {
        String name = typeName(element);
        if (atomicArrays.contains(array)) {
            return "atomic<" + name + ">";
        }
        int[] stride = m.decoration(array, Op.ARRAY_STRIDE);
        if (stride == null || stride[0] == stride(element)) {
            return name;
        }
        String wrapper = "W" + element + "_" + stride[0];
        wrappers.computeIfAbsent(wrapper, key -> "struct " + key + " { @size(" + stride[0]
                + ") v: " + name + " }\n\n");
        return wrapper;
    }

    private boolean wrapped(int array) {
        Type type = m.type(array);
        if (!type.is(Op.TYPE_ARRAY) && !type.is(Op.TYPE_RUNTIME_ARRAY)) {
            return false;
        }
        int[] stride = m.decoration(array, Op.ARRAY_STRIDE);
        return stride != null && !atomicArrays.contains(array)
                && stride[0] != stride(type.word(1));
    }

    // wgsl sizes and alignments, to match spir-v's explicit layout
    private int align(int id) {
        Type type = m.type(id);
        return switch (type.opcode) {
            case Op.TYPE_VECTOR -> type.word(2) == 2 ? 8 : 16;
            case Op.TYPE_MATRIX -> align(type.word(1));
            case Op.TYPE_ARRAY, Op.TYPE_RUNTIME_ARRAY -> wrapped(id) ? 4 : align(type.word(1));
            case Op.TYPE_STRUCT -> {
                int most = 1;
                for (int at = 1; at < type.words.length; at++) {
                    most = Math.max(most, align(type.word(at)));
                }
                yield most;
            }
            default -> 4;
        };
    }

    private int size(int id) {
        Type type = m.type(id);
        return switch (type.opcode) {
            case Op.TYPE_VECTOR -> 4 * type.word(2);
            case Op.TYPE_MATRIX -> type.word(2) * stride(type.word(1));
            case Op.TYPE_ARRAY -> {
                int[] declared = m.decoration(id, Op.ARRAY_STRIDE);
                int each = declared != null ? declared[0] : stride(type.word(1));
                yield constantInt(type.word(2)) * each;
            }
            case Op.TYPE_STRUCT -> structSize(id);
            default -> 4;
        };
    }

    private int stride(int element) {
        int alignment = align(element);
        return (size(element) + alignment - 1) / alignment * alignment;
    }

    private int structSize(int id) {
        Type type = m.type(id);
        int end = 0;
        for (int member = 0; member < type.words.length - 1; member++) {
            int[] offset = m.memberDecoration(id, member, Op.OFFSET);
            int at = offset != null ? offset[0] : roundUp(end, align(type.word(member + 1)));
            end = at + memberSize(id, member);
        }
        return roundUp(end, align(id));
    }

    private int memberSize(int struct, int member) {
        int type = m.type(struct).word(member + 1);
        int[] matrixStride = m.memberDecoration(struct, member, 7);
        if (matrixStride != null && m.type(type).is(Op.TYPE_MATRIX)) {
            return m.type(type).word(2) * matrixStride[0];
        }
        return size(type);
    }

    private static int roundUp(int value, int align) {
        return (value + align - 1) / align * align;
    }

    // a matrix whose columns sit further apart than wgsl's: its row count, else 0
    private int paddedRows(int struct, int member) {
        int type = m.type(struct).word(member + 1);
        int[] matrixStride = m.memberDecoration(struct, member, 7);
        if (matrixStride == null || !m.type(type).is(Op.TYPE_MATRIX)) {
            return 0;
        }
        if (m.memberDecoration(struct, member, Op.ROW_MAJOR) != null) {
            throw new ShaderException("wgsl has no row-major matrices");
        }
        int column = m.type(type).word(1);
        return matrixStride[0] == stride(column) ? 0 : components(column);
    }

    private String struct(int id) {
        String name = "S" + id;
        if (!declaredStructs.add(id)) {
            return name;
        }
        Type type = m.type(id);
        int count = type.words.length - 1;
        List<String> members = new ArrayList<>();
        int[] offsets = new int[count];
        boolean explicit = true;
        for (int member = 0; member < count; member++) {
            int[] offset = m.memberDecoration(id, member, Op.OFFSET);
            explicit &= offset != null;
            offsets[member] = offset == null ? 0 : offset[0];
        }
        for (int member = 0; member < count; member++) {
            int memberType = type.word(member + 1);
            int rows = paddedRows(id, member);
            String typed;
            if (rows > 0) {
                int[] matrixStride = m.memberDecoration(id, member, 7);
                typed = "array<vec" + matrixStride[0] / 4 + "<f32>, " + m.type(memberType).word(2)
                        + ">";
            } else if (atomicMembers.contains(Module.key(id, member))) {
                typed = "atomic<" + typeName(memberType) + ">";
            } else {
                typed = typeName(memberType);
            }
            String attributes = "";
            if (explicit && member + 1 < count) {
                int natural = rows > 0 ? m.type(memberType).word(2) * 16 : size(memberType);
                int room = offsets[member + 1] - offsets[member];
                if (room != natural && !m.type(memberType).is(Op.TYPE_RUNTIME_ARRAY)) {
                    attributes = "@size(" + room + ") ";
                }
            }
            if (explicit && member == 0 && offsets[0] != 0) {
                throw new ShaderException("wgsl cannot start a struct at offset " + offsets[0]);
            }
            members.add("    " + attributes + "m" + member + ": " + typed + ",\n");
        }
        StringBuilder text = new StringBuilder("struct ").append(name).append(" {\n");
        members.forEach(text::append);
        structs.append(text).append("}\n\n");
        return name;
    }

    private String imageType(Type type, boolean comparison) {
        int dim = type.word(2);
        boolean depth = type.word(3) == 1 || comparison;
        boolean arrayed = type.word(4) == 1;
        boolean multisampled = type.word(5) == 1;
        int sampled = type.word(6);
        String suffix = dimension(dim, arrayed).replace("-", "_");
        if (dim == 6) {
            return "texture_2d<" + typeName(type.word(1)) + ">";
        }
        if (sampled == 2) {
            return "texture_storage_" + suffix + "<" + storageFormat(type.word(7)) + ", "
                    + "read_write>";
        }
        if (depth) {
            return multisampled ? "texture_depth_multisampled_2d" : "texture_depth_" + suffix;
        }
        String scalar = typeName(type.word(1));
        return multisampled ? "texture_multisampled_2d<" + scalar + ">"
                : "texture_" + suffix + "<" + scalar + ">";
    }

    private static String dimension(int dim, boolean arrayed) {
        String base = switch (dim) {
            case 0 -> "1d";
            case 2 -> "3d";
            case 3 -> "cube";
            default -> "2d";
        };
        return arrayed ? base + "-array" : base;
    }

    private static String storageFormat(int format) {
        return switch (format) {
            case 1 -> "rgba32float";
            case 2 -> "rgba16float";
            case 3 -> "r32float";
            case 4 -> "rgba8unorm";
            case 5 -> "rgba8snorm";
            case 6 -> "rg32float";
            case 21 -> "rgba32sint";
            case 22 -> "rgba16sint";
            case 23 -> "rgba8sint";
            case 24 -> "r32sint";
            case 25 -> "rg32sint";
            case 30 -> "rgba32uint";
            case 31 -> "rgba16uint";
            case 32 -> "rgba8uint";
            case 33 -> "r32uint";
            case 35 -> "rg32uint";
            default -> throw new ShaderException("webgpu has no storage texture format for "
                    + "spir-v image format " + format);
        };
    }

    // ---- constants

    private int constantInt(int id) {
        Instruction constant = m.constants.get(id);
        if (constant == null) {
            throw new ShaderException("spir-v id " + id + " is not a constant");
        }
        if (constant.opcode == Op.SPEC_CONSTANT) {
            int[] spec = m.decoration(id, Op.SPEC_ID);
            if (spec != null && options.specialization().containsKey(spec[0])) {
                return options.specialization().get(spec[0]);
            }
        }
        if (constant.opcode == Op.CONSTANT_NULL) {
            return 0;
        }
        return constant.word(2);
    }

    private String constant(int id) {
        Instruction constant = m.constants.get(id);
        int type = constant.word(0);
        return switch (constant.opcode) {
            case Op.CONSTANT_TRUE -> "true";
            case Op.CONSTANT_FALSE -> "false";
            case Op.SPEC_CONSTANT_TRUE, Op.SPEC_CONSTANT_FALSE -> {
                int[] spec = m.decoration(id, Op.SPEC_ID);
                boolean value = constant.opcode == Op.SPEC_CONSTANT_TRUE;
                if (spec != null && options.specialization().containsKey(spec[0])) {
                    value = options.specialization().get(spec[0]) != 0;
                }
                yield Boolean.toString(value);
            }
            case Op.CONSTANT, Op.SPEC_CONSTANT -> literal(type, constantInt(id));
            case Op.CONSTANT_COMPOSITE, Op.SPEC_CONSTANT_COMPOSITE -> {
                List<String> parts = new ArrayList<>();
                for (int at = 2; at < constant.count(); at++) {
                    parts.add(value(constant.word(at)));
                }
                yield typeName(type) + "(" + String.join(", ", parts) + ")";
            }
            case Op.CONSTANT_NULL, Op.UNDEF -> typeName(type) + "()";
            case Op.SPEC_CONSTANT_OP -> {
                int[] words = new int[constant.count() - 1];
                words[0] = constant.word(0);
                words[1] = constant.word(1);
                System.arraycopy(constant.words, 3, words, 2, constant.count() - 3);
                yield "(" + expression(new Instruction(constant.word(2), words)) + ")";
            }
            default -> throw new ShaderException("spir-v constant op " + constant.opcode);
        };
    }

    private String literal(int type, int bits) {
        Type t = m.type(type);
        if (t.is(Op.TYPE_FLOAT)) {
            float value = Float.intBitsToFloat(bits);
            if (Float.isNaN(value) || Float.isInfinite(value)) {
                return "bitcast<f32>(" + Integer.toUnsignedString(bits) + "u)";
            }
            String text = Float.toString(value);
            return text + "f";
        }
        if (t.is(Op.TYPE_INT) && t.word(2) == 1) {
            return bits == Integer.MIN_VALUE ? "i32(-2147483648)" : bits + "i";
        }
        return Integer.toUnsignedString(bits) + "u";
    }

    // ---- values

    private String value(int id) {
        String known = exprs.get(id);
        if (known != null) {
            return known;
        }
        if (m.constants.containsKey(id)) {
            String text = constant(id);
            exprs.put(id, text);
            return text;
        }
        Ptr pointer = pointers.get(id);
        if (pointer != null) {
            return pointer.expr;
        }
        return "t" + id;
    }

    // a value as the given scalar signedness, for wgsl's stricter integer typing
    private String as(int id, boolean signed) {
        int type = m.resultTypes.get(id);
        String text = value(id);
        if (isInt(type) && isSigned(type) != signed) {
            return "bitcast<" + retyped(type, signed) + ">(" + text + ")";
        }
        return text;
    }

    private String typed(int resultType, String text, boolean signed) {
        if (isInt(resultType) && isSigned(resultType) != signed) {
            return "bitcast<" + typeName(resultType) + ">(" + text + ")";
        }
        return text;
    }

    private Ptr pointer(int id) {
        Ptr pointer = pointers.get(id);
        if (pointer == null) {
            throw new ShaderException("spir-v id " + id + " is not a pointer this translator "
                    + "knows");
        }
        return pointer;
    }

    // ---- globals

    private void declareGlobals(List<Integer> reachable) {
        Set<Integer> used = new HashSet<>();
        for (int id : reachable) {
            for (Block block : m.functions.get(id).blocks.values()) {
                for (Instruction instruction : block.body) {
                    for (int word : instruction.words) {
                        if (m.globals.containsKey(word)) {
                            used.add(word);
                        }
                    }
                }
            }
        }
        for (Instruction global : m.globals.values()) {
            int id = global.word(1);
            int storage = global.word(2);
            int type = pointee(global.word(0));
            if (storage == Op.INPUT || storage == Op.OUTPUT) {
                inputOrOutput(id, storage, type);
                continue;
            }
            if (!used.contains(id)) {
                continue;
            }
            switch (storage) {
                case Op.UNIFORM, Op.STORAGE_BUFFER, Op.PUSH_CONSTANT -> buffer(id, storage, type);
                case Op.UNIFORM_CONSTANT -> handle(id, type);
                case Op.PRIVATE, Op.WORKGROUP -> {
                    String space = storage == Op.PRIVATE ? "private" : "workgroup";
                    String typed = atomicVariables.contains(id) ? "atomic<" + typeName(type) + ">"
                            : typeName(type);
                    String init = global.count() > 3 && storage == Op.PRIVATE
                            ? " = " + value(global.word(3)) : "";
                    declarations.append("var<").append(space).append("> g").append(id)
                            .append(": ").append(typed).append(init).append(";\n\n");
                    pointers.put(id, new Ptr("g" + id, type, storage, 0,
                            atomicVariables.contains(id)));
                }
                default -> throw new ShaderException("wgsl has no storage class " + storage);
            }
        }
    }

    private void buffer(int id, int storage, int type) {
        boolean storageBuffer = storage == Op.STORAGE_BUFFER
                || m.decorated(type, Op.BUFFER_BLOCK);
        int group;
        int binding;
        String space;
        String kind;
        if (storage == Op.PUSH_CONSTANT) {
            group = options.pushGroup();
            binding = 0;
            space = "uniform";
            kind = null;
        } else {
            group = m.decoration(id, Op.DESCRIPTOR_SET)[0];
            binding = m.decoration(id, Op.BINDING)[0];
            if (storageBuffer) {
                boolean readOnly = readOnly(id, type);
                space = readOnly ? "storage, read" : "storage, read_write";
                kind = readOnly ? "read-only-storage" : "storage";
            } else {
                space = "uniform";
                kind = "uniform";
            }
            resources.add(new Shader.Resource(group, binding, kind, null, null, false, null,
                    null, false));
            binding = Shader.binding(binding);
        }
        declarations.append("@group(").append(group).append(") @binding(").append(binding)
                .append(") var<").append(space).append("> g").append(id).append(": ")
                .append(typeName(type)).append(";\n\n");
        pointers.put(id, new Ptr("g" + id, type, storage, 0, false));
    }

    private boolean readOnly(int id, int type) {
        if (m.decorated(id, Op.NON_WRITABLE)) {
            return true;
        }
        Type struct = m.type(type);
        if (!struct.is(Op.TYPE_STRUCT)) {
            return false;
        }
        for (int member = 0; member < struct.words.length - 1; member++) {
            if (m.memberDecoration(type, member, Op.NON_WRITABLE) == null) {
                return false;
            }
        }
        return true;
    }

    private void handle(int id, int type) {
        Type t = m.type(type);
        int count = 1;
        if (t.is(Op.TYPE_ARRAY)) {
            count = constantInt(t.word(2));
            if (count != 1) {
                throw new ShaderException("webgpu binds no arrays of textures or samplers");
            }
            type = t.word(1);
            t = m.type(type);
        }
        int group = m.decoration(id, Op.DESCRIPTOR_SET)[0];
        int binding = m.decoration(id, Op.BINDING)[0];
        int wgsl = Shader.binding(binding);
        boolean comparison = comparisons.contains(id);
        String prefix = "@group(" + group + ") @binding(";
        switch (t.opcode) {
            case Op.TYPE_SAMPLER -> {
                declarations.append(prefix).append(wgsl).append(") var g").append(id)
                        .append(comparison ? ": sampler_comparison;\n\n" : ": sampler;\n\n");
                resources.add(new Shader.Resource(group, binding, "sampler", null, null, false,
                        null, null, comparison));
                exprs.put(id, "g" + id);
            }
            case Op.TYPE_SAMPLED_IMAGE -> {
                Type image = m.type(t.word(1));
                declarations.append(prefix).append(wgsl).append(") var g").append(id)
                        .append(": ").append(imageType(image, comparison)).append(";\n");
                declarations.append(prefix).append(wgsl + 1).append(") var g").append(id)
                        .append("s: ").append(comparison ? "sampler_comparison" : "sampler")
                        .append(";\n\n");
                resources.add(imageResource(group, binding, "combined", image, comparison));
                exprs.put(id, "g" + id + "|g" + id + "s");
            }
            case Op.TYPE_IMAGE -> {
                boolean storage = t.word(6) == 2;
                String type2 = imageType(t, comparison);
                if (storage) {
                    String access = m.decorated(id, Op.NON_READABLE) ? "write"
                            : m.decorated(id, Op.NON_WRITABLE) ? "read" : "read_write";
                    type2 = type2.replace("read_write>", access + ">");
                    String webgpu = switch (access) {
                        case "write" -> "write-only";
                        case "read" -> "read-only";
                        default -> "read-write";
                    };
                    resources.add(new Shader.Resource(group, binding, "storage-texture", null,
                            dimension(t.word(2), t.word(4) == 1), false,
                            storageFormat(t.word(7)), webgpu, false));
                } else {
                    resources.add(imageResource(group, binding, "texture", t, comparison));
                }
                declarations.append(prefix).append(wgsl).append(") var g").append(id)
                        .append(": ").append(type2).append(";\n\n");
                exprs.put(id, "g" + id);
            }
            default -> throw new ShaderException("wgsl has no resource of spir-v type "
                    + t.opcode);
        }
    }

    private Shader.Resource imageResource(int group, int binding, String kind, Type image,
                                          boolean comparison) {
        boolean depth = image.word(3) == 1 || comparison;
        String sample = depth ? "depth" : isFloat(image.word(1)) ? "float"
                : isSigned(image.word(1)) ? "sint" : "uint";
        String dimension = image.word(2) == 6 ? "2d" : dimension(image.word(2), image.word(4) == 1);
        return new Shader.Resource(group, binding, kind, sample, dimension, image.word(5) == 1,
                null, null, comparison);
    }

    private final Map<Integer, String> interfaceNames = new LinkedHashMap<>();

    private void inputOrOutput(int id, int storage, int type) {
        String typed = typeName(type);
        declarations.append("var<private> g").append(id).append(": ").append(typed)
                .append(";\n\n");
        pointers.put(id, new Ptr("g" + id, type, storage, 0, false));
        interfaceNames.put(id, typed);
    }

    // ---- functions

    private void function(Function f) {
        function = f;
        body = new StringBuilder();
        indent = 1;
        StringBuilder head = new StringBuilder("fn f").append(f.id).append('(');
        List<String> params = new ArrayList<>();
        for (Instruction parameter : f.parameters) {
            int id = parameter.word(1);
            Type type = m.type(parameter.word(0));
            if (type.is(Op.TYPE_POINTER)) {
                String space = type.word(1) == Op.PRIVATE ? "private" : "function";
                params.add("p" + id + ": ptr<" + space + ", " + typeName(type.word(2)) + ">");
                pointers.put(id, new Ptr("(*p" + id + ")", type.word(2), type.word(1), 0, false));
            } else if (type.is(Op.TYPE_SAMPLED_IMAGE)) {
                throw new ShaderException("wgsl functions take no combined image samplers");
            } else {
                params.add("t" + id + ": " + typeName(parameter.word(0)));
                exprs.put(id, "t" + id);
            }
        }
        head.append(String.join(", ", params)).append(')');
        if (!m.type(f.resultType).is(Op.TYPE_VOID)) {
            head.append(" -> ").append(typeName(f.resultType));
        }
        head.append(" {\n");
        StringBuilder locals = new StringBuilder();
        for (Block block : f.blocks.values()) {
            for (Instruction instruction : block.body) {
                local(instruction, locals);
            }
        }
        constructs.clear();
        emit(f.entry);
        functions.append(head).append(locals).append(body);
        if (!m.type(f.resultType).is(Op.TYPE_VOID)) {
            functions.append("    return ").append(typeName(f.resultType)).append("();\n");
        }
        functions.append("}\n\n");
    }

    private void local(Instruction instruction, StringBuilder locals) {
        int op = instruction.opcode;
        if (!Op.hasResult(op) || op == Op.ACCESS_CHAIN || op == Op.IN_BOUNDS_ACCESS_CHAIN
                || op == Op.SAMPLED_IMAGE || op == Op.IMAGE) {
            return;
        }
        int id = instruction.word(1);
        int type = instruction.word(0);
        Type t = m.type(type);
        if (op == Op.VARIABLE) {
            int pointee = t.word(2);
            locals.append("    var v").append(id).append(": ").append(typeName(pointee));
            if (instruction.count() > 3) {
                locals.append(" = ").append(value(instruction.word(3)));
            }
            locals.append(";\n");
            pointers.put(id, new Ptr("v" + id, pointee, Op.FUNCTION_STORAGE, 0, false));
            return;
        }
        if (t.is(Op.TYPE_VOID) || t.is(Op.TYPE_POINTER) || t.is(Op.TYPE_IMAGE)
                || t.is(Op.TYPE_SAMPLER) || t.is(Op.TYPE_SAMPLED_IMAGE)) {
            return;
        }
        if (op == Op.LOAD && handleType(type)) {
            return;
        }
        if (op == Op.FUNCTION_PARAMETER) {
            return;
        }
        locals.append("    var t").append(id).append(": ").append(typeName(type)).append(";\n");
    }

    private boolean handleType(int type) {
        Type t = m.type(type);
        return t.is(Op.TYPE_IMAGE) || t.is(Op.TYPE_SAMPLER) || t.is(Op.TYPE_SAMPLED_IMAGE);
    }

    private void line(String text) {
        body.append("    ".repeat(indent)).append(text).append('\n');
    }

    // emits the block and what follows it, up to the innermost merge
    private void emit(int label) {
        while (true) {
            Construct innermost = constructs.peek();
            if (innermost != null && label == innermost.merge && !innermost.loop
                    && !innermost.switched) {
                return;
            }
            Block block = function.blocks.get(label);
            if (block.merge != null && block.merge.opcode == Op.LOOP_MERGE) {
                label = loop(block);
                if (label < 0) {
                    return;
                }
                continue;
            }
            for (Instruction instruction : block.body) {
                if (instruction.opcode != Op.PHI) {
                    statement(instruction);
                }
            }
            Instruction end = block.terminator;
            switch (end.opcode) {
                case Op.BRANCH -> {
                    int target = end.word(0);
                    phis(label, target);
                    if (exits(target)) {
                        return;
                    }
                    label = target;
                }
                case Op.BRANCH_CONDITIONAL -> {
                    int merge = block.merge != null ? block.merge.word(0) : -1;
                    selection(label, value(end.word(0)), end.word(1), end.word(2), merge);
                    if (merge < 0 || exits(merge)) {
                        return;
                    }
                    label = merge;
                }
                case Op.SWITCH -> {
                    int merge = block.merge.word(0);
                    switchCase(label, end, merge);
                    if (exits(merge)) {
                        return;
                    }
                    label = merge;
                }
                case Op.RETURN -> {
                    line("return;");
                    return;
                }
                case Op.RETURN_VALUE -> {
                    line("return " + value(end.word(0)) + ";");
                    return;
                }
                case Op.KILL, Op.TERMINATE_INVOCATION -> {
                    line("discard;");
                    return;
                }
                default -> {
                    return;
                }
            }
        }
    }

    // a branch that leaves the current construct: writes the jump and says so
    private boolean exits(int target) {
        for (Construct construct : constructs) {
            if (construct.loop && target == construct.header) {
                return true;
            }
            if (construct.loop && target == construct.merge) {
                line("break;");
                return true;
            }
            if (construct.loop && target == construct.continueTarget) {
                line("continue;");
                return true;
            }
            if (target == construct.merge) {
                if (construct.switched) {
                    line("break;");
                }
                return true;
            }
            if (construct.loop) {
                break;
            }
        }
        return false;
    }

    private void selection(int from, String condition, int whenTrue, int whenFalse, int merge) {
        if (merge < 0) {
            // a conditional branch with no merge: a loop exit or continue
            line("if (" + condition + ") {");
            indent++;
            branchTo(from, whenTrue);
            indent--;
            line("} else {");
            indent++;
            branchTo(from, whenFalse);
            indent--;
            line("}");
            return;
        }
        constructs.push(new Construct(merge, -1, -1, false, false));
        line("if (" + condition + ") {");
        indent++;
        branchTo(from, whenTrue);
        indent--;
        if (whenFalse != merge) {
            line("} else {");
            indent++;
            branchTo(from, whenFalse);
            indent--;
        } else if (!function.blocks.get(merge).phis.isEmpty()) {
            line("} else {");
            indent++;
            phis(from, merge);
            indent--;
        }
        line("}");
        constructs.pop();
    }

    private void branchTo(int from, int target) {
        phis(from, target);
        if (!exits(target)) {
            emit(target);
        }
    }

    private void switchCase(int from, Instruction end, int merge) {
        int selector = end.word(0);
        int type = m.resultTypes.get(selector);
        Map<Integer, List<String>> cases = new LinkedHashMap<>();
        for (int at = 2; at + 1 < end.count(); at += 2) {
            cases.computeIfAbsent(end.word(at + 1), key -> new ArrayList<>())
                    .add(literal(type, end.word(at)));
        }
        int fallback = end.word(1);
        constructs.push(new Construct(merge, -1, -1, false, true));
        line("switch (" + value(selector) + ") {");
        indent++;
        for (Map.Entry<Integer, List<String>> entry : cases.entrySet()) {
            if (entry.getKey() == fallback) {
                continue;
            }
            line("case " + String.join(", ", entry.getValue()) + ": {");
            indent++;
            branchTo(from, entry.getKey());
            indent--;
            line("}");
        }
        List<String> withDefault = cases.getOrDefault(fallback, List.of());
        line((withDefault.isEmpty() ? "" : "case " + String.join(", ", withDefault) + ", ")
                + "default: {");
        indent++;
        branchTo(from, fallback);
        indent--;
        line("}");
        indent--;
        line("}");
        constructs.pop();
    }

    // returns the label after the loop, or -1 when the loop leaves the function
    private int loop(Block header) {
        int merge = header.merge.word(0);
        int continueTarget = header.merge.word(1);
        constructs.push(new Construct(merge, continueTarget, header.label, true, false));
        line("loop {");
        indent++;
        if (continueTarget != header.label) {
            for (Instruction instruction : header.body) {
                if (instruction.opcode != Op.PHI) {
                    statement(instruction);
                }
            }
            Instruction end = header.terminator;
            if (end.opcode == Op.BRANCH) {
                branchTo(header.label, end.word(0));
            } else if (end.opcode == Op.BRANCH_CONDITIONAL) {
                String condition = value(end.word(0));
                int whenTrue = end.word(1);
                int whenFalse = end.word(2);
                if (whenFalse == merge) {
                    line("if (!(" + condition + ")) {");
                    indent++;
                    phis(header.label, merge);
                    line("break;");
                    indent--;
                    line("}");
                    branchTo(header.label, whenTrue);
                } else if (whenTrue == merge) {
                    line("if (" + condition + ") {");
                    indent++;
                    phis(header.label, merge);
                    line("break;");
                    indent--;
                    line("}");
                    branchTo(header.label, whenFalse);
                } else {
                    selection(header.label, condition, whenTrue, whenFalse, -1);
                }
            } else {
                emitTerminatorOnly(header);
            }
            line("continuing {");
            indent++;
            continuing(continueTarget, header.label, merge);
            indent--;
            line("}");
        } else {
            line("continuing {");
            indent++;
            continuing(continueTarget, header.label, merge);
            indent--;
            line("}");
        }
        indent--;
        line("}");
        constructs.pop();
        return merge;
    }

    private void emitTerminatorOnly(Block block) {
        Instruction end = block.terminator;
        switch (end.opcode) {
            case Op.RETURN -> line("return;");
            case Op.RETURN_VALUE -> line("return " + value(end.word(0)) + ";");
            case Op.KILL, Op.TERMINATE_INVOCATION -> line("discard;");
            default -> {
            }
        }
    }

    // the continue construct: blocks from its target back to the loop header
    private void continuing(int label, int header, int merge) {
        constructs.push(new Construct(header, -1, -1, false, false));
        while (true) {
            Block block = function.blocks.get(label);
            Instruction selection = block.merge != null
                    && block.merge.opcode == Op.SELECTION_MERGE ? block.merge : null;
            for (Instruction instruction : block.body) {
                if (instruction.opcode != Op.PHI) {
                    statement(instruction);
                }
            }
            Instruction end = block.terminator;
            if (end.opcode == Op.BRANCH) {
                phis(label, end.word(0));
                if (end.word(0) == header) {
                    break;
                }
                label = end.word(0);
            } else if (end.opcode == Op.BRANCH_CONDITIONAL && selection == null) {
                boolean backOnTrue = end.word(1) == header;
                int exit = backOnTrue ? end.word(2) : end.word(1);
                phis(label, header);
                phis(label, exit);
                String condition = value(end.word(0));
                line("break if " + (backOnTrue ? "!(" + condition + ")" : condition) + ";");
                break;
            } else if (end.opcode == Op.BRANCH_CONDITIONAL) {
                int innerMerge = selection.word(0);
                selection(label, value(end.word(0)), end.word(1), end.word(2), innerMerge);
                label = innerMerge;
            } else {
                break;
            }
        }
        constructs.pop();
    }

    // assigns the target's phi variables for the edge from this block
    private void phis(int from, int target) {
        Block block = function.blocks.get(target);
        if (block == null || block.phis.isEmpty()) {
            return;
        }
        List<String[]> assignments = new ArrayList<>();
        for (Instruction phi : block.phis) {
            for (int at = 2; at + 1 < phi.count(); at += 2) {
                if (phi.word(at + 1) == from) {
                    assignments.add(new String[] {"t" + phi.word(1), value(phi.word(at))});
                }
            }
        }
        if (assignments.size() == 1) {
            line(assignments.getFirst()[0] + " = " + assignments.getFirst()[1] + ";");
            return;
        }
        for (int at = 0; at < assignments.size(); at++) {
            line("let phi" + target + "_" + at + " = " + assignments.get(at)[1] + ";");
        }
        for (int at = 0; at < assignments.size(); at++) {
            line(assignments.get(at)[0] + " = phi" + target + "_" + at + ";");
        }
    }

    // ---- statements

    private void statement(Instruction instruction) {
        int op = instruction.opcode;
        switch (op) {
            case Op.VARIABLE, Op.NOP, Op.LINE, Op.NO_LINE, Op.UNDEF -> {
            }
            case Op.STORE -> {
                Ptr target = pointer(instruction.word(0));
                String stored = value(instruction.word(1));
                if (target.atomic) {
                    line("atomicStore(&" + target.expr + ", " + stored + ");");
                } else {
                    line(target.expr + " = " + stored + ";");
                }
            }
            case Op.COPY_MEMORY -> line(pointer(instruction.word(0)).expr + " = "
                    + load(pointer(instruction.word(1))) + ";");
            case Op.ACCESS_CHAIN, Op.IN_BOUNDS_ACCESS_CHAIN -> chain(instruction);
            case Op.LOAD -> {
                int id = instruction.word(1);
                if (handleType(instruction.word(0))) {
                    exprs.put(id, value(instruction.word(2)));
                } else {
                    line("t" + id + " = " + load(pointer(instruction.word(2))) + ";");
                }
            }
            case Op.SAMPLED_IMAGE -> exprs.put(instruction.word(1), value(instruction.word(2))
                    + "|" + value(instruction.word(3)));
            case Op.IMAGE -> exprs.put(instruction.word(1),
                    value(instruction.word(2)).split("\\|")[0]);
            case Op.IMAGE_WRITE -> line("textureStore(" + value(instruction.word(0)) + ", "
                    + value(instruction.word(1)) + ", " + texel(instruction.word(0),
                    instruction.word(2)) + ");");
            case Op.CONTROL_BARRIER -> {
                int semantics = constantInt(instruction.word(2));
                if ((semantics & 0x40) != 0) {
                    line("storageBarrier();");
                }
                line("workgroupBarrier();");
            }
            case Op.MEMORY_BARRIER -> line("storageBarrier();");
            case Op.ATOMIC_STORE -> line("atomicStore(&" + pointer(instruction.word(0)).expr
                    + ", " + value(instruction.word(3)) + ");");
            case Op.COMPOSITE_INSERT -> {
                int id = instruction.word(1);
                line("t" + id + " = " + value(instruction.word(3)) + ";");
                StringBuilder path = new StringBuilder("t" + id);
                int type = instruction.word(0);
                for (int at = 4; at < instruction.count(); at++) {
                    path.append(member(type, instruction.word(at)));
                    type = elementAt(type, instruction.word(at));
                }
                line(path + " = " + value(instruction.word(2)) + ";");
            }
            case Op.VECTOR_INSERT_DYNAMIC -> {
                int id = instruction.word(1);
                line("t" + id + " = " + value(instruction.word(2)) + ";");
                line("t" + id + "[" + value(instruction.word(4)) + "] = "
                        + value(instruction.word(3)) + ";");
            }
            case Op.FUNCTION_CALL -> call(instruction);
            case Op.EXT_INST -> {
                if (m.type(instruction.word(0)).is(Op.TYPE_VOID)) {
                    return;
                }
                extended(instruction);
            }
            case Op.DEMOTE_TO_HELPER_INVOCATION -> line("discard;");
            default -> {
                if (!Op.hasResult(op)) {
                    throw new ShaderException("this translator has no wgsl for spir-v op " + op);
                }
                int type = instruction.word(0);
                String text = expression(instruction);
                if (m.type(type).is(Op.TYPE_VOID)) {
                    line(text + ";");
                } else {
                    line("t" + instruction.word(1) + " = " + text + ";");
                }
            }
        }
    }

    private String load(Ptr pointer) {
        if (pointer.atomic) {
            return "atomicLoad(&" + pointer.expr + ")";
        }
        if (pointer.padded > 0) {
            Type matrix = m.type(pointer.pointee);
            if (matrix.is(Op.TYPE_MATRIX)) {
                List<String> columns = new ArrayList<>();
                for (int column = 0; column < matrix.word(2); column++) {
                    columns.add(pointer.expr + "[" + column + "]." + swizzle(pointer.padded));
                }
                return typeName(pointer.pointee) + "(" + String.join(", ", columns) + ")";
            }
            return pointer.expr + "." + swizzle(pointer.padded);
        }
        return pointer.expr;
    }

    private static String swizzle(int count) {
        return "xyzw".substring(0, count);
    }

    private String member(int type, int literal) {
        Type t = m.type(type);
        if (t.is(Op.TYPE_STRUCT)) {
            return ".m" + literal;
        }
        if (t.is(Op.TYPE_VECTOR)) {
            return "." + VECTOR[literal];
        }
        return "[" + literal + "]";
    }

    private void chain(Instruction instruction) {
        Ptr base = pointer(instruction.word(2));
        StringBuilder expr = new StringBuilder(base.expr);
        int type = base.pointee;
        int padded = base.padded;
        boolean atomic = base.atomic;
        for (int at = 3; at < instruction.count(); at++) {
            int index = instruction.word(at);
            Type container = m.type(type);
            if (container.is(Op.TYPE_STRUCT)) {
                int member = constantInt(index);
                expr.append(".m").append(member);
                padded = paddedRows(type, member);
                atomic = atomicMembers.contains(Module.key(type, member));
                type = container.word(1 + member);
                continue;
            }
            boolean constant = m.constants.containsKey(index);
            if (container.is(Op.TYPE_VECTOR) && constant && padded == 0) {
                expr.append('.').append(VECTOR[constantInt(index)]);
            } else {
                expr.append('[').append(value(index)).append(']');
            }
            if (padded > 0 && container.is(Op.TYPE_MATRIX)) {
                type = container.word(1);
                continue;
            }
            if (padded > 0 && container.is(Op.TYPE_VECTOR)) {
                padded = 0;
            }
            if (wrapped(type)) {
                expr.append(".v");
            }
            atomic = atomicArrays.contains(type);
            type = container.word(1);
        }
        pointers.put(instruction.word(1), new Ptr(expr.toString(), type, base.storage,
                padded, atomic));
    }

    private void call(Instruction instruction) {
        Function callee = m.functions.get(instruction.word(2));
        List<String> args = new ArrayList<>();
        for (int at = 3; at < instruction.count(); at++) {
            int arg = instruction.word(at);
            Ptr pointer = pointers.get(arg);
            if (pointer != null) {
                args.add(pointer.expr.startsWith("(*") ? pointer.expr.substring(2,
                        pointer.expr.length() - 1) : "&" + pointer.expr);
            } else {
                args.add(value(arg));
            }
        }
        String text = "f" + callee.id + "(" + String.join(", ", args) + ")";
        if (m.type(callee.resultType).is(Op.TYPE_VOID)) {
            line(text + ";");
        } else {
            line("t" + instruction.word(1) + " = " + text + ";");
        }
    }

    // ---- expressions

    private String expression(Instruction instruction) {
        int op = instruction.opcode;
        int type = instruction.word(0);
        String name = m.type(type).is(Op.TYPE_VOID) ? "" : typeName(type);
        return switch (op) {
            case Op.COPY_OBJECT, Op.COPY_LOGICAL -> value(instruction.word(2));
            case Op.UNDEF -> name + "()";
            case Op.COMPOSITE_CONSTRUCT -> construct(type, instruction);
            case Op.COMPOSITE_EXTRACT -> {
                StringBuilder path = new StringBuilder(value(instruction.word(2)));
                int container = m.resultTypes.get(instruction.word(2));
                for (int at = 3; at < instruction.count(); at++) {
                    path.append(member(container, instruction.word(at)));
                    container = elementAt(container, instruction.word(at));
                }
                yield path.toString();
            }
            case Op.VECTOR_EXTRACT_DYNAMIC -> value(instruction.word(2)) + "["
                    + value(instruction.word(3)) + "]";
            case Op.VECTOR_SHUFFLE -> shuffle(instruction);
            case Op.TRANSPOSE -> "transpose(" + value(instruction.word(2)) + ")";
            case Op.CONVERT_F_TO_U, Op.CONVERT_F_TO_S -> name + "(" + value(instruction.word(2))
                    + ")";
            case Op.CONVERT_S_TO_F -> name + "(" + as(instruction.word(2), true) + ")";
            case Op.CONVERT_U_TO_F -> name + "(" + as(instruction.word(2), false) + ")";
            case Op.U_CONVERT, Op.S_CONVERT -> typed(type, as(instruction.word(2),
                    op == Op.S_CONVERT), op == Op.S_CONVERT);
            case Op.F_CONVERT, Op.QUANTIZE_TO_F16 -> name + "(" + value(instruction.word(2)) + ")";
            case Op.BITCAST -> "bitcast<" + name + ">(" + value(instruction.word(2)) + ")";
            case Op.S_NEGATE -> typed(type, "-" + as(instruction.word(2), true), true);
            case Op.F_NEGATE -> "-" + value(instruction.word(2));
            case Op.F_ADD -> binary(instruction, "+");
            case Op.F_SUB -> binary(instruction, "-");
            case Op.F_MUL, Op.VECTOR_TIMES_SCALAR, Op.MATRIX_TIMES_SCALAR,
                 Op.VECTOR_TIMES_MATRIX, Op.MATRIX_TIMES_VECTOR, Op.MATRIX_TIMES_MATRIX ->
                    binary(instruction, "*");
            case Op.F_DIV -> binary(instruction, "/");
            case Op.F_REM -> binary(instruction, "%");
            case Op.F_MOD -> {
                String a = value(instruction.word(2));
                String b = value(instruction.word(3));
                yield "(" + a + " - " + b + " * floor(" + a + " / " + b + "))";
            }
            case Op.I_ADD -> integer(instruction, "+", isSigned(type));
            case Op.I_SUB -> integer(instruction, "-", isSigned(type));
            case Op.I_MUL -> integer(instruction, "*", isSigned(type));
            case Op.U_DIV -> integer(instruction, "/", false);
            case Op.S_DIV -> integer(instruction, "/", true);
            case Op.U_MOD -> integer(instruction, "%", false);
            case Op.S_REM -> integer(instruction, "%", true);
            case Op.S_MOD -> {
                String a = as(instruction.word(2), true);
                String b = as(instruction.word(3), true);
                yield typed(type, "((" + a + " % " + b + ") + " + b + ") % " + b, true);
            }
            case Op.OUTER_PRODUCT -> {
                int columns = m.type(type).word(2);
                List<String> parts = new ArrayList<>();
                for (int column = 0; column < columns; column++) {
                    parts.add(value(instruction.word(2)) + " * " + value(instruction.word(3))
                            + "." + VECTOR[column]);
                }
                yield name + "(" + String.join(", ", parts) + ")";
            }
            case Op.DOT -> "dot(" + value(instruction.word(2)) + ", "
                    + value(instruction.word(3)) + ")";
            case Op.ANY -> "any(" + value(instruction.word(2)) + ")";
            case Op.ALL -> "all(" + value(instruction.word(2)) + ")";
            case Op.IS_NAN -> "(" + value(instruction.word(2)) + " != "
                    + value(instruction.word(2)) + ")";
            case Op.IS_INF -> {
                int operand = m.resultTypes.get(instruction.word(2));
                String infinity = components(operand) == 1 ? "bitcast<f32>(0x7f800000u)"
                        : "vec" + components(operand) + "<f32>(bitcast<f32>(0x7f800000u))";
                yield "(abs(" + value(instruction.word(2)) + ") == " + infinity + ")";
            }
            case Op.LOGICAL_EQUAL -> binary(instruction, "==");
            case Op.LOGICAL_NOT_EQUAL -> binary(instruction, "!=");
            case Op.LOGICAL_OR -> binary(instruction, "|");
            case Op.LOGICAL_AND -> binary(instruction, "&");
            case Op.LOGICAL_NOT -> "!(" + value(instruction.word(2)) + ")";
            case Op.SELECT -> "select(" + value(instruction.word(4)) + ", "
                    + value(instruction.word(3)) + ", " + value(instruction.word(2)) + ")";
            case Op.I_EQUAL -> compare(instruction, "==", isSignedOperand(instruction));
            case Op.I_NOT_EQUAL -> compare(instruction, "!=", isSignedOperand(instruction));
            case Op.U_GREATER_THAN -> compare(instruction, ">", false);
            case Op.S_GREATER_THAN -> compare(instruction, ">", true);
            case Op.U_GREATER_THAN_EQUAL -> compare(instruction, ">=", false);
            case Op.S_GREATER_THAN_EQUAL -> compare(instruction, ">=", true);
            case Op.U_LESS_THAN -> compare(instruction, "<", false);
            case Op.S_LESS_THAN -> compare(instruction, "<", true);
            case Op.U_LESS_THAN_EQUAL -> compare(instruction, "<=", false);
            case Op.S_LESS_THAN_EQUAL -> compare(instruction, "<=", true);
            case Op.SHIFT_RIGHT_LOGICAL -> shift(instruction, ">>", false);
            case Op.SHIFT_RIGHT_ARITHMETIC -> shift(instruction, ">>", true);
            case Op.SHIFT_LEFT_LOGICAL -> shift(instruction, "<<", isSigned(type));
            case Op.BITWISE_OR -> integer(instruction, "|", isSigned(type));
            case Op.BITWISE_XOR -> integer(instruction, "^", isSigned(type));
            case Op.BITWISE_AND -> integer(instruction, "&", isSigned(type));
            case Op.NOT -> "~" + value(instruction.word(2));
            case Op.BIT_FIELD_INSERT -> "insertBits(" + value(instruction.word(2)) + ", "
                    + value(instruction.word(3)) + ", " + as(instruction.word(4), false) + ", "
                    + as(instruction.word(5), false) + ")";
            case Op.BIT_FIELD_S_EXTRACT, Op.BIT_FIELD_U_EXTRACT -> {
                boolean signed = op == Op.BIT_FIELD_S_EXTRACT;
                yield typed(type, "extractBits(" + as(instruction.word(2), signed) + ", "
                        + as(instruction.word(3), false) + ", "
                        + as(instruction.word(4), false) + ")", signed);
            }
            case Op.BIT_REVERSE -> "reverseBits(" + value(instruction.word(2)) + ")";
            case Op.BIT_COUNT -> typed(type, "countOneBits(" + value(instruction.word(2)) + ")",
                    isSigned(m.resultTypes.get(instruction.word(2))));
            case Op.ARRAY_LENGTH -> "arrayLength(&" + pointer(instruction.word(2)).expr + ".m"
                    + instruction.word(3) + ")";
            case Op.IS_HELPER_INVOCATION -> "false";
            default -> {
                if (op >= Op.F_ORD_EQUAL && op <= Op.F_UNORD_GREATER_THAN_EQUAL) {
                    String[] symbols = {"==", "==", "!=", "!=", "<", "<", ">", ">", "<=", "<=",
                        ">=", ">="};
                    yield binary(instruction, symbols[op - Op.F_ORD_EQUAL]);
                }
                if (op >= Op.DPDX && op <= Op.FWIDTH_COARSE) {
                    String[] functions = {"dpdx", "dpdy", "fwidth", "dpdxFine", "dpdyFine",
                        "fwidthFine", "dpdxCoarse", "dpdyCoarse", "fwidthCoarse"};
                    yield functions[op - Op.DPDX] + "(" + value(instruction.word(2)) + ")";
                }
                if (op >= Op.IMAGE_SAMPLE_IMPLICIT_LOD && op <= Op.IMAGE_DREF_GATHER
                        || op >= Op.IMAGE_QUERY_SIZE_LOD && op <= Op.IMAGE_QUERY_SAMPLES
                        || op == Op.IMAGE_READ) {
                    yield image(instruction);
                }
                if (op >= Op.ATOMIC_LOAD && op <= Op.ATOMIC_XOR) {
                    yield atomic(instruction);
                }
                throw new ShaderException("this translator has no wgsl for spir-v op " + op);
            }
        };
    }

    private boolean isSignedOperand(Instruction instruction) {
        return isSigned(m.resultTypes.get(instruction.word(2)));
    }

    private String binary(Instruction instruction, String symbol) {
        return "(" + value(instruction.word(2)) + " " + symbol + " " + value(instruction.word(3))
                + ")";
    }

    private String integer(Instruction instruction, String symbol, boolean signed) {
        return typed(instruction.word(0), "(" + as(instruction.word(2), signed) + " " + symbol
                + " " + as(instruction.word(3), signed) + ")", signed);
    }

    private String compare(Instruction instruction, String symbol, boolean signed) {
        return "(" + as(instruction.word(2), signed) + " " + symbol + " "
                + as(instruction.word(3), signed) + ")";
    }

    private String shift(Instruction instruction, String symbol, boolean signed) {
        return typed(instruction.word(0), "(" + as(instruction.word(2), signed) + " " + symbol
                + " " + as(instruction.word(3), false) + ")", signed);
    }

    private String construct(int type, Instruction instruction) {
        Type t = m.type(type);
        List<String> parts = new ArrayList<>();
        for (int at = 2; at < instruction.count(); at++) {
            parts.add(value(instruction.word(at)));
        }
        if (t.is(Op.TYPE_VECTOR) && parts.size() == 1) {
            return typeName(type) + "(" + parts.getFirst() + ")";
        }
        return typeName(type) + "(" + String.join(", ", parts) + ")";
    }

    private String shuffle(Instruction instruction) {
        int first = instruction.word(2);
        int second = instruction.word(3);
        int firstCount = components(m.resultTypes.get(first));
        List<String> parts = new ArrayList<>();
        boolean onlyFirst = true;
        boolean onlySecond = true;
        StringBuilder swizzle = new StringBuilder();
        StringBuilder swizzleSecond = new StringBuilder();
        for (int at = 4; at < instruction.count(); at++) {
            int component = instruction.word(at);
            if (component == -1) {
                component = 0;
            }
            if (component < firstCount) {
                parts.add(value(first) + "." + VECTOR[component]);
                swizzle.append(VECTOR[component]);
                onlySecond = false;
            } else {
                parts.add(value(second) + "." + VECTOR[component - firstCount]);
                swizzleSecond.append(VECTOR[component - firstCount]);
                onlyFirst = false;
            }
        }
        if (onlyFirst && parts.size() > 1) {
            return value(first) + "." + swizzle;
        }
        if (onlySecond && parts.size() > 1) {
            return value(second) + "." + swizzleSecond;
        }
        return typeName(instruction.word(0)) + "(" + String.join(", ", parts) + ")";
    }

    private String atomic(Instruction instruction) {
        int op = instruction.opcode;
        Ptr target = pointer(instruction.word(2));
        String at = "&" + target.expr;
        boolean signed = isSigned(instruction.word(0));
        return switch (op) {
            case Op.ATOMIC_LOAD -> "atomicLoad(" + at + ")";
            case Op.ATOMIC_EXCHANGE -> "atomicExchange(" + at + ", " + value(instruction.word(5))
                    + ")";
            case Op.ATOMIC_COMPARE_EXCHANGE, Op.ATOMIC_COMPARE_EXCHANGE_WEAK ->
                    "atomicCompareExchangeWeak(" + at + ", " + value(instruction.word(7)) + ", "
                            + value(instruction.word(6)) + ").old_value";
            case Op.ATOMIC_I_INCREMENT -> "atomicAdd(" + at + ", " + (signed ? "1i" : "1u") + ")";
            case Op.ATOMIC_I_DECREMENT -> "atomicSub(" + at + ", " + (signed ? "1i" : "1u") + ")";
            default -> {
                String function = switch (op) {
                    case Op.ATOMIC_I_ADD -> "atomicAdd";
                    case Op.ATOMIC_I_SUB -> "atomicSub";
                    case Op.ATOMIC_S_MIN, Op.ATOMIC_U_MIN -> "atomicMin";
                    case Op.ATOMIC_S_MAX, Op.ATOMIC_U_MAX -> "atomicMax";
                    case Op.ATOMIC_AND -> "atomicAnd";
                    case Op.ATOMIC_OR -> "atomicOr";
                    default -> "atomicXor";
                };
                yield function + "(" + at + ", " + as(instruction.word(5), signed) + ")";
            }
        };
    }

    // ---- images

    private String[] sampled(int id) {
        String text = value(id);
        String[] parts = text.split("\\|");
        return parts.length == 2 ? parts : new String[] {parts[0], null};
    }

    private Type imageOf(int id) {
        Type type = m.typeOf(id);
        return type.is(Op.TYPE_SAMPLED_IMAGE) ? m.type(type.word(1)) : type;
    }

    private String coordinates(Type image, String coordinate, int given, boolean projective) {
        int dim = image.word(2);
        boolean arrayed = image.word(4) == 1;
        int size = switch (dim) {
            case 0 -> 1;
            case 2, 3 -> 3;
            default -> 2;
        };
        String base = coordinate;
        if (projective) {
            String q = coordinate + "." + VECTOR[size];
            return "(" + coordinate + "." + swizzle(size) + " / " + q + ")";
        }
        if (!arrayed) {
            if (given > size) {
                return size == 1 ? base + ".x" : base + "." + swizzle(size);
            }
            return size == 1 ? "(" + base + ")" : base;
        }
        String coords = size == 1 ? base + ".x" : base + "." + swizzle(size);
        return coords + ", i32(" + base + "." + VECTOR[size] + ")";
    }

    private String image(Instruction instruction) {
        int op = instruction.opcode;
        int resultType = instruction.word(0);
        int source = instruction.word(2);
        Type image = imageOf(source);
        String[] pair = sampled(source);
        String texture = pair[0];
        String sampler = pair[1];
        boolean depth = image.word(3) == 1 || comparisons.contains(source);
        Map<Integer, String> operands = new HashMap<>();
        int operandStart = switch (op) {
            case Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD,
                 Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD,
                 Op.IMAGE_GATHER, Op.IMAGE_DREF_GATHER -> 5;
            default -> 4;
        };
        if (instruction.count() > operandStart) {
            int mask = instruction.word(operandStart);
            int at = operandStart + 1;
            for (int bit = 0; bit < 8; bit++) {
                if ((mask & (1 << bit)) == 0) {
                    continue;
                }
                if (bit == 2) {
                    operands.put(bit, value(instruction.word(at)) + ", "
                            + value(instruction.word(at + 1)));
                    at += 2;
                } else {
                    operands.put(bit, value(instruction.word(at)));
                    at++;
                }
            }
        }
        String offset = operands.containsKey(3) ? ", " + operands.get(3) : "";
        String coordinate = instruction.count() > 3 ? value(instruction.word(3)) : "";
        boolean projective = op >= Op.IMAGE_SAMPLE_PROJ_IMPLICIT_LOD
                && op <= Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD;
        String coords = op <= Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD
                || op == Op.IMAGE_GATHER || op == Op.IMAGE_DREF_GATHER
                ? coordinates(image, coordinate, instruction.count() > 3
                        ? components(m.resultTypes.get(instruction.word(3))) : 0, projective)
                : coordinate;
        String sample = switch (op) {
            case Op.IMAGE_SAMPLE_IMPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_IMPLICIT_LOD -> {
                if (operands.containsKey(0)) {
                    yield "textureSampleBias(" + texture + ", " + sampler + ", " + coords + ", "
                            + operands.get(0) + offset + ")";
                }
                yield "textureSample(" + texture + ", " + sampler + ", " + coords + offset + ")";
            }
            case Op.IMAGE_SAMPLE_EXPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_EXPLICIT_LOD -> {
                if (operands.containsKey(2)) {
                    yield "textureSampleGrad(" + texture + ", " + sampler + ", " + coords + ", "
                            + operands.get(2) + offset + ")";
                }
                String lod = operands.getOrDefault(1, "0.0");
                yield "textureSampleLevel(" + texture + ", " + sampler + ", " + coords + ", "
                        + (depth ? "i32(" + lod + ")" : lod) + offset + ")";
            }
            case Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD -> {
                String reference = value(instruction.word(4));
                if (projective) {
                    reference = reference + " / " + coordinate + "."
                            + VECTOR[projectiveSize(image)];
                }
                yield "textureSampleCompare(" + texture + ", " + sampler + ", " + coords + ", "
                        + reference + offset + ")";
            }
            case Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD -> {
                String reference = value(instruction.word(4));
                if (projective) {
                    reference = reference + " / " + coordinate + "."
                            + VECTOR[projectiveSize(image)];
                }
                yield "textureSampleCompareLevel(" + texture + ", " + sampler + ", " + coords
                        + ", " + reference + offset + ")";
            }
            case Op.IMAGE_GATHER -> {
                String component = depth ? "" : as(instruction.word(4), false) + ", ";
                yield "textureGather(" + component + texture + ", " + sampler + ", " + coords
                        + offset + ")";
            }
            case Op.IMAGE_DREF_GATHER -> "textureGatherCompare(" + texture + ", " + sampler + ", "
                    + coords + ", " + value(instruction.word(4)) + offset + ")";
            case Op.IMAGE_FETCH, Op.IMAGE_READ -> fetch(image, texture, coordinate, operands,
                    op == Op.IMAGE_READ);
            case Op.IMAGE_QUERY_SIZE_LOD, Op.IMAGE_QUERY_SIZE -> {
                String level = op == Op.IMAGE_QUERY_SIZE_LOD
                        ? ", " + as(instruction.word(3), false) : "";
                int count = components(resultType);
                String dimensions = "textureDimensions(" + texture + level + ")";
                boolean arrayed = image.word(4) == 1;
                int sizeCount = arrayed ? count - 1 : count;
                String sized = sizeCount == 1 ? scalarName(resultType) + "("
                        + dimensions + ")" : "vec" + sizeCount + "<" + scalarName(resultType)
                        + ">(" + dimensions + (image.word(2) == 3 ? ".xy" : "") + ")";
                if (arrayed) {
                    sized = typeName(resultType) + "(" + sized + ", " + scalarName(resultType)
                            + "(textureNumLayers(" + texture + ")))";
                }
                yield sized;
            }
            case Op.IMAGE_QUERY_LEVELS -> scalarName(resultType) + "(textureNumLevels(" + texture
                    + "))";
            case Op.IMAGE_QUERY_SAMPLES -> scalarName(resultType) + "(textureNumSamples("
                    + texture + "))";
            case Op.IMAGE_QUERY_LOD -> "vec2<f32>(0.0)";
            default -> throw new ShaderException("spir-v image op " + op);
        };
        boolean scalarResult = components(resultType) == 1;
        boolean returnsScalar = depth && (op == Op.IMAGE_SAMPLE_IMPLICIT_LOD
                || op == Op.IMAGE_SAMPLE_EXPLICIT_LOD || op == Op.IMAGE_FETCH);
        if (returnsScalar && !scalarResult) {
            return "vec4<f32>(" + sample + ")";
        }
        return sample;
    }

    private int projectiveSize(Type image) {
        return switch (image.word(2)) {
            case 0 -> 1;
            case 2, 3 -> 3;
            default -> 2;
        };
    }

    private String scalarName(int type) {
        return typeName(scalar(type));
    }

    private String fetch(Type image, String texture, String coordinate, Map<Integer, String> ops,
                         boolean read) {
        int dim = image.word(2);
        boolean arrayed = image.word(4) == 1;
        boolean multisampled = image.word(5) == 1;
        if (dim == 6) {
            usesFragCoord = true;
            return "textureLoad(" + texture + ", vec2<i32>(fragCoord.xy) + " + coordinate
                    + ", 0)";
        }
        String coords = coordinate;
        if (arrayed) {
            int size = dim == 0 ? 1 : 2;
            coords = (size == 1 ? coordinate + ".x" : coordinate + ".xy") + ", " + coordinate
                    + "." + VECTOR[size];
        }
        if (read || image.word(6) == 2) {
            return "textureLoad(" + texture + ", " + coords + ")";
        }
        String level = multisampled ? ops.getOrDefault(6, "0") : ops.getOrDefault(1, "0");
        return "textureLoad(" + texture + ", " + coords + ", " + level + ")";
    }

    private String texel(int imageId, int texelId) {
        Type image = imageOf(imageId);
        String format = storageFormat(image.word(7));
        int type = m.resultTypes.get(texelId);
        String text = value(texelId);
        int count = components(type);
        String scalar = format.endsWith("float") || format.endsWith("norm") ? "f32"
                : format.endsWith("uint") ? "u32" : "i32";
        if (count == 4) {
            return text;
        }
        String padding = count == 1 ? text + ", 0, 0, 1" : count == 2 ? text + ", 0, 1"
                : text + ", 1";
        return "vec4<" + scalar + ">(" + padding + ")";
    }

    // ---- glsl.std.450

    private void extended(Instruction instruction) {
        int id = instruction.word(1);
        int type = instruction.word(0);
        int number = instruction.word(3);
        List<String> args = new ArrayList<>();
        for (int at = 4; at < instruction.count(); at++) {
            args.add(value(instruction.word(at)));
        }
        String set = m.imports.get(instruction.word(2));
        if (set == null || !set.startsWith("GLSL.std.450")) {
            throw new ShaderException("wgsl has no extended instruction set " + set);
        }
        String result = switch (number) {
            case 35 -> {
                line("let modf" + id + " = modf(" + args.get(0) + ");");
                line(pointer(instruction.word(5)).expr + " = modf" + id + ".whole;");
                yield "modf" + id + ".fract";
            }
            case 36 -> {
                line("let modf" + id + " = modf(" + args.get(0) + ");");
                yield typeName(type) + "(modf" + id + ".fract, modf" + id + ".whole)";
            }
            case 51 -> {
                line("let frexp" + id + " = frexp(" + args.get(0) + ");");
                line(pointer(instruction.word(5)).expr + " = frexp" + id + ".exp;");
                yield "frexp" + id + ".fract";
            }
            case 52 -> {
                line("let frexp" + id + " = frexp(" + args.get(0) + ");");
                yield typeName(type) + "(frexp" + id + ".fract, frexp" + id + ".exp)";
            }
            default -> glsl(instruction, number, type, args);
        };
        line("t" + id + " = " + result + ";");
    }

    private String glsl(Instruction instruction, int number, int type, List<String> args) {
        String simple = switch (number) {
            case 1, 2 -> "round";
            case 3 -> "trunc";
            case 4, 5 -> "abs";
            case 6, 7 -> "sign";
            case 8 -> "floor";
            case 9 -> "ceil";
            case 10 -> "fract";
            case 11 -> "radians";
            case 12 -> "degrees";
            case 13 -> "sin";
            case 14 -> "cos";
            case 15 -> "tan";
            case 16 -> "asin";
            case 17 -> "acos";
            case 18 -> "atan";
            case 19 -> "sinh";
            case 20 -> "cosh";
            case 21 -> "tanh";
            case 22 -> "asinh";
            case 23 -> "acosh";
            case 24 -> "atanh";
            case 25 -> "atan2";
            case 26 -> "pow";
            case 27 -> "exp";
            case 28 -> "log";
            case 29 -> "exp2";
            case 30 -> "log2";
            case 31 -> "sqrt";
            case 32 -> "inverseSqrt";
            case 33 -> "determinant";
            case 37, 79 -> "min";
            case 40, 80 -> "max";
            case 43, 81 -> "clamp";
            case 46 -> "mix";
            case 48 -> "step";
            case 49 -> "smoothstep";
            case 50 -> "fma";
            case 53 -> "ldexp";
            case 54 -> "pack4x8snorm";
            case 55 -> "pack4x8unorm";
            case 56 -> "pack2x16snorm";
            case 57 -> "pack2x16unorm";
            case 58 -> "pack2x16float";
            case 60 -> "unpack2x16snorm";
            case 61 -> "unpack2x16unorm";
            case 62 -> "unpack2x16float";
            case 63 -> "unpack4x8snorm";
            case 64 -> "unpack4x8unorm";
            case 66 -> "length";
            case 67 -> "distance";
            case 68 -> "cross";
            case 69 -> "normalize";
            case 70 -> "faceForward";
            case 71 -> "reflect";
            case 72 -> "refract";
            default -> null;
        };
        if (simple != null) {
            return simple + "(" + String.join(", ", args) + ")";
        }
        boolean signed = switch (number) {
            case 39, 42, 45, 73, 74 -> true;
            default -> false;
        };
        List<String> converted = new ArrayList<>();
        for (int at = 4; at < instruction.count(); at++) {
            converted.add(as(instruction.word(at), signed));
        }
        String joined = String.join(", ", converted);
        return switch (number) {
            case 38, 39 -> typed(type, "min(" + joined + ")", signed);
            case 41, 42 -> typed(type, "max(" + joined + ")", signed);
            case 44, 45 -> typed(type, "clamp(" + joined + ")", signed);
            case 73 -> typed(type, "firstTrailingBit(" + joined + ")", true);
            case 74 -> typed(type, "firstLeadingBit(" + joined + ")", true);
            case 75 -> typed(type, "firstLeadingBit(" + as(instruction.word(4), false) + ")",
                    false);
            case 34 -> {
                int size = m.type(type).word(2);
                helpers.add(size);
                yield "inverse" + size + "(" + args.getFirst() + ")";
            }
            case 76, 77, 78 -> args.getFirst();
            default -> throw new ShaderException("this translator has no wgsl for glsl.std.450 "
                    + "instruction " + number);
        };
    }

    private String helperFunctions() {
        StringBuilder text = new StringBuilder();
        if (helpers.contains(2)) {
            text.append("""
                    fn inverse2(m: mat2x2<f32>) -> mat2x2<f32> {
                        let d = 1.0 / determinant(m);
                        return mat2x2<f32>(m[1][1] * d, -m[0][1] * d, -m[1][0] * d, m[0][0] * d);
                    }

                    """);
        }
        if (helpers.contains(3)) {
            text.append("""
                    fn inverse3(m: mat3x3<f32>) -> mat3x3<f32> {
                        let a = cross(m[1], m[2]);
                        let b = cross(m[2], m[0]);
                        let c = cross(m[0], m[1]);
                        let d = 1.0 / dot(m[0], a);
                        return transpose(mat3x3<f32>(a * d, b * d, c * d));
                    }

                    """);
        }
        if (helpers.contains(4)) {
            text.append("""
                    fn inverse4(m: mat4x4<f32>) -> mat4x4<f32> {
                        let a = m[0]; let b = m[1]; let c = m[2]; let e = m[3];
                        let s0 = a.x * b.y - b.x * a.y; let s1 = a.x * b.z - b.x * a.z;
                        let s2 = a.x * b.w - b.x * a.w; let s3 = a.y * b.z - b.y * a.z;
                        let s4 = a.y * b.w - b.y * a.w; let s5 = a.z * b.w - b.z * a.w;
                        let c5 = c.z * e.w - e.z * c.w; let c4 = c.y * e.w - e.y * c.w;
                        let c3 = c.y * e.z - e.y * c.z; let c2 = c.x * e.w - e.x * c.w;
                        let c1 = c.x * e.z - e.x * c.z; let c0 = c.x * e.y - e.x * c.y;
                        let d = 1.0 / (s0 * c5 - s1 * c4 + s2 * c3 + s3 * c2 - s4 * c1 + s5 * c0);
                        return mat4x4<f32>(
                    vec4<f32>(b.y * c5 - b.z * c4 + b.w * c3, -a.y * c5 + a.z * c4 - a.w * c3,
                        e.y * s5 - e.z * s4 + e.w * s3, -c.y * s5 + c.z * s4 - c.w * s3) * d,
                    vec4<f32>(-b.x * c5 + b.z * c2 - b.w * c1, a.x * c5 - a.z * c2 + a.w * c1,
                        -e.x * s5 + e.z * s2 - e.w * s1, c.x * s5 - c.z * s2 + c.w * s1) * d,
                    vec4<f32>(b.x * c4 - b.y * c2 + b.w * c0, -a.x * c4 + a.y * c2 - a.w * c0,
                        e.x * s4 - e.y * s2 + e.w * s0, -c.x * s4 + c.y * s2 - c.w * s0) * d,
                    vec4<f32>(-b.x * c3 + b.y * c1 - b.z * c0, a.x * c3 - a.y * c1 + a.z * c0,
                        -e.x * s3 + e.y * s1 - e.z * s0, c.x * s3 - c.y * s1 + c.z * s0) * d);
                    }

                    """);
        }
        return text.toString();
    }

    // ---- entry point

    private int[] workgroupSize() {
        if (entry.model != Op.GL_COMPUTE) {
            return null;
        }
        for (Instruction constant : m.constants.values()) {
            int[] builtin = m.decoration(constant.word(1), Op.BUILT_IN);
            if (builtin != null && builtin[0] == 25) {
                return new int[] {constantInt(constant.word(2)), constantInt(constant.word(3)),
                    constantInt(constant.word(4))};
            }
        }
        int[] size = entry.modes.get(Op.LOCAL_SIZE);
        if (size != null) {
            return new int[] {size[2], size[3], size[4]};
        }
        int[] ids = entry.modes.get(Op.LOCAL_SIZE_ID);
        if (ids != null) {
            return new int[] {constantInt(ids[2]), constantInt(ids[3]), constantInt(ids[4])};
        }
        return new int[] {1, 1, 1};
    }

    private String wrapper() {
        StringBuilder text = new StringBuilder();
        List<String> params = new ArrayList<>();
        List<String> loads = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        List<String> stores = new ArrayList<>();
        Set<Integer> interfaceIds = new LinkedHashSet<>();
        for (Instruction global : m.globals.values()) {
            int storage = global.word(2);
            if (storage == Op.INPUT || storage == Op.OUTPUT) {
                interfaceIds.add(global.word(1));
            }
        }
        for (int id : interfaceIds) {
            Instruction global = m.globals.get(id);
            int storage = global.word(2);
            int type = pointee(global.word(0));
            int[] builtin = m.decoration(id, Op.BUILT_IN);
            int[] location = m.decoration(id, Op.LOCATION);
            if (storage == Op.INPUT) {
                input(id, type, builtin, location, params, loads);
            } else {
                output(id, type, builtin, location, fields, stores);
            }
        }
        if (usesFragCoord && fragCoord < 0) {
            params.add("@builtin(position) fragCoord: vec4<f32>");
        }
        String stage = switch (entry.model) {
            case Op.VERTEX -> "@vertex";
            case Op.FRAGMENT -> "@fragment";
            default -> {
                int[] size = workgroupSize();
                yield "@compute @workgroup_size(" + size[0] + ", " + size[1] + ", " + size[2]
                        + ")";
            }
        };
        if (!fields.isEmpty()) {
            text.append("struct Outputs {\n");
            fields.forEach(field -> text.append("    ").append(field).append(",\n"));
            text.append("}\n\n");
        }
        text.append(stage).append("\nfn main(").append(String.join(", ", params)).append(")");
        if (!fields.isEmpty()) {
            text.append(" -> Outputs");
        }
        text.append(" {\n");
        loads.forEach(load -> text.append("    ").append(load).append('\n'));
        text.append("    f").append(entry.function).append("();\n");
        if (!fields.isEmpty()) {
            text.append("    var outputs: Outputs;\n");
            stores.forEach(store -> text.append("    ").append(store).append('\n'));
            text.append("    return outputs;\n");
        }
        text.append("}\n");
        return text.toString();
    }

    private void input(int id, int type, int[] builtin, int[] location, List<String> params,
                       List<String> loads) {
        String name = "i" + id;
        if (builtin != null) {
            String wgsl;
            String wgslType;
            switch (builtin[0]) {
                case 42, 5 -> {
                    wgsl = "vertex_index";
                    wgslType = "u32";
                }
                case 43, 6 -> {
                    wgsl = "instance_index";
                    wgslType = "u32";
                }
                case 15 -> {
                    wgsl = "position";
                    wgslType = "vec4<f32>";
                    fragCoord = id;
                }
                case 17 -> {
                    wgsl = "front_facing";
                    wgslType = "bool";
                }
                case 18 -> {
                    wgsl = "sample_index";
                    wgslType = "u32";
                }
                case 20 -> {
                    wgsl = "sample_mask";
                    wgslType = "u32";
                }
                case 24 -> {
                    wgsl = "num_workgroups";
                    wgslType = "vec3<u32>";
                }
                case 26 -> {
                    wgsl = "workgroup_id";
                    wgslType = "vec3<u32>";
                }
                case 27 -> {
                    wgsl = "local_invocation_id";
                    wgslType = "vec3<u32>";
                }
                case 28 -> {
                    wgsl = "global_invocation_id";
                    wgslType = "vec3<u32>";
                }
                case 29 -> {
                    wgsl = "local_invocation_index";
                    wgslType = "u32";
                }
                case 16 -> {
                    loads.add("g" + id + " = vec2<f32>(0.5);");
                    return;
                }
                default -> {
                    return;
                }
            }
            if (builtin[0] == 15) {
                name = "fragCoord";
            }
            params.add("@builtin(" + wgsl + ") " + name + ": " + wgslType);
            String target = typeName(type);
            String loaded = target.equals(wgslType) ? name
                    : target.startsWith("vec") || target.equals("i32") || target.equals("u32")
                    ? "bitcast<" + target + ">(" + name + ")" : target + "(" + name + ")";
            if (builtin[0] == 18 || builtin[0] == 20) {
                loaded = target.equals("i32") ? "bitcast<i32>(" + name + ")" : loaded;
            }
            loads.add("g" + id + " = " + loaded + ";");
            return;
        }
        if (location == null) {
            return;
        }
        params.add("@location(" + location[0] + ")" + interpolation(id, type) + " " + name + ": "
                + typeName(type));
        loads.add("g" + id + " = " + name + ";");
    }

    private String interpolation(int id, int type) {
        if (m.decorated(id, Op.FLAT) || isInt(type)) {
            return " @interpolate(flat)";
        }
        String sampling = m.decorated(id, Op.CENTROID) ? ", centroid"
                : m.decorated(id, Op.SAMPLE) ? ", sample" : "";
        if (m.decorated(id, Op.NO_PERSPECTIVE)) {
            return " @interpolate(linear" + sampling + ")";
        }
        return sampling.isEmpty() ? "" : " @interpolate(perspective" + sampling + ")";
    }

    private void output(int id, int type, int[] builtin, int[] location, List<String> fields,
                        List<String> stores) {
        if (builtin != null) {
            builtinOutput(builtin[0], "g" + id, type, fields, stores);
            return;
        }
        Type t = m.type(type);
        if (t.is(Op.TYPE_STRUCT)) {
            for (int member = 0; member < t.words.length - 1; member++) {
                int[] memberBuiltin = m.memberDecoration(type, member, Op.BUILT_IN);
                if (memberBuiltin != null) {
                    builtinOutput(memberBuiltin[0], "g" + id + ".m" + member, t.word(member + 1),
                            fields, stores);
                }
            }
            return;
        }
        if (location == null) {
            return;
        }
        outputs.add(location[0]);
        String interpolation = entry.model == Op.VERTEX ? interpolation(id, type) : "";
        fields.add("@location(" + location[0] + ")" + interpolation + " o" + id + ": "
                + typeName(type));
        stores.add("outputs.o" + id + " = g" + id + ";");
    }

    private void builtinOutput(int builtin, String source, int type, List<String> fields,
                               List<String> stores) {
        switch (builtin) {
            case 0 -> {
                fields.add("@builtin(position) position: vec4<f32>");
                stores.add(options.flipY()
                        ? "outputs.position = vec4<f32>(" + source + ".x, -" + source + ".y, "
                                + source
                                + ".z, " + source + ".w);"
                        : "outputs.position = " + source + ";");
            }
            case 22 -> {
                fields.add("@builtin(frag_depth) depth: f32");
                stores.add("outputs.depth = " + source + ";");
            }
            case 20 -> {
                fields.add("@builtin(sample_mask) mask: u32");
                stores.add("outputs.mask = bitcast<u32>(" + source + "[0]);");
            }
            default -> {
            }
        }
    }
}
