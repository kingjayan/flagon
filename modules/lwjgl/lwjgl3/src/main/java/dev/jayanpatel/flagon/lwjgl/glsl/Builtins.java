package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Expr;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Builder.Layout;
import dev.jayanpatel.flagon.lwjgl.glsl.Generator.LValue;
import dev.jayanpatel.flagon.lwjgl.glsl.Generator.Symbol;
import dev.jayanpatel.flagon.lwjgl.glsl.Generator.Value;
import dev.jayanpatel.flagon.lwjgl.glsl.Generator.Var;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Basic;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Opaque;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Usage;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Vector;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

// built-in variables and functions
final class Builtins {
    // GLSL.std.450 instructions
    private static final Map<String, Integer> UNARY = Map.ofEntries(Map.entry("round", 1),
            Map.entry("roundEven", 2), Map.entry("trunc", 3), Map.entry("floor", 8),
            Map.entry("ceil", 9), Map.entry("fract", 10), Map.entry("radians", 11),
            Map.entry("degrees", 12), Map.entry("sin", 13), Map.entry("cos", 14),
            Map.entry("tan", 15), Map.entry("asin", 16), Map.entry("acos", 17),
            Map.entry("sinh", 19), Map.entry("cosh", 20), Map.entry("tanh", 21),
            Map.entry("asinh", 22), Map.entry("acosh", 23), Map.entry("atanh", 24),
            Map.entry("exp", 27), Map.entry("log", 28), Map.entry("exp2", 29),
            Map.entry("log2", 30), Map.entry("sqrt", 31), Map.entry("inversesqrt", 32),
            Map.entry("normalize", 69));
    private static final int FABS = 4;
    private static final int SABS = 5;
    private static final int FSIGN = 6;
    private static final int SSIGN = 7;
    private static final int ATAN = 18;
    private static final int ATAN2 = 25;
    private static final int POW = 26;
    private static final int DETERMINANT = 33;
    private static final int INVERSE = 34;
    private static final int MODF = 35;
    private static final int FMIN = 37;
    private static final int UMIN = 38;
    private static final int SMIN = 39;
    private static final int FMAX = 40;
    private static final int UMAX = 41;
    private static final int SMAX = 42;
    private static final int FCLAMP = 43;
    private static final int UCLAMP = 44;
    private static final int SCLAMP = 45;
    private static final int FMIX = 46;
    private static final int STEP = 48;
    private static final int SMOOTHSTEP = 49;
    private static final int FMA = 50;
    private static final int FREXP = 51;
    private static final int LDEXP = 53;
    private static final int LENGTH = 66;
    private static final int DISTANCE = 67;
    private static final int CROSS = 68;
    private static final int FACEFORWARD = 70;
    private static final int REFLECT = 71;
    private static final int REFRACT = 72;
    private static final int FIND_LSB = 73;
    private static final int FIND_SMSB = 74;
    private static final int FIND_UMSB = 75;
    private static final Map<String, Integer> PACK = Map.of("packSnorm4x8", 54,
            "packUnorm4x8", 55, "packSnorm2x16", 56, "packUnorm2x16", 57, "packHalf2x16", 58);
    private static final Map<String, Integer> UNPACK = Map.of("unpackSnorm2x16", 60,
            "unpackUnorm2x16", 61, "unpackHalf2x16", 62, "unpackSnorm4x8", 63,
            "unpackUnorm4x8", 64);

    // image operands
    private static final int BIAS = 0x1;
    private static final int LOD = 0x2;
    private static final int GRAD = 0x4;
    private static final int CONST_OFFSET = 0x8;
    private static final int SAMPLE = 0x40;

    private static final Map<String, Integer> ATOMICS = Map.of("atomicAdd", Op.ATOMIC_I_ADD,
            "atomicMin", Op.ATOMIC_S_MIN, "atomicMax", Op.ATOMIC_S_MAX, "atomicAnd",
            Op.ATOMIC_AND, "atomicOr", Op.ATOMIC_OR, "atomicXor", Op.ATOMIC_XOR,
            "atomicExchange", Op.ATOMIC_EXCHANGE, "atomicCompSwap", Op.ATOMIC_COMPARE_EXCHANGE);
    private static final Set<String> IMPURE = Set.of("modf", "frexp", "barrier",
            "memoryBarrier", "memoryBarrierShared", "groupMemoryBarrier", "atomicAdd",
            "atomicMin", "atomicMax", "atomicAnd", "atomicOr", "atomicXor", "atomicExchange",
            "atomicCompSwap");
    private static final Set<String> OTHER = Set.of("abs", "sign", "atan", "pow", "min", "max",
            "clamp", "mix", "step", "smoothstep", "fma", "length", "distance", "dot", "cross",
            "faceforward", "reflect", "refract", "mod", "modf", "frexp", "ldexp", "isnan", "isinf",
            "floatBitsToInt", "floatBitsToUint", "intBitsToFloat", "uintBitsToFloat",
            "lessThan", "lessThanEqual", "greaterThan", "greaterThanEqual", "equal", "notEqual",
            "any", "all", "not", "matrixCompMult", "outerProduct", "transpose", "determinant",
            "inverse", "dFdx", "dFdy", "fwidth", "dFdxFine", "dFdyFine", "fwidthFine",
            "dFdxCoarse", "dFdyCoarse", "fwidthCoarse", "texture", "textureLod", "textureGrad",
            "textureOffset", "textureLodOffset", "textureGradOffset", "textureProj",
            "textureProjLod", "textureProjOffset", "textureProjLodOffset", "texelFetch",
            "texelFetchOffset", "textureSize", "textureQueryLevels", "textureQueryLod",
            "textureGather", "textureGatherOffset", "bitfieldExtract", "bitfieldInsert",
            "bitfieldReverse", "bitCount", "findLSB", "findMSB", "barrier", "memoryBarrier",
            "memoryBarrierShared", "groupMemoryBarrier", "atomicAdd", "atomicMin", "atomicMax",
            "atomicAnd", "atomicOr", "atomicXor", "atomicExchange", "atomicCompSwap");

    private final Generator g;
    private final Map<String, Var> variables = new HashMap<>();
    private int fragDepth;
    private boolean depthWritten;

    Builtins(Generator g) {
        this.g = g;
    }

    static boolean isBuiltin(String name) {
        return UNARY.containsKey(name) || OTHER.contains(name) || PACK.containsKey(name)
                || UNPACK.containsKey(name);
    }

    static boolean isPure(String name) {
        return isBuiltin(name) && !IMPURE.contains(name);
    }

    boolean writesDepth() {
        return depthWritten;
    }

    void written(int pointer) {
        if (pointer != 0 && pointer == fragDepth) {
            depthWritten = true;
        }
    }

    // ---- variables

    Symbol variable(Token name) {
        Var known = variables.get(name.text());
        if (known != null) {
            return known;
        }
        Compiler.Stage stage = g.stage;
        Var var = switch (name.text()) {
            case "gl_Position" -> stage == Compiler.Stage.VERTEX
                    ? builtin("gl_Position", new Vector(Scalar.FLOAT, 4), Op.OUTPUT, Op.POSITION)
                    : null;
            case "gl_PointSize" -> stage == Compiler.Stage.VERTEX
                    ? builtin("gl_PointSize", Type.FLOAT, Op.OUTPUT, Op.POINT_SIZE) : null;
            case "gl_VertexIndex" -> stage == Compiler.Stage.VERTEX
                    ? builtin("gl_VertexIndex", Type.INT, Op.INPUT, Op.VERTEX_INDEX) : null;
            case "gl_InstanceIndex" -> stage == Compiler.Stage.VERTEX
                    ? builtin("gl_InstanceIndex", Type.INT, Op.INPUT, Op.INSTANCE_INDEX) : null;
            case "gl_VertexID", "gl_InstanceID" -> throw new GlslException(name, "'"
                    + name.text() + "' : not available for Vulkan, use gl_VertexIndex or"
                    + " gl_InstanceIndex");
            case "gl_FragCoord" -> stage == Compiler.Stage.FRAGMENT
                    ? builtin("gl_FragCoord", new Vector(Scalar.FLOAT, 4), Op.INPUT, Op.FRAG_COORD)
                    : null;
            case "gl_FrontFacing" -> stage == Compiler.Stage.FRAGMENT
                    ? builtin("gl_FrontFacing", Type.BOOL, Op.INPUT, Op.FRONT_FACING) : null;
            case "gl_PointCoord" -> stage == Compiler.Stage.FRAGMENT
                    ? builtin("gl_PointCoord", new Vector(Scalar.FLOAT, 2), Op.INPUT,
                            Op.POINT_COORD) : null;
            case "gl_FragDepth" -> {
                if (stage != Compiler.Stage.FRAGMENT) {
                    yield null;
                }
                Var depth = builtin("gl_FragDepth", Type.FLOAT, Op.OUTPUT, Op.FRAG_DEPTH);
                fragDepth = depth.pointer();
                yield depth;
            }
            case "gl_GlobalInvocationID" -> compute("gl_GlobalInvocationID",
                    Op.GLOBAL_INVOCATION_ID);
            case "gl_LocalInvocationID" -> compute("gl_LocalInvocationID", Op.LOCAL_INVOCATION_ID);
            case "gl_WorkGroupID" -> compute("gl_WorkGroupID", Op.WORKGROUP_ID);
            case "gl_NumWorkGroups" -> compute("gl_NumWorkGroups", Op.NUM_WORKGROUPS);
            case "gl_LocalInvocationIndex" -> stage == Compiler.Stage.COMPUTE
                    ? builtin("gl_LocalInvocationIndex", Type.UINT, Op.INPUT,
                            Op.LOCAL_INVOCATION_INDEX) : null;
            default -> null;
        };
        if (var != null) {
            variables.put(name.text(), var);
        }
        return var;
    }

    private Var compute(String name, int builtin) {
        return g.stage == Compiler.Stage.COMPUTE
                ? builtin(name, new Vector(Scalar.UINT, 3), Op.INPUT, builtin) : null;
    }

    private Var builtin(String name, Type type, int storage, int builtin) {
        int id = g.global(type, storage, Layout.NONE, name);
        g.spv.decorate(id, Op.BUILT_IN, builtin);
        if (storage == Op.INPUT && g.stage == Compiler.Stage.FRAGMENT
                && Type.integral(type)) {
            g.spv.decorate(id, Op.FLAT);
        }
        return new Var(type, id, storage, Layout.NONE, storage == Op.OUTPUT, null);
    }

    // ---- functions

    Value call(Token at, List<Expr> expressions) {
        String name = at.text();
        if (name.equals("modf") || name.equals("frexp")) {
            return withOut(at, expressions, name.equals("modf") ? MODF : FREXP);
        }
        if (ATOMICS.containsKey(name)) {
            return atomic(at, expressions);
        }
        List<Value> args = new ArrayList<>();
        for (Expr expression : expressions) {
            args.add(g.rvalue(expression));
        }
        Integer unary = UNARY.get(name);
        if (unary != null) {
            arity(at, args, 1);
            Value x = floats(at, args).getFirst();
            if (name.equals("normalize") && !(x.type() instanceof Vector) && x.type() != Type.FLOAT
                    && x.type() != Type.DOUBLE) {
                throw noMatch(at);
            }
            return g.ext(unary, x.type(), x.id());
        }
        if (name.startsWith("texture") || name.startsWith("texel")) {
            return texture(at, name, args);
        }
        if (PACK.containsKey(name)) {
            arity(at, args, 1);
            return g.ext(PACK.get(name), Type.UINT, floats(at, args).getFirst().id());
        }
        if (UNPACK.containsKey(name)) {
            arity(at, args, 1);
            int size = name.endsWith("4x8") ? 4 : 2;
            return g.ext(UNPACK.get(name), new Vector(Scalar.FLOAT, size),
                    g.convert(args.getFirst(), Type.UINT, at).id());
        }
        return switch (name) {
            case "abs", "sign" -> {
                arity(at, args, 1);
                Value x = args.getFirst();
                if (Type.scalar(x.type()) == Scalar.INT) {
                    yield g.ext(name.equals("abs") ? SABS : SSIGN, x.type(), x.id());
                }
                x = floats(at, args).getFirst();
                yield g.ext(name.equals("abs") ? FABS : FSIGN, x.type(), x.id());
            }
            case "atan" -> {
                if (args.size() == 1) {
                    Value x = floats(at, args).getFirst();
                    yield g.ext(ATAN, x.type(), x.id());
                }
                arity(at, args, 2);
                List<Value> both = same(at, floats(at, args));
                yield g.ext(ATAN2, both.getFirst().type(), ids(both));
            }
            case "pow" -> sameFloat(at, args, 2, POW);
            case "fma" -> sameFloat(at, args, 3, FMA);
            case "cross" -> sameFloat(at, args, 2, CROSS);
            case "reflect" -> sameFloat(at, args, 2, REFLECT);
            case "faceforward" -> sameFloat(at, args, 3, FACEFORWARD);
            case "refract" -> {
                arity(at, args, 3);
                List<Value> f = floats(at, args);
                List<Value> vectors = same(at, f.subList(0, 2));
                yield g.ext(REFRACT, vectors.getFirst().type(), vectors.get(0).id(),
                        vectors.get(1).id(), f.get(2).id());
            }
            case "ldexp" -> {
                arity(at, args, 2);
                Value x = floats(at, args.subList(0, 1)).getFirst();
                yield g.ext(LDEXP, x.type(), x.id(), args.get(1).id());
            }
            case "min", "max" -> minMax(at, args, name.equals("min"));
            case "clamp" -> clamp(at, args);
            case "mix" -> mix(at, args);
            case "step" -> {
                arity(at, args, 2);
                List<Value> f = floats(at, args);
                Value x = f.get(1);
                yield g.ext(STEP, x.type(), widen(f.get(0), x.type()).id(), x.id());
            }
            case "smoothstep" -> {
                arity(at, args, 3);
                List<Value> f = floats(at, args);
                Value x = f.get(2);
                yield g.ext(SMOOTHSTEP, x.type(), widen(f.get(0), x.type()).id(),
                        widen(f.get(1), x.type()).id(), x.id());
            }
            case "mod" -> {
                arity(at, args, 2);
                List<Value> f = floats(at, args);
                Value x = f.get(0);
                yield g.op(Op.F_MOD, x.type(), x.id(), widen(f.get(1), x.type()).id());
            }
            case "length" -> {
                arity(at, args, 1);
                Value x = floats(at, args).getFirst();
                yield g.ext(LENGTH, Type.of(Type.scalar(x.type()), 1), x.id());
            }
            case "distance" -> {
                List<Value> both = same(at, floats(at, args));
                arity(at, both, 2);
                yield g.ext(DISTANCE, Type.of(Type.scalar(both.getFirst().type()), 1), ids(both));
            }
            case "dot" -> {
                arity(at, args, 2);
                List<Value> both = same(at, floats(at, args));
                Type scalar = Type.of(Type.scalar(both.getFirst().type()), 1);
                if (both.getFirst().type() instanceof Basic) {
                    yield g.op(Op.F_MUL, scalar, ids(both));
                }
                yield g.op(Op.DOT, scalar, ids(both));
            }
            case "isnan", "isinf" -> {
                arity(at, args, 1);
                Value x = floats(at, args).getFirst();
                yield g.op(name.equals("isnan") ? Op.IS_NAN : Op.IS_INF,
                        Type.withScalar(x.type(), Scalar.BOOL), x.id());
            }
            case "floatBitsToInt", "floatBitsToUint" -> {
                arity(at, args, 1);
                Value x = floats(at, args).getFirst();
                yield g.op(Op.BITCAST, Type.withScalar(x.type(),
                        name.endsWith("Int") ? Scalar.INT : Scalar.UINT), x.id());
            }
            case "intBitsToFloat", "uintBitsToFloat" -> {
                arity(at, args, 1);
                Value x = args.getFirst();
                if (!Type.integral(x.type())) {
                    throw noMatch(at);
                }
                yield g.op(Op.BITCAST, Type.withScalar(x.type(), Scalar.FLOAT), x.id());
            }
            case "lessThan", "lessThanEqual", "greaterThan", "greaterThanEqual", "equal",
                 "notEqual" -> relational(at, name, args);
            case "any", "all" -> {
                arity(at, args, 1);
                Value x = args.getFirst();
                if (!(x.type() instanceof Vector vector) || vector.scalar() != Scalar.BOOL) {
                    throw noMatch(at);
                }
                yield g.op(name.equals("any") ? Op.ANY : Op.ALL, Type.BOOL, x.id());
            }
            case "not" -> {
                arity(at, args, 1);
                Value x = args.getFirst();
                if (!(x.type() instanceof Vector vector) || vector.scalar() != Scalar.BOOL) {
                    throw noMatch(at);
                }
                yield g.op(Op.LOGICAL_NOT, x.type(), x.id());
            }
            case "matrixCompMult" -> {
                arity(at, args, 2);
                if (!(args.get(0).type() instanceof Matrix matrix)
                        || !args.get(1).type().equals(matrix)) {
                    throw noMatch(at);
                }
                int[] columns = new int[matrix.columns()];
                for (int c = 0; c < columns.length; c++) {
                    Value a = g.op(Op.COMPOSITE_EXTRACT, matrix.column(), args.get(0).id(), c);
                    Value b = g.op(Op.COMPOSITE_EXTRACT, matrix.column(), args.get(1).id(), c);
                    columns[c] = g.op(Op.F_MUL, matrix.column(), a.id(), b.id()).id();
                }
                yield g.op(Op.COMPOSITE_CONSTRUCT, matrix, columns);
            }
            case "outerProduct" -> {
                arity(at, args, 2);
                List<Value> f = floats(at, args);
                if (!(f.get(0).type() instanceof Vector c)
                        || !(f.get(1).type() instanceof Vector r)) {
                    throw noMatch(at);
                }
                yield g.op(Op.OUTER_PRODUCT, new Matrix(c.scalar(), r.size(), c.size()),
                        f.get(0).id(), f.get(1).id());
            }
            case "transpose" -> {
                arity(at, args, 1);
                if (!(args.getFirst().type() instanceof Matrix m)) {
                    throw noMatch(at);
                }
                yield g.op(Op.TRANSPOSE, new Matrix(m.scalar(), m.rows(), m.columns()),
                        args.getFirst().id());
            }
            case "determinant", "inverse" -> {
                arity(at, args, 1);
                if (!(args.getFirst().type() instanceof Matrix m) || m.rows() != m.columns()) {
                    throw noMatch(at);
                }
                yield name.equals("inverse") ? g.ext(INVERSE, m, args.getFirst().id())
                        : g.ext(DETERMINANT, Type.of(m.scalar(), 1), args.getFirst().id());
            }
            case "dFdx", "dFdy", "fwidth", "dFdxFine", "dFdyFine", "fwidthFine", "dFdxCoarse",
                 "dFdyCoarse", "fwidthCoarse" -> derivative(at, name, args);
            case "bitfieldExtract" -> {
                arity(at, args, 3);
                Value x = integer(at, args.getFirst());
                yield g.op(Type.scalar(x.type()) == Scalar.INT ? Op.BIT_FIELD_S_EXTRACT
                        : Op.BIT_FIELD_U_EXTRACT, x.type(), x.id(), args.get(1).id(),
                        args.get(2).id());
            }
            case "bitfieldInsert" -> {
                arity(at, args, 4);
                List<Value> both = same(at, args.subList(0, 2));
                Value x = integer(at, both.getFirst());
                yield g.op(Op.BIT_FIELD_INSERT, x.type(), x.id(), both.get(1).id(),
                        args.get(2).id(), args.get(3).id());
            }
            case "bitfieldReverse", "bitCount" -> {
                arity(at, args, 1);
                Value x = integer(at, args.getFirst());
                Type result = name.equals("bitCount") ? Type.withScalar(x.type(), Scalar.INT)
                        : x.type();
                yield g.op(name.equals("bitCount") ? Op.BIT_COUNT : Op.BIT_REVERSE, result, x.id());
            }
            case "findLSB", "findMSB" -> {
                arity(at, args, 1);
                Value x = integer(at, args.getFirst());
                int instruction = name.equals("findLSB") ? FIND_LSB
                        : Type.scalar(x.type()) == Scalar.INT ? FIND_SMSB : FIND_UMSB;
                yield g.ext(instruction, Type.withScalar(x.type(), Scalar.INT), x.id());
            }
            case "barrier", "memoryBarrier", "memoryBarrierShared", "groupMemoryBarrier" -> {
                arity(at, args, 0);
                int workgroup = g.intConstant(2).id();
                int semantics = g.intConstant(name.equals("barrier") ? 0x108 : 0x3D8).id();
                if (name.equals("barrier")) {
                    g.emitVoid(Op.CONTROL_BARRIER, workgroup, workgroup, semantics);
                } else {
                    g.emitVoid(Op.MEMORY_BARRIER, g.intConstant(1).id(), semantics);
                }
                yield new Value(Type.VOID, 0, null);
            }
            default -> throw noMatch(at);
        };
    }

    private Value withOut(Token at, List<Expr> expressions, int instruction) {
        if (expressions.size() != 2) {
            throw noMatch(at);
        }
        Value x = floats(at, List.of(g.rvalue(expressions.get(0)))).getFirst();
        Object out = g.ref(expressions.get(1));
        Type outType = instruction == MODF ? x.type() : Type.withScalar(x.type(), Scalar.INT);
        if (!(out instanceof LValue lvalue) || !lvalue.writable()
                || !lvalue.type().equals(outType)) {
            throw new GlslException(at, "'" + at.text()
                    + "' : second argument must be an l-value of"
                    + " type " + Type.name(outType));
        }
        int temporary = g.local(outType, null);
        Value result = g.ext(instruction, x.type(), x.id(), temporary);
        g.storeRef(lvalue, g.load(outType, temporary, Layout.NONE), at);
        return result;
    }

    // on the variable itself: device scope, relaxed order, as glslang
    private Value atomic(Token at, List<Expr> expressions) {
        String name = at.text();
        int count = name.equals("atomicCompSwap") ? 3 : 2;
        if (expressions.size() != count) {
            throw noMatch(at);
        }
        Object target = g.ref(expressions.getFirst());
        if (!(target instanceof LValue lvalue) || !lvalue.writable() || lvalue.swizzle() != null
                || lvalue.storage() != Op.UNIFORM && lvalue.storage() != Op.STORAGE_BUFFER
                && lvalue.storage() != Op.WORKGROUP) {
            throw new GlslException(at, "'" + name + "' : Atomic memory function can only be "
                    + "used for shader storage block member or shared variable.");
        }
        Type type = lvalue.type();
        if (type != Type.INT && type != Type.UINT) {
            throw noMatch(at);
        }
        int opcode = ATOMICS.get(name);
        if (type == Type.UINT && opcode == Op.ATOMIC_S_MIN) {
            opcode = Op.ATOMIC_U_MIN;
        } else if (type == Type.UINT && opcode == Op.ATOMIC_S_MAX) {
            opcode = Op.ATOMIC_U_MAX;
        }
        int pointer = g.chainPointer(lvalue);
        int scope = g.intConstant(1).id();
        int relaxed = g.intConstant(0).id();
        List<Integer> operands = new ArrayList<>(List.of(pointer, scope, relaxed));
        if (count == 3) {
            operands.add(relaxed);
            operands.add(g.convert(g.rvalue(expressions.get(2)), type, at).id());
        }
        operands.add(g.convert(g.rvalue(expressions.get(1)), type, at).id());
        written(lvalue.base());
        return g.op(opcode, type, operands.stream().mapToInt(Integer::intValue).toArray());
    }

    // ---- argument helpers

    private static GlslException noMatch(Token at) {
        return new GlslException(at, "'" + at.text() + "' : no matching overloaded function found");
    }

    private static void arity(Token at, List<Value> args, int count) {
        if (args.size() != count) {
            throw noMatch(at);
        }
    }

    private static int[] ids(List<Value> values) {
        return values.stream().mapToInt(Value::id).toArray();
    }

    // converts integer arguments to float, or to double when any argument is double
    private List<Value> floats(Token at, List<Value> args) {
        Scalar target = Scalar.FLOAT;
        for (Value arg : args) {
            Scalar scalar = Type.scalar(arg.type());
            if (scalar == null || scalar == Scalar.BOOL) {
                throw noMatch(at);
            }
            if (scalar == Scalar.DOUBLE) {
                target = Scalar.DOUBLE;
            }
        }
        List<Value> out = new ArrayList<>();
        for (Value arg : args) {
            out.add(g.convertScalar(arg, target));
        }
        return out;
    }

    private Value integer(Token at, Value value) {
        if (!Type.integral(value.type())) {
            throw noMatch(at);
        }
        return value;
    }

    // all arguments of one type, scalars widened to the widest vector
    private List<Value> same(Token at, List<Value> args) {
        Type widest = args.getFirst().type();
        for (Value arg : args) {
            if (Type.size(arg.type()) > Type.size(widest)) {
                widest = arg.type();
            }
        }
        List<Value> out = new ArrayList<>();
        for (Value arg : args) {
            if (!arg.type().equals(widest)) {
                throw noMatch(at);
            }
            out.add(arg);
        }
        return out;
    }

    private Value widen(Value scalar, Type like) {
        return scalar.type().equals(like) ? scalar : g.splat(scalar, like);
    }

    private Value sameFloat(Token at, List<Value> args, int count, int instruction) {
        arity(at, args, count);
        List<Value> f = same(at, floats(at, args));
        return g.ext(instruction, f.getFirst().type(), ids(f));
    }

    // common kind for min, max and clamp: integers stay integers when all are one kind
    private List<Value> numbers(Token at, List<Value> args) {
        Scalar first = Type.scalar(args.getFirst().type());
        boolean integers = args.stream().allMatch(arg -> Type.scalar(arg.type()) == first)
                && (first == Scalar.INT || first == Scalar.UINT);
        List<Value> converted = integers ? args : floats(at, args);
        Type x = converted.getFirst().type();
        List<Value> out = new ArrayList<>();
        for (Value arg : converted) {
            if (!arg.type().equals(x) && !(arg.type() instanceof Basic)) {
                throw noMatch(at);
            }
            out.add(widen(arg, x));
        }
        return out;
    }

    private Value minMax(Token at, List<Value> args, boolean min) {
        arity(at, args, 2);
        List<Value> n = numbers(at, args);
        Scalar scalar = Type.scalar(n.getFirst().type());
        int instruction = switch (scalar) {
            case INT -> min ? SMIN : SMAX;
            case UINT -> min ? UMIN : UMAX;
            default -> min ? FMIN : FMAX;
        };
        return g.ext(instruction, n.getFirst().type(), ids(n));
    }

    private Value clamp(Token at, List<Value> args) {
        arity(at, args, 3);
        List<Value> n = numbers(at, args);
        int instruction = switch (Type.scalar(n.getFirst().type())) {
            case INT -> SCLAMP;
            case UINT -> UCLAMP;
            default -> FCLAMP;
        };
        return g.ext(instruction, n.getFirst().type(), ids(n));
    }

    private Value mix(Token at, List<Value> args) {
        arity(at, args, 3);
        Value a = args.get(2);
        if (Type.scalar(a.type()) == Scalar.BOOL) {
            List<Value> both = same(at, args.subList(0, 2));
            Type type = both.getFirst().type();
            Value condition = Type.size(type) > 1 && a.type() == Type.BOOL
                    ? g.splat(a, Type.of(Scalar.BOOL, Type.size(type))) : a;
            return g.select(condition, both.get(1), both.get(0));
        }
        List<Value> f = floats(at, args);
        List<Value> both = same(at, f.subList(0, 2));
        Type type = both.getFirst().type();
        return g.ext(FMIX, type, both.get(0).id(), both.get(1).id(), widen(f.get(2), type).id());
    }

    private Value relational(Token at, String name, List<Value> args) {
        arity(at, args, 2);
        Value a = args.get(0);
        Value b = args.get(1);
        if (!(a.type() instanceof Vector vector) || !a.type().equals(b.type())) {
            throw noMatch(at);
        }
        String op = switch (name) {
            case "lessThan" -> "<";
            case "lessThanEqual" -> "<=";
            case "greaterThan" -> ">";
            case "greaterThanEqual" -> ">=";
            case "equal" -> "==";
            default -> "!=";
        };
        if (vector.scalar() == Scalar.BOOL && op.length() == 1) {
            throw noMatch(at);
        }
        return g.op(Generator.compareOp(op, vector.scalar()), Type.of(Scalar.BOOL, vector.size()),
                a.id(), b.id());
    }

    private Value derivative(Token at, String name, List<Value> args) {
        if (g.stage != Compiler.Stage.FRAGMENT) {
            throw new GlslException(at, "'" + name + "' : only in fragment shaders");
        }
        arity(at, args, 1);
        Value x = floats(at, args).getFirst();
        if (name.endsWith("Fine") || name.endsWith("Coarse")) {
            g.spv.capability(Builder.DERIVATIVE_CONTROL);
        }
        int opcode = switch (name) {
            case "dFdx" -> Op.DPDX;
            case "dFdy" -> Op.DPDY;
            case "fwidth" -> Op.FWIDTH;
            case "dFdxFine" -> Op.DPDX_FINE;
            case "dFdyFine" -> Op.DPDY_FINE;
            case "fwidthFine" -> Op.FWIDTH_FINE;
            case "dFdxCoarse" -> Op.DPDX_COARSE;
            case "dFdyCoarse" -> Op.DPDY_COARSE;
            default -> Op.FWIDTH_COARSE;
        };
        return g.op(opcode, x.type(), x.id());
    }

    // ---- textures

    private Value texture(Token at, String name, List<Value> args) {
        if (args.isEmpty() || !(args.getFirst().type() instanceof Opaque sampler)
                || sampler.usage() != Usage.COMBINED) {
            throw noMatch(at);
        }
        Value image = args.getFirst();
        Type texel = sampler.depth() ? Type.FLOAT : new Vector(sampler.sampled(), 4);
        int coordinates = switch (sampler.dim()) {
            case Type.DIM_1D, Type.DIM_BUFFER -> 1;
            case Type.DIM_3D, Type.DIM_CUBE -> 3;
            default -> 2;
        } + (sampler.arrayed() ? 1 : 0);
        return switch (name) {
            case "texture", "textureOffset" -> {
                boolean offset = name.equals("textureOffset");
                int extra = args.size() - 2 - (offset ? 1 : 0);
                if (extra < 0 || extra > 1) {
                    throw noMatch(at);
                }
                Operands operands = new Operands();
                if (offset) {
                    operands.add(CONST_OFFSET, constant(at, args.get(2)));
                }
                if (extra == 1) {
                    if (g.stage != Compiler.Stage.FRAGMENT) {
                        throw noMatch(at);
                    }
                    operands.add(BIAS, scalarFloat(at, args.getLast()).id());
                }
                yield sample(sampler, image, args.get(1), coordinates, texel, operands, false, at);
            }
            case "textureLod", "textureLodOffset" -> {
                arity(at, args, name.equals("textureLod") ? 3 : 4);
                Operands operands = new Operands();
                operands.add(LOD, scalarFloat(at, args.get(2)).id());
                if (args.size() == 4) {
                    operands.add(CONST_OFFSET, constant(at, args.get(3)));
                }
                yield sample(sampler, image, args.get(1), coordinates, texel, operands, false, at);
            }
            case "textureGrad", "textureGradOffset" -> {
                arity(at, args, name.equals("textureGrad") ? 4 : 5);
                Operands operands = new Operands();
                List<Value> gradients = floats(at, args.subList(2, 4));
                operands.add(GRAD, gradients.get(0).id(), gradients.get(1).id());
                if (args.size() == 5) {
                    operands.add(CONST_OFFSET, constant(at, args.get(4)));
                }
                yield sample(sampler, image, args.get(1), coordinates, texel, operands, false, at);
            }
            case "textureProj", "textureProjOffset", "textureProjLod", "textureProjLodOffset" -> {
                boolean lod = name.contains("Lod");
                boolean offset = name.endsWith("Offset");
                int fixed = 2 + (lod ? 1 : 0) + (offset ? 1 : 0);
                if (args.size() != fixed && !(args.size() == fixed + 1 && !lod)) {
                    throw noMatch(at);
                }
                Operands operands = new Operands();
                if (lod) {
                    operands.add(LOD, scalarFloat(at, args.get(2)).id());
                } else if (args.size() == fixed + 1) {
                    operands.add(BIAS, scalarFloat(at, args.getLast()).id());
                }
                if (offset) {
                    operands.add(CONST_OFFSET, constant(at, args.get(lod ? 3 : 2)));
                }
                yield sample(sampler, image, args.get(1), coordinates, texel, operands, true, at);
            }
            case "texelFetch", "texelFetchOffset" -> {
                Value coordinate = args.size() > 1 ? args.get(1) : null;
                if (coordinate == null || !Type.integral(coordinate.type())) {
                    throw noMatch(at);
                }
                int raw = raw(image, sampler);
                Operands operands = new Operands();
                boolean noLod = sampler.dim() == Type.DIM_BUFFER || sampler.dim() == Type.DIM_RECT;
                int expected = 2 + (noLod ? 0 : 1) + (name.endsWith("Offset") ? 1 : 0);
                arity(at, args, expected);
                if (!noLod) {
                    operands.add(sampler.multisampled() ? SAMPLE : LOD,
                            g.convert(args.get(2), Type.INT, at).id());
                }
                if (name.endsWith("Offset")) {
                    operands.add(CONST_OFFSET, constant(at, args.getLast()));
                }
                yield g.op(Op.IMAGE_FETCH, new Vector(sampler.sampled(), 4),
                        operands.after(raw, coordinate.id()));
            }
            case "textureSize" -> {
                g.spv.capability(Builder.IMAGE_QUERY);
                int size = switch (sampler.dim()) {
                    case Type.DIM_1D, Type.DIM_BUFFER -> 1;
                    case Type.DIM_3D -> 3;
                    default -> 2;
                } + (sampler.arrayed() ? 1 : 0);
                Type result = Type.of(Scalar.INT, size);
                int raw = raw(image, sampler);
                if (sampler.dim() == Type.DIM_BUFFER || sampler.dim() == Type.DIM_RECT
                        || sampler.multisampled()) {
                    arity(at, args, 1);
                    yield g.op(Op.IMAGE_QUERY_SIZE, result, raw);
                }
                arity(at, args, 2);
                yield g.op(Op.IMAGE_QUERY_SIZE_LOD, result, raw,
                        g.convert(args.get(1), Type.INT, at).id());
            }
            case "textureQueryLevels" -> {
                g.spv.capability(Builder.IMAGE_QUERY);
                arity(at, args, 1);
                yield g.op(Op.IMAGE_QUERY_LEVELS, Type.INT, raw(image, sampler));
            }
            case "textureQueryLod" -> {
                g.spv.capability(Builder.IMAGE_QUERY);
                arity(at, args, 2);
                Value coordinate = floats(at, args.subList(1, 2)).getFirst();
                yield g.op(Op.IMAGE_QUERY_LOD, new Vector(Scalar.FLOAT, 2), image.id(),
                        coordinate.id());
            }
            case "textureGather", "textureGatherOffset" -> {
                boolean offset = name.endsWith("Offset");
                Value coordinate = floats(at, args.subList(1, 2)).getFirst();
                Operands operands = new Operands();
                int component;
                int next = 2;
                if (sampler.depth()) {
                    Value reference = scalarFloat(at, args.get(next++));
                    if (offset) {
                        operands.add(CONST_OFFSET, constant(at, args.get(next++)));
                    }
                    arity(at, args, next);
                    yield g.op(Op.IMAGE_DREF_GATHER, new Vector(Scalar.FLOAT, 4),
                            operands.after(image.id(), coordinate.id(), reference.id()));
                }
                if (offset) {
                    operands.add(CONST_OFFSET, constant(at, args.get(next++)));
                }
                component = args.size() > next ? constant(at, args.get(next++))
                        : g.intConstant(0).id();
                arity(at, args, next);
                yield g.op(Op.IMAGE_GATHER, new Vector(sampler.sampled(), 4),
                        operands.after(image.id(), coordinate.id(), component));
            }
            default -> throw noMatch(at);
        };
    }

    private int raw(Value sampledImage, Opaque sampler) {
        int type = g.spv.image(sampler);
        return g.emitRaw(Op.IMAGE, type, sampledImage.id());
    }

    private Value scalarFloat(Token at, Value value) {
        Value converted = floats(at, List.of(value)).getFirst();
        if (Type.size(converted.type()) != 1) {
            throw noMatch(at);
        }
        return converted;
    }

    private int constant(Token at, Value value) {
        if (value.constant() == null) {
            throw new GlslException(at, "'" + at.text()
                    + "' : offset must be a constant expression");
        }
        return value.id();
    }

    private Value sample(Opaque sampler, Value image, Value coordinate, int coordinates,
            Type texel, Operands operands, boolean projective, Token at) {
        Value p = floats(at, List.of(coordinate)).getFirst();
        int given = Type.size(p.type());
        int needed = coordinates + (sampler.depth() ? 1 : 0) + (projective ? 1 : 0);
        if (given < needed || !projective && given != needed) {
            throw noMatch(at);
        }
        Value reference = null;
        if (projective) {
            // the q component goes last, right after the coordinates
            int[] keep = new int[coordinates + 1];
            for (int i = 0; i < coordinates; i++) {
                keep[i] = i;
            }
            keep[coordinates] = given - 1;
            if (sampler.depth()) {
                reference = g.shuffle(p, new int[] {coordinates});
            }
            p = given == keep.length ? p : g.shuffle(p, keep);
        } else if (sampler.depth()) {
            reference = g.shuffle(p, new int[] {coordinates});
            p = coordinates == 1 ? g.shuffle(p, new int[] {0}) : g.shuffle(p, range(coordinates));
        }
        boolean explicit = operands.has(LOD) || operands.has(GRAD);
        if (!explicit && g.stage != Compiler.Stage.FRAGMENT) {
            operands.add(LOD, g.floatConstant(Type.FLOAT, 0).id());
            explicit = true;
        }
        int opcode;
        if (sampler.depth()) {
            opcode = projective ? explicit ? Op.IMAGE_SAMPLE_PROJ_DREF_EXPLICIT_LOD
                    : Op.IMAGE_SAMPLE_PROJ_DREF_IMPLICIT_LOD
                    : explicit ? Op.IMAGE_SAMPLE_DREF_EXPLICIT_LOD
                            : Op.IMAGE_SAMPLE_DREF_IMPLICIT_LOD;
            return g.op(opcode, texel, operands.after(image.id(), p.id(), reference.id()));
        }
        opcode = projective ? explicit ? Op.IMAGE_SAMPLE_PROJ_EXPLICIT_LOD
                : Op.IMAGE_SAMPLE_PROJ_IMPLICIT_LOD
                : explicit ? Op.IMAGE_SAMPLE_EXPLICIT_LOD : Op.IMAGE_SAMPLE_IMPLICIT_LOD;
        return g.op(opcode, texel, operands.after(image.id(), p.id()));
    }

    private static int[] range(int count) {
        int[] out = new int[count];
        for (int i = 0; i < count; i++) {
            out[i] = i;
        }
        return out;
    }

    // image operands, kept in mask order
    private static final class Operands {
        private final Map<Integer, int[]> byBit = new TreeMap<>();

        void add(int bit, int... ids) {
            byBit.put(bit, ids);
        }

        boolean has(int bit) {
            return byBit.containsKey(bit);
        }

        int[] after(int... leading) {
            List<Integer> out = new ArrayList<>();
            for (int id : leading) {
                out.add(id);
            }
            if (!byBit.isEmpty()) {
                int mask = 0;
                for (int bit : byBit.keySet()) {
                    mask |= bit;
                }
                out.add(mask);
                for (int[] ids : byBit.values()) {
                    for (int id : ids) {
                        out.add(id);
                    }
                }
            }
            return out.stream().mapToInt(Integer::intValue).toArray();
        }
    }
}
