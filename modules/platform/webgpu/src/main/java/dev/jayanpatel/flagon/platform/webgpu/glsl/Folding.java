package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.List;

// constant folding on per-component values; matrices are column major
final class Folding {
    private Folding() {
    }

    static double wrap(double value, int base) {
        return switch (base) {
            case Type.INT -> (int) (long) value;
            case Type.UINT -> (long) value & 0xFFFFFFFFL;
            case Type.BOOL -> value != 0 ? 1 : 0;
            default -> (float) value;
        };
    }

    static double convert(double value, int from, int to) {
        if (to == Type.BOOL) {
            return value != 0 ? 1 : 0;
        }
        if (to == Type.FLOAT) {
            return (float) value;
        }
        if (from == Type.FLOAT) {
            value = value < 0 ? Math.ceil(value) : Math.floor(value);
        }
        return wrap(value, to);
    }

    private static double at(double[] values, int index) {
        return values.length == 1 ? values[0] : values[index];
    }

    static double[] unary(String operator, Type type, double[] value) {
        double[] out = new double[value.length];
        for (int index = 0; index < value.length; index++) {
            double v = value[index];
            out[index] = wrap(switch (operator) {
                case "-" -> -v;
                case "~" -> type.base == Type.UINT ? ~(long) v : ~(int) v;
                case "!" -> v == 0 ? 1 : 0;
                default -> v;
            }, type.base);
        }
        return out;
    }

    static double[] binary(String operator, Type left, Type right, Type result, double[] a,
                           double[] b) {
        if (operator.equals("*") && (left.isMatrix() || right.isMatrix())
                && !(left.isScalar() || right.isScalar())) {
            return multiply(left, right, result, a, b);
        }
        switch (operator) {
            case "==", "!=" -> {
                boolean equal = a.length == b.length;
                for (int index = 0; equal && index < a.length; index++) {
                    equal = a[index] == b[index];
                }
                return new double[] {equal == operator.equals("==") ? 1 : 0};
            }
            case "<" -> {
                return new double[] {a[0] < b[0] ? 1 : 0};
            }
            case ">" -> {
                return new double[] {a[0] > b[0] ? 1 : 0};
            }
            case "<=" -> {
                return new double[] {a[0] <= b[0] ? 1 : 0};
            }
            case ">=" -> {
                return new double[] {a[0] >= b[0] ? 1 : 0};
            }
            case "&&" -> {
                return new double[] {a[0] != 0 && b[0] != 0 ? 1 : 0};
            }
            case "||" -> {
                return new double[] {a[0] != 0 || b[0] != 0 ? 1 : 0};
            }
            case "^^" -> {
                return new double[] {(a[0] != 0) != (b[0] != 0) ? 1 : 0};
            }
            default -> {
            }
        }
        int count = Math.max(a.length, b.length);
        double[] out = new double[count];
        int base = result.base;
        for (int index = 0; index < count; index++) {
            double x = at(a, index);
            double y = at(b, index);
            double value;
            switch (operator) {
                case "+" -> value = x + y;
                case "-" -> value = x - y;
                case "*" -> value = base == Type.FLOAT ? x * y : multiplyInt(x, y, base);
                case "/" -> {
                    if (base == Type.FLOAT) {
                        value = (float) x / (float) y;
                    } else if (y == 0) {
                        value = 0;
                    } else if (base == Type.UINT) {
                        value = (long) x / (long) y;
                    } else {
                        value = (int) x / (int) y;
                    }
                }
                case "%" -> {
                    if (y == 0) {
                        value = 0;
                    } else if (base == Type.UINT) {
                        value = (long) x % (long) y;
                    } else {
                        value = (int) x % (int) y;
                    }
                }
                case "&" -> value = (long) x & (long) y;
                case "|" -> value = (long) x | (long) y;
                case "^" -> value = (long) x ^ (long) y;
                case "<<" -> value = (long) x << ((long) y & 31);
                case ">>" -> value = base == Type.UINT ? (long) x >>> ((long) y & 31)
                        : (int) x >> ((long) y & 31);
                default -> throw new IllegalStateException(operator);
            }
            out[index] = wrap(value, base);
        }
        return out;
    }

    private static double multiplyInt(double x, double y, int base) {
        long product = (long) x * (long) y;
        return base == Type.UINT ? product & 0xFFFFFFFFL : (int) product;
    }

    // linear algebra products of matrices and vectors
    private static double[] multiply(Type left, Type right, Type result, double[] a,
                                     double[] b) {
        int rows = left.isVector() ? 1 : left.rows;
        int inner = left.isVector() ? left.rows : left.columns;
        int columns = right.isVector() ? 1 : right.columns;
        double[] out = new double[result.components()];
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < rows; row++) {
                double sum = 0;
                for (int k = 0; k < inner; k++) {
                    double x = left.isVector() ? a[k] : a[k * left.rows + row];
                    double y = right.isVector() ? b[k] : b[column * right.rows + k];
                    sum += x * y;
                }
                out[column * rows + row] = (float) sum;
            }
        }
        return out;
    }

    // a constructor of a scalar, vector or matrix, or null when some argument is unknown
    static double[] construct(Type type, List<Ast.Expression> arguments) {
        for (Ast.Expression argument : arguments) {
            if (argument.constant == null) {
                return null;
            }
        }
        int count = type.components();
        double[] out = new double[count];
        Ast.Expression first = arguments.get(0);
        if (type.isMatrix() && arguments.size() == 1 && first.type.isScalar()) {
            double value = convert(first.constant[0], first.type.base, Type.FLOAT);
            for (int column = 0; column < Math.min(type.columns, type.rows); column++) {
                out[column * type.rows + column] = value;
            }
            return out;
        }
        if (type.isMatrix() && arguments.size() == 1 && first.type.isMatrix()) {
            for (int column = 0; column < type.columns; column++) {
                for (int row = 0; row < type.rows; row++) {
                    out[column * type.rows + row] = column < first.type.columns
                            && row < first.type.rows
                            ? first.constant[column * first.type.rows + row]
                            : column == row ? 1 : 0;
                }
            }
            return out;
        }
        if (arguments.size() == 1 && first.type.isScalar()) {
            double value = convert(first.constant[0], first.type.base, type.base);
            java.util.Arrays.fill(out, value);
            return out;
        }
        int at = 0;
        for (Ast.Expression argument : arguments) {
            for (int index = 0; index < argument.constant.length && at < count; index++) {
                out[at++] = convert(argument.constant[index], argument.type.base, type.base);
            }
        }
        return out;
    }

    // component-wise built-ins with constant arguments
    static double[] call(String name, Type result, List<Ast.Expression> arguments) {
        for (Ast.Expression argument : arguments) {
            if (argument.constant == null || argument.type.isMatrix()) {
                return null;
            }
        }
        if (result.isMatrix() || arguments.isEmpty()) {
            return null;
        }
        double[] a = arguments.get(0).constant;
        double[] b = arguments.size() > 1 ? arguments.get(1).constant : null;
        double[] c = arguments.size() > 2 ? arguments.get(2).constant : null;
        switch (name) {
            case "length" -> {
                return new double[] {(float) Math.sqrt(dot(a, a))};
            }
            case "dot" -> {
                return new double[] {(float) dot(a, b)};
            }
            case "distance" -> {
                double sum = 0;
                for (int index = 0; index < a.length; index++) {
                    sum += (a[index] - b[index]) * (a[index] - b[index]);
                }
                return new double[] {(float) Math.sqrt(sum)};
            }
            case "any", "all" -> {
                boolean any = false;
                boolean all = true;
                for (double value : a) {
                    any |= value != 0;
                    all &= value != 0;
                }
                return new double[] {(name.equals("any") ? any : all) ? 1 : 0};
            }
            default -> {
            }
        }
        int count = result.components();
        double[] out = new double[count];
        int base = result.base;
        for (int index = 0; index < count; index++) {
            double x = at(a, index);
            double y = b == null ? 0 : at(b, index);
            double z = c == null ? 0 : at(c, index);
            double value;
            switch (name) {
                case "radians" -> value = x * Math.PI / 180;
                case "degrees" -> value = x * 180 / Math.PI;
                case "sin" -> value = Math.sin(x);
                case "cos" -> value = Math.cos(x);
                case "tan" -> value = Math.tan(x);
                case "asin" -> value = Math.asin(x);
                case "acos" -> value = Math.acos(x);
                case "atan" -> value = b == null ? Math.atan(x) : Math.atan2(x, y);
                case "pow" -> value = Math.pow(x, y);
                case "exp" -> value = Math.exp(x);
                case "log" -> value = Math.log(x);
                case "exp2" -> value = Math.pow(2, x);
                case "log2" -> value = Math.log(x) / Math.log(2);
                case "sqrt" -> value = Math.sqrt(x);
                case "inversesqrt" -> value = 1 / Math.sqrt(x);
                case "abs" -> value = Math.abs(x);
                case "sign" -> value = Math.signum(x);
                case "floor" -> value = Math.floor(x);
                case "ceil" -> value = Math.ceil(x);
                case "trunc" -> value = x < 0 ? Math.ceil(x) : Math.floor(x);
                case "round", "roundEven" -> value = Math.rint(x);
                case "fract" -> value = x - Math.floor(x);
                case "mod" -> value = x - y * Math.floor(x / y);
                case "min" -> value = Math.min(x, y);
                case "max" -> value = Math.max(x, y);
                case "clamp" -> value = Math.min(Math.max(x, y), z);
                case "step" -> value = x > y ? 0 : 1;
                case "not" -> value = x == 0 ? 1 : 0;
                case "lessThan" -> value = x < y ? 1 : 0;
                case "lessThanEqual" -> value = x <= y ? 1 : 0;
                case "greaterThan" -> value = x > y ? 1 : 0;
                case "greaterThanEqual" -> value = x >= y ? 1 : 0;
                case "equal" -> value = x == y ? 1 : 0;
                case "notEqual" -> value = x != y ? 1 : 0;
                default -> {
                    return null;
                }
            }
            out[index] = wrap(value, base);
        }
        return out;
    }

    private static double dot(double[] a, double[] b) {
        double sum = 0;
        for (int index = 0; index < a.length; index++) {
            sum += a[index] * b[index];
        }
        return sum;
    }
}
