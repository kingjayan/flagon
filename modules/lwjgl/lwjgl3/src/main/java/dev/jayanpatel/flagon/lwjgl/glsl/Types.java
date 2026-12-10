package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Opaque;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Usage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// the built-in type names and reserved words
final class Types {
    private static final Map<String, Type> BUILTIN = new HashMap<>();
    private static final Set<String> KEYWORDS = new HashSet<>(Set.of("attribute", "const",
            "uniform", "varying", "buffer", "shared", "coherent", "volatile", "restrict",
            "readonly", "writeonly", "layout", "centroid", "flat", "smooth", "noperspective",
            "patch", "sample", "break", "continue", "do", "for", "while", "switch", "case",
            "default", "if", "else", "subroutine", "in", "out", "inout", "true", "false",
            "invariant", "precise", "discard", "return", "lowp", "mediump", "highp", "precision",
            "struct"));

    private static final String[][] SAMPLED = {
        {"1D", "0", ""}, {"2D", "1", ""}, {"3D", "2", ""}, {"Cube", "3", ""}, {"2DRect", "4", ""},
        {"1DArray", "0", "a"}, {"2DArray", "1", "a"}, {"CubeArray", "3", "a"}, {"Buffer", "5", ""},
        {"2DMS", "1", "m"}, {"2DMSArray", "1", "am"},
    };
    private static final String[] SHADOW = {"1D", "2D", "Cube", "2DRect", "1DArray", "2DArray",
        "CubeArray"};

    static {
        BUILTIN.put("void", Type.VOID);
        for (Scalar scalar : Scalar.values()) {
            BUILTIN.put(Type.name(Type.of(scalar, 1)), Type.of(scalar, 1));
            for (int size = 2; size <= 4; size++) {
                BUILTIN.put(Type.prefix(scalar) + "vec" + size, Type.of(scalar, size));
            }
        }
        for (Scalar scalar : new Scalar[] {Scalar.FLOAT, Scalar.DOUBLE}) {
            for (int columns = 2; columns <= 4; columns++) {
                for (int rows = 2; rows <= 4; rows++) {
                    Matrix matrix = new Matrix(scalar, columns, rows);
                    BUILTIN.put(Type.name(matrix), matrix);
                    if (columns == rows) {
                        BUILTIN.put(Type.name(matrix) + "x" + rows, matrix);
                    }
                }
            }
        }
        for (Scalar scalar : new Scalar[] {Scalar.FLOAT, Scalar.INT, Scalar.UINT}) {
            String prefix = Type.prefix(scalar);
            for (String[] sampled : SAMPLED) {
                int dim = Integer.parseInt(sampled[1]);
                boolean arrayed = sampled[2].contains("a");
                boolean multisampled = sampled[2].contains("m");
                opaque(prefix + "sampler" + sampled[0], scalar, dim, arrayed, false, multisampled,
                        Usage.COMBINED);
                opaque(prefix + "texture" + sampled[0], scalar, dim, arrayed, false, multisampled,
                        Usage.TEXTURE);
                opaque(prefix + "image" + sampled[0], scalar, dim, arrayed, false, multisampled,
                        Usage.IMAGE);
            }
        }
        for (String shadow : SHADOW) {
            for (String[] sampled : SAMPLED) {
                if (sampled[0].equals(shadow)) {
                    opaque("sampler" + shadow + "Shadow", Scalar.FLOAT,
                            Integer.parseInt(sampled[1]), sampled[2].contains("a"), true, false,
                            Usage.COMBINED);
                }
            }
        }
        opaque("sampler", Scalar.FLOAT, 0, false, false, false, Usage.SAMPLER);
        opaque("samplerShadow", Scalar.FLOAT, 0, false, true, false, Usage.SAMPLER);
        KEYWORDS.addAll(BUILTIN.keySet());
    }

    private Types() {
    }

    private static void opaque(String name, Scalar scalar, int dim, boolean arrayed,
            boolean depth, boolean multisampled, Usage usage) {
        BUILTIN.put(name, new Opaque(name, scalar, dim, arrayed, depth, multisampled, usage));
    }

    static boolean isBuiltin(String name) {
        return BUILTIN.containsKey(name);
    }

    static boolean isKeyword(String name) {
        return KEYWORDS.contains(name);
    }

    static Type builtin(String name) {
        return BUILTIN.get(name);
    }
}
