package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;

// compile-time values per component: boolean[], int[] (int and uint), or double[] (float, double)
final class Fold {
    private Fold() {
    }

    static int length(Object components) {
        return switch (components) {
            case boolean[] b -> b.length;
            case int[] i -> i.length;
            case double[] d -> d.length;
            default -> 0;
        };
    }

    static Object empty(Scalar scalar, int length) {
        return switch (scalar) {
            case BOOL -> new boolean[length];
            case INT, UINT -> new int[length];
            case FLOAT, DOUBLE -> new double[length];
        };
    }

    static Object pick(Object components, int[] indices) {
        Object out = switch (components) {
            case boolean[] b -> new boolean[indices.length];
            case int[] i -> new int[indices.length];
            default -> new double[indices.length];
        };
        for (int i = 0; i < indices.length; i++) {
            System.arraycopy(components, indices[i], out, i, 1);
        }
        return out;
    }

    static Object concat(Object[] parts, Scalar scalar) {
        int total = 0;
        for (Object part : parts) {
            total += length(part);
        }
        Object out = empty(scalar, total);
        int at = 0;
        for (Object part : parts) {
            Object converted = convert(part, scalar);
            int length = length(converted);
            System.arraycopy(converted, 0, out, at, length);
            at += length;
        }
        return out;
    }

    // one value repeated
    static Object splat(Object components, int length) {
        int[] indices = new int[length];
        return pick(components, indices);
    }

    static Object convert(Object components, Scalar to) {
        int length = length(components);
        Object out = empty(to, length);
        for (int i = 0; i < length; i++) {
            switch (out) {
                case boolean[] b -> b[i] = switch (components) {
                    case boolean[] from -> from[i];
                    case int[] from -> from[i] != 0;
                    default -> ((double[]) components)[i] != 0;
                };
                case int[] n -> n[i] = switch (components) {
                    case boolean[] from -> from[i] ? 1 : 0;
                    case int[] from -> from[i];
                    default -> to == Scalar.UINT ? (int) (long) ((double[]) components)[i]
                            : (int) ((double[]) components)[i];
                };
                default -> ((double[]) out)[i] = round(to, switch (components) {
                    case boolean[] from -> from[i] ? 1 : 0;
                    case int[] from -> from[i];
                    default -> ((double[]) components)[i];
                });
            }
        }
        return out;
    }

    // a uint array read as unsigned
    static Object convertFrom(Object components, Scalar from, Scalar to) {
        if (from == Scalar.UINT && components instanceof int[] values
                && (to == Scalar.FLOAT || to == Scalar.DOUBLE)) {
            double[] out = new double[values.length];
            for (int i = 0; i < values.length; i++) {
                out[i] = round(to, Integer.toUnsignedLong(values[i]));
            }
            return out;
        }
        return convert(components, to);
    }

    private static double round(Scalar scalar, double value) {
        return scalar == Scalar.FLOAT ? (float) value : value;
    }

    static Object negate(Object components, Scalar scalar) {
        return switch (components) {
            case int[] values -> map(values, v -> -v);
            case double[] values -> {
                double[] out = new double[values.length];
                for (int i = 0; i < values.length; i++) {
                    out[i] = -values[i];
                }
                yield out;
            }
            default -> null;
        };
    }

    static Object not(Object components) {
        return switch (components) {
            case boolean[] values -> {
                boolean[] out = new boolean[values.length];
                for (int i = 0; i < values.length; i++) {
                    out[i] = !values[i];
                }
                yield out;
            }
            case int[] values -> map(values, v -> ~v);
            default -> null;
        };
    }

    private interface IntOp {
        int apply(int value);
    }

    private static int[] map(int[] values, IntOp op) {
        int[] out = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = op.apply(values[i]);
        }
        return out;
    }

    // component-wise; both sides already the same length and kind; null when it does not fold
    static Object binary(String op, Object left, Object right, Scalar scalar) {
        int length = length(left);
        switch (left) {
            case double[] a -> {
                double[] b = (double[]) right;
                if (isComparison(op)) {
                    boolean[] out = new boolean[length];
                    for (int i = 0; i < length; i++) {
                        out[i] = compare(op, Double.compare(a[i], b[i]), a[i] == b[i]);
                    }
                    return out;
                }
                if (!op.equals("+") && !op.equals("-") && !op.equals("*") && !op.equals("/")) {
                    return null;
                }
                double[] out = new double[length];
                for (int i = 0; i < length; i++) {
                    out[i] = round(scalar, switch (op) {
                        case "+" -> a[i] + b[i];
                        case "-" -> a[i] - b[i];
                        case "*" -> a[i] * b[i];
                        default -> a[i] / b[i];
                    });
                }
                return out;
            }
            case int[] a -> {
                int[] b = (int[]) right;
                boolean unsigned = scalar == Scalar.UINT;
                if (isComparison(op)) {
                    boolean[] out = new boolean[length];
                    for (int i = 0; i < length; i++) {
                        int order = unsigned ? Integer.compareUnsigned(a[i], b[i])
                                : Integer.compare(a[i], b[i]);
                        out[i] = compare(op, order, a[i] == b[i]);
                    }
                    return out;
                }
                int[] out = new int[length];
                for (int i = 0; i < length; i++) {
                    if ((op.equals("/") || op.equals("%")) && b[i] == 0) {
                        return null;
                    }
                    out[i] = switch (op) {
                        case "+" -> a[i] + b[i];
                        case "-" -> a[i] - b[i];
                        case "*" -> a[i] * b[i];
                        case "/" -> unsigned ? Integer.divideUnsigned(a[i], b[i]) : a[i] / b[i];
                        case "%" -> unsigned ? Integer.remainderUnsigned(a[i], b[i]) : a[i] % b[i];
                        case "&" -> a[i] & b[i];
                        case "|" -> a[i] | b[i];
                        case "^" -> a[i] ^ b[i];
                        case "<<" -> a[i] << b[i];
                        case ">>" -> unsigned ? a[i] >>> b[i] : a[i] >> b[i];
                        default -> 0;
                    };
                }
                return out;
            }
            case boolean[] a -> {
                boolean[] b = (boolean[]) right;
                boolean[] out = new boolean[length];
                for (int i = 0; i < length; i++) {
                    out[i] = switch (op) {
                        case "==" -> a[i] == b[i];
                        case "!=", "^^" -> a[i] != b[i];
                        case "&&" -> a[i] && b[i];
                        case "||" -> a[i] || b[i];
                        default -> false;
                    };
                }
                return out;
            }
            default -> {
                return null;
            }
        }
    }

    private static boolean isComparison(String op) {
        return switch (op) {
            case "<", ">", "<=", ">=", "==", "!=" -> true;
            default -> false;
        };
    }

    private static boolean compare(String op, int order, boolean equal) {
        return switch (op) {
            case "<" -> order < 0;
            case ">" -> order > 0;
            case "<=" -> order <= 0;
            case ">=" -> order >= 0;
            case "==" -> equal;
            default -> !equal;
        };
    }

    static boolean allTrue(Object components) {
        for (boolean value : (boolean[]) components) {
            if (!value) {
                return false;
            }
        }
        return true;
    }
}
