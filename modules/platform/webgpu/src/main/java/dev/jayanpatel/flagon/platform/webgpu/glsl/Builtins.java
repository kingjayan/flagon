package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// built-in function signatures of glsl es 3.00, with the 1.00 texture names as aliases
final class Builtins {
    // G, I, U, B: float, int, uint and bool scalars or vectors of one shared size;
    // f, i, u, b: scalars; v2..v4: float vectors; M: a matrix; Q: a square matrix;
    // a leading & marks an out parameter
    private static final String[] SIGNATURES = {
        "G radians G", "G degrees G", "G sin G", "G cos G", "G tan G", "G asin G", "G acos G",
        "G atan G G", "G atan G", "G sinh G", "G cosh G", "G tanh G", "G asinh G", "G acosh G",
        "G atanh G", "G pow G G", "G exp G", "G log G", "G exp2 G", "G log2 G", "G sqrt G",
        "G inversesqrt G", "G abs G", "I abs I", "G sign G", "I sign I", "G floor G",
        "G trunc G", "G round G", "G roundEven G", "G ceil G", "G fract G", "G mod G f",
        "G mod G G", "G modf G &G", "G min G G", "G min G f", "I min I I", "I min I i",
        "U min U U", "U min U u", "G max G G", "G max G f", "I max I I", "I max I i",
        "U max U U", "U max U u", "G clamp G G G", "G clamp G f f", "I clamp I I I",
        "I clamp I i i", "U clamp U U U", "U clamp U u u", "G mix G G G", "G mix G G f",
        "G mix G G B", "G step G G", "G step f G", "G smoothstep G G G", "G smoothstep f f G",
        "B isnan G", "B isinf G", "I floatBitsToInt G", "U floatBitsToUint G",
        "G intBitsToFloat I", "G uintBitsToFloat U", "u packSnorm2x16 v2",
        "v2 unpackSnorm2x16 u", "u packUnorm2x16 v2", "v2 unpackUnorm2x16 u",
        "u packHalf2x16 v2", "v2 unpackHalf2x16 u", "f length G", "f distance G G",
        "f dot G G", "v3 cross v3 v3", "G normalize G", "G faceforward G G G",
        "G reflect G G", "G refract G G f", "M matrixCompMult M M", "f determinant Q",
        "Q inverse Q", "B lessThan G G", "B lessThan I I", "B lessThan U U",
        "B lessThanEqual G G", "B lessThanEqual I I", "B lessThanEqual U U",
        "B greaterThan G G", "B greaterThan I I", "B greaterThan U U",
        "B greaterThanEqual G G", "B greaterThanEqual I I", "B greaterThanEqual U U",
        "B equal G G", "B equal I I", "B equal U U", "B equal B B", "B notEqual G G",
        "B notEqual I I", "B notEqual U U", "B notEqual B B", "b any B", "b all B", "B not B",
        "G dFdx G", "G dFdy G", "G fwidth G",
    };

    private static final Set<String> VECTOR_ONLY = Set.of("lessThan", "lessThanEqual",
            "greaterThan", "greaterThanEqual", "equal", "notEqual", "any", "all", "not");
    private static final Set<String> FRAGMENT_ONLY = Set.of("dFdx", "dFdy", "fwidth");

    static final Set<String> TEXTURE = Set.of("textureSize", "texture", "textureProj",
            "textureLod", "textureOffset", "texelFetch", "texelFetchOffset", "textureProjOffset",
            "textureLodOffset", "textureProjLod", "textureProjLodOffset", "textureGrad",
            "textureGradOffset", "textureProjGrad", "textureProjGradOffset");

    // es 1.00 name: es 3.00 name, sampler dimension, shadow
    private static final Map<String, Object[]> ALIASES = new HashMap<>();
    private static final Map<String, List<String[]>> TABLE = new HashMap<>();

    static {
        for (String signature : SIGNATURES) {
            String[] parts = signature.split(" ");
            List<String[]> overloads = TABLE.get(parts[1]);
            if (overloads == null) {
                overloads = new ArrayList<>();
                TABLE.put(parts[1], overloads);
            }
            overloads.add(parts);
        }
        alias("texture2D", "texture", Type.DIM_2D, false);
        alias("texture2DProj", "textureProj", Type.DIM_2D, false);
        alias("texture2DLod", "textureLod", Type.DIM_2D, false);
        alias("texture2DLodEXT", "textureLod", Type.DIM_2D, false);
        alias("texture2DProjLod", "textureProjLod", Type.DIM_2D, false);
        alias("texture2DProjLodEXT", "textureProjLod", Type.DIM_2D, false);
        alias("textureCube", "texture", Type.DIM_CUBE, false);
        alias("textureCubeLod", "textureLod", Type.DIM_CUBE, false);
        alias("textureCubeLodEXT", "textureLod", Type.DIM_CUBE, false);
        alias("texture2DGradEXT", "textureGrad", Type.DIM_2D, false);
        alias("texture2DProjGradEXT", "textureProjGrad", Type.DIM_2D, false);
        alias("textureCubeGradEXT", "textureGrad", Type.DIM_CUBE, false);
        alias("shadow2DEXT", "texture", Type.DIM_2D, true);
        alias("shadow2DProjEXT", "textureProj", Type.DIM_2D, true);
        alias("texture3D", "texture", Type.DIM_3D, false);
        alias("texture3DProj", "textureProj", Type.DIM_3D, false);
        alias("texture3DLod", "textureLod", Type.DIM_3D, false);
        alias("texture3DProjLod", "textureProjLod", Type.DIM_3D, false);
    }

    private Builtins() {
    }

    private static void alias(String name, String canonical, int dimension, boolean shadow) {
        ALIASES.put(name, new Object[] {canonical, dimension, shadow});
    }

    static boolean exists(String name) {
        return TABLE.containsKey(name) || TEXTURE.contains(name) || ALIASES.containsKey(name)
                || name.equals("outerProduct") || name.equals("transpose");
    }

    static String canonical(String name) {
        Object[] alias = ALIASES.get(name);
        return alias == null ? name : (String) alias[0];
    }

    // which arguments are written
    static boolean writes(String name, int argument) {
        return name.equals("modf") && argument == 1;
    }

    static Type type(String name, List<Type> arguments, boolean vertex, int line) {
        if (FRAGMENT_ONLY.contains(name) && vertex) {
            throw new ShaderError(line, "'" + name + "' : only allowed in fragment shaders");
        }
        Object[] alias = ALIASES.get(name);
        if (alias != null) {
            if (arguments.isEmpty() || !arguments.get(0).isSampler()
                    || arguments.get(0).dimension != (int) alias[1]
                    || arguments.get(0).shadow != (boolean) alias[2]
                    || arguments.get(0).sampled != Type.FLOAT) {
                throw noMatch(name, line);
            }
            return texture((String) alias[0], arguments, vertex, name, line);
        }
        if (TEXTURE.contains(name)) {
            return texture(name, arguments, vertex, name, line);
        }
        if (name.equals("outerProduct")) {
            if (arguments.size() == 2 && floatVector(arguments.get(0))
                    && floatVector(arguments.get(1))) {
                return Type.matrix(arguments.get(1).rows, arguments.get(0).rows);
            }
            throw noMatch(name, line);
        }
        if (name.equals("transpose")) {
            if (arguments.size() == 1 && arguments.get(0).isMatrix()) {
                return Type.matrix(arguments.get(0).rows, arguments.get(0).columns);
            }
            throw noMatch(name, line);
        }
        List<String[]> candidates = TABLE.get(name);
        if (candidates == null) {
            return null;
        }
        for (String[] candidate : candidates) {
            Type result = match(candidate, arguments);
            if (result != null && (!VECTOR_ONLY.contains(name) || vectorArguments(arguments))) {
                return result;
            }
        }
        throw noMatch(name, line);
    }

    private static boolean vectorArguments(List<Type> arguments) {
        for (Type argument : arguments) {
            if (!argument.isVector()) {
                return false;
            }
        }
        return true;
    }

    private static boolean floatVector(Type type) {
        return type.isVector() && type.base == Type.FLOAT;
    }

    private static ShaderError noMatch(String name, int line) {
        return new ShaderError(line, "'" + name
                + "' : no matching overloaded function found");
    }

    private static Type match(String[] signature, List<Type> arguments) {
        if (signature.length - 2 != arguments.size()) {
            return null;
        }
        int size = -1;
        Type matrix = null;
        for (int index = 0; index < arguments.size(); index++) {
            String want = signature[index + 2];
            if (want.startsWith("&")) {
                want = want.substring(1);
            }
            Type have = arguments.get(index);
            if (have.isArray()) {
                return null;
            }
            switch (want) {
                case "G", "I", "U", "B" -> {
                    if (!(have.isScalar() || have.isVector()) || have.base != base(want)) {
                        return null;
                    }
                    if (size == -1) {
                        size = have.rows;
                    } else if (size != have.rows) {
                        return null;
                    }
                }
                case "M", "Q" -> {
                    if (!have.isMatrix() || want.equals("Q") && have.rows != have.columns
                            || matrix != null && !matrix.equals(have)) {
                        return null;
                    }
                    matrix = have;
                }
                default -> {
                    if (!have.equals(fixed(want))) {
                        return null;
                    }
                }
            }
        }
        String result = signature[0];
        return switch (result) {
            case "G", "I", "U", "B" -> Type.vector(base(result), size);
            case "M", "Q" -> matrix;
            default -> fixed(result);
        };
    }

    private static int base(String generic) {
        return switch (generic) {
            case "I" -> Type.INT;
            case "U" -> Type.UINT;
            case "B" -> Type.BOOL;
            default -> Type.FLOAT;
        };
    }

    private static Type fixed(String name) {
        return switch (name) {
            case "f" -> Type.FLOAT_TYPE;
            case "i" -> Type.INT_TYPE;
            case "u" -> Type.UINT_TYPE;
            case "b" -> Type.BOOL_TYPE;
            case "v2" -> Type.vector(Type.FLOAT, 2);
            case "v3" -> Type.vector(Type.FLOAT, 3);
            default -> Type.vector(Type.FLOAT, 4);
        };
    }

    // coordinate sizes of a sampler kind: coordinate, size, offset, gradient, projective, fetch
    private static int[] sizes(Type sampler) {
        if (sampler.shadow) {
            return switch (sampler.dimension) {
                case Type.DIM_CUBE -> new int[] {4, 2, 0, 3, 0, 0};
                case Type.DIM_2D_ARRAY -> new int[] {4, 3, 2, 2, 0, 0};
                default -> new int[] {3, 2, 2, 2, 4, 0};
            };
        }
        return switch (sampler.dimension) {
            case Type.DIM_3D -> new int[] {3, 3, 3, 3, 4, 3};
            case Type.DIM_CUBE -> new int[] {3, 2, 0, 3, 0, 0};
            case Type.DIM_2D_ARRAY -> new int[] {3, 3, 2, 2, 0, 3};
            default -> new int[] {2, 2, 2, 2, 3, 2};
        };
    }

    private static Type texture(String name, List<Type> arguments, boolean vertex,
                                String written, int line) {
        if (arguments.isEmpty() || !arguments.get(0).isSampler()) {
            throw noMatch(written, line);
        }
        Type sampler = arguments.get(0);
        int[] sizes = sizes(sampler);
        boolean cubeShadow = sampler.shadow && sampler.dimension == Type.DIM_CUBE;
        boolean arrayShadow = sampler.shadow && sampler.dimension == Type.DIM_2D_ARRAY;
        List<Type> rest = arguments.subList(1, arguments.size());
        Type result = sampler.shadow ? Type.FLOAT_TYPE : Type.vector(sampler.sampled, 4);
        // the fixed arguments, then whether a trailing float bias may follow
        List<Type> fixed = new ArrayList<>();
        boolean bias = false;
        boolean allowed = true;
        Type coordinate = Type.vector(Type.FLOAT, sizes[0]);
        Type offset = sizes[2] == 0 ? null : Type.vector(Type.INT, sizes[2]);
        Type gradient = Type.vector(Type.FLOAT, sizes[3]);
        switch (name) {
            case "textureSize" -> {
                fixed.add(Type.INT_TYPE);
                result = Type.vector(Type.INT, sizes[1]);
            }
            case "texture" -> {
                fixed.add(coordinate);
                bias = !arrayShadow;
            }
            case "textureProj" -> {
                allowed = sizes[4] != 0;
                fixed.add(projective(sizes, rest));
                bias = true;
            }
            case "textureLod" -> {
                allowed = !cubeShadow && !arrayShadow;
                fixed.add(coordinate);
                fixed.add(Type.FLOAT_TYPE);
            }
            case "textureOffset" -> {
                allowed = offset != null && !arrayShadow;
                fixed.add(coordinate);
                fixed.add(offset);
                bias = true;
            }
            case "texelFetch", "texelFetchOffset" -> {
                allowed = sizes[5] != 0;
                fixed.add(Type.vector(Type.INT, sizes[5]));
                fixed.add(Type.INT_TYPE);
                if (name.equals("texelFetchOffset")) {
                    fixed.add(offset);
                }
            }
            case "textureProjOffset" -> {
                allowed = sizes[4] != 0;
                fixed.add(projective(sizes, rest));
                fixed.add(offset);
                bias = true;
            }
            case "textureLodOffset" -> {
                allowed = offset != null && !arrayShadow;
                fixed.add(coordinate);
                fixed.add(Type.FLOAT_TYPE);
                fixed.add(offset);
            }
            case "textureProjLod", "textureProjLodOffset" -> {
                allowed = sizes[4] != 0;
                fixed.add(projective(sizes, rest));
                fixed.add(Type.FLOAT_TYPE);
                if (name.endsWith("Offset")) {
                    fixed.add(offset);
                }
            }
            case "textureGrad" -> {
                fixed.add(coordinate);
                fixed.add(gradient);
                fixed.add(gradient);
            }
            case "textureGradOffset" -> {
                allowed = offset != null;
                fixed.add(coordinate);
                fixed.add(gradient);
                fixed.add(gradient);
                fixed.add(offset);
            }
            default -> {
                allowed = sizes[4] != 0;
                fixed.add(projective(sizes, rest));
                fixed.add(gradient);
                fixed.add(gradient);
                if (name.endsWith("Offset")) {
                    fixed.add(offset);
                }
            }
        }
        if (!allowed) {
            throw noMatch(written, line);
        }
        boolean withBias = bias && rest.size() == fixed.size() + 1;
        if (rest.size() != fixed.size() && !withBias) {
            throw noMatch(written, line);
        }
        for (int index = 0; index < fixed.size(); index++) {
            if (!rest.get(index).equals(fixed.get(index))) {
                throw noMatch(written, line);
            }
        }
        if (withBias) {
            if (!rest.get(fixed.size()).equals(Type.FLOAT_TYPE)) {
                throw noMatch(written, line);
            }
            if (vertex) {
                throw new ShaderError(line, "'" + written
                        + "' : bias is only allowed in fragment shaders");
            }
        }
        return result;
    }

    // a 2d projective coordinate may have 3 or 4 components
    private static Type projective(int[] sizes, List<Type> rest) {
        if (sizes[4] == 3 && !rest.isEmpty() && rest.get(0).equals(Type.vector(Type.FLOAT, 4))) {
            return rest.get(0);
        }
        return Type.vector(Type.FLOAT, Math.max(sizes[4], 1));
    }

    static Set<String> names() {
        Set<String> names = new HashSet<>(TABLE.keySet());
        names.addAll(TEXTURE);
        names.addAll(ALIASES.keySet());
        names.add("outerProduct");
        names.add("transpose");
        return names;
    }
}
