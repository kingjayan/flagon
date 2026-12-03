package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.Map;

// std140 layout for uniforms, and the wgsl storage types that match it
public final class Std140 {
    private Std140() {
    }

    // samplers have no storage
    public static boolean opaque(Type type) {
        return type.isSampler() || type.isArray() && type.element.isSampler();
    }

    public static int roundUp(int value, int to) {
        return (value + to - 1) / to * to;
    }

    public static int align(Type type) {
        if (type.isArray() || type.isStruct() || type.isMatrix()) {
            return 16;
        }
        return type.rows == 1 ? 4 : type.rows == 2 ? 8 : 16;
    }

    public static int size(Type type, boolean rowMajor) {
        if (type.isArray()) {
            return stride(type.element, rowMajor) * type.length;
        }
        if (type.isStruct()) {
            int offset = 0;
            for (Type.Field field : type.fields) {
                if (opaque(field.type())) {
                    continue;
                }
                offset = roundUp(offset, align(field.type())) + size(field.type(), rowMajor);
            }
            return roundUp(Math.max(offset, 16), 16);
        }
        if (type.isMatrix()) {
            return 16 * (rowMajor ? type.rows : type.columns);
        }
        return 4 * type.rows;
    }

    // array element stride
    public static int stride(Type element, boolean rowMajor) {
        return roundUp(size(element, rowMajor), 16);
    }

    public static int fieldOffset(Type struct, String name, boolean rowMajor) {
        int offset = 0;
        for (Type.Field field : struct.fields) {
            if (opaque(field.type())) {
                continue;
            }
            offset = roundUp(offset, align(field.type()));
            if (field.name().equals(name)) {
                return offset;
            }
            offset += size(field.type(), rowMajor);
        }
        return -1;
    }

    static String scalar(int base) {
        return switch (base) {
            case Type.INT -> "i32";
            case Type.FLOAT -> "f32";
            default -> "u32";
        };
    }

    // the storage type; struct declarations are added to structs
    static String storage(Type type, boolean rowMajor, Map<String, String> structs) {
        if (type.isArray()) {
            Type element = type.element;
            String inner = element.isScalar() || element.isVector()
                    ? "vec4<" + scalar(element.base) + ">" : storage(element, rowMajor, structs);
            return "array<" + inner + ", " + type.length + ">";
        }
        if (type.isStruct()) {
            String name = (rowMajor ? "gpu_stdr_" : "gpu_std_") + type.name;
            if (!structs.containsKey(name)) {
                structs.put(name, "");
                StringBuilder out = new StringBuilder("struct ").append(name).append(" {\n");
                int offset = 0;
                int count = 0;
                java.util.List<Type.Field> fields = new java.util.ArrayList<>();
                for (Type.Field field : type.fields) {
                    if (!opaque(field.type())) {
                        fields.add(field);
                    }
                }
                int total = size(type, rowMajor);
                for (int index = 0; index < fields.size(); index++) {
                    Type.Field field = fields.get(index);
                    offset = roundUp(offset, align(field.type()));
                    int end;
                    if (index + 1 < fields.size()) {
                        end = roundUp(offset + size(field.type(), rowMajor),
                                align(fields.get(index + 1).type()));
                    } else {
                        end = total;
                    }
                    out.append("  @align(").append(align(field.type())).append(") @size(")
                            .append(end - offset).append(") f_").append(field.name())
                            .append(": ").append(storage(field.type(), rowMajor, structs))
                            .append(",\n");
                    offset += size(field.type(), rowMajor);
                    count++;
                }
                if (count == 0) {
                    out.append("  gpu_pad: vec4<f32>,\n");
                }
                structs.put(name, out.append("}\n").toString());
            }
            return name;
        }
        if (type.isMatrix()) {
            int columns = rowMajor ? type.rows : type.columns;
            int rows = rowMajor ? type.columns : type.rows;
            return rows == 2 ? "array<vec4<f32>, " + columns + ">"
                    : "mat" + columns + "x" + rows + "<f32>";
        }
        if (type.isVector()) {
            return "vec" + type.rows + "<" + scalar(type.base) + ">";
        }
        return scalar(type.base);
    }

    // whether reading the storage form needs a conversion to the value form
    static boolean converts(Type type, boolean rowMajor) {
        if (type.isArray()) {
            Type element = type.element;
            if (element.isMatrix()) {
                return converts(element, rowMajor);
            }
            return !(element.isVector() && element.rows == 4 && element.base != Type.BOOL);
        }
        if (type.isStruct()) {
            return true;
        }
        if (type.isMatrix()) {
            return rowMajor || type.rows == 2;
        }
        return type.base == Type.BOOL;
    }
}
