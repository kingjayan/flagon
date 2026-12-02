package dev.jayanpatel.flagon.platform.webgpu.glsl;

import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Expression;
import java.util.ArrayList;
import java.util.List;

// wgsl for built-in function calls
final class Calls {
    private Calls() {
    }

    static String builtin(Writer writer, Ast.Call call, List<String> a) {
        String name = call.name;
        if (Builtins.TEXTURE.contains(name)) {
            return texture(writer, call, a);
        }
        List<Type> types = new ArrayList<>();
        for (Expression argument : call.arguments) {
            types.add(argument.type);
        }
        Type result = call.type;
        Type first = types.get(0);
        switch (name) {
            case "radians", "degrees", "sin", "cos", "tan", "asin", "acos", "sinh", "cosh",
                 "tanh", "asinh", "acosh", "atanh", "pow", "exp", "log", "exp2", "log2", "sqrt",
                 "abs", "sign", "floor", "trunc", "ceil", "fract", "length", "distance", "cross",
                 "transpose", "determinant", "any", "all", "fwidth" -> {
                return call(name, a);
            }
            case "atan" -> {
                return call(a.size() == 2 ? "atan2" : "atan", a);
            }
            case "inversesqrt" -> {
                return call("inverseSqrt", a);
            }
            case "round", "roundEven" -> {
                return call("round", a);
            }
            case "dFdx" -> {
                return call("dpdx", a);
            }
            case "dFdy" -> {
                return call("dpdy", a);
            }
            case "mod" -> {
                String helper = writer.helper("mod " + types, helperName -> "fn " + helperName
                        + "(x: " + Writer.type(first) + ", y: " + Writer.type(types.get(1))
                        + ") -> " + Writer.type(first) + " {\n  return x - y * floor(x / y);\n}\n");
                return helper + "(" + a.get(0) + ", " + a.get(1) + ")";
            }
            case "modf" -> {
                String parts = writer.temp("modf(" + a.get(0) + ")");
                writer.storeTo(call.arguments.get(1), parts + ".whole");
                return parts + ".fract";
            }
            case "min", "max", "clamp", "mix", "smoothstep", "step" -> {
                if (name.equals("mix") && types.get(2).base == Type.BOOL) {
                    return "select(" + a.get(0) + ", " + a.get(1) + ", " + a.get(2) + ")";
                }
                List<String> spread = new ArrayList<>();
                for (int index = 0; index < a.size(); index++) {
                    spread.add(types.get(index).isScalar() && result.isVector()
                            ? Writer.type(Type.vector(types.get(index).base, result.rows)) + "("
                            + a.get(index) + ")" : a.get(index));
                }
                return call(name, spread);
            }
            case "isnan", "isinf" -> {
                String bits = Writer.type(Type.vector(Type.UINT, first.rows));
                String test = name.equals("isnan") ? " > " : " == ";
                return "((bitcast<" + bits + ">(" + a.get(0) + ") & " + bits + "(0x7fffffffu))"
                        + test + bits + "(0x7f800000u))";
            }
            case "floatBitsToInt", "floatBitsToUint", "intBitsToFloat", "uintBitsToFloat" -> {
                return "bitcast<" + Writer.type(result) + ">(" + a.get(0) + ")";
            }
            case "packSnorm2x16" -> {
                return call("pack2x16snorm", a);
            }
            case "unpackSnorm2x16" -> {
                return call("unpack2x16snorm", a);
            }
            case "packUnorm2x16" -> {
                return call("pack2x16unorm", a);
            }
            case "unpackUnorm2x16" -> {
                return call("unpack2x16unorm", a);
            }
            case "packHalf2x16" -> {
                return call("pack2x16float", a);
            }
            case "unpackHalf2x16" -> {
                return call("unpack2x16float", a);
            }
            case "dot" -> {
                return first.isScalar() ? "(" + a.get(0) + " * " + a.get(1) + ")"
                        : call("dot", a);
            }
            case "normalize" -> {
                return first.isScalar() ? call("sign", a) : call("normalize", a);
            }
            case "faceforward" -> {
                if (!first.isScalar()) {
                    return call("faceForward", a);
                }
                return "select(-(" + a.get(0) + "), " + a.get(0) + ", (" + a.get(1) + " * "
                        + a.get(2) + ") < 0.0f)";
            }
            case "reflect" -> {
                if (!first.isScalar()) {
                    return call("reflect", a);
                }
                String helper = writer.helper("reflect f32", helperName -> "fn " + helperName
                        + "(i: f32, n: f32) -> f32 {\n  return i - 2.0f * n * n * i;\n}\n");
                return call(helper, a);
            }
            case "refract" -> {
                if (!first.isScalar()) {
                    return call("refract", a);
                }
                String helper = writer.helper("refract f32", helperName -> "fn " + helperName
                        + "(i: f32, n: f32, eta: f32) -> f32 {\n"
                        + "  let k = 1.0f - eta * eta * (1.0f - n * i * n * i);\n"
                        + "  if (k < 0.0f) { return 0.0f; }\n"
                        + "  return eta * i - (eta * n * i + sqrt(k)) * n;\n}\n");
                return call(helper, a);
            }
            case "matrixCompMult" -> {
                String helper = writer.helper("compmult " + Writer.type(first), helperName -> {
                    StringBuilder body = new StringBuilder("fn ").append(helperName)
                            .append("(a: ").append(Writer.type(first)).append(", b: ")
                            .append(Writer.type(first)).append(") -> ")
                            .append(Writer.type(first)).append(" {\n  return ")
                            .append(Writer.type(first)).append('(');
                    for (int column = 0; column < first.columns; column++) {
                        body.append(column == 0 ? "" : ", ").append("a[").append(column)
                                .append("] * b[").append(column).append(']');
                    }
                    return body.append(");\n}\n").toString();
                });
                return call(helper, a);
            }
            case "outerProduct" -> {
                String helper = writer.helper("outer " + types, helperName -> {
                    StringBuilder body = new StringBuilder("fn ").append(helperName)
                            .append("(c: ").append(Writer.type(types.get(0))).append(", r: ")
                            .append(Writer.type(types.get(1))).append(") -> ")
                            .append(Writer.type(result)).append(" {\n  return ")
                            .append(Writer.type(result)).append('(');
                    for (int column = 0; column < result.columns; column++) {
                        body.append(column == 0 ? "" : ", ").append("c * r[").append(column)
                                .append(']');
                    }
                    return body.append(");\n}\n").toString();
                });
                return call(helper, a);
            }
            case "inverse" -> {
                return call(inverse(writer, first.columns), a);
            }
            case "lessThan" -> {
                return "(" + a.get(0) + " < " + a.get(1) + ")";
            }
            case "lessThanEqual" -> {
                return "(" + a.get(0) + " <= " + a.get(1) + ")";
            }
            case "greaterThan" -> {
                return "(" + a.get(0) + " > " + a.get(1) + ")";
            }
            case "greaterThanEqual" -> {
                return "(" + a.get(0) + " >= " + a.get(1) + ")";
            }
            case "equal" -> {
                return "(" + a.get(0) + " == " + a.get(1) + ")";
            }
            case "notEqual" -> {
                return "(" + a.get(0) + " != " + a.get(1) + ")";
            }
            case "not" -> {
                return "(!" + a.get(0) + ")";
            }
            default -> throw new IllegalStateException(name);
        }
    }

    private static String call(String function, List<String> arguments) {
        return function + "(" + String.join(", ", arguments) + ")";
    }

    private static String inverse(Writer writer, int size) {
        return writer.helper("inverse " + size, name -> switch (size) {
            case 2 -> "fn " + name + "(m: mat2x2<f32>) -> mat2x2<f32> {\n"
                    + "  let d = 1.0f / determinant(m);\n"
                    + "  return mat2x2<f32>(m[1][1] * d, -m[0][1] * d, -m[1][0] * d, "
                    + "m[0][0] * d);\n}\n";
            case 3 -> "fn " + name + "(m: mat3x3<f32>) -> mat3x3<f32> {\n"
                    + "  let a = m[0]; let b = m[1]; let c = m[2];\n"
                    + "  let r0 = cross(b, c); let r1 = cross(c, a); let r2 = cross(a, b);\n"
                    + "  let d = 1.0f / dot(a, r0);\n"
                    + "  return transpose(mat3x3<f32>(r0 * d, r1 * d, r2 * d));\n}\n";
            default -> "fn " + name + "(m: mat4x4<f32>) -> mat4x4<f32> {\n"
                    + "  let a00 = m[0][0]; let a01 = m[0][1]; let a02 = m[0][2]; "
                    + "let a03 = m[0][3];\n"
                    + "  let a10 = m[1][0]; let a11 = m[1][1]; let a12 = m[1][2]; "
                    + "let a13 = m[1][3];\n"
                    + "  let a20 = m[2][0]; let a21 = m[2][1]; let a22 = m[2][2]; "
                    + "let a23 = m[2][3];\n"
                    + "  let a30 = m[3][0]; let a31 = m[3][1]; let a32 = m[3][2]; "
                    + "let a33 = m[3][3];\n"
                    + "  let b00 = a00 * a11 - a01 * a10; let b01 = a00 * a12 - a02 * a10;\n"
                    + "  let b02 = a00 * a13 - a03 * a10; let b03 = a01 * a12 - a02 * a11;\n"
                    + "  let b04 = a01 * a13 - a03 * a11; let b05 = a02 * a13 - a03 * a12;\n"
                    + "  let b06 = a20 * a31 - a21 * a30; let b07 = a20 * a32 - a22 * a30;\n"
                    + "  let b08 = a20 * a33 - a23 * a30; let b09 = a21 * a32 - a22 * a31;\n"
                    + "  let b10 = a21 * a33 - a23 * a31; let b11 = a22 * a33 - a23 * a32;\n"
                    + "  let d = 1.0f / (b00 * b11 - b01 * b10 + b02 * b09 + b03 * b08 "
                    + "- b04 * b07 + b05 * b06);\n"
                    + "  return mat4x4<f32>(\n"
                    + "    (a11 * b11 - a12 * b10 + a13 * b09) * d,\n"
                    + "    (a02 * b10 - a01 * b11 - a03 * b09) * d,\n"
                    + "    (a31 * b05 - a32 * b04 + a33 * b03) * d,\n"
                    + "    (a22 * b04 - a21 * b05 - a23 * b03) * d,\n"
                    + "    (a12 * b08 - a10 * b11 - a13 * b07) * d,\n"
                    + "    (a00 * b11 - a02 * b08 + a03 * b07) * d,\n"
                    + "    (a32 * b02 - a30 * b05 - a33 * b01) * d,\n"
                    + "    (a20 * b05 - a22 * b02 + a23 * b01) * d,\n"
                    + "    (a10 * b10 - a11 * b08 + a13 * b06) * d,\n"
                    + "    (a01 * b08 - a00 * b10 - a03 * b06) * d,\n"
                    + "    (a30 * b04 - a31 * b02 + a33 * b00) * d,\n"
                    + "    (a21 * b02 - a20 * b04 - a23 * b00) * d,\n"
                    + "    (a11 * b07 - a10 * b09 - a12 * b06) * d,\n"
                    + "    (a00 * b09 - a01 * b07 + a02 * b06) * d,\n"
                    + "    (a31 * b01 - a30 * b03 - a32 * b00) * d,\n"
                    + "    (a20 * b03 - a21 * b01 + a22 * b00) * d);\n}\n";
        });
    }

    // ---- textures

    private static boolean simple(String text) {
        return text.matches("[A-Za-z_][A-Za-z_0-9]*");
    }

    private static String stable(Writer writer, String text) {
        return simple(text) ? text : writer.temp(text);
    }

    private static String texture(Writer writer, Ast.Call call, List<String> all) {
        String name = call.name;
        Type sampler = call.arguments.get(0).type;
        String[] names = writer.sampler(call.arguments.get(0));
        String t = names[0];
        String s = names[1];
        List<String> a = all.subList(1, all.size());
        List<Type> types = new ArrayList<>();
        for (Expression argument : call.arguments.subList(1, call.arguments.size())) {
            types.add(argument.type);
        }
        boolean array = sampler.dimension == Type.DIM_2D_ARRAY;
        if (name.equals("textureSize")) {
            String dimensions = "textureDimensions(" + t + ", " + a.get(0) + ")";
            if (array) {
                return "vec3<i32>(vec2<i32>(" + dimensions + "), i32(textureNumLayers(" + t
                        + ")))";
            }
            return Writer.type(call.type) + "(" + dimensions + ")";
        }
        if (name.startsWith("texelFetch")) {
            String coordinate = a.get(0);
            if (name.equals("texelFetchOffset")) {
                coordinate = "(" + coordinate + " + " + a.get(2) + ")";
            }
            if (array) {
                coordinate = stable(writer, coordinate);
                return "textureLoad(" + t + ", " + coordinate + ".xy, " + coordinate + ".z, "
                        + a.get(1) + ")";
            }
            return "textureLoad(" + t + ", " + coordinate + ", " + a.get(1) + ")";
        }
        boolean projective = name.startsWith("textureProj");
        boolean lod = name.contains("Lod");
        boolean grad = name.contains("Grad");
        boolean offset = name.endsWith("Offset");
        int fixed = 1 + (lod ? 1 : 0) + (grad ? 2 : 0) + (offset ? 1 : 0);
        String bias = a.size() > fixed ? a.get(fixed) : null;
        String offsetText = offset ? a.get(fixed - 1) : null;
        String coordinate = a.get(0);
        Type coordinateType = types.get(0);
        String reference = null;
        String layer = null;
        if (projective) {
            coordinate = stable(writer, coordinate);
            int size = coordinateType.rows;
            if (sampler.shadow) {
                reference = "(" + coordinate + ".z / " + coordinate + ".w)";
                coordinate = "(" + coordinate + ".xy / " + coordinate + ".w)";
            } else if (sampler.dimension == Type.DIM_3D) {
                coordinate = "(" + coordinate + ".xyz / " + coordinate + ".w)";
            } else {
                coordinate = "(" + coordinate + ".xy / " + coordinate
                        + (size == 3 ? ".z)" : ".w)");
            }
        } else if (array || sampler.shadow) {
            coordinate = stable(writer, coordinate);
            if (array) {
                layer = "i32(floor(" + coordinate + ".z + 0.5f))";
            }
            if (sampler.shadow) {
                reference = coordinate + (array || sampler.dimension == Type.DIM_CUBE ? ".w"
                        : ".z");
            }
            coordinate = coordinate + (sampler.dimension == Type.DIM_CUBE ? ".xyz" : ".xy");
        }
        if (sampler.sampled != Type.FLOAT) {
            return integerSample(writer, sampler, t, s, coordinate, layer,
                    lod ? "i32(" + a.get(1) + ")" : "0", offsetText);
        }
        StringBuilder text = new StringBuilder();
        List<String> arguments = new ArrayList<>();
        arguments.add(t);
        arguments.add(s);
        arguments.add(coordinate);
        if (layer != null) {
            arguments.add(layer);
        }
        if (sampler.shadow) {
            arguments.add(reference);
            text.append(writer.implicitLod && !lod ? "textureSampleCompare"
                    : "textureSampleCompareLevel");
        } else if (lod) {
            arguments.add(a.get(1));
            text.append("textureSampleLevel");
        } else if (grad) {
            arguments.add(a.get(1));
            arguments.add(a.get(2));
            text.append("textureSampleGrad");
        } else if (bias != null && writer.implicitLod) {
            arguments.add(bias);
            text.append("textureSampleBias");
        } else if (writer.implicitLod) {
            text.append("textureSample");
        } else {
            arguments.add("0.0f");
            text.append("textureSampleLevel");
        }
        if (offsetText != null) {
            arguments.add(offsetText);
        }
        return call(text.toString(), arguments);
    }

    // integer textures cannot be filtered, so texels are loaded with the wrap modes applied
    private static String integerSample(Writer writer, Type sampler, String t, String modes,
                                        String coordinate, String layer, String lod,
                                        String offset) {
        String texel = Std140.scalar(sampler.sampled);
        String textureType = Writer.textureType(sampler);
        String wrap = writer.helper("wrap", name -> "fn " + name + "(c: i32, n: i32, mode: i32)"
                + " -> i32 {\n"
                + "  if (mode == 0) { return ((c % n) + n) % n; }\n"
                + "  if (mode == 2) {\n"
                + "    let m = ((c % (2 * n)) + 2 * n) % (2 * n);\n"
                + "    return select(2 * n - 1 - m, m, m < n);\n  }\n"
                + "  return clamp(c, 0, n - 1);\n}\n");
        int dimension = sampler.dimension;
        String helper = writer.helper("itex " + dimension + " " + texel, name -> {
            StringBuilder body = new StringBuilder("fn ").append(name).append("(t: ")
                    .append(textureType).append(", p: ");
            switch (dimension) {
                case Type.DIM_3D -> body.append("vec3<f32>, layer: i32, lod: i32, w: vec4<i32>, "
                        + "o: vec3<i32>) -> vec4<").append(texel).append("> {\n"
                        + "  let l = clamp(lod, 0, i32(textureNumLevels(t)) - 1);\n"
                        + "  let n = vec3<i32>(textureDimensions(t, l));\n"
                        + "  let c = vec3<i32>(floor(p * vec3<f32>(n))) + o;\n"
                        + "  return textureLoad(t, vec3<i32>(").append(wrap)
                        .append("(c.x, n.x, w.x), ").append(wrap).append("(c.y, n.y, w.y), ")
                        .append(wrap).append("(c.z, n.z, w.z)), l);\n}\n");
                case Type.DIM_CUBE -> body.append("vec3<f32>, layer: i32, lod: i32, w: vec4<i32>, "
                        + "o: vec2<i32>) -> vec4<").append(texel).append("> {\n"
                        + "  let a = abs(p);\n"
                        + "  var face: i32; var uv: vec2<f32>; var m: f32;\n"
                        + "  if (a.x >= a.y && a.x >= a.z) {\n"
                        + "    m = a.x; face = select(1, 0, p.x > 0.0f);\n"
                        + "    uv = vec2<f32>(select(p.z, -p.z, p.x > 0.0f), -p.y);\n"
                        + "  } else if (a.y >= a.z) {\n"
                        + "    m = a.y; face = select(3, 2, p.y > 0.0f);\n"
                        + "    uv = vec2<f32>(p.x, select(-p.z, p.z, p.y > 0.0f));\n"
                        + "  } else {\n"
                        + "    m = a.z; face = select(5, 4, p.z > 0.0f);\n"
                        + "    uv = vec2<f32>(select(-p.x, p.x, p.z > 0.0f), -p.y);\n"
                        + "  }\n"
                        + "  let st = (uv / m + 1.0f) * 0.5f;\n"
                        + "  let l = clamp(lod, 0, i32(textureNumLevels(t)) - 1);\n"
                        + "  let n = vec2<i32>(textureDimensions(t, l));\n"
                        + "  let c = clamp(vec2<i32>(floor(st * vec2<f32>(n))), vec2<i32>(0), "
                        + "n - 1);\n"
                        + "  return textureLoad(t, c, face, l);\n}\n");
                default -> {
                    body.append("vec2<f32>, layer: i32, lod: i32, w: vec4<i32>, o: vec2<i32>) -> "
                            + "vec4<").append(texel).append("> {\n"
                            + "  let l = clamp(lod, 0, i32(textureNumLevels(t)) - 1);\n"
                            + "  let n = vec2<i32>(textureDimensions(t, l));\n"
                            + "  let c = vec2<i32>(floor(p * vec2<f32>(n))) + o;\n"
                            + "  let at = vec2<i32>(").append(wrap).append("(c.x, n.x, w.x), ")
                            .append(wrap).append("(c.y, n.y, w.y));\n");
                    if (dimension == Type.DIM_2D_ARRAY) {
                        body.append("  return textureLoad(t, at, clamp(layer, 0, "
                                + "i32(textureNumLayers(t)) - 1), l);\n}\n");
                    } else {
                        body.append("  return textureLoad(t, at, l);\n}\n");
                    }
                }
            }
            return body.toString();
        });
        String zero = dimension == Type.DIM_3D ? "vec3<i32>()" : "vec2<i32>()";
        return helper + "(" + t + ", " + coordinate + ", " + (layer == null ? "0" : layer) + ", "
                + lod + ", " + modes + ", " + (offset == null ? zero : offset) + ")";
    }
}
