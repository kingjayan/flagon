package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Array;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Basic;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Member;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Opaque;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Struct;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Usage;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Vector;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// the module being written: ids, sections, and one id per type and constant
final class Builder {
    enum Layout { NONE, STD140, STD430 }

    // capabilities
    static final int MATRIX = 0;
    static final int SHADER = 1;
    static final int FLOAT64 = 10;
    static final int SAMPLED_RECT = 37;
    static final int SAMPLED_1D = 43;
    static final int IMAGE_1D = 44;
    static final int SAMPLED_CUBE_ARRAY = 45;
    static final int SAMPLED_BUFFER = 46;
    static final int IMAGE_BUFFER = 47;
    static final int IMAGE_MS_ARRAY = 48;
    static final int IMAGE_QUERY = 50;
    static final int DERIVATIVE_CONTROL = 51;
    static final int IMAGE_RECT = 36;
    static final int READ_WITHOUT_FORMAT = 55;
    static final int WRITE_WITHOUT_FORMAT = 56;

    private record TypeKey(Type type, Layout layout) {
    }

    private record PointerKey(int storage, int type) {
    }

    final Words debug = new Words();
    final Words annotations = new Words();
    final Words globals = new Words();
    final Words functions = new Words();
    final Words modes = new Words();
    private final Words entries = new Words();
    private final Set<Integer> capabilities = new LinkedHashSet<>();
    private final Map<TypeKey, Integer> types = new HashMap<>();
    private final Map<PointerKey, Integer> pointers = new HashMap<>();
    private final Map<String, Integer> functionTypes = new HashMap<>();
    private final Map<String, Integer> constants = new HashMap<>();
    private final Map<Opaque, Integer> images = new HashMap<>();
    private int bound = 1;
    private int std450;

    Builder() {
        capability(SHADER);
    }

    int id() {
        return bound++;
    }

    void capability(int capability) {
        capabilities.add(capability);
    }

    int std450() {
        if (std450 == 0) {
            std450 = id();
        }
        return std450;
    }

    void name(int id, String name) {
        debug.op(Op.NAME, name, new int[] {id});
    }

    void memberName(int type, int member, String name) {
        debug.op(Op.MEMBER_NAME, name, new int[] {type, member});
    }

    void decorate(int id, int decoration, int... values) {
        int[] operands = new int[values.length + 2];
        operands[0] = id;
        operands[1] = decoration;
        System.arraycopy(values, 0, operands, 2, values.length);
        annotations.op(Op.DECORATE, operands);
    }

    void memberDecorate(int type, int member, int decoration, int... values) {
        int[] operands = new int[values.length + 3];
        operands[0] = type;
        operands[1] = member;
        operands[2] = decoration;
        System.arraycopy(values, 0, operands, 3, values.length);
        annotations.op(Op.MEMBER_DECORATE, operands);
    }

    void entryPoint(int model, int function, String name, List<Integer> interfaceIds) {
        int[] after = interfaceIds.stream().mapToInt(Integer::intValue).toArray();
        entries.op(Op.ENTRY_POINT, name, new int[] {model, function}, after);
    }

    // ---- types

    int type(Type type) {
        return type(type, Layout.NONE);
    }

    int type(Type type, Layout layout) {
        Layout keyed = type instanceof Array || type instanceof Struct ? layout : Layout.NONE;
        TypeKey key = new TypeKey(type, keyed);
        Integer known = types.get(key);
        if (known != null) {
            return known;
        }
        int id;
        switch (type) {
            case Type.Void v -> {
                id = id();
                globals.op(Op.TYPE_VOID, id);
            }
            case Basic basic -> {
                id = id();
                switch (basic.scalar()) {
                    case BOOL -> globals.op(Op.TYPE_BOOL, id);
                    case INT -> globals.op(Op.TYPE_INT, id, 32, 1);
                    case UINT -> globals.op(Op.TYPE_INT, id, 32, 0);
                    case FLOAT -> globals.op(Op.TYPE_FLOAT, id, 32);
                    case DOUBLE -> {
                        capability(FLOAT64);
                        globals.op(Op.TYPE_FLOAT, id, 64);
                    }
                }
            }
            case Vector vector -> {
                int component = type(Type.of(vector.scalar(), 1));
                id = id();
                globals.op(Op.TYPE_VECTOR, id, component, vector.size());
            }
            case Matrix matrix -> {
                int column = type(matrix.column());
                id = id();
                globals.op(Op.TYPE_MATRIX, id, column, matrix.columns());
            }
            case Array array -> {
                int element = type(array.element(), keyed);
                if (array.length() == 0) {
                    id = id();
                    globals.op(Op.TYPE_RUNTIME_ARRAY, id, element);
                } else {
                    int length = constant(Scalar.UINT, array.length());
                    id = id();
                    globals.op(Op.TYPE_ARRAY, id, element, length);
                }
                if (keyed != Layout.NONE) {
                    decorate(id, Op.ARRAY_STRIDE, arrayStride(array, keyed));
                }
            }
            case Struct struct -> id = struct(struct, keyed);
            case Opaque opaque -> id = opaque(opaque);
        }
        types.put(key, id);
        return id;
    }

    private int struct(Struct struct, Layout layout) {
        int[] members = new int[struct.members.size()];
        for (int i = 0; i < members.length; i++) {
            members[i] = type(struct.members.get(i).type(), layout);
        }
        int id = id();
        globals.op(Op.TYPE_STRUCT, prepend(id, members));
        name(id, struct.name);
        int[] offsets = layout == Layout.NONE ? null : offsets(struct, layout);
        for (int i = 0; i < members.length; i++) {
            Member member = struct.members.get(i);
            memberName(id, i, member.name());
            if (offsets == null) {
                continue;
            }
            memberDecorate(id, i, Op.OFFSET, offsets[i]);
            Type inner = member.type();
            while (inner instanceof Array array) {
                inner = array.element();
            }
            if (inner instanceof Matrix matrix) {
                memberDecorate(id, i, member.rowMajor() ? Op.ROW_MAJOR : Op.COL_MAJOR);
                memberDecorate(id, i, Op.MATRIX_STRIDE,
                        matrixStride(matrix, layout, member.rowMajor()));
            }
        }
        return id;
    }

    private int opaque(Opaque opaque) {
        return switch (opaque.usage()) {
            case SAMPLER -> {
                int id = id();
                globals.op(Op.TYPE_SAMPLER, id);
                yield id;
            }
            case COMBINED -> {
                int image = image(opaque);
                int id = id();
                globals.op(Op.TYPE_SAMPLED_IMAGE, id, image);
                yield id;
            }
            case TEXTURE, IMAGE -> image(opaque);
        };
    }

    int image(Opaque opaque) {
        Opaque key = new Opaque("", opaque.sampled(), opaque.dim(), opaque.arrayed(),
                opaque.depth(), opaque.multisampled(),
                opaque.usage() == Usage.IMAGE ? Usage.IMAGE : Usage.TEXTURE);
        Integer known = images.get(key);
        if (known != null) {
            return known;
        }
        boolean storage = opaque.usage() == Usage.IMAGE;
        switch (opaque.dim()) {
            case Type.DIM_1D -> capability(storage ? IMAGE_1D : SAMPLED_1D);
            case Type.DIM_RECT -> capability(storage ? IMAGE_RECT : SAMPLED_RECT);
            case Type.DIM_BUFFER -> capability(storage ? IMAGE_BUFFER : SAMPLED_BUFFER);
            case Type.DIM_CUBE -> {
                if (opaque.arrayed()) {
                    capability(SAMPLED_CUBE_ARRAY);
                }
            }
            default -> {
            }
        }
        if (opaque.multisampled() && opaque.arrayed()) {
            capability(IMAGE_MS_ARRAY);
        }
        if (storage) {
            capability(READ_WITHOUT_FORMAT);
            capability(WRITE_WITHOUT_FORMAT);
        }
        int sampled = type(Type.of(opaque.sampled(), 1));
        int id = id();
        globals.op(Op.TYPE_IMAGE, id, sampled, opaque.dim(), opaque.depth() ? 1 : 0,
                opaque.arrayed() ? 1 : 0, opaque.multisampled() ? 1 : 0, storage ? 2 : 1, 0);
        images.put(key, id);
        return id;
    }

    int pointer(int storage, Type type, Layout layout) {
        int pointee = type(type, layout);
        PointerKey key = new PointerKey(storage, pointee);
        Integer known = pointers.get(key);
        if (known != null) {
            return known;
        }
        int id = id();
        globals.op(Op.TYPE_POINTER, id, storage, pointee);
        pointers.put(key, id);
        return id;
    }

    int functionType(int result, int[] parameters) {
        String key = result + ":" + Arrays.toString(parameters);
        Integer known = functionTypes.get(key);
        if (known != null) {
            return known;
        }
        int id = id();
        globals.op(Op.TYPE_FUNCTION, prepend(id, prepend(result, parameters)));
        functionTypes.put(key, id);
        return id;
    }

    // ---- constants

    int constant(Scalar scalar, int bits) {
        return constant(Type.of(scalar, 1), bits, 0);
    }

    int constantDouble(double value) {
        long bits = Double.doubleToRawLongBits(value);
        return constant(Type.DOUBLE, (int) bits, (int) (bits >>> 32));
    }

    int bool(boolean value) {
        String key = "b" + value;
        Integer known = constants.get(key);
        if (known != null) {
            return known;
        }
        int type = type(Type.BOOL);
        int id = id();
        globals.op(value ? Op.CONSTANT_TRUE : Op.CONSTANT_FALSE, type, id);
        constants.put(key, id);
        return id;
    }

    private int constant(Type type, int low, int high) {
        String key = Type.name(type) + ":" + low + ":" + high;
        Integer known = constants.get(key);
        if (known != null) {
            return known;
        }
        int typeId = type(type);
        int id = id();
        if (type == Type.DOUBLE) {
            globals.op(Op.CONSTANT, typeId, id, low, high);
        } else {
            globals.op(Op.CONSTANT, typeId, id, low);
        }
        constants.put(key, id);
        return id;
    }

    int composite(int type, int[] parts) {
        String key = "c" + type + Arrays.toString(parts);
        Integer known = constants.get(key);
        if (known != null) {
            return known;
        }
        int id = id();
        globals.op(Op.CONSTANT_COMPOSITE, prepend(type, prepend(id, parts)));
        constants.put(key, id);
        return id;
    }

    int nullConstant(int type) {
        String key = "n" + type;
        Integer known = constants.get(key);
        if (known != null) {
            return known;
        }
        int id = id();
        globals.op(Op.CONSTANT_NULL, type, id);
        constants.put(key, id);
        return id;
    }

    static int[] prepend(int first, int[] rest) {
        int[] out = new int[rest.length + 1];
        out[0] = first;
        System.arraycopy(rest, 0, out, 1, rest.length);
        return out;
    }

    // ---- std140 and std430

    static int align(Type type, Layout layout, boolean rowMajor) {
        int align = switch (type) {
            case Basic basic -> scalarSize(basic.scalar());
            case Vector vector -> scalarSize(vector.scalar()) * (vector.size() == 2 ? 2 : 4);
            case Matrix matrix -> align(rowMajor ? new Vector(matrix.scalar(), matrix.columns())
                    : matrix.column(), layout, false);
            case Array array -> align(array.element(), layout, rowMajor);
            case Struct struct -> {
                int widest = 0;
                for (Member member : struct.members) {
                    widest = Math.max(widest, align(member.type(), layout, member.rowMajor()));
                }
                yield widest;
            }
            default -> 4;
        };
        return layout == Layout.STD140 && (type instanceof Matrix || type instanceof Array
                || type instanceof Struct) ? roundUp(align, 16) : align;
    }

    static int size(Type type, Layout layout, boolean rowMajor) {
        return switch (type) {
            case Basic basic -> scalarSize(basic.scalar());
            case Vector vector -> scalarSize(vector.scalar()) * vector.size();
            case Matrix matrix -> (rowMajor ? matrix.rows() : matrix.columns())
                    * matrixStride(matrix, layout, rowMajor);
            case Array array -> array.length() * arrayStride(array, layout);
            case Struct struct -> {
                int[] offsets = offsets(struct, layout);
                if (offsets.length == 0) {
                    yield 0;
                }
                Member last = struct.members.getLast();
                int end = offsets[offsets.length - 1] + size(last.type(), layout, last.rowMajor());
                yield roundUp(end, align(struct, layout, false));
            }
            default -> 0;
        };
    }

    static int arrayStride(Array array, Layout layout) {
        Type element = array.element();
        int align = align(element, layout, false);
        if (layout == Layout.STD140) {
            align = roundUp(align, 16);
        }
        return roundUp(size(element, layout, false), align);
    }

    static int matrixStride(Matrix matrix, Layout layout, boolean rowMajor) {
        Vector vector = rowMajor ? new Vector(matrix.scalar(), matrix.columns()) : matrix.column();
        int align = align(vector, layout, false);
        return layout == Layout.STD140 ? roundUp(align, 16) : align;
    }

    static int[] offsets(Struct struct, Layout layout) {
        int[] offsets = new int[struct.members.size()];
        int offset = 0;
        for (int i = 0; i < offsets.length; i++) {
            Member member = struct.members.get(i);
            int align = align(member.type(), layout, member.rowMajor());
            offset = member.offset() >= 0 ? member.offset() : roundUp(offset, align);
            offsets[i] = offset;
            offset += size(member.type(), layout, member.rowMajor());
        }
        return offsets;
    }

    private static int scalarSize(Scalar scalar) {
        return scalar == Scalar.DOUBLE ? 8 : 4;
    }

    static int roundUp(int value, int multiple) {
        return (value + multiple - 1) / multiple * multiple;
    }

    // ---- the whole module

    // glsl is source language 2
    int[] assemble(int model, int addressing, int glslVersion) {
        Words out = new Words();
        out.add(0x07230203);
        out.add(0x00010000);
        out.add(0);
        out.add(bound);
        out.add(0);
        for (int capability : capabilities) {
            out.op(Op.CAPABILITY, capability);
        }
        if (std450 != 0) {
            out.op(Op.EXT_INST_IMPORT, "GLSL.std.450", new int[] {std450});
        }
        out.op(Op.MEMORY_MODEL, addressing, model);
        out.addAll(entries);
        out.addAll(modes);
        out.op(Op.SOURCE, 2, glslVersion);
        out.addAll(debug);
        out.addAll(annotations);
        out.addAll(globals);
        out.addAll(functions);
        return out.toArray();
    }
}
