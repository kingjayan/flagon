package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import java.util.List;

sealed interface Type {
    Type VOID = new Void();
    Type BOOL = new Basic(Scalar.BOOL);
    Type INT = new Basic(Scalar.INT);
    Type UINT = new Basic(Scalar.UINT);
    Type FLOAT = new Basic(Scalar.FLOAT);
    Type DOUBLE = new Basic(Scalar.DOUBLE);

    // SPIR-V Dim
    int DIM_1D = 0;
    int DIM_2D = 1;
    int DIM_3D = 2;
    int DIM_CUBE = 3;
    int DIM_RECT = 4;
    int DIM_BUFFER = 5;

    record Void() implements Type {
    }

    record Basic(Scalar scalar) implements Type {
    }

    record Vector(Scalar scalar, int size) implements Type {
    }

    record Matrix(Scalar scalar, int columns, int rows) implements Type {
        Vector column() {
            return new Vector(scalar, rows);
        }
    }

    // length 0 is unsized
    record Array(Type element, int length) implements Type {
    }

    enum Usage { COMBINED, TEXTURE, SAMPLER, IMAGE }

    record Opaque(String name, Scalar sampled, int dim, boolean arrayed, boolean depth,
            boolean multisampled, Usage usage) implements Type {
    }

    // offset is -1 unless the layout names one
    record Member(String name, Type type, boolean rowMajor, int offset) {
    }

    // compared by identity: two declarations are two types
    final class Struct implements Type {
        final String name;
        final List<Member> members;

        Struct(String name, List<Member> members) {
            this.name = name;
            this.members = members;
        }

        int member(String field) {
            for (int i = 0; i < members.size(); i++) {
                if (members.get(i).name().equals(field)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    static Type of(Scalar scalar, int size) {
        if (size == 1) {
            return switch (scalar) {
                case BOOL -> BOOL;
                case INT -> INT;
                case UINT -> UINT;
                case FLOAT -> FLOAT;
                case DOUBLE -> DOUBLE;
            };
        }
        return new Vector(scalar, size);
    }

    // the component kind of a scalar, vector or matrix, else null
    static Scalar scalar(Type type) {
        return switch (type) {
            case Basic basic -> basic.scalar();
            case Vector vector -> vector.scalar();
            case Matrix matrix -> matrix.scalar();
            default -> null;
        };
    }

    // components of a scalar or vector, 0 for others
    static int size(Type type) {
        return switch (type) {
            case Basic basic -> 1;
            case Vector vector -> vector.size();
            default -> 0;
        };
    }

    // components of a scalar, vector or matrix
    static int count(Type type) {
        return type instanceof Matrix matrix ? matrix.columns() * matrix.rows() : size(type);
    }

    static boolean numeric(Type type) {
        Scalar scalar = scalar(type);
        return scalar != null && scalar != Scalar.BOOL;
    }

    static boolean floating(Type type) {
        Scalar scalar = scalar(type);
        return scalar == Scalar.FLOAT || scalar == Scalar.DOUBLE;
    }

    static boolean integral(Type type) {
        Scalar scalar = scalar(type);
        return scalar == Scalar.INT || scalar == Scalar.UINT;
    }

    static Type withScalar(Type type, Scalar scalar) {
        return switch (type) {
            case Basic basic -> of(scalar, 1);
            case Vector vector -> new Vector(scalar, vector.size());
            case Matrix matrix -> new Matrix(scalar, matrix.columns(), matrix.rows());
            default -> type;
        };
    }

    static boolean opaque(Type type) {
        return type instanceof Opaque || type instanceof Array array && opaque(array.element())
                || type instanceof Struct struct
                        && struct.members.stream().anyMatch(member -> opaque(member.type()));
    }

    static String name(Type type) {
        return switch (type) {
            case Void v -> "void";
            case Basic basic -> switch (basic.scalar()) {
                case BOOL -> "bool";
                case INT -> "int";
                case UINT -> "uint";
                case FLOAT -> "float";
                case DOUBLE -> "double";
            };
            case Vector vector -> prefix(vector.scalar()) + "vec" + vector.size();
            case Matrix matrix -> (matrix.scalar() == Scalar.DOUBLE ? "dmat" : "mat")
                    + (matrix.columns() == matrix.rows() ? "" + matrix.columns()
                            : matrix.columns() + "x" + matrix.rows());
            case Array array -> name(array.element()) + "["
                    + (array.length() == 0 ? "" : array.length()) + "]";
            case Opaque opaque -> opaque.name();
            case Struct struct -> struct.name;
        };
    }

    static String prefix(Scalar scalar) {
        return switch (scalar) {
            case BOOL -> "b";
            case INT -> "i";
            case UINT -> "u";
            case FLOAT -> "";
            case DOUBLE -> "d";
        };
    }
}
