package dev.jayanpatel.flagon.lwjgl.spirv;

import dev.jayanpatel.flagon.lwjgl.spirv.Module.EntryPoint;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.Instruction;
import dev.jayanpatel.flagon.lwjgl.spirv.Module.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// resources, decorations, names and types of a module, as spirv-cross reflects them
public final class Reflection {
    public static final int UNIFORM_BUFFER = 1;
    public static final int STORAGE_BUFFER = 2;
    public static final int STAGE_INPUT = 3;
    public static final int STAGE_OUTPUT = 4;
    public static final int SUBPASS_INPUT = 5;
    public static final int STORAGE_IMAGE = 6;
    public static final int SAMPLED_IMAGE = 7;
    public static final int ATOMIC_COUNTER = 8;
    public static final int PUSH_CONSTANT = 9;
    public static final int SEPARATE_IMAGE = 10;
    public static final int SEPARATE_SAMPLERS = 11;

    // spvc_basetype
    public static final int VOID = 1;
    public static final int BOOLEAN = 2;
    public static final int STRUCT = 15;
    public static final int IMAGE = 16;
    public static final int SAMPLED_IMAGE_TYPE = 17;
    public static final int SAMPLER = 18;

    private static final int SUBPASS_DATA = 6;

    private final Module m;

    public record Resource(int id, int baseType, int type, String name) {
    }

    public Reflection(Module module) {
        this.m = module;
    }

    public Module module() {
        return m;
    }

    public int idBound() {
        return m.bound;
    }

    // the model of the named entry point, or -1
    public int entryPoint(String name, int model) {
        for (EntryPoint entry : m.entryPoints) {
            if (entry.name.equals(name) && (model < 0 || entry.model == model)) {
                return entry.model;
            }
        }
        return -1;
    }

    public String firstEntryPoint() {
        return m.entryPoints.isEmpty() ? "main" : m.entryPoints.getFirst().name;
    }

    public List<Resource> resources(int kind) {
        List<Resource> found = new ArrayList<>();
        Map<Integer, Instruction> byId = new TreeMap<>(m.globals);
        for (Instruction variable : byId.values()) {
            int id = variable.word(1);
            int pointer = variable.word(0);
            int storage = variable.word(2);
            int pointee = m.type(pointer).word(2);
            int base = base(pointee);
            Type type = m.type(base);
            if (kindOf(id, storage, base, type) == kind) {
                found.add(new Resource(id, base, pointer, resourceName(id, storage, base)));
            }
        }
        return found;
    }

    private int kindOf(int id, int storage, int base, Type type) {
        boolean block = m.decorated(base, Op.BLOCK);
        switch (storage) {
            case Op.INPUT, Op.OUTPUT -> {
                if (!inInterface(id) || builtIn(id, base)) {
                    return 0;
                }
                return storage == Op.INPUT ? STAGE_INPUT : STAGE_OUTPUT;
            }
            case Op.UNIFORM -> {
                if (m.decorated(base, Op.BUFFER_BLOCK)) {
                    return STORAGE_BUFFER;
                }
                return block ? UNIFORM_BUFFER : 0;
            }
            case Op.STORAGE_BUFFER -> {
                return STORAGE_BUFFER;
            }
            case Op.PUSH_CONSTANT -> {
                return PUSH_CONSTANT;
            }
            case Op.UNIFORM_CONSTANT -> {
                if (type.is(Op.TYPE_SAMPLED_IMAGE)) {
                    return SAMPLED_IMAGE;
                }
                if (type.is(Op.TYPE_SAMPLER)) {
                    return SEPARATE_SAMPLERS;
                }
                if (type.is(Op.TYPE_IMAGE)) {
                    if (type.word(2) == SUBPASS_DATA) {
                        return SUBPASS_INPUT;
                    }
                    return type.word(6) == 2 ? STORAGE_IMAGE : SEPARATE_IMAGE;
                }
                return 0;
            }
            default -> {
                return 0;
            }
        }
    }

    private boolean inInterface(int id) {
        for (EntryPoint entry : m.entryPoints) {
            for (int candidate : entry.interfaces) {
                if (candidate == id) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean builtIn(int id, int base) {
        if (m.decorated(id, Op.BUILT_IN)) {
            return true;
        }
        Type type = m.type(base);
        if (!type.is(Op.TYPE_STRUCT)) {
            return false;
        }
        for (int member = 0; member + 1 < type.words.length; member++) {
            if (m.memberDecoration(base, member, Op.BUILT_IN) != null) {
                return true;
            }
        }
        return false;
    }

    private String resourceName(int id, int storage, int base) {
        if (storage == Op.UNIFORM && m.decorated(base, Op.BLOCK)
                || storage == Op.STORAGE_BUFFER || storage == Op.UNIFORM
                && m.decorated(base, Op.BUFFER_BLOCK)) {
            String block = m.names.get(base);
            if (block != null && !block.isEmpty()) {
                return block;
            }
            String instance = m.names.get(id);
            return instance != null && !instance.isEmpty() ? instance : "_" + id;
        }
        return name(id);
    }

    // the element type under arrays
    public int base(int type) {
        Type t = m.type(type);
        while (t.is(Op.TYPE_ARRAY) || t.is(Op.TYPE_RUNTIME_ARRAY) || t.is(Op.TYPE_POINTER)) {
            type = t.is(Op.TYPE_POINTER) ? t.word(2) : t.word(1);
            t = m.type(type);
        }
        return type;
    }

    public String name(int id) {
        String name = m.names.get(id);
        return name == null ? "" : name;
    }

    public void rename(int id, String name) {
        m.names.put(id, name);
    }

    public String memberName(int type, int member) {
        String name = m.memberNames.get(Module.key(type, member));
        return name == null ? "" : name;
    }

    public int decoration(int id, int decoration) {
        int[] operands = m.decoration(id, decoration);
        if (operands == null) {
            return 0;
        }
        return operands.length > 0 ? operands[0] : 1;
    }

    public boolean decorated(int id, int decoration) {
        return m.decorated(id, decoration);
    }

    // word offset of the decoration's literal, or -1
    public int decorationOffset(int id, int decoration) {
        Integer offset = m.decorationOffsets.get(Module.key(id, decoration));
        return offset == null ? -1 : offset;
    }

    public int memberDecoration(int type, int member, int decoration) {
        int[] operands = m.memberDecoration(type, member, decoration);
        if (operands == null) {
            return 0;
        }
        return operands.length > 0 ? operands[0] : 1;
    }

    // ---- types; a pointer stands for its pointee

    private Type resolved(int type) {
        Type t = m.type(type);
        while (t.is(Op.TYPE_POINTER)) {
            t = m.type(t.word(2));
        }
        return t;
    }

    private Type element(int type) {
        Type t = resolved(type);
        while (t.is(Op.TYPE_ARRAY) || t.is(Op.TYPE_RUNTIME_ARRAY)) {
            t = resolved(t.word(1));
        }
        return t;
    }

    public int baseType(int type) {
        Type t = element(type);
        while (t.is(Op.TYPE_VECTOR) || t.is(Op.TYPE_MATRIX)) {
            t = m.type(t.word(1));
        }
        return switch (t.opcode) {
            case Op.TYPE_VOID -> VOID;
            case Op.TYPE_BOOL -> BOOLEAN;
            case Op.TYPE_INT -> {
                int width = switch (t.word(1)) {
                    case 8 -> 3;
                    case 16 -> 5;
                    case 64 -> 9;
                    default -> 7;
                };
                yield t.word(2) == 0 ? width + 1 : width;
            }
            case Op.TYPE_FLOAT -> switch (t.word(1)) {
                case 16 -> 12;
                case 64 -> 14;
                default -> 13;
            };
            case Op.TYPE_STRUCT -> STRUCT;
            case Op.TYPE_IMAGE -> IMAGE;
            case Op.TYPE_SAMPLED_IMAGE -> SAMPLED_IMAGE_TYPE;
            case Op.TYPE_SAMPLER -> SAMPLER;
            default -> 0;
        };
    }

    public int bitWidth(int type) {
        Type t = element(type);
        while (t.is(Op.TYPE_VECTOR) || t.is(Op.TYPE_MATRIX)) {
            t = m.type(t.word(1));
        }
        return t.is(Op.TYPE_INT) || t.is(Op.TYPE_FLOAT) ? t.word(1) : t.is(Op.TYPE_BOOL) ? 1 : 0;
    }

    public int storageClass(int type) {
        Type t = m.type(type);
        return t.is(Op.TYPE_POINTER) ? t.word(1) : 0;
    }

    public int vectorSize(int type) {
        Type t = element(type);
        if (t.is(Op.TYPE_MATRIX)) {
            t = m.type(t.word(1));
        }
        return t.is(Op.TYPE_VECTOR) ? t.word(2) : 1;
    }

    public int columns(int type) {
        Type t = element(type);
        return t.is(Op.TYPE_MATRIX) ? t.word(2) : 1;
    }

    // innermost dimension first, as spirv-cross orders them
    public int[] arrayDimensions(int type) {
        List<Integer> lengths = new ArrayList<>();
        Type t = resolved(type);
        while (t.is(Op.TYPE_ARRAY) || t.is(Op.TYPE_RUNTIME_ARRAY)) {
            lengths.add(0, t.is(Op.TYPE_ARRAY) ? constantInt(t.word(2)) : 0);
            t = resolved(t.word(1));
        }
        return lengths.stream().mapToInt(Integer::intValue).toArray();
    }

    private Type image(int type) {
        Type t = element(type);
        return t.is(Op.TYPE_SAMPLED_IMAGE) ? m.type(t.word(1)) : t;
    }

    public int imageDimension(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) ? t.word(2) : 0;
    }

    public boolean imageArrayed(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) && t.word(4) != 0;
    }

    public boolean imageDepth(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) && t.word(3) == 1;
    }

    public boolean imageMultisampled(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) && t.word(5) != 0;
    }

    public boolean imageStorage(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) && t.word(6) == 2;
    }

    public int imageSampledType(int type) {
        Type t = image(type);
        return t.is(Op.TYPE_IMAGE) ? t.word(1) : 0;
    }

    public int[] memberTypes(int type) {
        Type t = element(type);
        if (!t.is(Op.TYPE_STRUCT)) {
            return new int[0];
        }
        return java.util.Arrays.copyOfRange(t.words, 1, t.words.length);
    }

    public int memberOffset(int type, int member) {
        return memberDecoration(type, member, Op.OFFSET);
    }

    public int arrayStride(int type, int member) {
        return decoration(memberTypes(type)[member], Op.ARRAY_STRIDE);
    }

    public int matrixStride(int type, int member) {
        return memberDecoration(base(type), member, Op.MATRIX_STRIDE);
    }

    // last member's offset plus its declared size
    public int declaredStructSize(int type) {
        int[] members = memberTypes(type);
        if (members.length == 0) {
            return 0;
        }
        int last = members.length - 1;
        return memberOffset(base(type), last) + declaredMemberSize(type, last);
    }

    public int declaredMemberSize(int type, int member) {
        int struct = base(type);
        return declaredSize(memberTypes(type)[member],
                m.memberDecoration(struct, member, Op.MATRIX_STRIDE),
                m.memberDecoration(struct, member, Op.ROW_MAJOR) != null);
    }

    private int declaredSize(int type, int[] matrixStride, boolean rowMajor) {
        Type t = m.type(type);
        return switch (t.opcode) {
            case Op.TYPE_ARRAY -> {
                int[] stride = m.decoration(type, Op.ARRAY_STRIDE);
                yield constantInt(t.word(2)) * (stride != null ? stride[0]
                        : declaredSize(t.word(1), matrixStride, rowMajor));
            }
            case Op.TYPE_RUNTIME_ARRAY -> 0;
            case Op.TYPE_STRUCT -> declaredStructSize(type);
            case Op.TYPE_MATRIX -> {
                int columns = t.word(2);
                int rows = m.type(t.word(1)).word(2);
                int stride = matrixStride != null ? matrixStride[0] : rows * 4;
                yield stride * (rowMajor ? rows : columns);
            }
            case Op.TYPE_VECTOR -> t.word(2) * declaredSize(t.word(1), null, false);
            case Op.TYPE_BOOL -> 4;
            default -> t.word(1) / 8;
        };
    }

    int constantInt(int id) {
        Instruction constant = m.constants.get(id);
        if (constant == null || constant.opcode != Op.CONSTANT
                && constant.opcode != Op.SPEC_CONSTANT) {
            throw new ShaderException("spir-v id " + id + " is not an integer constant");
        }
        return constant.word(2);
    }
}
