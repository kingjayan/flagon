package dev.jayanpatel.flagon.lwjgl.spirv;

import dev.jayanpatel.flagon.lwjgl.spirv.Module.Block;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.EntryPoint;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.Function;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.Instruction;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntFunction;

// spir-v to glsl 330 for one entry point. every ssa value is a function variable; a loop runs
// its continue block at the top behind a flag, so continue needs no copies. varyings carry no
// locations: stages link by name
public final class Decompiler {
    private static final String[] VECTOR = {"x", "y", "z", "w"};
    private static final Set<String> KEYWORDS = Set.of(("attribute const uniform varying layout "
            + "centroid flat smooth noperspective break continue do for while switch case default "
            + "if else in out inout float int void bool true false invariant discard return mat2 "
            + "mat3 mat4 vec2 vec3 vec4 ivec2 ivec3 ivec4 bvec2 bvec3 bvec4 uint uvec2 uvec3 uvec4 "
            + "lowp mediump highp precision struct main input output sample filter common "
            + "partition active resource texture").split(" "));

    public record Options(int version, boolean zeroInitialize) {
    }

    private final Module m;
    private final Options options;
    private EntryPoint entry;
    private final StringBuilder structs = new StringBuilder();
    private final StringBuilder constants = new StringBuilder();
    private final StringBuilder globals = new StringBuilder();
    private final StringBuilder functions = new StringBuilder();
    private final Map<Integer, String> names = new HashMap<>();
    private final Set<String> used = new HashSet<>();
    private final Set<Integer> declaredStructs = new HashSet<>();
    private final Set<Integer> hoisted = new HashSet<>();
    private final Map<Integer, String> exprs = new HashMap<>();
    private final Map<Integer, Integer> builtInBlocks = new HashMap<>();

    // per function
    private Function function;
    private StringBuilder body;
    private StringBuilder locals;
    private int indent;
    private final Deque<Construct> constructs = new ArrayDeque<>();

    private record Construct(int merge, int continueTarget, int header, boolean loop,
                             boolean switched) {
    }

    public Decompiler(Module module, Options options) {
        this.m = module;
        this.options = options;
    }

    public String decompile(String entryPoint, int model) {
        for (EntryPoint candidate : m.entryPoints) {
            if (candidate.name.equals(entryPoint) && candidate.model == model) {
                entry = candidate;
            }
        }
        if (entry == null) {
            throw new ShaderException("spir-v has no entry point " + entryPoint + " for model "
                    + model);
        }
        if (model != Op.VERTEX && model != Op.FRAGMENT) {
            throw new ShaderException("glsl " + options.version()
                    + " has only vertex and fragment shaders");
        }
        reserveNames();
        declareGlobals();
        List<Integer> reachable = reachable();
        StringBuilder prototypes = new StringBuilder();
        for (int at = reachable.size() - 1; at >= 0; at--) {
            Function f = m.functions.get(reachable.get(at));
            String head = signature(f);
            if (f.id != entry.function) {
                prototypes.append(head).append(";\n");
            }
            function(f, head);
        }
        StringBuilder code = new StringBuilder("#version ").append(options.version())
                .append("\n\n");
        for (StringBuilder part : List.of(structs, constants, globals, prototypes)) {
            if (!part.isEmpty()) {
                code.append(part).append('\n');
            }
        }
        return code.append(functions).toString();
    }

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

    // ---- names

    // interface and resource names first, so renames survive as given
    private void reserveNames() {
        for (Instruction variable : new TreeMap<>(m.globals).values()) {
            int storage = variable.word(2);
            int pointee = m.type(variable.word(0)).word(2);
            int base = element(pointee);
            if ((storage == Op.UNIFORM || storage == Op.PUSH_CONSTANT)
                    && m.type(base).is(Op.TYPE_STRUCT)) {
                name(base);
            }
            name(variable.word(1));
        }
        names.put(entry.function, "main");
        used.add("main");
    }

    private String name(int id) {
        String chosen = names.get(id);
        if (chosen != null) {
            return chosen;
        }
        chosen = identifier(m.names.get(id));
        if (chosen.isEmpty()) {
            chosen = "_" + id;
        }
        if (used.contains(chosen)) {
            chosen = chosen + "_" + id;
        }
        used.add(chosen);
        names.put(id, chosen);
        return chosen;
    }

    private static String identifier(String raw) {
        if (raw == null) {
            return "";
        }
        int paren = raw.indexOf('(');
        String text = paren >= 0 ? raw.substring(0, paren) : raw;
        StringBuilder clean = new StringBuilder();
        for (int at = 0; at < text.length(); at++) {
            char c = text.charAt(at);
            boolean letter = c == '_' || c < 128 && Character.isLetterOrDigit(c);
            boolean doubled = c == '_' && !clean.isEmpty()
                    && clean.charAt(clean.length() - 1) == '_';
            if (letter && !doubled) {
                clean.append(c);
            }
        }
        String name = clean.toString();
        if (name.isEmpty()) {
            return "";
        }
        if (Character.isDigit(name.charAt(0)) || name.startsWith("gl_")
                || KEYWORDS.contains(name)) {
            return "_" + name;
        }
        return name;
    }

    private String memberName(int struct, int member) {
        String name = identifier(m.memberNames.get(Module.key(struct, member)));
        if (name.isEmpty()) {
            return "_m" + member;
        }
        for (int other = 0; other < member; other++) {
            if (name.equals(identifier(m.memberNames.get(Module.key(struct, other))))) {
                return name + "_" + member;
            }
        }
        return name;
    }

    // ---- types

    private int element(int type) {
        Type t = m.type(type);
        while (t.is(Op.TYPE_ARRAY) || t.is(Op.TYPE_RUNTIME_ARRAY)) {
            type = t.word(1);
            t = m.type(type);
        }
        return type;
    }

    private int component(int type) {
        Type t = m.type(type);
        while (t.is(Op.TYPE_VECTOR) || t.is(Op.TYPE_MATRIX)) {
            type = t.word(1);
            t = m.type(type);
        }
        return type;
    }

    private int components(int type) {
        Type t = m.type(type);
        return t.is(Op.TYPE_VECTOR) ? t.word(2) : 1;
    }

    private boolean isInt(int type) {
        return m.type(component(type)).is(Op.TYPE_INT);
    }

    private boolean isSigned(int type) {
        Type t = m.type(component(type));
        return t.is(Op.TYPE_INT) && t.word(2) != 0;
    }

    private boolean isFloat(int type) {
        return m.type(component(type)).is(Op.TYPE_FLOAT);
    }

    private boolean isVector(int type) {
        return m.type(type).is(Op.TYPE_VECTOR);
    }

    private int typeOf(int id) {
        Integer type = m.resultTypes.get(id);
        if (type == null) {
            throw new ShaderException("spir-v id " + id + " has no type");
        }
        return type;
    }

    private int pointee(int pointer) {
        return m.type(typeOf(pointer)).word(2);
    }

    private static String intName(int count, boolean signed) {
        if (count == 1) {
            return signed ? "int" : "uint";
        }
        return (signed ? "ivec" : "uvec") + count;
    }

    private String typeName(int type) {
        Type t = m.type(type);
        return switch (t.opcode) {
            case Op.TYPE_VOID -> "void";
            case Op.TYPE_BOOL -> "bool";
            case Op.TYPE_INT -> {
                if (t.word(1) != 32) {
                    throw new ShaderException("glsl has no " + t.word(1) + "-bit integers");
                }
                yield t.word(2) != 0 ? "int" : "uint";
            }
            case Op.TYPE_FLOAT -> {
                if (t.word(1) != 32) {
                    throw new ShaderException("glsl " + options.version() + " has no "
                            + t.word(1) + "-bit floats");
                }
                yield "float";
            }
            case Op.TYPE_VECTOR -> {
                Type scalar = m.type(t.word(1));
                String prefix = scalar.is(Op.TYPE_BOOL) ? "b" : scalar.is(Op.TYPE_INT)
                        ? scalar.word(2) != 0 ? "i" : "u" : "";
                typeName(t.word(1));
                yield prefix + "vec" + t.word(2);
            }
            case Op.TYPE_MATRIX -> {
                int columns = t.word(2);
                int rows = m.type(t.word(1)).word(2);
                typeName(t.word(1));
                yield columns == rows ? "mat" + columns : "mat" + columns + "x" + rows;
            }
            case Op.TYPE_ARRAY -> {
                if (m.type(t.word(1)).is(Op.TYPE_ARRAY)) {
                    throw new ShaderException("glsl " + options.version()
                            + " has no arrays of arrays");
                }
                yield typeName(t.word(1)) + "[" + arrayLength(t) + "]";
            }
            case Op.TYPE_STRUCT -> struct(type);
            case Op.TYPE_SAMPLED_IMAGE -> sampler(m.type(t.word(1)));
            case Op.TYPE_IMAGE -> throw new ShaderException(t.word(6) == 2
                    ? "glsl " + options.version() + " has no storage images"
                    : "glsl " + options.version() + " has no separate images; combine them "
                    + "with their samplers");
            case Op.TYPE_SAMPLER -> throw new ShaderException("glsl " + options.version()
                    + " has no separate samplers; combine them with their images");
            case Op.TYPE_POINTER -> typeName(t.word(2));
            default -> throw new ShaderException("glsl has no type for spir-v op " + t.opcode);
        };
    }

    private int arrayLength(Type array) {
        return constantInt(array.word(2));
    }

    // a declarator: arrays put their length after the name
    private String declaration(int type, String name) {
        Type t = m.type(type);
        if (t.is(Op.TYPE_ARRAY)) {
            return typeName(t.word(1)) + " " + name + "[" + arrayLength(t) + "]";
        }
        if (t.is(Op.TYPE_RUNTIME_ARRAY)) {
            return typeName(t.word(1)) + " " + name + "[]";
        }
        return typeName(type) + " " + name;
    }

    private String sampler(Type image) {
        Type sampled = m.type(image.word(1));
        String prefix = sampled.is(Op.TYPE_INT) ? sampled.word(2) != 0 ? "i" : "u" : "";
        String dim = switch (image.word(2)) {
            case 0 -> "1D";
            case 1 -> "2D";
            case 2 -> "3D";
            case 3 -> "Cube";
            case 4 -> "2DRect";
            case 5 -> "Buffer";
            default -> throw new ShaderException("glsl has no sampler of dimension "
                    + image.word(2));
        };
        return prefix + "sampler" + dim + (image.word(5) != 0 ? "MS" : "")
                + (image.word(4) != 0 ? "Array" : "") + (image.word(3) == 1 ? "Shadow" : "");
    }

    private String struct(int type) {
        if (declaredStructs.add(type)) {
            String members = members(type);
            structs.append("struct ").append(name(type)).append("\n{\n").append(members)
                    .append("};\n\n");
        }
        return name(type);
    }

    private String members(int struct) {
        Type t = m.type(struct);
        StringBuilder members = new StringBuilder();
        for (int member = 0; member + 1 < t.words.length; member++) {
            int type = t.word(member + 1);
            members.append("    ");
            if (m.memberDecoration(struct, member, Op.ROW_MAJOR) != null
                    && m.type(element(type)).is(Op.TYPE_MATRIX)) {
                members.append("layout(row_major) ");
            }
            members.append(declaration(type, memberName(struct, member))).append(";\n");
        }
        return members.toString();
    }

    // ---- std140

    private record Layout(int align, int size) {
    }

    private Layout std140(int type, boolean rowMajor) {
        Type t = m.type(type);
        return switch (t.opcode) {
            case Op.TYPE_VECTOR -> new Layout(t.word(2) == 2 ? 8 : 16, 4 * t.word(2));
            case Op.TYPE_MATRIX -> {
                int columns = t.word(2);
                int rows = m.type(t.word(1)).word(2);
                yield new Layout(16, 16 * (rowMajor ? rows : columns));
            }
            case Op.TYPE_ARRAY -> {
                Layout inner = std140(t.word(1), rowMajor);
                yield new Layout(roundUp(inner.align, 16), roundUp(inner.size, 16)
                        * arrayLength(t));
            }
            case Op.TYPE_STRUCT -> {
                int align = 16;
                int end = 0;
                for (int member = 0; member + 1 < t.words.length; member++) {
                    Layout inner = std140(t.word(member + 1),
                            m.memberDecoration(type, member, Op.ROW_MAJOR) != null);
                    align = Math.max(align, inner.align);
                    end = roundUp(end, inner.align) + inner.size;
                }
                yield new Layout(align, roundUp(end, 16));
            }
            default -> new Layout(4, 4);
        };
    }

    private static int roundUp(int value, int to) {
        return (value + to - 1) / to * to;
    }

    // spir-v offsets and strides must be the ones std140 gives
    private void checkStd140(int struct, String block) {
        Type t = m.type(struct);
        int end = 0;
        for (int member = 0; member + 1 < t.words.length; member++) {
            int type = t.word(member + 1);
            boolean rowMajor = m.memberDecoration(struct, member, Op.ROW_MAJOR) != null;
            Layout layout = std140(type, rowMajor);
            int offset = roundUp(end, layout.align);
            int[] declared = m.memberDecoration(struct, member, Op.OFFSET);
            if (declared != null && declared[0] != offset) {
                throw new ShaderException("uniform block " + block + " has member "
                        + memberName(struct, member) + " at offset " + declared[0]
                        + "; std140 puts it at " + offset);
            }
            int[] stride = m.decoration(type, Op.ARRAY_STRIDE);
            if (stride != null && stride[0] != layout.size / arrayLength(m.type(type))) {
                throw new ShaderException("uniform block " + block + " has member "
                        + memberName(struct, member) + " with array stride " + stride[0]
                        + "; std140 needs " + layout.size / arrayLength(m.type(type)));
            }
            if (m.type(element(type)).is(Op.TYPE_STRUCT)) {
                checkStd140(element(type), block);
            }
            end = offset + layout.size;
        }
    }

    // ---- constants

    private String constant(int id) {
        Instruction c = m.constants.get(id);
        int type = c.word(0);
        return switch (c.opcode) {
            case Op.CONSTANT_TRUE, Op.SPEC_CONSTANT_TRUE -> "true";
            case Op.CONSTANT_FALSE, Op.SPEC_CONSTANT_FALSE -> "false";
            case Op.CONSTANT, Op.SPEC_CONSTANT -> scalar(type, c.word(2));
            case Op.CONSTANT_COMPOSITE, Op.SPEC_CONSTANT_COMPOSITE -> {
                List<String> parts = new ArrayList<>();
                for (int at = 2; at < c.count(); at++) {
                    parts.add(value(c.word(at)));
                }
                yield composite(id, type, typeName(type) + "(" + String.join(", ", parts)
                        + ")");
            }
            case Op.CONSTANT_NULL, Op.UNDEF -> composite(id, type, zero(type));
            default -> throw new ShaderException("glsl has no spec constant ops");
        };
    }

    // arrays and structs become named constants
    private String composite(int id, int type, String text) {
        Type t = m.type(type);
        if (!t.is(Op.TYPE_ARRAY) && !t.is(Op.TYPE_STRUCT)) {
            return text;
        }
        if (hoisted.add(id)) {
            constants.append("const ").append(declaration(type, name(id))).append(" = ")
                    .append(text).append(";\n");
        }
        return name(id);
    }

    private String scalar(int type, int bits) {
        Type t = m.type(type);
        if (t.is(Op.TYPE_FLOAT)) {
            float value = Float.intBitsToFloat(bits);
            if (Float.isNaN(value) || Float.isInfinite(value)) {
                return "uintBitsToFloat(0x" + Integer.toHexString(bits) + "u)";
            }
            return Float.toString(value);
        }
        if (t.is(Op.TYPE_BOOL)) {
            return bits != 0 ? "true" : "false";
        }
        if (t.word(2) == 0) {
            return Integer.toUnsignedString(bits) + "u";
        }
        return bits == Integer.MIN_VALUE ? "(-2147483647 - 1)" : Integer.toString(bits);
    }

    private String zero(int type) {
        Type t = m.type(type);
        return switch (t.opcode) {
            case Op.TYPE_BOOL -> "false";
            case Op.TYPE_INT, Op.TYPE_FLOAT -> scalar(type, 0);
            case Op.TYPE_VECTOR, Op.TYPE_MATRIX -> typeName(type) + "(" + zero(component(type))
                    + ")";
            case Op.TYPE_ARRAY -> {
                List<String> parts = new ArrayList<>();
                for (int at = 0; at < arrayLength(t); at++) {
                    parts.add(zero(t.word(1)));
                }
                yield typeName(type) + "(" + String.join(", ", parts) + ")";
            }
            case Op.TYPE_STRUCT -> {
                List<String> parts = new ArrayList<>();
                for (int member = 1; member < t.words.length; member++) {
                    parts.add(zero(t.word(member)));
                }
                yield typeName(type) + "(" + String.join(", ", parts) + ")";
            }
            default -> throw new ShaderException("glsl has no zero for spir-v type op "
                    + t.opcode);
        };
    }

    private int constantInt(int id) {
        Instruction c = m.constants.get(id);
        if (c == null || c.opcode != Op.CONSTANT && c.opcode != Op.SPEC_CONSTANT) {
            throw new ShaderException("spir-v id " + id + " is not an integer constant");
        }
        return c.word(2);
    }

    private String value(int id) {
        String expr = exprs.get(id);
        if (expr != null) {
            return expr;
        }
        if (m.constants.containsKey(id)) {
            return constant(id);
        }
        return name(id);
    }

    // ---- globals

    private void declareGlobals() {
        StringBuilder invariants = new StringBuilder();
        for (Instruction variable : new TreeMap<>(m.globals).values()) {
            int id = variable.word(1);
            int storage = variable.word(2);
            int pointee = m.type(variable.word(0)).word(2);
            switch (storage) {
                case Op.INPUT, Op.OUTPUT -> {
                    int[] builtIn = m.decoration(id, Op.BUILT_IN);
                    if (builtIn != null) {
                        exprs.put(id, builtIn(builtIn[0]));
                        if (m.decorated(id, Op.INVARIANT)) {
                            invariants.append("invariant ").append(builtIn(builtIn[0]))
                                    .append(";\n");
                        }
                    } else if (builtInBlock(pointee)) {
                        builtInBlocks.put(id, pointee);
                        Type block = m.type(pointee);
                        for (int member = 0; member + 1 < block.words.length; member++) {
                            if (m.memberDecoration(pointee, member, Op.INVARIANT) != null) {
                                invariants.append("invariant ").append(builtIn(
                                        m.memberDecoration(pointee, member, Op.BUILT_IN)[0]))
                                        .append(";\n");
                            }
                        }
                    } else if (inInterface(id)) {
                        globals.append(stageVariable(id, storage, pointee));
                    }
                }
                case Op.UNIFORM, Op.PUSH_CONSTANT -> uniformBlock(id, storage, pointee);
                case Op.STORAGE_BUFFER -> throw new ShaderException("glsl "
                        + options.version() + " has no storage buffers");
                case Op.UNIFORM_CONSTANT -> globals.append("uniform ")
                        .append(declaration(pointee, name(id))).append(";\n");
                case Op.PRIVATE -> {
                    globals.append(declaration(pointee, name(id)));
                    if (variable.count() > 3) {
                        globals.append(" = ").append(value(variable.word(3)));
                    } else if (options.zeroInitialize()) {
                        globals.append(" = ").append(zero(pointee));
                    }
                    globals.append(";\n");
                }
                default -> throw new ShaderException("glsl " + options.version()
                        + " has no variables in spir-v storage class " + storage);
            }
        }
        globals.append(invariants);
    }

    private boolean builtInBlock(int type) {
        Type t = m.type(type);
        if (!t.is(Op.TYPE_STRUCT)) {
            return false;
        }
        for (int member = 0; member + 1 < t.words.length; member++) {
            if (m.memberDecoration(type, member, Op.BUILT_IN) != null) {
                return true;
            }
        }
        return false;
    }

    private boolean inInterface(int id) {
        for (int candidate : entry.interfaces) {
            if (candidate == id) {
                return true;
            }
        }
        return false;
    }

    private String stageVariable(int id, int storage, int pointee) {
        if (m.type(element(pointee)).is(Op.TYPE_STRUCT) && m.decorated(element(pointee),
                Op.BLOCK)) {
            throw new ShaderException("glsl es has no interface blocks; " + name(id)
                    + " is one");
        }
        boolean input = storage == Op.INPUT;
        boolean varying = input ? entry.model == Op.FRAGMENT : entry.model == Op.VERTEX;
        StringBuilder line = new StringBuilder();
        int[] location = m.decoration(id, Op.LOCATION);
        if (!varying && location != null) {
            line.append("layout(location = ").append(location[0]).append(") ");
        }
        if (varying) {
            if (m.decorated(id, Op.FLAT) || isInt(element(pointee))) {
                line.append("flat ");
            } else if (m.decorated(id, Op.NO_PERSPECTIVE)) {
                line.append("noperspective ");
            }
            if (m.decorated(id, Op.CENTROID)) {
                line.append("centroid ");
            }
        }
        return line.append(input ? "in " : "out ").append(declaration(pointee, name(id)))
                .append(";\n").toString();
    }

    private void uniformBlock(int id, int storage, int pointee) {
        int struct = element(pointee);
        if (m.decorated(struct, Op.BUFFER_BLOCK)) {
            throw new ShaderException("glsl " + options.version() + " has no storage buffers");
        }
        if (storage == Op.UNIFORM && !m.decorated(struct, Op.BLOCK)) {
            throw new ShaderException("uniform " + name(id) + " is not a block");
        }
        String block = name(struct);
        checkStd140(struct, block);
        String members = members(struct);
        Type t = m.type(pointee);
        String instance = name(id) + (t.is(Op.TYPE_ARRAY) ? "[" + arrayLength(t) + "]" : "");
        globals.append("layout(std140) uniform ").append(block).append("\n{\n").append(members)
                .append("} ").append(instance).append(";\n\n");
    }

    private String builtIn(int builtIn) {
        return switch (builtIn) {
            case Op.POSITION -> "gl_Position";
            case Op.POINT_SIZE -> "gl_PointSize";
            case Op.CLIP_DISTANCE -> "gl_ClipDistance";
            case Op.VERTEX_ID, Op.VERTEX_INDEX -> "gl_VertexID";
            case Op.INSTANCE_ID, Op.INSTANCE_INDEX -> "gl_InstanceID";
            case Op.PRIMITIVE_ID -> "gl_PrimitiveID";
            case Op.FRAG_COORD -> "gl_FragCoord";
            case Op.POINT_COORD -> "gl_PointCoord";
            case Op.FRONT_FACING -> "gl_FrontFacing";
            case Op.SAMPLE_ID -> "gl_SampleID";
            case Op.FRAG_DEPTH -> "gl_FragDepth";
            default -> throw new ShaderException("glsl " + options.version()
                    + " has no built-in " + builtIn);
        };
    }

    // ---- functions

    private String signature(Function f) {
        StringBuilder head = new StringBuilder(typeName(f.resultType)).append(' ')
                .append(name(f.id)).append('(');
        List<String> params = new ArrayList<>();
        for (Instruction parameter : f.parameters) {
            int id = parameter.word(1);
            Type type = m.type(parameter.word(0));
            if (type.is(Op.TYPE_POINTER)) {
                String direction = type.word(1) == Op.UNIFORM_CONSTANT ? "" : "inout ";
                params.add(direction + declaration(type.word(2), name(id)));
            } else {
                params.add(declaration(parameter.word(0), name(id)));
            }
        }
        return head.append(String.join(", ", params)).append(')').toString();
    }

    private void function(Function f, String head) {
        function = f;
        body = new StringBuilder();
        locals = new StringBuilder();
        indent = 1;
        for (Block block : f.blocks.values()) {
            for (Instruction instruction : block.body) {
                local(instruction);
            }
        }
        constructs.clear();
        emit(f.entry);
        functions.append(head).append("\n{\n").append(locals).append(body).append("}\n\n");
    }

    private void local(Instruction instruction) {
        int op = instruction.opcode;
        if (!Op.hasResult(op) || op == Op.ACCESS_CHAIN || op == Op.IN_BOUNDS_ACCESS_CHAIN
                || op == Op.UNDEF) {
            return;
        }
        int id = instruction.word(1);
        Type t = m.type(instruction.word(0));
        if (op == Op.VARIABLE) {
            int pointee = t.word(2);
            locals.append("    ").append(declaration(pointee, name(id)));
            if (instruction.count() > 3) {
                locals.append(" = ").append(value(instruction.word(3)));
            } else if (options.zeroInitialize()) {
                locals.append(" = ").append(zero(pointee));
            }
            locals.append(";\n");
            return;
        }
        if (t.is(Op.TYPE_VOID) || t.is(Op.TYPE_POINTER) || handle(instruction.word(0))) {
            return;
        }
        locals.append("    ").append(declaration(instruction.word(0), name(id)));
        if (options.zeroInitialize()) {
            locals.append(" = ").append(zero(instruction.word(0)));
        }
        locals.append(";\n");
    }

    private boolean handle(int type) {
        Type t = m.type(element(type));
        return t.is(Op.TYPE_IMAGE) || t.is(Op.TYPE_SAMPLER) || t.is(Op.TYPE_SAMPLED_IMAGE);
    }

    private void line(String text) {
        body.append("    ".repeat(indent)).append(text).append('\n');
    }

    private void open(String text) {
        if (!text.isEmpty()) {
            line(text);
        }
        line("{");
        indent++;
    }

    private void close() {
        indent--;
        line("}");
    }

    // ---- control flow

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
                continue;
            }
            statements(block);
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
                default -> {
                    terminator(end);
                    return;
                }
            }
        }
    }

    private void statements(Block block) {
        for (Instruction instruction : block.body) {
            if (instruction.opcode != Op.PHI) {
                statement(instruction);
            }
        }
    }

    private void terminator(Instruction end) {
        switch (end.opcode) {
            case Op.RETURN -> line("return;");
            case Op.RETURN_VALUE -> line("return " + value(end.word(0)) + ";");
            case Op.KILL, Op.TERMINATE_INVOCATION -> line("discard;");
            default -> {
            }
        }
    }

    // a branch that leaves the current construct: writes the jump and says so
    private boolean exits(int target) {
        boolean inSwitch = false;
        for (Construct construct : constructs) {
            if (construct.loop && target == construct.header) {
                return true;
            }
            if (construct.loop && target == construct.merge) {
                if (inSwitch) {
                    throw new ShaderException("glsl cannot leave a loop from inside a switch");
                }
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
            inSwitch |= construct.switched;
        }
        return false;
    }

    private void selection(int from, String condition, int whenTrue, int whenFalse, int merge) {
        if (merge < 0) {
            // a conditional branch with no merge: a loop exit or continue
            open("if (" + condition + ")");
            branchTo(from, whenTrue);
            close();
            open("else");
            branchTo(from, whenFalse);
            close();
            return;
        }
        constructs.push(new Construct(merge, -1, -1, false, false));
        open("if (" + condition + ")");
        branchTo(from, whenTrue);
        close();
        if (whenFalse != merge) {
            open("else");
            branchTo(from, whenFalse);
            close();
        } else if (!function.blocks.get(merge).phis.isEmpty()) {
            open("else");
            phis(from, merge);
            close();
        }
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
        int type = typeOf(selector);
        Map<Integer, List<String>> cases = new LinkedHashMap<>();
        for (int at = 2; at + 1 < end.count(); at += 2) {
            cases.computeIfAbsent(end.word(at + 1), key -> new ArrayList<>())
                    .add(scalar(type, end.word(at)));
        }
        int fallback = end.word(1);
        cases.computeIfAbsent(fallback, key -> new ArrayList<>());
        constructs.push(new Construct(merge, -1, -1, false, true));
        open("switch (" + value(selector) + ")");
        for (Map.Entry<Integer, List<String>> entry : cases.entrySet()) {
            for (String literal : entry.getValue()) {
                line("case " + literal + ":");
            }
            if (entry.getKey() == fallback) {
                line("default:");
            }
            open("");
            branchTo(from, entry.getKey());
            close();
        }
        close();
        constructs.pop();
    }

    // returns the label after the loop
    private int loop(Block header) {
        int merge = header.merge.word(0);
        int continueTarget = header.merge.word(1);
        constructs.push(new Construct(merge, continueTarget, header.label, true, false));
        if (continueTarget == header.label) {
            open("for (;;)");
            continuing(continueTarget, header.label);
            close();
            constructs.pop();
            return merge;
        }
        String flag = null;
        if (!trivialContinue(continueTarget, header)) {
            flag = "_" + header.label + "_continued";
            locals.append("    bool ").append(flag).append(";\n");
            line(flag + " = false;");
        }
        open("for (;;)");
        if (flag != null) {
            open("if (" + flag + ")");
            continuing(continueTarget, header.label);
            close();
            line(flag + " = true;");
        }
        statements(header);
        Instruction end = header.terminator;
        if (end.opcode == Op.BRANCH) {
            branchTo(header.label, end.word(0));
        } else if (end.opcode == Op.BRANCH_CONDITIONAL) {
            String condition = value(end.word(0));
            int whenTrue = end.word(1);
            int whenFalse = end.word(2);
            if (whenFalse == merge || whenTrue == merge) {
                open("if (" + (whenFalse == merge ? "!(" + condition + ")" : condition) + ")");
                phis(header.label, merge);
                line("break;");
                close();
                branchTo(header.label, whenFalse == merge ? whenTrue : whenFalse);
            } else {
                selection(header.label, condition, whenTrue, whenFalse, -1);
            }
        } else {
            terminator(end);
        }
        close();
        constructs.pop();
        return merge;
    }

    private boolean trivialContinue(int label, Block header) {
        Block block = function.blocks.get(label);
        return block.body.isEmpty() && header.phis.isEmpty()
                && block.terminator.opcode == Op.BRANCH && block.terminator.word(0) == header.label;
    }

    // the continue construct: blocks from its target back to the loop header
    private void continuing(int label, int header) {
        constructs.push(new Construct(header, -1, -1, false, false));
        while (true) {
            Block block = function.blocks.get(label);
            Instruction selection = block.merge != null
                    && block.merge.opcode == Op.SELECTION_MERGE ? block.merge : null;
            statements(block);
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
                String condition = value(end.word(0));
                open("if (" + (backOnTrue ? "!(" + condition + ")" : condition) + ")");
                phis(label, exit);
                line("break;");
                close();
                break;
            } else if (end.opcode == Op.BRANCH_CONDITIONAL) {
                int innerMerge = selection.word(0);
                selection(label, value(end.word(0)), end.word(1), end.word(2), innerMerge);
                label = innerMerge;
            } else {
                terminator(end);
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
        List<Instruction> incoming = new ArrayList<>();
        List<String> values = new ArrayList<>();
        for (Instruction phi : block.phis) {
            for (int at = 2; at + 1 < phi.count(); at += 2) {
                if (phi.word(at + 1) == from) {
                    incoming.add(phi);
                    values.add(value(phi.word(at)));
                }
            }
        }
        if (incoming.size() == 1) {
            line(name(incoming.getFirst().word(1)) + " = " + values.getFirst() + ";");
            return;
        }
        open("");
        for (int at = 0; at < incoming.size(); at++) {
            line(declaration(incoming.get(at).word(0), "_phi" + at) + " = " + values.get(at)
                    + ";");
        }
        for (int at = 0; at < incoming.size(); at++) {
            line(name(incoming.get(at).word(1)) + " = _phi" + at + ";");
        }
        close();
    }

    // ---- statements

    private void statement(Instruction instruction) {
        int op = instruction.opcode;
        switch (op) {
            case Op.VARIABLE, Op.NOP, Op.LINE, Op.NO_LINE -> {
            }
            case Op.UNDEF -> exprs.put(instruction.word(1), zero(instruction.word(0)));
            case Op.STORE -> line(value(instruction.word(0)) + " = "
                    + value(instruction.word(1)) + ";");
            case Op.COPY_MEMORY -> line(value(instruction.word(0)) + " = "
                    + value(instruction.word(1)) + ";");
            case Op.ACCESS_CHAIN, Op.IN_BOUNDS_ACCESS_CHAIN -> chain(instruction);
            case Op.LOAD -> load(instruction);
            case Op.IMAGE -> exprs.put(instruction.word(1), value(instruction.word(2)));
            case Op.SAMPLED_IMAGE -> throw new ShaderException("glsl " + options.version()
                    + " has no separate images; combine them with their samplers");
            case Op.COPY_OBJECT -> {
                if (m.type(instruction.word(0)).is(Op.TYPE_POINTER)
                        || handle(instruction.word(0))) {
                    exprs.put(instruction.word(1), value(instruction.word(2)));
                } else {
                    assign(instruction, value(instruction.word(2)));
                }
            }
            case Op.COMPOSITE_INSERT -> {
                String target = name(instruction.word(1));
                line(target + " = " + value(instruction.word(3)) + ";");
                line(target + path(instruction.word(0), instruction, 4) + " = "
                        + value(instruction.word(2)) + ";");
            }
            case Op.VECTOR_INSERT_DYNAMIC -> {
                String target = name(instruction.word(1));
                line(target + " = " + value(instruction.word(2)) + ";");
                line(target + "[" + value(instruction.word(4)) + "] = "
                        + value(instruction.word(3)) + ";");
            }
            case Op.EXT_INST -> extended(instruction);
            case Op.DEMOTE_TO_HELPER_INVOCATION -> line("discard;");
            default -> {
                if (!Op.hasResult(op)) {
                    throw new ShaderException("glsl " + options.version()
                            + " has nothing for spir-v op " + op);
                }
                assign(instruction, expression(instruction));
            }
        }
    }

    private void assign(Instruction instruction, String text) {
        if (m.type(instruction.word(0)).is(Op.TYPE_VOID)) {
            line(text + ";");
        } else {
            line(name(instruction.word(1)) + " = " + text + ";");
        }
    }

    private void load(Instruction instruction) {
        int id = instruction.word(1);
        int type = instruction.word(0);
        String source = value(instruction.word(2));
        if (handle(type)) {
            exprs.put(id, source);
            return;
        }
        // gl_VertexID and friends are int; spir-v may load them as uint
        if (source.startsWith("gl_") && isInt(type) && !isSigned(type)) {
            source = typeName(type) + "(" + source + ")";
        }
        line(name(id) + " = " + source + ";");
    }

    private void chain(Instruction instruction) {
        int base = instruction.word(2);
        int type = pointee(base);
        StringBuilder expr;
        int at = 3;
        Integer block = builtInBlocks.get(base);
        if (block != null) {
            int member = constantInt(instruction.word(3));
            expr = new StringBuilder(builtIn(m.memberDecoration(block, member, Op.BUILT_IN)[0]));
            type = m.type(block).word(1 + member);
            at = 4;
        } else {
            expr = new StringBuilder(value(base));
        }
        for (; at < instruction.count(); at++) {
            int index = instruction.word(at);
            Type container = m.type(type);
            if (container.is(Op.TYPE_STRUCT)) {
                int member = constantInt(index);
                expr.append('.').append(memberName(type, member));
                type = container.word(1 + member);
            } else {
                if (container.is(Op.TYPE_VECTOR) && m.constants.containsKey(index)) {
                    expr.append('.').append(VECTOR[constantInt(index)]);
                } else {
                    expr.append('[').append(value(index)).append(']');
                }
                type = container.word(1);
            }
        }
        exprs.put(instruction.word(1), expr.toString());
    }

    // member access for literal indices
    private String path(int type, Instruction instruction, int from) {
        StringBuilder path = new StringBuilder();
        for (int at = from; at < instruction.count(); at++) {
            int literal = instruction.word(at);
            Type t = m.type(type);
            if (t.is(Op.TYPE_STRUCT)) {
                path.append('.').append(memberName(type, literal));
                type = t.word(1 + literal);
            } else {
                path.append(t.is(Op.TYPE_VECTOR) ? "." + VECTOR[literal] : "[" + literal + "]");
                type = t.word(1);
            }
        }
        return path.toString();
    }

    // ---- expressions

    private String as(int id, boolean signed) {
        int type = typeOf(id);
        if (isInt(type) && isSigned(type) != signed) {
            return intName(components(type), signed) + "(" + value(id) + ")";
        }
        return value(id);
    }

    // casts an integer result computed with the given signedness to the result type
    private String typed(int type, String expr, boolean signed) {
        if (isInt(type) && isSigned(type) != signed) {
            return typeName(type) + "(" + expr + ")";
        }
        return expr;
    }

    private String binary(Instruction instruction, String operator) {
        return value(instruction.word(2)) + " " + operator + " " + value(instruction.word(3));
    }

    private String integer(Instruction instruction, String operator, boolean signed) {
        return typed(instruction.word(0), as(instruction.word(2), signed) + " " + operator + " "
                + as(instruction.word(3), signed), signed);
    }

    private String compare(Instruction instruction, String operator, String function,
                           Boolean signed) {
        int left = instruction.word(2);
        int right = instruction.word(3);
        boolean sign = signed != null ? signed : isSigned(typeOf(left));
        String a = isInt(typeOf(left)) ? as(left, sign) : value(left);
        String b = isInt(typeOf(right)) ? as(right, sign) : value(right);
        if (isVector(instruction.word(0))) {
            return function + "(" + a + ", " + b + ")";
        }
        return a + " " + operator + " " + b;
    }

    private String unordered(Instruction instruction, String operator, String function) {
        String a = value(instruction.word(2));
        String b = value(instruction.word(3));
        if (isVector(instruction.word(0))) {
            return "not(" + function + "(" + a + ", " + b + "))";
        }
        return "!(" + a + " " + operator + " " + b + ")";
    }

    private String componentwise(int type, IntFunction<String> part) {
        List<String> parts = new ArrayList<>();
        for (int at = 0; at < components(type); at++) {
            parts.add(part.apply(at));
        }
        return typeName(type) + "(" + String.join(", ", parts) + ")";
    }

    private String logical(Instruction instruction, String operator) {
        int type = instruction.word(0);
        String a = value(instruction.word(2));
        String b = value(instruction.word(3));
        if (!isVector(type)) {
            return a + " " + operator + " " + b;
        }
        return componentwise(type, at -> a + "." + VECTOR[at] + " " + operator + " " + b + "."
                + VECTOR[at]);
    }

    private static String negated(String operand) {
        return operand.startsWith("-") ? "-(" + operand + ")" : "-" + operand;
    }

    private String expression(Instruction instruction) {
        int type = instruction.word(0);
        int op = instruction.opcode;
        return switch (op) {
            case Op.F_ADD -> binary(instruction, "+");
            case Op.F_SUB -> binary(instruction, "-");
            case Op.F_MUL, Op.VECTOR_TIMES_SCALAR, Op.MATRIX_TIMES_SCALAR,
                 Op.VECTOR_TIMES_MATRIX, Op.MATRIX_TIMES_VECTOR, Op.MATRIX_TIMES_MATRIX ->
                    binary(instruction, "*");
            case Op.F_DIV -> binary(instruction, "/");
            case Op.F_MOD -> "mod(" + value(instruction.word(2)) + ", "
                    + value(instruction.word(3)) + ")";
            case Op.F_REM -> value(instruction.word(2)) + " - " + value(instruction.word(3))
                    + " * trunc(" + value(instruction.word(2)) + " / "
                    + value(instruction.word(3)) + ")";
            case Op.F_NEGATE -> negated(value(instruction.word(2)));
            case Op.I_ADD -> integer(instruction, "+", isSigned(type));
            case Op.I_SUB -> integer(instruction, "-", isSigned(type));
            case Op.I_MUL -> integer(instruction, "*", isSigned(type));
            case Op.S_DIV -> integer(instruction, "/", true);
            case Op.U_DIV -> integer(instruction, "/", false);
            case Op.S_REM, Op.S_MOD -> integer(instruction, "%", true);
            case Op.U_MOD -> integer(instruction, "%", false);
            case Op.S_NEGATE -> typed(type, negated(as(instruction.word(2), true)), true);
            case Op.BITWISE_AND -> integer(instruction, "&", isSigned(type));
            case Op.BITWISE_OR -> integer(instruction, "|", isSigned(type));
            case Op.BITWISE_XOR -> integer(instruction, "^", isSigned(type));
            case Op.NOT -> "~" + value(instruction.word(2));
            case Op.SHIFT_LEFT_LOGICAL -> typed(type, as(instruction.word(2), isSigned(type))
                    + " << " + value(instruction.word(3)), isSigned(type));
            case Op.SHIFT_RIGHT_LOGICAL -> typed(type, as(instruction.word(2), false) + " >> "
                    + value(instruction.word(3)), false);
            case Op.SHIFT_RIGHT_ARITHMETIC -> typed(type, as(instruction.word(2), true)
                    + " >> " + value(instruction.word(3)), true);
            case Op.DOT -> call("dot", instruction, 2);
            case Op.OUTER_PRODUCT -> call("outerProduct", instruction, 2);
            case Op.TRANSPOSE -> call("transpose", instruction, 2);
            case Op.ANY -> call("any", instruction, 2);
            case Op.ALL -> call("all", instruction, 2);
            case Op.IS_NAN -> call("isnan", instruction, 2);
            case Op.IS_INF -> call("isinf", instruction, 2);
            case Op.DPDX, Op.DPDX_FINE, Op.DPDX_COARSE -> call("dFdx", instruction, 2);
            case Op.DPDY, Op.DPDY_FINE, Op.DPDY_COARSE -> call("dFdy", instruction, 2);
            case Op.FWIDTH, Op.FWIDTH_FINE, Op.FWIDTH_COARSE -> call("fwidth", instruction, 2);
            case Op.BIT_COUNT -> call("bitCount", instruction, 2);
            case Op.BIT_REVERSE -> call("bitfieldReverse", instruction, 2);
            case Op.BIT_FIELD_INSERT -> call("bitfieldInsert", instruction, 2);
            case Op.BIT_FIELD_S_EXTRACT, Op.BIT_FIELD_U_EXTRACT ->
                    call("bitfieldExtract", instruction, 2);
            case Op.LOGICAL_OR -> logical(instruction, "||");
            case Op.LOGICAL_AND -> logical(instruction, "&&");
            case Op.LOGICAL_EQUAL -> compare(instruction, "==", "equal", null);
            case Op.LOGICAL_NOT_EQUAL -> compare(instruction, "!=", "notEqual", null);
            case Op.LOGICAL_NOT -> isVector(type) ? "not(" + value(instruction.word(2)) + ")"
                    : "!" + value(instruction.word(2));
            case Op.I_EQUAL -> compare(instruction, "==", "equal", null);
            case Op.I_NOT_EQUAL -> compare(instruction, "!=", "notEqual", null);
            case Op.S_LESS_THAN -> compare(instruction, "<", "lessThan", true);
            case Op.U_LESS_THAN -> compare(instruction, "<", "lessThan", false);
            case Op.S_LESS_THAN_EQUAL -> compare(instruction, "<=", "lessThanEqual", true);
            case Op.U_LESS_THAN_EQUAL -> compare(instruction, "<=", "lessThanEqual", false);
            case Op.S_GREATER_THAN -> compare(instruction, ">", "greaterThan", true);
            case Op.U_GREATER_THAN -> compare(instruction, ">", "greaterThan", false);
            case Op.S_GREATER_THAN_EQUAL -> compare(instruction, ">=", "greaterThanEqual", true);
            case Op.U_GREATER_THAN_EQUAL -> compare(instruction, ">=", "greaterThanEqual",
                    false);
            case Op.F_ORD_EQUAL -> compare(instruction, "==", "equal", null);
            case Op.F_UNORD_NOT_EQUAL, Op.F_ORD_NOT_EQUAL ->
                    compare(instruction, "!=", "notEqual", null);
            case Op.F_ORD_LESS_THAN -> compare(instruction, "<", "lessThan", null);
            case Op.F_ORD_LESS_THAN_EQUAL -> compare(instruction, "<=", "lessThanEqual", null);
            case Op.F_ORD_GREATER_THAN -> compare(instruction, ">", "greaterThan", null);
            case Op.F_ORD_GREATER_THAN_EQUAL ->
                    compare(instruction, ">=", "greaterThanEqual", null);
            case Op.F_UNORD_EQUAL -> unordered(instruction, "!=", "notEqual");
            case Op.F_UNORD_LESS_THAN -> unordered(instruction, ">=", "greaterThanEqual");
            case Op.F_UNORD_LESS_THAN_EQUAL -> unordered(instruction, ">", "greaterThan");
            case Op.F_UNORD_GREATER_THAN -> unordered(instruction, "<=", "lessThanEqual");
            case Op.F_UNORD_GREATER_THAN_EQUAL -> unordered(instruction, "<", "lessThan");
            case Op.SELECT -> select(instruction);
            case Op.CONVERT_F_TO_U, Op.CONVERT_F_TO_S, Op.F_CONVERT ->
                    typeName(type) + "(" + value(instruction.word(2)) + ")";
            case Op.CONVERT_S_TO_F, Op.S_CONVERT ->
                    typeName(type) + "(" + as(instruction.word(2), true) + ")";
            case Op.CONVERT_U_TO_F, Op.U_CONVERT ->
                    typeName(type) + "(" + as(instruction.word(2), false) + ")";
            case Op.BITCAST -> bitcast(type, instruction.word(2));
            case Op.COMPOSITE_CONSTRUCT -> {
                List<String> parts = new ArrayList<>();
                for (int at = 2; at < instruction.count(); at++) {
                    parts.add(value(instruction.word(at)));
                }
                yield typeName(type) + "(" + String.join(", ", parts) + ")";
            }
            case Op.COMPOSITE_EXTRACT -> value(instruction.word(2))
                    + path(typeOf(instruction.word(2)), instruction, 3);
            case Op.VECTOR_EXTRACT_DYNAMIC -> value(instruction.word(2)) + "["
                    + value(instruction.word(3)) + "]";
            case Op.VECTOR_SHUFFLE -> shuffle(instruction);
            case Op.FUNCTION_CALL -> {
                List<String> args = new ArrayList<>();
                for (int at = 3; at < instruction.count(); at++) {
                    args.add(value(instruction.word(at)));
                }
                yield name(instruction.word(2)) + "(" + String.join(", ", args) + ")";
            }
            case Op.IMAGE_SAMPLE_IMPLICIT_LOD, Op.IMAGE_SAMPLE_EXPLICIT_LOD,
                 Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD,
                 Op.IMAGE_SAMPLE_PROJ_IMPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_EXPLICIT_LOD,
                 Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD, Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD,
                 Op.IMAGE_GATHER, Op.IMAGE_DREF_GATHER -> sample(instruction);
            case Op.IMAGE_FETCH -> fetch(instruction);
            case Op.IMAGE_QUERY_SIZE_LOD -> typed(type, "textureSize("
                    + value(instruction.word(2)) + ", " + as(instruction.word(3), true) + ")",
                    true);
            case Op.IMAGE_QUERY_SIZE -> typed(type, "textureSize(" + value(instruction.word(2))
                    + ")", true);
            case Op.IMAGE_QUERY_LEVELS -> typed(type, "textureQueryLevels("
                    + value(instruction.word(2)) + ")", true);
            case Op.IMAGE_QUERY_LOD -> "textureQueryLod(" + value(instruction.word(2)) + ", "
                    + value(instruction.word(3)) + ")";
            default -> throw new ShaderException("glsl " + options.version()
                    + " has nothing for spir-v op " + op);
        };
    }

    private String call(String function, Instruction instruction, int from) {
        List<String> args = new ArrayList<>();
        for (int at = from; at < instruction.count(); at++) {
            args.add(value(instruction.word(at)));
        }
        return function + "(" + String.join(", ", args) + ")";
    }

    private String select(Instruction instruction) {
        int type = instruction.word(0);
        int condition = instruction.word(2);
        String whenTrue = value(instruction.word(3));
        String whenFalse = value(instruction.word(4));
        if (!isVector(typeOf(condition))) {
            return value(condition) + " ? " + whenTrue + " : " + whenFalse;
        }
        String c = value(condition);
        if (isFloat(type)) {
            return "mix(" + whenFalse + ", " + whenTrue + ", " + c + ")";
        }
        return componentwise(type, at -> c + "." + VECTOR[at] + " ? " + whenTrue + "."
                + VECTOR[at] + " : " + whenFalse + "." + VECTOR[at]);
    }

    private String bitcast(int type, int operand) {
        int from = typeOf(operand);
        if (isFloat(from) && isInt(type)) {
            return (isSigned(type) ? "floatBitsToInt(" : "floatBitsToUint(") + value(operand)
                    + ")";
        }
        if (isInt(from) && isFloat(type)) {
            return (isSigned(from) ? "intBitsToFloat(" : "uintBitsToFloat(") + value(operand)
                    + ")";
        }
        if (isInt(from) && isInt(type) && isSigned(from) != isSigned(type)) {
            return typeName(type) + "(" + value(operand) + ")";
        }
        return value(operand);
    }

    private String shuffle(Instruction instruction) {
        int first = instruction.word(2);
        int second = instruction.word(3);
        int size = components(typeOf(first));
        boolean fromFirst = true;
        boolean fromSecond = true;
        for (int at = 4; at < instruction.count(); at++) {
            int index = instruction.word(at) == -1 ? 0 : instruction.word(at);
            fromFirst &= index < size;
            fromSecond &= index >= size;
        }
        if (fromFirst || fromSecond) {
            StringBuilder swizzle = new StringBuilder(value(fromFirst ? first : second))
                    .append('.');
            for (int at = 4; at < instruction.count(); at++) {
                int index = instruction.word(at) == -1 ? 0 : instruction.word(at);
                swizzle.append(VECTOR[fromFirst ? index : index - size]);
            }
            return swizzle.toString();
        }
        List<String> parts = new ArrayList<>();
        for (int at = 4; at < instruction.count(); at++) {
            int index = instruction.word(at) == -1 ? 0 : instruction.word(at);
            parts.add(index < size ? value(first) + "." + VECTOR[index]
                    : value(second) + "." + VECTOR[index - size]);
        }
        return typeName(instruction.word(0)) + "(" + String.join(", ", parts) + ")";
    }

    // ---- images

    private Type imageOf(int sampledImage) {
        Type t = m.type(typeOf(sampledImage));
        return t.is(Op.TYPE_SAMPLED_IMAGE) ? m.type(t.word(1)) : t;
    }

    private static int coordinates(Type image) {
        int count = switch (image.word(2)) {
            case 0, 5 -> 1;
            case 2, 3 -> 3;
            default -> 2;
        };
        return count + (image.word(4) != 0 ? 1 : 0);
    }

    // the first n components of a vector
    private String first(int id, int count) {
        int size = components(typeOf(id));
        if (size == count) {
            return value(id);
        }
        return value(id) + "." + "xyzw".substring(0, count);
    }

    private String sample(Instruction instruction) {
        int op = instruction.opcode;
        boolean dref = op == Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD
                || op == Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD
                || op == Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD
                || op == Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD || op == Op.IMAGE_DREF_GATHER;
        boolean proj = op >= Op.IMAGE_SAMPLE_PROJ_IMPLICIT_LOD
                && op <= Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD;
        boolean gather = op == Op.IMAGE_GATHER || op == Op.IMAGE_DREF_GATHER;
        int sampler = instruction.word(2);
        int coordinate = instruction.word(3);
        Type image = imageOf(sampler);
        int at = 4;
        String reference = null;
        String component = null;
        if (dref) {
            reference = value(instruction.word(at++));
        } else if (gather) {
            component = value(instruction.word(at++));
        }
        int mask = at < instruction.count() ? instruction.word(at++) : 0;
        String bias = null;
        String lod = null;
        String gradX = null;
        String gradY = null;
        String offset = null;
        if ((mask & 0x1) != 0) {
            bias = value(instruction.word(at++));
        }
        if ((mask & 0x2) != 0) {
            lod = value(instruction.word(at++));
        }
        if ((mask & 0x4) != 0) {
            gradX = value(instruction.word(at++));
            gradY = value(instruction.word(at++));
        }
        if ((mask & 0x18) != 0) {
            offset = value(instruction.word(at++));
        }
        if ((mask & ~0x1F) != 0) {
            throw new ShaderException("glsl " + options.version()
                    + " has no image operands " + Integer.toHexString(mask & ~0x1F));
        }
        String coordinates;
        int count = coordinates(image);
        if (proj && dref) {
            String q = value(coordinate) + "." + VECTOR[components(typeOf(coordinate)) - 1];
            String uv = first(coordinate, count);
            coordinates = "vec4(" + uv + (count == 1 ? ", 0.0" : "") + ", " + reference + ", " + q
                    + ")";
        } else if (proj) {
            coordinates = value(coordinate);
        } else if (dref && !gather && count < 4) {
            coordinates = "vec" + (count + 1) + "(" + first(coordinate, count) + ", " + reference
                    + ")";
        } else {
            coordinates = first(coordinate, count);
        }
        List<String> args = new ArrayList<>(List.of(value(sampler), coordinates));
        String name;
        if (gather) {
            name = "textureGather";
            if (dref) {
                args.add(reference);
            }
        } else {
            name = proj ? "textureProj" : "texture";
            if (dref && !proj && count >= 4) {
                args.add(reference);
            }
        }
        if (lod != null) {
            name += "Lod";
            args.add(lod);
        } else if (gradX != null) {
            name += "Grad";
            args.add(gradX);
            args.add(gradY);
        }
        if (offset != null) {
            name += "Offset";
            args.add(offset);
        }
        if (component != null && !component.equals("0")) {
            args.add(component);
        }
        if (bias != null) {
            args.add(bias);
        }
        return name + "(" + String.join(", ", args) + ")";
    }

    private String fetch(Instruction instruction) {
        int sampler = instruction.word(2);
        Type image = imageOf(sampler);
        List<String> args = new ArrayList<>(List.of(value(sampler), as(instruction.word(3),
                true)));
        int mask = instruction.count() > 4 ? instruction.word(4) : 0;
        int at = 5;
        String lod = (mask & 0x2) != 0 ? as(instruction.word(at++), true) : null;
        String offset = (mask & 0x18) != 0 ? value(instruction.word(at++)) : null;
        String sample = (mask & 0x40) != 0 ? as(instruction.word(at), true) : null;
        if (image.word(2) != 5 && image.word(5) == 0) {
            args.add(lod != null ? lod : "0");
        }
        if (sample != null) {
            args.add(sample);
        }
        if (offset != null) {
            args.add(offset);
            return "texelFetchOffset(" + String.join(", ", args) + ")";
        }
        return "texelFetch(" + String.join(", ", args) + ")";
    }

    // ---- glsl.std.450

    private void extended(Instruction instruction) {
        int number = instruction.word(3);
        int type = instruction.word(0);
        List<String> args = new ArrayList<>();
        for (int at = 4; at < instruction.count(); at++) {
            args.add(value(instruction.word(at)));
        }
        if (number == 36 || number == 52) {
            // modf and frexp returning a struct of both results
            String target = name(instruction.word(1));
            String function = number == 36 ? "modf(" : "frexp(";
            line(target + "." + memberName(type, 0) + " = " + function + args.getFirst() + ", "
                    + target + "." + memberName(type, 1) + ");");
            return;
        }
        String simple = switch (number) {
            case 1 -> "round";
            case 2 -> "roundEven";
            case 3 -> "trunc";
            case 4 -> "abs";
            case 6 -> "sign";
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
            case 18, 25 -> "atan";
            case 19 -> "sinh";
            case 20 -> "cosh";
            case 21 -> "tanh";
            case 22 -> "asinh";
            case 23 -> "acosh";
            case 24 -> "atanh";
            case 26 -> "pow";
            case 27 -> "exp";
            case 28 -> "log";
            case 29 -> "exp2";
            case 30 -> "log2";
            case 31 -> "sqrt";
            case 32 -> "inversesqrt";
            case 33 -> "determinant";
            case 34 -> "inverse";
            case 35 -> "modf";
            case 37, 79 -> "min";
            case 40, 80 -> "max";
            case 43, 81 -> "clamp";
            case 46, 47 -> "mix";
            case 48 -> "step";
            case 49 -> "smoothstep";
            case 51 -> "frexp";
            case 53 -> "ldexp";
            case 54 -> "packSnorm4x8";
            case 55 -> "packUnorm4x8";
            case 56 -> "packSnorm2x16";
            case 57 -> "packUnorm2x16";
            case 58 -> "packHalf2x16";
            case 60 -> "unpackSnorm2x16";
            case 61 -> "unpackUnorm2x16";
            case 62 -> "unpackHalf2x16";
            case 63 -> "unpackSnorm4x8";
            case 64 -> "unpackUnorm4x8";
            case 66 -> "length";
            case 67 -> "distance";
            case 68 -> "cross";
            case 69 -> "normalize";
            case 70 -> "faceforward";
            case 71 -> "reflect";
            case 72 -> "refract";
            case 76 -> "interpolateAtCentroid";
            case 77 -> "interpolateAtSample";
            case 78 -> "interpolateAtOffset";
            default -> null;
        };
        String text;
        if (simple != null) {
            text = simple + "(" + String.join(", ", args) + ")";
        } else {
            boolean signed = switch (number) {
                case 5, 7, 39, 42, 45, 74 -> true;
                case 38, 41, 44, 75 -> false;
                case 73 -> isSigned(type);
                case 50 -> false;
                default -> throw new ShaderException("glsl " + options.version()
                        + " has nothing for glsl.std.450 instruction " + number);
            };
            if (number == 50) {
                text = args.get(0) + " * " + args.get(1) + " + " + args.get(2);
            } else {
                List<String> converted = new ArrayList<>();
                for (int at = 4; at < instruction.count(); at++) {
                    converted.add(as(instruction.word(at), signed));
                }
                String function = switch (number) {
                    case 5 -> "abs";
                    case 7 -> "sign";
                    case 38, 39 -> "min";
                    case 41, 42 -> "max";
                    case 44, 45 -> "clamp";
                    case 73 -> "findLSB";
                    default -> "findMSB";
                };
                boolean bitQuery = number >= 73;
                String call = function + "(" + String.join(", ", converted) + ")";
                text = bitQuery ? typed(type, call, true) : typed(type, call, signed);
            }
        }
        assign(instruction, text);
    }
}
