package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// a glsl es type: scalar, vector, matrix, sampler, struct or array
public final class Type {
    public static final int VOID = 0;
    public static final int BOOL = 1;
    public static final int INT = 2;
    public static final int UINT = 3;
    public static final int FLOAT = 4;
    public static final int SAMPLER = 5;
    public static final int STRUCT = 6;

    public static final int DIM_2D = 0;
    public static final int DIM_3D = 1;
    public static final int DIM_CUBE = 2;
    public static final int DIM_2D_ARRAY = 3;

    public static final Type VOID_TYPE = new Type(VOID, 1, 1);
    public static final Type BOOL_TYPE = new Type(BOOL, 1, 1);
    public static final Type INT_TYPE = new Type(INT, 1, 1);
    public static final Type UINT_TYPE = new Type(UINT, 1, 1);
    public static final Type FLOAT_TYPE = new Type(FLOAT, 1, 1);

    public final int base;
    // vector size, or rows of a matrix
    public final int rows;
    // matrix columns; 1 for scalars and vectors
    public final int columns;
    // samplers
    public final int dimension;
    public final boolean shadow;
    public final int sampled;
    // structs
    public final String name;
    public final List<Field> fields;
    // arrays: element type and length, 0 when unsized
    public final Type element;
    public final int length;

    public record Field(String name, Type type) {
    }

    private Type(int base, int rows, int columns) {
        this(base, rows, columns, 0, false, FLOAT, null, null, null, -1);
    }

    private Type(int base, int rows, int columns, int dimension, boolean shadow, int sampled,
                 String name, List<Field> fields, Type element, int length) {
        this.base = base;
        this.rows = rows;
        this.columns = columns;
        this.dimension = dimension;
        this.shadow = shadow;
        this.sampled = sampled;
        this.name = name;
        this.fields = fields;
        this.element = element;
        this.length = length;
    }

    public static Type scalar(int base) {
        return switch (base) {
            case BOOL -> BOOL_TYPE;
            case INT -> INT_TYPE;
            case UINT -> UINT_TYPE;
            case FLOAT -> FLOAT_TYPE;
            default -> VOID_TYPE;
        };
    }

    public static Type vector(int base, int size) {
        return size == 1 ? scalar(base) : new Type(base, size, 1);
    }

    public static Type matrix(int columns, int rows) {
        return new Type(FLOAT, rows, columns);
    }

    public static Type sampler(int dimension, boolean shadow, int sampled) {
        return new Type(SAMPLER, 1, 1, dimension, shadow, sampled, null, null, null, -1);
    }

    public static Type struct(String name, List<Field> fields) {
        return new Type(STRUCT, 1, 1, 0, false, FLOAT, name, fields, null, -1);
    }

    public static Type array(Type element, int length) {
        return new Type(element.base, element.rows, element.columns, element.dimension,
                element.shadow, element.sampled, element.name, element.fields, element, length);
    }

    public boolean isArray() {
        return element != null;
    }

    public boolean isScalar() {
        return !isArray() && base >= BOOL && base <= FLOAT && rows == 1 && columns == 1;
    }

    public boolean isVector() {
        return !isArray() && base >= BOOL && base <= FLOAT && rows > 1 && columns == 1;
    }

    public boolean isMatrix() {
        return !isArray() && base == FLOAT && columns > 1;
    }

    public boolean isNumeric() {
        return !isArray() && (base == INT || base == UINT || base == FLOAT);
    }

    public boolean isSampler() {
        return !isArray() && base == SAMPLER;
    }

    public boolean isStruct() {
        return !isArray() && base == STRUCT;
    }

    public boolean holdsSampler() {
        if (isArray()) {
            return element.holdsSampler();
        }
        if (base == SAMPLER) {
            return true;
        }
        if (base == STRUCT) {
            for (Field field : fields) {
                if (field.type.holdsSampler()) {
                    return true;
                }
            }
        }
        return false;
    }

    // scalar components of a scalar, vector or matrix
    public int components() {
        return rows * columns;
    }

    public Type scalarType() {
        return scalar(base);
    }

    public Type column() {
        return vector(base, rows);
    }

    public Type withSize(int size) {
        return vector(base, size);
    }

    public Field field(String wanted) {
        if (fields != null) {
            for (Field field : fields) {
                if (field.name.equals(wanted)) {
                    return field;
                }
            }
        }
        return null;
    }

    public String glsl() {
        if (isArray()) {
            return element.glsl() + "[" + (length == 0 ? "" : Integer.toString(length)) + "]";
        }
        return switch (base) {
            case VOID -> "void";
            case STRUCT -> name;
            case SAMPLER -> samplerName();
            default -> {
                String prefix = switch (base) {
                    case BOOL -> "b";
                    case INT -> "i";
                    case UINT -> "u";
                    default -> "";
                };
                if (columns > 1) {
                    yield columns == rows ? "mat" + columns : "mat" + columns + "x" + rows;
                }
                if (rows > 1) {
                    yield prefix + "vec" + rows;
                }
                yield switch (base) {
                    case BOOL -> "bool";
                    case INT -> "int";
                    case UINT -> "uint";
                    default -> "float";
                };
            }
        };
    }

    private String samplerName() {
        String prefix = sampled == INT ? "i" : sampled == UINT ? "u" : "";
        String dim = switch (dimension) {
            case DIM_3D -> "3D";
            case DIM_CUBE -> "Cube";
            case DIM_2D_ARRAY -> "2DArray";
            default -> "2D";
        };
        return prefix + "sampler" + dim + (shadow ? "Shadow" : "");
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Type that)) {
            return false;
        }
        if (isArray() || that.isArray()) {
            return isArray() && that.isArray() && length == that.length
                    && element.equals(that.element);
        }
        if (base != that.base) {
            return false;
        }
        if (base == STRUCT) {
            return Objects.equals(name, that.name);
        }
        if (base == SAMPLER) {
            return dimension == that.dimension && shadow == that.shadow
                    && sampled == that.sampled;
        }
        return rows == that.rows && columns == that.columns;
    }

    @Override
    public int hashCode() {
        return Objects.hash(base, rows, columns, name, length, dimension, shadow, sampled);
    }

    @Override
    public String toString() {
        return glsl();
    }

    static List<Field> copy(List<Field> fields) {
        return new ArrayList<>(fields);
    }
}
