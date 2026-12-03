package dev.jayanpatel.flagon.platform.webgpu.glsl;

import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Expression;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Statement;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Variable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// parses and checks a glsl es 1.00 or 3.00 shader in one pass
public final class Parser {
    private static final Map<String, Type> TYPES = new HashMap<>();
    private static final Set<String> RESERVED = new HashSet<>(List.of(
            "attribute", "const", "uniform", "varying", "layout", "centroid", "flat", "smooth",
            "break", "continue", "do", "for", "while", "switch", "case", "default", "if", "else",
            "in", "out", "inout", "true", "false", "invariant", "discard", "return", "lowp",
            "mediump", "highp", "precision", "struct", "asm", "class", "union", "enum",
            "typedef", "template", "this", "goto", "inline", "noinline", "volatile", "public",
            "static", "extern", "external", "interface", "long", "short", "double", "half",
            "fixed", "unsigned", "superp", "input", "output", "hvec2", "hvec3", "hvec4",
            "dvec2", "dvec3", "dvec4", "fvec2", "fvec3", "fvec4", "sampler1D", "sampler1DShadow",
            "sampler2DRect", "sampler3DRect", "sampler2DRectShadow", "sizeof", "cast",
            "namespace", "using", "resource", "patch", "sample", "subroutine", "common",
            "partition", "active", "filter", "image1D", "image2D", "image3D", "imageCube",
            "iimage2D", "uimage2D", "buffer", "shared", "coherent", "restrict", "readonly",
            "writeonly", "noperspective", "atomic_uint"));
    private static final String[][] LEVELS = {
        {"||"}, {"^^"}, {"&&"}, {"|"}, {"^"}, {"&"}, {"==", "!="}, {"<", ">", "<=", ">="},
        {"<<", ">>"}, {"+", "-"}, {"*", "/", "%"},
    };
    private static final Set<String> ASSIGNMENTS = Set.of("=", "+=", "-=", "*=", "/=", "%=",
            "<<=", ">>=", "&=", "^=", "|=");

    static {
        TYPES.put("void", Type.VOID_TYPE);
        TYPES.put("bool", Type.BOOL_TYPE);
        TYPES.put("int", Type.INT_TYPE);
        TYPES.put("uint", Type.UINT_TYPE);
        TYPES.put("float", Type.FLOAT_TYPE);
        for (int size = 2; size <= 4; size++) {
            TYPES.put("vec" + size, Type.vector(Type.FLOAT, size));
            TYPES.put("bvec" + size, Type.vector(Type.BOOL, size));
            TYPES.put("ivec" + size, Type.vector(Type.INT, size));
            TYPES.put("uvec" + size, Type.vector(Type.UINT, size));
            TYPES.put("mat" + size, Type.matrix(size, size));
            for (int rows = 2; rows <= 4; rows++) {
                TYPES.put("mat" + size + "x" + rows, Type.matrix(size, rows));
            }
        }
        String[] prefixes = {"", "i", "u"};
        int[] sampled = {Type.FLOAT, Type.INT, Type.UINT};
        for (int index = 0; index < 3; index++) {
            String prefix = prefixes[index];
            TYPES.put(prefix + "sampler2D", Type.sampler(Type.DIM_2D, false, sampled[index]));
            TYPES.put(prefix + "sampler3D", Type.sampler(Type.DIM_3D, false, sampled[index]));
            TYPES.put(prefix + "samplerCube", Type.sampler(Type.DIM_CUBE, false, sampled[index]));
            TYPES.put(prefix + "sampler2DArray",
                    Type.sampler(Type.DIM_2D_ARRAY, false, sampled[index]));
        }
        TYPES.put("sampler2DShadow", Type.sampler(Type.DIM_2D, true, Type.FLOAT));
        TYPES.put("samplerCubeShadow", Type.sampler(Type.DIM_CUBE, true, Type.FLOAT));
        TYPES.put("sampler2DArrayShadow", Type.sampler(Type.DIM_2D_ARRAY, true, Type.FLOAT));
    }

    private static final class Qualifiers {
        int storage = Ast.LOCAL;
        int direction = -1;
        int interpolation = Ast.SMOOTH;
        boolean invariant;
        int location = -1;
        Boolean rowMajor;
        boolean any;
        boolean onlyInvariant = true;
    }

    private final List<Token> tokens;
    private final Ast.Shader shader;
    private final Limits limits;
    private final Deque<Map<String, Object>> scopes = new ArrayDeque<>();
    private int at;
    private Ast.Function function;
    private int loops;
    private int switches;
    private boolean rowMajor;
    private int anonymous;

    private Parser(List<Token> tokens, Ast.Shader shader, Limits limits) {
        this.tokens = tokens;
        this.shader = shader;
        this.limits = limits;
    }

    public static Ast.Shader parse(String source, boolean vertex, Limits limits) {
        List<Token> tokens = new ArrayList<>();
        Preprocessor preprocessor = Preprocessor.run(source, tokens);
        int last = tokens.isEmpty() ? 1 : tokens.get(tokens.size() - 1).line;
        tokens.add(new Token(Token.END, "", last, true));
        Parser parser = new Parser(tokens, new Ast.Shader(vertex, preprocessor.version), limits);
        parser.builtins();
        parser.unit();
        return parser.shader;
    }

    private boolean es3() {
        return shader.version == 300;
    }

    // ---- built-ins

    private void builtins() {
        scopes.push(new HashMap<>());
        if (shader.vertex) {
            builtin("gl_Position", Type.vector(Type.FLOAT, 4), false);
            builtin("gl_PointSize", Type.FLOAT_TYPE, false);
            builtin("gl_VertexID", Type.INT_TYPE, true);
            builtin("gl_InstanceID", Type.INT_TYPE, true);
            if (!es3()) {
                // es 1.00 has no such names, but the entry point still sets them
                scopes.peek().remove("gl_VertexID");
                scopes.peek().remove("gl_InstanceID");
            }
        } else {
            builtin("gl_FragCoord", Type.vector(Type.FLOAT, 4), true);
            builtin("gl_FrontFacing", Type.BOOL_TYPE, true);
            builtin("gl_PointCoord", Type.vector(Type.FLOAT, 2), true);
            if (es3()) {
                builtin("gl_FragDepth", Type.FLOAT_TYPE, false);
            } else {
                builtin("gl_FragColor", Type.vector(Type.FLOAT, 4), false);
                builtin("gl_FragData", Type.array(Type.vector(Type.FLOAT, 4),
                        limits.drawBuffers), false);
                builtin("gl_FragDepthEXT", Type.FLOAT_TYPE, false);
            }
        }
        Type range = Type.struct("gl_DepthRangeParameters", List.of(
                new Type.Field("near", Type.FLOAT_TYPE), new Type.Field("far", Type.FLOAT_TYPE),
                new Type.Field("diff", Type.FLOAT_TYPE)));
        scopes.peek().put("gl_DepthRangeParameters", range);
        builtin("gl_DepthRange", range, true);
        constant("gl_MaxVertexAttribs", limits.vertexAttributes);
        constant("gl_MaxVertexUniformVectors", limits.vertexUniformVectors);
        constant("gl_MaxFragmentUniformVectors", limits.fragmentUniformVectors);
        constant("gl_MaxVertexTextureImageUnits", limits.textureUnits);
        constant("gl_MaxCombinedTextureImageUnits", limits.textureUnits * 2);
        constant("gl_MaxTextureImageUnits", limits.textureUnits);
        constant("gl_MaxDrawBuffers", limits.drawBuffers);
        if (es3()) {
            constant("gl_MaxVertexOutputVectors", limits.varyingVectors);
            constant("gl_MaxFragmentInputVectors", limits.varyingVectors);
            constant("gl_MinProgramTexelOffset", -8);
            constant("gl_MaxProgramTexelOffset", 7);
        } else {
            constant("gl_MaxVaryingVectors", limits.varyingVectors);
        }
        scopes.push(new HashMap<>());
    }

    private void builtin(String name, Type type, boolean readOnly) {
        Variable variable = new Variable(name, type, Ast.BUILTIN);
        variable.global = true;
        variable.readOnly = readOnly;
        shader.builtins.add(variable);
        scopes.peek().put(name, variable);
    }

    private void constant(String name, int value) {
        Variable variable = new Variable(name, Type.INT_TYPE, Ast.CONST);
        variable.global = true;
        variable.constant = new double[] {value};
        scopes.peek().put(name, variable);
    }

    // ---- tokens

    private Token peek() {
        return tokens.get(at);
    }

    private Token peek(int ahead) {
        return tokens.get(Math.min(at + ahead, tokens.size() - 1));
    }

    private boolean is(String text) {
        return peek().is(text);
    }

    private boolean accept(String text) {
        if (is(text)) {
            at++;
            return true;
        }
        return false;
    }

    private Token expect(String text) {
        if (!is(text)) {
            throw syntax(peek(), "expected '" + text + "'");
        }
        return tokens.get(at++);
    }

    private ShaderError syntax(Token token, String detail) {
        String text = token.kind == Token.END ? "end of file" : token.text;
        return new ShaderError(token.line, "'" + text + "' : syntax error" + (detail == null
                ? "" : ", " + detail));
    }

    private String identifier() {
        Token token = peek();
        if (token.kind != Token.IDENTIFIER || RESERVED.contains(token.text)
                || TYPES.containsKey(token.text)) {
            throw syntax(token, "expected an identifier");
        }
        at++;
        if (token.text.startsWith("gl_")) {
            throw new ShaderError(token.line, "'" + token.text
                    + "' : identifiers starting with gl_ are reserved");
        }
        return token.text;
    }

    // ---- scopes

    private Object lookup(String name) {
        for (Map<String, Object> scope : scopes) {
            Object symbol = scope.get(name);
            if (symbol != null) {
                return symbol;
            }
        }
        return null;
    }

    private void declare(String name, Object symbol, int line) {
        Map<String, Object> scope = scopes.peek();
        Object existing = scope.get(name);
        if (existing != null || scopes.size() == 2 && Builtins.exists(name)
                && !(symbol instanceof List)) {
            throw new ShaderError(line, "'" + name + "' : redefinition");
        }
        scope.put(name, symbol);
    }

    private Type structType(Token token) {
        if (token.kind != Token.IDENTIFIER) {
            return null;
        }
        Object symbol = lookup(token.text);
        return symbol instanceof Type type ? type : null;
    }

    private boolean startsType(Token token) {
        return TYPES.containsKey(token.text) && token.kind == Token.IDENTIFIER
                || token.is("struct") || structType(token) != null;
    }

    private static boolean qualifierWord(Token token) {
        return token.kind == Token.IDENTIFIER && switch (token.text) {
            case "const", "in", "out", "inout", "uniform", "attribute", "varying", "layout",
                 "invariant", "flat", "smooth", "centroid", "highp", "mediump", "lowp" -> true;
            default -> false;
        };
    }

    // ---- declarations

    private void unit() {
        while (peek().kind != Token.END) {
            if (accept(";")) {
                continue;
            }
            external();
        }
    }

    private void external() {
        Token start = peek();
        if (is("precision")) {
            precision();
            return;
        }
        Qualifiers qualifiers = qualifiers(true);
        if (qualifiers.any && qualifiers.onlyInvariant && peek().kind == Token.IDENTIFIER
                && !startsType(peek()) && (peek(1).is(";") || peek(1).is(","))) {
            invariantList();
            return;
        }
        if (qualifiers.storage == Ast.UNIFORM && peek().kind == Token.IDENTIFIER
                && !startsType(peek()) && peek(1).is("{")) {
            uniformBlock(qualifiers);
            return;
        }
        if (qualifiers.storage == Ast.UNIFORM && is(";")) {
            at++;
            if (qualifiers.rowMajor != null) {
                rowMajor = qualifiers.rowMajor;
            }
            return;
        }
        Type type = typeSpecifier();
        if (accept(";")) {
            return;
        }
        Token name = peek();
        String identifier = identifier();
        if (is("(")) {
            if (qualifiers.storage != Ast.LOCAL) {
                throw new ShaderError(start.line, "'" + identifier
                        + "' : functions cannot be qualified");
            }
            functionDeclaration(type, identifier, name.line);
            return;
        }
        Statement.Declaration declaration = declarators(qualifiers, type, identifier, name.line,
                true);
        for (int index = 0; index < declaration.variables.size(); index++) {
            shader.globals.add(new Ast.Global(declaration.variables.get(index),
                    declaration.initializers.get(index), null, null));
        }
    }

    private void precision() {
        expect("precision");
        if (!(accept("highp") || accept("mediump") || accept("lowp"))) {
            throw syntax(peek(), "expected a precision");
        }
        Token type = peek();
        if (!TYPES.containsKey(type.text)) {
            throw syntax(type, "expected a type");
        }
        at++;
        expect(";");
    }

    private void invariantList() {
        do {
            Token token = peek();
            at++;
            Object symbol = lookup(token.text);
            if (!(symbol instanceof Variable variable) || !(variable.storage == Ast.OUT
                    || variable.storage == Ast.BUILTIN || variable.storage == Ast.IN
                    && !shader.vertex)) {
                throw new ShaderError(token.line, "'" + token.text
                        + "' : undeclared identifier in an invariant declaration");
            }
            variable.invariant = true;
        } while (accept(","));
        expect(";");
    }

    private Qualifiers qualifiers(boolean global) {
        Qualifiers out = new Qualifiers();
        while (qualifierWord(peek())) {
            Token token = tokens.get(at++);
            out.any = true;
            if (!token.is("invariant")) {
                out.onlyInvariant = false;
            }
            switch (token.text) {
                case "const" -> out.storage = Ast.CONST;
                case "uniform" -> out.storage = Ast.UNIFORM;
                case "in", "out", "inout" -> {
                    if (global && !token.is("inout")) {
                        out.storage = token.is("in") ? Ast.IN : Ast.OUT;
                    } else {
                        out.direction = token.is("in") ? Ast.DIRECTION_IN
                                : token.is("out") ? Ast.DIRECTION_OUT : Ast.DIRECTION_INOUT;
                    }
                }
                case "attribute" -> {
                    if (!shader.vertex || es3()) {
                        throw new ShaderError(token.line,
                                "'attribute' : only allowed in es 1.00 vertex shaders");
                    }
                    out.storage = Ast.IN;
                }
                case "varying" -> {
                    if (es3()) {
                        throw new ShaderError(token.line, "'varying' : not in es 3.00");
                    }
                    out.storage = shader.vertex ? Ast.OUT : Ast.IN;
                }
                case "invariant" -> out.invariant = true;
                case "flat" -> out.interpolation = Ast.FLAT;
                case "smooth" -> out.interpolation = Ast.SMOOTH;
                case "centroid" -> out.interpolation = Ast.CENTROID;
                case "layout" -> layout(out);
                default -> {
                }
            }
        }
        return out;
    }

    private void layout(Qualifiers out) {
        expect("(");
        do {
            Token key = peek();
            at++;
            switch (key.text) {
                case "location" -> {
                    expect("=");
                    Token value = peek();
                    if (value.kind != Token.INT && value.kind != Token.UINT) {
                        throw syntax(value, "expected a location");
                    }
                    at++;
                    out.location = (int) Literals.integer(value.text);
                }
                case "row_major" -> out.rowMajor = true;
                case "column_major" -> out.rowMajor = false;
                case "std140", "shared", "packed" -> {
                }
                default -> throw new ShaderError(key.line, "'" + key.text
                        + "' : invalid layout qualifier");
            }
        } while (accept(","));
        expect(")");
    }

    private Type typeSpecifier() {
        while (accept("highp") || accept("mediump") || accept("lowp")) {
            // precision is not modelled
        }
        Token token = peek();
        Type type;
        if (token.is("struct")) {
            type = struct();
        } else if (TYPES.containsKey(token.text) && token.kind == Token.IDENTIFIER) {
            at++;
            type = TYPES.get(token.text);
        } else {
            type = structType(token);
            if (type == null) {
                throw syntax(token, "expected a type");
            }
            at++;
        }
        if (is("[")) {
            if (!es3()) {
                throw syntax(peek(), "array types need es 3.00");
            }
            type = Type.array(type, arraySize(true));
        }
        return type;
    }

    private Type struct() {
        Token start = expect("struct");
        String name = null;
        if (peek().kind == Token.IDENTIFIER && !is("{")) {
            name = identifier();
        }
        expect("{");
        List<Type.Field> fields = new ArrayList<>();
        Set<String> names = new HashSet<>();
        while (!accept("}")) {
            Qualifiers qualifiers = qualifiers(false);
            if (qualifiers.storage != Ast.LOCAL || qualifiers.direction != -1) {
                throw new ShaderError(peek().line, "struct members cannot be qualified");
            }
            Type type = typeSpecifier();
            if (type.base == Type.VOID) {
                throw new ShaderError(peek().line, "struct members cannot be void");
            }
            do {
                Token fieldToken = peek();
                String field = identifier();
                Type fieldType = type;
                if (is("[")) {
                    fieldType = arrayOf(type, arraySize(false), fieldToken.line);
                }
                if (!names.add(field)) {
                    throw new ShaderError(fieldToken.line, "'" + field
                            + "' : duplicate field name in structure");
                }
                fields.add(new Type.Field(field, fieldType));
            } while (accept(","));
            expect(";");
        }
        if (fields.isEmpty()) {
            throw new ShaderError(start.line, "structs need at least one member");
        }
        Type type = Type.struct(name == null ? "gpu_anonymous" + anonymous++ : name, fields);
        if (name != null) {
            declare(name, type, start.line);
        }
        shader.structs.add(type);
        return type;
    }

    private Type arrayOf(Type element, int length, int line) {
        if (element.isArray()) {
            throw new ShaderError(line, "arrays of arrays are not allowed");
        }
        return Type.array(element, length);
    }

    // [ constant ] or [], returning 0 when unsized
    private int arraySize(boolean allowUnsized) {
        Token open = expect("[");
        if (accept("]")) {
            if (!allowUnsized) {
                throw new ShaderError(open.line, "array size required");
            }
            return 0;
        }
        Expression size = conditional();
        expect("]");
        if (size.constant == null || !size.type.isScalar()
                || size.type.base != Type.INT && size.type.base != Type.UINT) {
            throw new ShaderError(open.line,
                    "array size must be a constant integer expression");
        }
        if (size.constant[0] <= 0) {
            throw new ShaderError(open.line, "array size must be greater than zero");
        }
        return (int) size.constant[0];
    }

    private Statement.Declaration declarators(Qualifiers qualifiers, Type type, String first,
                                              int line, boolean global) {
        Statement.Declaration declaration = new Statement.Declaration(line);
        String name = first;
        int nameLine = line;
        while (true) {
            Type variableType = type;
            if (is("[")) {
                int size = arraySize(es3());
                variableType = arrayOf(type, size, nameLine);
            }
            Expression initializer = null;
            if (accept("=")) {
                initializer = assignment();
                if (variableType.isArray() && variableType.length == 0
                        && initializer.type.isArray()) {
                    variableType = initializer.type;
                }
                if (!initializer.type.equals(variableType)) {
                    throw new ShaderError(nameLine, "'=' : cannot convert from '"
                            + initializer.type.glsl() + "' to '" + variableType.glsl() + "'");
                }
            }
            Variable variable = variable(qualifiers, variableType, name, nameLine, global,
                    initializer);
            declare(name, variable, nameLine);
            declaration.variables.add(variable);
            declaration.initializers.add(initializer);
            if (!accept(",")) {
                break;
            }
            Token next = peek();
            name = identifier();
            nameLine = next.line;
        }
        expect(";");
        return declaration;
    }

    private Variable variable(Qualifiers qualifiers, Type type, String name, int line,
                              boolean global, Expression initializer) {
        int storage = qualifiers.storage;
        if (type.base == Type.VOID && !type.isArray()) {
            throw new ShaderError(line, "'" + name + "' : illegal use of type 'void'");
        }
        if (type.isArray() && type.length == 0) {
            throw new ShaderError(line, "'" + name + "' : unsized array needs an initializer");
        }
        if (!global && storage != Ast.LOCAL && storage != Ast.CONST) {
            throw new ShaderError(line, "'" + name
                    + "' : only const is allowed on local variables");
        }
        if (type.holdsSampler() && storage != Ast.UNIFORM) {
            throw new ShaderError(line, "'" + name + "' : samplers must be uniform");
        }
        switch (storage) {
            case Ast.CONST -> {
                if (initializer == null) {
                    throw new ShaderError(line, "'" + name
                            + "' : const variables need an initializer");
                }
                if (!constantExpression(initializer)) {
                    throw new ShaderError(line, "'" + name
                            + "' : const initializer must be a constant expression");
                }
            }
            case Ast.UNIFORM, Ast.IN, Ast.OUT -> {
                if (initializer != null) {
                    throw new ShaderError(line, "'" + name
                            + "' : this variable cannot have an initializer");
                }
                interfaceRules(qualifiers, type, name, line);
            }
            default -> {
            }
        }
        Variable variable = new Variable(name, type, storage);
        variable.global = global;
        variable.interpolation = qualifiers.interpolation;
        variable.invariant = qualifiers.invariant;
        variable.location = qualifiers.location;
        if (storage == Ast.CONST) {
            variable.constant = initializer.constant;
        }
        return variable;
    }

    private void interfaceRules(Qualifiers qualifiers, Type type, String name, int line) {
        int storage = qualifiers.storage;
        Type element = type.isArray() ? type.element : type;
        if (storage == Ast.IN && shader.vertex) {
            if (type.isArray() || type.isStruct() || element.base == Type.BOOL
                    || !es3() && element.base != Type.FLOAT) {
                throw new ShaderError(line, "'" + name + "' : invalid vertex input type");
            }
        } else if (storage == Ast.OUT && !shader.vertex) {
            if (element.isMatrix() || element.isStruct() || element.base == Type.BOOL) {
                throw new ShaderError(line, "'" + name + "' : invalid fragment output type");
            }
        } else if (storage == Ast.IN || storage == Ast.OUT) {
            if (holdsBool(type)) {
                throw new ShaderError(line, "'" + name + "' : varyings cannot be bool");
            }
            if (es3() && holdsInteger(type) && qualifiers.interpolation != Ast.FLAT) {
                throw new ShaderError(line, "'" + name
                        + "' : integer varyings must be qualified flat");
            }
        }
        if (qualifiers.location >= 0 && !(storage == Ast.IN && shader.vertex
                || storage == Ast.OUT && !shader.vertex)) {
            throw new ShaderError(line, "'" + name + "' : location is not allowed here");
        }
    }

    private static boolean holdsBool(Type type) {
        if (type.isArray()) {
            return holdsBool(type.element);
        }
        if (type.isStruct()) {
            for (Type.Field field : type.fields) {
                if (holdsBool(field.type())) {
                    return true;
                }
            }
            return false;
        }
        return type.base == Type.BOOL;
    }

    private static boolean holdsInteger(Type type) {
        if (type.isArray()) {
            return holdsInteger(type.element);
        }
        if (type.isStruct()) {
            for (Type.Field field : type.fields) {
                if (holdsInteger(field.type())) {
                    return true;
                }
            }
            return false;
        }
        return type.base == Type.INT || type.base == Type.UINT;
    }

    private void uniformBlock(Qualifiers qualifiers) {
        Token start = peek();
        if (!es3()) {
            throw new ShaderError(start.line, "uniform blocks need es 3.00");
        }
        String name = identifier();
        expect("{");
        boolean blockRowMajor = qualifiers.rowMajor != null ? qualifiers.rowMajor : rowMajor;
        List<Variable> members = new ArrayList<>();
        List<Type.Field> fields = new ArrayList<>();
        while (!accept("}")) {
            Qualifiers memberQualifiers = qualifiers(false);
            Type type = typeSpecifier();
            do {
                Token memberToken = peek();
                String member = identifier();
                Type memberType = type;
                if (is("[")) {
                    memberType = arrayOf(type, arraySize(false), memberToken.line);
                }
                if (memberType.holdsSampler()) {
                    throw new ShaderError(memberToken.line, "'" + member
                            + "' : samplers are not allowed in uniform blocks");
                }
                Variable variable = new Variable(member, memberType, Ast.UNIFORM);
                variable.global = true;
                variable.rowMajor = memberQualifiers.rowMajor != null
                        ? memberQualifiers.rowMajor : blockRowMajor;
                members.add(variable);
                fields.add(new Type.Field(member, memberType));
            } while (accept(","));
            expect(";");
        }
        String instance = null;
        int arraySize = 0;
        int instanceLine = peek().line;
        if (peek().kind == Token.IDENTIFIER && !is(";")) {
            instance = identifier();
            if (is("[")) {
                arraySize = arraySize(false);
            }
        }
        expect(";");
        Ast.Block block = new Ast.Block(name, instance, arraySize);
        block.rowMajor = blockRowMajor;
        for (Ast.Block other : shader.blocks) {
            if (other.name.equals(name)) {
                throw new ShaderError(start.line, "'" + name + "' : redefinition of block");
            }
        }
        shader.blocks.add(block);
        for (Variable member : members) {
            member.block = block;
            block.members.add(member);
        }
        if (instance == null) {
            for (Variable member : members) {
                declare(member.name, member, start.line);
            }
        } else {
            Type struct = Type.struct(name, fields);
            Type type = arraySize == 0 ? struct : Type.array(struct, arraySize);
            Variable variable = new Variable(instance, type, Ast.UNIFORM);
            variable.global = true;
            variable.block = block;
            declare(instance, variable, instanceLine);
        }
    }

    // ---- functions

    private void functionDeclaration(Type result, String name, int line) {
        if (result.holdsSampler()) {
            throw new ShaderError(line, "'" + name + "' : functions cannot return samplers");
        }
        expect("(");
        List<Variable> parameters = new ArrayList<>();
        if (is("void") && peek(1).is(")")) {
            at++;
        }
        if (!is(")")) {
            do {
                parameters.add(parameter());
            } while (accept(","));
        }
        expect(")");
        Ast.Function declared = new Ast.Function(name, result, parameters, line);
        Ast.Function existing = findOverload(name, parameters, line);
        if (existing != null) {
            if (!existing.result.equals(result)) {
                throw new ShaderError(line, "'" + name
                        + "' : overloads cannot differ only in return type");
            }
            for (int index = 0; index < parameters.size(); index++) {
                if (existing.parameters.get(index).direction
                        != parameters.get(index).direction) {
                    throw new ShaderError(line, "'" + name
                            + "' : parameter qualifiers do not match the prototype");
                }
            }
        }
        Ast.Function target = existing == null ? declared : existing;
        if (accept(";")) {
            if (existing == null) {
                addOverload(declared, line);
            }
            return;
        }
        if (target.body != null) {
            throw new ShaderError(line, "'" + name + "' : function already has a body");
        }
        if (existing == null) {
            addOverload(declared, line);
        } else {
            // the definition's parameter names win
            target.parameters.clear();
            target.parameters.addAll(parameters);
        }
        if (name.equals("main")) {
            if (!parameters.isEmpty() || result.base != Type.VOID || result.isArray()) {
                throw new ShaderError(line, "'main' : must be void main()");
            }
            shader.main = target;
        }
        function = target;
        scopes.push(new HashMap<>());
        for (Variable parameter : target.parameters) {
            if (parameter.name != null) {
                declare(parameter.name, parameter, line);
            }
        }
        Token open = expect("{");
        Statement.Compound body = new Statement.Compound(open.line);
        while (!accept("}")) {
            body.statements.add(statement());
        }
        target.body = body;
        scopes.pop();
        function = null;
        shader.globals.add(new Ast.Global(null, null, target, null));
    }

    private Variable parameter() {
        Token start = peek();
        boolean readOnly = false;
        int direction = Ast.DIRECTION_IN;
        while (qualifierWord(peek())) {
            Token token = tokens.get(at++);
            switch (token.text) {
                case "const" -> readOnly = true;
                case "in" -> direction = Ast.DIRECTION_IN;
                case "out" -> direction = Ast.DIRECTION_OUT;
                case "inout" -> direction = Ast.DIRECTION_INOUT;
                case "highp", "mediump", "lowp" -> {
                }
                default -> throw new ShaderError(token.line, "'" + token.text
                        + "' : invalid parameter qualifier");
            }
        }
        if (readOnly && direction != Ast.DIRECTION_IN) {
            throw new ShaderError(start.line, "const parameters must be in parameters");
        }
        Type type = typeSpecifier();
        String name = null;
        if (peek().kind == Token.IDENTIFIER && !is(",") && !is(")")) {
            name = identifier();
            if (is("[")) {
                type = arrayOf(type, arraySize(false), start.line);
            }
        }
        if (type.base == Type.VOID && !type.isArray()) {
            throw new ShaderError(start.line, "parameters cannot be void");
        }
        if (type.holdsSampler() && (direction != Ast.DIRECTION_IN || type.isStruct()
                || type.isArray() && type.element.isStruct())) {
            throw new ShaderError(start.line,
                    "samplers can only be passed as in parameters on their own");
        }
        Variable parameter = new Variable(name, type, Ast.PARAMETER);
        parameter.direction = direction;
        parameter.readOnly = readOnly;
        return parameter;
    }

    @SuppressWarnings("unchecked")
    private Ast.Function findOverload(String name, List<Variable> parameters, int line) {
        Object symbol = lookup(name);
        if (symbol == null) {
            return null;
        }
        if (!(symbol instanceof List)) {
            throw new ShaderError(line, "'" + name + "' : redefinition");
        }
        for (Ast.Function candidate : (List<Ast.Function>) symbol) {
            if (candidate.parameters.size() != parameters.size()) {
                continue;
            }
            boolean same = true;
            for (int index = 0; index < parameters.size() && same; index++) {
                same = candidate.parameters.get(index).type.equals(parameters.get(index).type);
            }
            if (same) {
                return candidate;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void addOverload(Ast.Function declared, int line) {
        if (Builtins.exists(declared.name)) {
            throw new ShaderError(line, "'" + declared.name
                    + "' : built-in functions cannot be redefined");
        }
        Map<String, Object> globals = scopes.peek();
        Object symbol = globals.get(declared.name);
        if (symbol == null) {
            List<Ast.Function> overloads = new ArrayList<>();
            overloads.add(declared);
            globals.put(declared.name, overloads);
        } else if (symbol instanceof List) {
            ((List<Ast.Function>) symbol).add(declared);
        } else {
            throw new ShaderError(line, "'" + declared.name + "' : redefinition");
        }
    }

    // ---- statements

    private Statement statement() {
        Token token = peek();
        int line = token.line;
        if (token.is("{")) {
            return compound();
        }
        if (token.is(";")) {
            at++;
            return new Statement.Jump(line, "empty");
        }
        switch (token.text) {
            case "if" -> {
                at++;
                expect("(");
                Expression condition = boolCondition(expression(), line);
                expect(")");
                Statement whenTrue = scoped();
                Statement whenFalse = accept("else") ? scoped() : null;
                return new Statement.If(line, condition, whenTrue, whenFalse);
            }
            case "for" -> {
                at++;
                return forLoop(line);
            }
            case "while" -> {
                at++;
                expect("(");
                scopes.push(new HashMap<>());
                Statement.Declaration declaration = null;
                Expression condition;
                if (startsDeclaration()) {
                    declaration = conditionDeclaration();
                    condition = null;
                } else {
                    condition = boolCondition(expression(), line);
                }
                expect(")");
                loops++;
                Statement body = scoped();
                loops--;
                scopes.pop();
                return new Statement.Loop(line, null, declaration, condition, null, body, false);
            }
            case "do" -> {
                at++;
                loops++;
                Statement body = scoped();
                loops--;
                expect("while");
                expect("(");
                Expression condition = boolCondition(expression(), line);
                expect(")");
                expect(";");
                return new Statement.Loop(line, null, null, condition, null, body, true);
            }
            case "switch" -> {
                at++;
                return switchStatement(line);
            }
            case "case", "default" -> {
                if (switches == 0) {
                    throw new ShaderError(line, "'" + token.text + "' : outside a switch");
                }
                at++;
                Expression value = null;
                if (token.is("case")) {
                    value = expression();
                    if (value.constant == null || !value.type.isScalar()
                            || value.type.base != Type.INT && value.type.base != Type.UINT) {
                        throw new ShaderError(line,
                                "case label must be a constant integer expression");
                    }
                }
                expect(":");
                return new Statement.Case(line, value);
            }
            case "break" -> {
                at++;
                if (loops == 0 && switches == 0) {
                    throw new ShaderError(line, "'break' : outside a loop or switch");
                }
                expect(";");
                return new Statement.Jump(line, "break");
            }
            case "continue" -> {
                at++;
                if (loops == 0) {
                    throw new ShaderError(line, "'continue' : outside a loop");
                }
                expect(";");
                return new Statement.Jump(line, "continue");
            }
            case "discard" -> {
                at++;
                if (shader.vertex) {
                    throw new ShaderError(line, "'discard' : only in fragment shaders");
                }
                expect(";");
                return new Statement.Jump(line, "discard");
            }
            case "return" -> {
                at++;
                Expression value = is(";") ? null : expression();
                expect(";");
                Type result = function.result;
                if (value == null ? result.base != Type.VOID || result.isArray()
                        : !value.type.equals(result)) {
                    throw new ShaderError(line, "'return' : function return is not matching "
                            + "type");
                }
                return new Statement.Return(line, value);
            }
            case "precision" -> {
                precision();
                return new Statement.Jump(line, "empty");
            }
            default -> {
            }
        }
        if (startsDeclaration()) {
            return localDeclaration();
        }
        Expression expression = expression();
        expect(";");
        return new Statement.Evaluate(line, expression);
    }

    private Statement compound() {
        Token open = expect("{");
        scopes.push(new HashMap<>());
        Statement.Compound block = new Statement.Compound(open.line);
        while (!accept("}")) {
            block.statements.add(statement());
        }
        scopes.pop();
        return block;
    }

    // a sub-statement gets its own scope
    private Statement scoped() {
        scopes.push(new HashMap<>());
        Statement statement = statement();
        scopes.pop();
        return statement;
    }

    private Expression boolCondition(Expression condition, int line) {
        if (!condition.type.equals(Type.BOOL_TYPE)) {
            throw new ShaderError(line, "boolean expression expected");
        }
        return condition;
    }

    private boolean startsDeclaration() {
        Token token = peek();
        if (qualifierWord(token) || token.is("struct")) {
            return true;
        }
        if (!startsType(token)) {
            return false;
        }
        Token next = peek(1);
        if (next.kind == Token.IDENTIFIER) {
            return true;
        }
        if (next.is("[")) {
            int depth = 0;
            for (int ahead = 1; ; ahead++) {
                Token look = peek(ahead);
                if (look.kind == Token.END) {
                    return false;
                }
                if (look.is("[")) {
                    depth++;
                } else if (look.is("]") && --depth == 0) {
                    return peek(ahead + 1).kind == Token.IDENTIFIER;
                }
            }
        }
        return false;
    }

    private Statement localDeclaration() {
        int line = peek().line;
        Qualifiers qualifiers = qualifiers(false);
        if (qualifiers.direction != -1) {
            throw new ShaderError(line, "in, out and inout are not allowed on locals");
        }
        Type type = typeSpecifier();
        if (accept(";")) {
            return new Statement.Jump(line, "empty");
        }
        Token name = peek();
        return declarators(qualifiers, type, identifier(), name.line, false);
    }

    private Statement.Declaration conditionDeclaration() {
        int line = peek().line;
        Type type = typeSpecifier();
        Token nameToken = peek();
        String name = identifier();
        expect("=");
        Expression initializer = assignment();
        if (!type.equals(Type.BOOL_TYPE) || !initializer.type.equals(type)) {
            throw new ShaderError(line, "boolean expression expected");
        }
        Variable variable = new Variable(name, type, Ast.LOCAL);
        declare(name, variable, nameToken.line);
        Statement.Declaration declaration = new Statement.Declaration(line);
        declaration.variables.add(variable);
        declaration.initializers.add(initializer);
        return declaration;
    }

    private Statement forLoop(int line) {
        expect("(");
        scopes.push(new HashMap<>());
        Statement init;
        if (accept(";")) {
            init = null;
        } else if (startsDeclaration()) {
            init = localDeclaration();
        } else {
            Expression expression = expression();
            expect(";");
            init = new Statement.Evaluate(line, expression);
        }
        Statement.Declaration declaration = null;
        Expression condition = null;
        if (!is(";")) {
            if (startsDeclaration()) {
                declaration = conditionDeclaration();
            } else {
                condition = boolCondition(expression(), line);
            }
        }
        expect(";");
        Expression step = is(")") ? null : expression();
        expect(")");
        loops++;
        Statement body = statement();
        loops--;
        scopes.pop();
        return new Statement.Loop(line, init, declaration, condition, step, body, false);
    }

    private Statement switchStatement(int line) {
        if (!es3()) {
            throw new ShaderError(line, "'switch' : needs es 3.00");
        }
        expect("(");
        Expression selector = expression();
        if (!selector.type.isScalar()
                || selector.type.base != Type.INT && selector.type.base != Type.UINT) {
            throw new ShaderError(line, "'switch' : init-expression must be a scalar integer");
        }
        expect(")");
        expect("{");
        scopes.push(new HashMap<>());
        switches++;
        List<Statement> body = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        boolean sawDefault = false;
        while (!accept("}")) {
            Statement statement = statement();
            if (statement instanceof Statement.Case label) {
                if (label.value == null) {
                    if (sawDefault) {
                        throw new ShaderError(label.line, "duplicate default label");
                    }
                    sawDefault = true;
                } else {
                    if (label.value.type.base != selector.type.base) {
                        throw new ShaderError(label.line,
                                "case label type must match the switch selector");
                    }
                    if (!seen.add((long) label.value.constant[0])) {
                        throw new ShaderError(label.line, "duplicate case label");
                    }
                }
            } else if (body.isEmpty()) {
                throw new ShaderError(statement.line,
                        "statement before the first case label");
            }
            body.add(statement);
        }
        switches--;
        scopes.pop();
        return new Statement.Switch(line, selector, body);
    }

    // ---- expressions

    private Expression expression() {
        Expression left = assignment();
        while (is(",")) {
            int line = tokens.get(at++).line;
            Expression right = assignment();
            Ast.Sequence sequence = new Ast.Sequence(line, left, right);
            sequence.type = right.type;
            left = sequence;
        }
        return left;
    }

    private Expression assignment() {
        Expression target = conditional();
        Token token = peek();
        if (token.kind == Token.PUNCT && ASSIGNMENTS.contains(token.text)) {
            at++;
            Expression value = assignment();
            lvalue(target, token.line, token.text);
            Type type;
            if (token.text.equals("=")) {
                type = value.type;
            } else {
                String operator = token.text.substring(0, token.text.length() - 1);
                type = binaryType(operator, target.type, value.type, token.line);
            }
            if (!type.equals(target.type) || target.type.holdsSampler()) {
                throw new ShaderError(token.line, "'" + token.text
                        + "' : cannot convert from '" + value.type.glsl() + "' to '"
                        + target.type.glsl() + "'");
            }
            Ast.Assignment assignment = new Ast.Assignment(token.line, token.text, target,
                    value);
            assignment.type = target.type;
            return assignment;
        }
        return target;
    }

    private void lvalue(Expression target, int line, String operator) {
        if (target instanceof Ast.Name name) {
            Variable variable = name.variable;
            boolean readOnly = variable.readOnly || variable.storage == Ast.CONST
                    || variable.storage == Ast.UNIFORM || variable.storage == Ast.IN;
            if (readOnly) {
                throw new ShaderError(line, "'" + operator
                        + "' : l-value required (can't modify '" + variable.name + "')");
            }
            variable.written = true;
            return;
        }
        if (target instanceof Ast.Index index) {
            lvalue(index.base, line, operator);
            return;
        }
        if (target instanceof Ast.Member member) {
            if (member.swizzle != null) {
                for (int a = 0; a < member.swizzle.length; a++) {
                    for (int b = a + 1; b < member.swizzle.length; b++) {
                        if (member.swizzle[a] == member.swizzle[b]) {
                            throw new ShaderError(line, "'" + operator
                                    + "' : l-value of swizzle cannot have duplicate components");
                        }
                    }
                }
            }
            lvalue(member.base, line, operator);
            return;
        }
        throw new ShaderError(line, "'" + operator + "' : l-value required");
    }

    private Expression conditional() {
        Expression condition = binary(0);
        if (!is("?")) {
            return condition;
        }
        int line = tokens.get(at++).line;
        boolCondition(condition, line);
        Expression whenTrue = expression();
        expect(":");
        Expression whenFalse = assignment();
        if (!whenTrue.type.equals(whenFalse.type) || whenTrue.type.holdsSampler()) {
            throw new ShaderError(line, "'?:' : wrong operand types");
        }
        Ast.Conditional out = new Ast.Conditional(line, condition, whenTrue, whenFalse);
        out.type = whenTrue.type;
        if (condition.constant != null && whenTrue.constant != null
                && whenFalse.constant != null) {
            out.constant = condition.constant[0] != 0 ? whenTrue.constant : whenFalse.constant;
        }
        return out;
    }

    private Expression binary(int level) {
        if (level == LEVELS.length) {
            return unary();
        }
        Expression left = binary(level + 1);
        while (true) {
            Token token = peek();
            String operator = null;
            if (token.kind == Token.PUNCT) {
                for (String candidate : LEVELS[level]) {
                    if (token.text.equals(candidate)) {
                        operator = candidate;
                    }
                }
            }
            if (operator == null) {
                return left;
            }
            at++;
            Expression right = binary(level + 1);
            left = makeBinary(operator, left, right, token.line);
        }
    }

    private Expression makeBinary(String operator, Expression left, Expression right, int line) {
        Ast.Binary binary = new Ast.Binary(line, operator, left, right);
        binary.type = binaryType(operator, left.type, right.type, line);
        if (left.constant != null && right.constant != null && !left.type.isArray()
                && !left.type.isStruct()) {
            binary.constant = Folding.binary(operator, left.type, right.type, binary.type,
                    left.constant, right.constant);
        }
        return binary;
    }

    private ShaderError operandError(String operator, Type left, Type right, int line) {
        return new ShaderError(line, "'" + operator + "' : wrong operand types - no operation '"
                + operator + "' exists that takes a left-hand operand of type '" + left.glsl()
                + "' and a right operand of type '" + right.glsl() + "'");
    }

    Type binaryType(String operator, Type left, Type right, int line) {
        if (left.holdsSampler() || right.holdsSampler()
                || left.base == Type.VOID || right.base == Type.VOID) {
            throw operandError(operator, left, right, line);
        }
        if (left.isArray() || right.isArray() || left.isStruct() || right.isStruct()) {
            if ((operator.equals("==") || operator.equals("!=")) && left.equals(right)) {
                return Type.BOOL_TYPE;
            }
            throw operandError(operator, left, right, line);
        }
        switch (operator) {
            case "&&", "||", "^^" -> {
                if (left.equals(Type.BOOL_TYPE) && right.equals(Type.BOOL_TYPE)) {
                    return Type.BOOL_TYPE;
                }
            }
            case "==", "!=" -> {
                if (left.equals(right)) {
                    return Type.BOOL_TYPE;
                }
            }
            case "<", ">", "<=", ">=" -> {
                if (left.isScalar() && left.equals(right) && left.base != Type.BOOL) {
                    return Type.BOOL_TYPE;
                }
            }
            case "+", "-", "*", "/" -> {
                Type type = arithmetic(operator, left, right);
                if (type != null) {
                    return type;
                }
            }
            case "%", "&", "|", "^" -> {
                if (left.base == right.base && (left.base == Type.INT || left.base == Type.UINT)
                        && !left.isMatrix() && (left.isScalar() || right.isScalar()
                        || left.rows == right.rows)) {
                    if (!es3()) {
                        throw new ShaderError(line, "'" + operator + "' : needs es 3.00");
                    }
                    return left.isScalar() ? right : left;
                }
            }
            case "<<", ">>" -> {
                boolean integers = (left.base == Type.INT || left.base == Type.UINT)
                        && (right.base == Type.INT || right.base == Type.UINT);
                if (integers && (right.isScalar() || left.isVector()
                        && right.rows == left.rows)) {
                    if (!es3()) {
                        throw new ShaderError(line, "'" + operator + "' : needs es 3.00");
                    }
                    return left;
                }
            }
            default -> {
            }
        }
        throw operandError(operator, left, right, line);
    }

    private static Type arithmetic(String operator, Type left, Type right) {
        if (!left.isNumeric() || !right.isNumeric() || left.base != right.base) {
            return null;
        }
        if (left.isScalar()) {
            return right;
        }
        if (right.isScalar()) {
            return left;
        }
        if (left.isVector() && right.isVector()) {
            return left.rows == right.rows ? left : null;
        }
        if (operator.equals("*")) {
            if (left.isMatrix() && right.isMatrix()) {
                return left.columns == right.rows ? Type.matrix(right.columns, left.rows) : null;
            }
            if (left.isVector()) {
                return left.rows == right.rows ? Type.vector(Type.FLOAT, right.columns) : null;
            }
            return left.columns == right.rows ? Type.vector(Type.FLOAT, left.rows) : null;
        }
        return left.isMatrix() && left.equals(right) ? left : null;
    }

    private Expression unary() {
        Token token = peek();
        if (token.kind == Token.PUNCT && (token.is("++") || token.is("--") || token.is("+")
                || token.is("-") || token.is("!") || token.is("~"))) {
            at++;
            Expression operand = unary();
            Type type = operand.type;
            boolean valid = switch (token.text) {
                case "!" -> type.equals(Type.BOOL_TYPE);
                case "~" -> (type.base == Type.INT || type.base == Type.UINT)
                        && (type.isScalar() || type.isVector());
                default -> type.isNumeric();
            };
            if (!valid) {
                throw new ShaderError(token.line, "'" + token.text
                        + "' : wrong operand type - no operation '" + token.text
                        + "' exists that takes an operand of type " + type.glsl());
            }
            if (token.is("~") && !es3()) {
                throw new ShaderError(token.line, "'~' : needs es 3.00");
            }
            if (token.is("++") || token.is("--")) {
                lvalue(operand, token.line, token.text);
            }
            Ast.Unary out = new Ast.Unary(token.line, token.text, operand);
            out.type = type;
            if (operand.constant != null && !token.is("++") && !token.is("--")) {
                out.constant = Folding.unary(token.text, type, operand.constant);
            }
            return out;
        }
        return postfix(primary());
    }

    private Expression postfix(Expression base) {
        while (true) {
            Token token = peek();
            if (token.is("[")) {
                at++;
                Expression index = expression();
                expect("]");
                base = index(base, index, token.line);
            } else if (token.is(".")) {
                at++;
                Token name = peek();
                if (name.kind != Token.IDENTIFIER) {
                    throw syntax(name, "expected a field name");
                }
                at++;
                if (name.is("length") && is("(")) {
                    expect("(");
                    expect(")");
                    if (!base.type.isArray()) {
                        throw new ShaderError(name.line, "'length' : only arrays have length");
                    }
                    base = new Ast.Literal(name.line, Type.INT_TYPE, base.type.length);
                } else {
                    base = member(base, name.text, name.line);
                }
            } else if (token.is("++") || token.is("--")) {
                at++;
                if (!base.type.isNumeric()) {
                    throw new ShaderError(token.line, "'" + token.text
                            + "' : wrong operand type");
                }
                lvalue(base, token.line, token.text);
                Ast.Unary out = new Ast.Unary(token.line, "post" + token.text, base);
                out.type = base.type;
                base = out;
            } else {
                return base;
            }
        }
    }

    private Expression index(Expression base, Expression index, int line) {
        Type type = base.type;
        if (!index.type.isScalar() || index.type.base != Type.INT
                && index.type.base != Type.UINT) {
            throw new ShaderError(line, "'[]' : integer expression required");
        }
        int size;
        Type result;
        if (type.isArray()) {
            size = type.length;
            result = type.element;
        } else if (type.isVector()) {
            size = type.rows;
            result = type.scalarType();
        } else if (type.isMatrix()) {
            size = type.columns;
            result = type.column();
        } else {
            throw new ShaderError(line, "'[]' : left of '[' is not of type array, matrix, or "
                    + "vector");
        }
        if (index.constant != null && (index.constant[0] < 0 || index.constant[0] >= size)) {
            throw new ShaderError(line, "'[]' : index out of range '"
                    + (long) index.constant[0] + "'");
        }
        if (type.holdsSampler() && index.constant == null && es3()) {
            throw new ShaderError(line, "'[]' : sampler arrays need a constant index");
        }
        Ast.Index out = new Ast.Index(line, base, index);
        out.type = result;
        if (base.constant != null && index.constant != null && !type.isArray()) {
            int component = (int) index.constant[0];
            int width = type.isMatrix() ? type.rows : 1;
            double[] value = new double[width];
            System.arraycopy(base.constant, component * width, value, 0, width);
            out.constant = value;
        }
        return out;
    }

    private Expression member(Expression base, String name, int line) {
        Type type = base.type;
        Ast.Member out = new Ast.Member(line, base, name);
        if (type.isStruct()) {
            Type.Field field = type.field(name);
            if (field == null) {
                throw new ShaderError(line, "'" + name + "' : no such field in structure");
            }
            out.type = field.type();
            return out;
        }
        if (!type.isVector() && !(type.isScalar() && !es3())) {
            throw new ShaderError(line, "'" + name + "' : field selection requires structure "
                    + "or vector on left hand side");
        }
        if (name.length() > 4) {
            throw new ShaderError(line, "'" + name + "' : illegal vector field selection");
        }
        int[] swizzle = new int[name.length()];
        int set = -1;
        for (int index = 0; index < name.length(); index++) {
            char c = name.charAt(index);
            int found = -1;
            int foundSet = -1;
            String[] sets = {"xyzw", "rgba", "stpq"};
            for (int candidate = 0; candidate < 3; candidate++) {
                int position = sets[candidate].indexOf(c);
                if (position >= 0) {
                    found = position;
                    foundSet = candidate;
                }
            }
            if (found < 0 || set >= 0 && foundSet != set || found >= type.rows) {
                throw new ShaderError(line, "'" + name + "' : illegal vector field selection");
            }
            set = foundSet;
            swizzle[index] = found;
        }
        out.swizzle = swizzle;
        out.type = Type.vector(type.base, swizzle.length);
        if (base.constant != null) {
            double[] value = new double[swizzle.length];
            for (int index = 0; index < swizzle.length; index++) {
                value[index] = base.constant[base.constant.length == 1 ? 0 : swizzle[index]];
            }
            out.constant = value;
        }
        return out;
    }

    private Expression primary() {
        Token token = peek();
        switch (token.kind) {
            case Token.INT, Token.UINT -> {
                at++;
                long value;
                try {
                    value = Literals.integer(token.text);
                } catch (NumberFormatException overflow) {
                    throw new ShaderError(token.line, "'" + token.text
                            + "' : integer constant overflow");
                }
                boolean decimal = !token.text.startsWith("0") || token.text.length() == 1
                        || token.text.endsWith("u") && token.text.length() == 2;
                if (value > 0xFFFFFFFFL || token.kind == Token.INT && decimal
                        && value > Integer.MAX_VALUE) {
                    throw new ShaderError(token.line, "'" + token.text
                            + "' : integer constant overflow");
                }
                if (token.kind == Token.UINT && !es3()) {
                    throw new ShaderError(token.line, "unsigned literals need es 3.00");
                }
                Type type = token.kind == Token.UINT ? Type.UINT_TYPE : Type.INT_TYPE;
                return new Ast.Literal(token.line, type, Folding.wrap(value, type.base));
            }
            case Token.FLOAT -> {
                at++;
                return new Ast.Literal(token.line, Type.FLOAT_TYPE,
                        (float) Literals.floating(token.text));
            }
            default -> {
            }
        }
        if (token.is("(")) {
            at++;
            Expression inner = expression();
            expect(")");
            return inner;
        }
        if (token.is("true") || token.is("false")) {
            at++;
            return new Ast.Literal(token.line, Type.BOOL_TYPE, token.is("true") ? 1 : 0);
        }
        if (token.kind != Token.IDENTIFIER) {
            throw syntax(token, null);
        }
        Type constructed = TYPES.get(token.text);
        if (constructed == null) {
            constructed = structType(token);
        }
        if (constructed != null) {
            at++;
            if (is("[")) {
                constructed = Type.array(constructed, arraySize(true));
            }
            List<Expression> arguments = arguments();
            return construct(constructed, arguments, token.line);
        }
        at++;
        if (is("(")) {
            return call(token.text, arguments(), token.line);
        }
        Object symbol = lookup(token.text);
        if (!(symbol instanceof Variable variable)) {
            throw new ShaderError(token.line, "'" + token.text + "' : undeclared identifier");
        }
        return new Ast.Name(token.line, variable);
    }

    private List<Expression> arguments() {
        expect("(");
        List<Expression> arguments = new ArrayList<>();
        if (is("void") && peek(1).is(")")) {
            at++;
        }
        if (!is(")")) {
            do {
                arguments.add(assignment());
            } while (accept(","));
        }
        expect(")");
        return arguments;
    }

    private Expression construct(Type type, List<Expression> arguments, int line) {
        String name = type.glsl();
        if (arguments.isEmpty()) {
            throw new ShaderError(line, "'" + name + "' : constructor does not have any "
                    + "arguments");
        }
        for (Expression argument : arguments) {
            if (argument.type.holdsSampler() || argument.type.base == Type.VOID) {
                throw new ShaderError(line, "'" + name + "' : cannot construct from '"
                        + argument.type.glsl() + "'");
            }
        }
        Ast.Call call = new Ast.Call(line, name, arguments);
        if (type.isArray()) {
            int length = type.length == 0 ? arguments.size() : type.length;
            if (arguments.size() != length) {
                throw new ShaderError(line, "'" + name
                        + "' : array constructor needs one argument per element");
            }
            for (Expression argument : arguments) {
                if (!argument.type.equals(type.element)) {
                    throw new ShaderError(line, "'" + name + "' : cannot convert from '"
                            + argument.type.glsl() + "'");
                }
            }
            call.constructs = Type.array(type.element, length);
            call.type = call.constructs;
            return call;
        }
        if (type.isStruct()) {
            if (arguments.size() != type.fields.size()) {
                throw new ShaderError(line, "'" + name
                        + "' : wrong number of arguments for the struct constructor");
            }
            for (int index = 0; index < arguments.size(); index++) {
                if (!arguments.get(index).type.equals(type.fields.get(index).type())) {
                    throw new ShaderError(line, "'" + name + "' : cannot convert from '"
                            + arguments.get(index).type.glsl() + "'");
                }
            }
            call.constructs = type;
            call.type = type;
            return call;
        }
        if (type.base == Type.VOID || type.isSampler()) {
            throw new ShaderError(line, "'" + name + "' : cannot construct this type");
        }
        int total = 0;
        boolean hasMatrix = false;
        for (Expression argument : arguments) {
            if (argument.type.isArray() || argument.type.isStruct()) {
                throw new ShaderError(line, "'" + name + "' : cannot construct from '"
                        + argument.type.glsl() + "'");
            }
            hasMatrix |= argument.type.isMatrix();
            total += argument.type.components();
        }
        int needed = type.components();
        Expression first = arguments.get(0);
        boolean single = arguments.size() == 1;
        if (type.isScalar()) {
            if (!single) {
                throw new ShaderError(line, "'" + name + "' : too many arguments");
            }
        } else if (type.isMatrix()) {
            if (!(single && (first.type.isScalar() || first.type.isMatrix()))) {
                if (hasMatrix) {
                    throw new ShaderError(line, "'" + name
                            + "' : cannot construct a matrix from a matrix and other arguments");
                }
                if (total != needed) {
                    throw new ShaderError(line, "'" + name + "' : " + (total < needed
                            ? "not enough data provided for construction"
                            : "too many arguments"));
                }
            }
        } else if (!(single && first.type.isScalar())) {
            int last = arguments.get(arguments.size() - 1).type.components();
            if (total < needed) {
                throw new ShaderError(line, "'" + name
                        + "' : not enough data provided for construction");
            }
            if (total - last >= needed) {
                throw new ShaderError(line, "'" + name + "' : too many arguments");
            }
        }
        call.constructs = type;
        call.type = type;
        call.constant = Folding.construct(type, arguments);
        return call;
    }

    @SuppressWarnings("unchecked")
    private Expression call(String name, List<Expression> arguments, int line) {
        Object symbol = lookup(name);
        if (symbol instanceof Variable || symbol instanceof Type) {
            throw new ShaderError(line, "'" + name + "' : not a function");
        }
        if (symbol instanceof List) {
            for (Ast.Function candidate : (List<Ast.Function>) symbol) {
                if (candidate.parameters.size() != arguments.size()) {
                    continue;
                }
                boolean same = true;
                for (int index = 0; index < arguments.size() && same; index++) {
                    same = candidate.parameters.get(index).type
                            .equals(arguments.get(index).type);
                }
                if (!same) {
                    continue;
                }
                for (int index = 0; index < arguments.size(); index++) {
                    if (candidate.parameters.get(index).direction != Ast.DIRECTION_IN) {
                        lvalue(arguments.get(index), line, name);
                    }
                }
                Ast.Call call = new Ast.Call(line, name, arguments);
                call.function = candidate;
                call.type = candidate.result;
                if (function != null && !function.calls.contains(candidate)) {
                    function.calls.add(candidate);
                }
                return call;
            }
            throw new ShaderError(line, "'" + name
                    + "' : no matching overloaded function found");
        }
        List<Type> types = new ArrayList<>();
        for (Expression argument : arguments) {
            types.add(argument.type);
        }
        Type result = Builtins.type(name, types, shader.vertex, line);
        if (result == null) {
            throw new ShaderError(line, "'" + name + "' : no matching overloaded function "
                    + "found");
        }
        String canonical = Builtins.canonical(name);
        for (int index = 0; index < arguments.size(); index++) {
            if (Builtins.writes(canonical, index)) {
                lvalue(arguments.get(index), line, name);
            }
        }
        if (Builtins.TEXTURE.contains(canonical)) {
            textureOffsets(canonical, arguments, line);
        }
        Ast.Call call = new Ast.Call(line, canonical, arguments);
        call.type = result;
        call.constant = Folding.call(canonical, result, arguments);
        return call;
    }

    // texel offsets must be constant and within the device range
    private static void textureOffsets(String name, List<Expression> arguments, int line) {
        if (!name.endsWith("Offset")) {
            return;
        }
        int index = name.equals("textureOffset") || name.equals("textureProjOffset")
                ? 2 : name.startsWith("textureGrad") || name.startsWith("textureProjGrad")
                ? 4 : 3;
        Expression offset = arguments.get(index);
        if (offset.constant == null) {
            throw new ShaderError(line, "'" + name + "' : offset must be a constant expression");
        }
        for (double value : offset.constant) {
            if (value < -8 || value > 7) {
                throw new ShaderError(line, "'" + name + "' : offset value out of range");
            }
        }
    }

    private boolean constantExpression(Expression expression) {
        if (expression.constant != null) {
            return true;
        }
        if (expression instanceof Ast.Name name) {
            return name.variable.storage == Ast.CONST;
        }
        if (expression instanceof Ast.Call call) {
            if (call.function != null || Builtins.TEXTURE.contains(call.name)) {
                return false;
            }
            for (Expression argument : call.arguments) {
                if (!constantExpression(argument)) {
                    return false;
                }
            }
            return true;
        }
        if (expression instanceof Ast.Binary binary) {
            return constantExpression(binary.left) && constantExpression(binary.right);
        }
        if (expression instanceof Ast.Unary unary) {
            return !unary.operator.contains("++") && !unary.operator.contains("--")
                    && constantExpression(unary.operand);
        }
        if (expression instanceof Ast.Member member) {
            return constantExpression(member.base);
        }
        if (expression instanceof Ast.Index index) {
            return constantExpression(index.base) && constantExpression(index.index);
        }
        if (expression instanceof Ast.Conditional conditional) {
            return constantExpression(conditional.condition)
                    && constantExpression(conditional.whenTrue)
                    && constantExpression(conditional.whenFalse);
        }
        return false;
    }
}
