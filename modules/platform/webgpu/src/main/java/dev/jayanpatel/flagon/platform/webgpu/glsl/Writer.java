package dev.jayanpatel.flagon.platform.webgpu.glsl;

import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Expression;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Statement;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast.Variable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// wgsl for the functions of one shader; side effects inside expressions are hoisted into
// statements in evaluation order
final class Writer {
    private static final String XYZW = "xyzw";

    final Program program;
    final Ast.Shader shader;
    // vertex code running in a compute shader has no implicit derivatives either
    final boolean implicitLod;
    final Map<String, String> helpers = new LinkedHashMap<>();
    final Map<String, String> storageStructs = new LinkedHashMap<>();
    private final Map<String, String> helperNames = new HashMap<>();
    private final Map<Ast.Function, String> functionNames = new IdentityHashMap<>();
    private final Map<Expression, Integer> samplerOverride = new IdentityHashMap<>();
    private StringBuilder out = new StringBuilder();
    private String indent = "";
    private int temps;
    private int locals;
    private Ast.Function current;

    Writer(Program program, Ast.Shader shader, boolean implicitLod) {
        this.program = program;
        this.shader = shader;
        this.implicitLod = implicitLod;
    }

    // ---- names and types

    String name(Variable variable) {
        if (variable.wgsl == null) {
            if (variable.storage == Ast.BUILTIN) {
                variable.wgsl = "gpu_" + variable.name.substring(3);
            } else if (variable.global) {
                variable.wgsl = "g_" + variable.name;
            } else {
                variable.wgsl = "l_" + (variable.name == null ? "unnamed" : variable.name) + "_"
                        + ++locals;
            }
        }
        return variable.wgsl;
    }

    String functionName(Ast.Function function) {
        String name = functionNames.get(function);
        if (name == null) {
            name = function.name.equals("main") ? "fn_main"
                    : "fn_" + function.name + "_" + functionNames.size();
            functionNames.put(function, name);
        }
        return name;
    }

    static String type(Type type) {
        if (type.isArray()) {
            return "array<" + type(type.element) + ", " + type.length + ">";
        }
        if (type.isStruct()) {
            return "st_" + type.name;
        }
        if (type.isMatrix()) {
            return "mat" + type.columns + "x" + type.rows + "<f32>";
        }
        String scalar = switch (type.base) {
            case Type.BOOL -> "bool";
            case Type.INT -> "i32";
            case Type.UINT -> "u32";
            default -> "f32";
        };
        return type.rows > 1 ? "vec" + type.rows + "<" + scalar + ">" : scalar;
    }

    static String structDeclaration(Type struct) {
        StringBuilder text = new StringBuilder("struct st_").append(struct.name).append(" {\n");
        int count = 0;
        for (Type.Field field : struct.fields) {
            if (!Std140.opaque(field.type())) {
                text.append("  f_").append(field.name()).append(": ")
                        .append(type(field.type())).append(",\n");
                count++;
            }
        }
        if (count == 0) {
            text.append("  gpu_pad: f32,\n");
        }
        return text.append("}\n").toString();
    }

    static String textureType(Type sampler) {
        String dimension = switch (sampler.dimension) {
            case Type.DIM_3D -> "3d";
            case Type.DIM_CUBE -> sampler.sampled == Type.FLOAT ? "cube" : "2d_array";
            case Type.DIM_2D_ARRAY -> "2d_array";
            default -> "2d";
        };
        if (sampler.shadow) {
            return "texture_depth_" + dimension;
        }
        return "texture_" + dimension + "<" + Std140.scalar(sampler.sampled) + ">";
    }

    // integer textures are never filtered; their wrap modes stand in for the sampler
    static String samplerType(Type sampler) {
        if (sampler.sampled != Type.FLOAT) {
            return "vec4<i32>";
        }
        return sampler.shadow ? "sampler_comparison" : "sampler";
    }

    // ---- output

    void line(String text) {
        out.append(indent).append(text).append('\n');
    }

    private void open(String text) {
        line(text + " {");
        indent += "  ";
    }

    private void close() {
        indent = indent.substring(2);
        line("}");
    }

    String temp(String value) {
        String name = "gpu_x" + temps++;
        line("let " + name + " = " + value + ";");
        return name;
    }

    private String tempVar(Type type) {
        String name = "gpu_x" + temps++;
        line("var " + name + ": " + type(type) + ";");
        return name;
    }

    // not jdk interfaces, whose pausing implementations would make the compiler async
    interface Helper {
        String write(String name);
    }

    interface Body {
        void write();
    }

    // a helper function, generated once per signature
    String helper(String signature, Helper body) {
        String name = helperNames.get(signature);
        if (name == null) {
            name = "gpu_h" + helperNames.size();
            helperNames.put(signature, name);
            helpers.put(name, body.write(name));
        }
        return name;
    }

    // ---- functions

    String function(Ast.Function function) {
        current = function;
        out = new StringBuilder();
        indent = "";
        temps = 0;
        String name = functionName(function);
        StringBuilder signature = new StringBuilder("fn ").append(name).append('(');
        List<String> prologue = new ArrayList<>();
        for (Variable parameter : function.parameters) {
            String local = name(parameter);
            if (parameter.direction != Ast.DIRECTION_OUT
                    && signature.charAt(signature.length() - 1) != '(') {
                signature.append(", ");
            }
            if (parameter.type.isSampler()) {
                signature.append(local).append("_t: ").append(textureType(parameter.type))
                        .append(", ").append(local).append("_s: ")
                        .append(samplerType(parameter.type));
                continue;
            }
            if (parameter.direction == Ast.DIRECTION_OUT) {
                prologue.add("var " + local + ": " + type(parameter.type) + ";");
                continue;
            }
            signature.append("p_").append(local).append(": ").append(type(parameter.type));
            prologue.add("var " + local + " = p_" + local + ";");
        }
        signature.append(')');
        boolean returns = function.result.base != Type.VOID || function.result.isArray();
        if (function.hasOutputs()) {
            signature.append(" -> ").append(resultStruct(function));
        } else if (returns) {
            signature.append(" -> ").append(type(function.result));
        }
        open(signature.toString());
        for (String text : prologue) {
            line(text);
        }
        statements(function.body.statements);
        List<Statement> body = function.body.statements;
        boolean ends = !body.isEmpty() && body.get(body.size() - 1) instanceof Statement.Return;
        if (!ends && function.hasOutputs()) {
            line("return " + resultValue(function, returns ? type(function.result) + "()"
                    : null) + ";");
        } else if (!ends && returns) {
            line("return " + type(function.result) + "();");
        }
        close();
        current = null;
        return out.toString();
    }

    private String resultStruct(Ast.Function function) {
        String name = "gpu_r_" + functionName(function).substring(3);
        StringBuilder text = new StringBuilder("struct ").append(name).append(" {\n");
        if (function.result.base != Type.VOID || function.result.isArray()) {
            text.append("  v: ").append(type(function.result)).append(",\n");
        }
        for (int index = 0; index < function.parameters.size(); index++) {
            Variable parameter = function.parameters.get(index);
            if (parameter.direction != Ast.DIRECTION_IN) {
                text.append("  o").append(index).append(": ").append(type(parameter.type))
                        .append(",\n");
            }
        }
        helpers.put(name, text.append("}\n").toString());
        return name;
    }

    private String resultValue(Ast.Function function, String value) {
        StringBuilder text = new StringBuilder(resultStruct(function)).append('(');
        boolean first = true;
        if (value != null) {
            text.append(value);
            first = false;
        }
        for (Variable parameter : function.parameters) {
            if (parameter.direction != Ast.DIRECTION_IN) {
                text.append(first ? "" : ", ").append(name(parameter));
                first = false;
            }
        }
        return text.append(')').toString();
    }

    // an entry point whose body the caller writes with line() and value()
    String entry(String signature, Body body) {
        out = new StringBuilder();
        indent = "";
        temps = 0;
        open(signature);
        body.write();
        close();
        return out.toString();
    }

    // ---- statements

    void statements(List<Statement> statements) {
        for (Statement statement : statements) {
            statement(statement);
        }
    }

    void statement(Statement statement) {
        if (statement instanceof Statement.Compound compound) {
            open("");
            statements(compound.statements);
            close();
        } else if (statement instanceof Statement.Declaration declaration) {
            declaration(declaration);
        } else if (statement instanceof Statement.Evaluate evaluate) {
            evaluate(evaluate.expression);
        } else if (statement instanceof Statement.If branch) {
            String condition = value(branch.condition);
            open("if (" + condition + ")");
            statement(branch.whenTrue);
            close();
            if (branch.whenFalse != null) {
                open("else");
                statement(branch.whenFalse);
                close();
            }
        } else if (statement instanceof Statement.Loop loop) {
            loop(loop);
        } else if (statement instanceof Statement.Switch choice) {
            switchStatement(choice);
        } else if (statement instanceof Statement.Return ret) {
            returnStatement(ret);
        } else if (statement instanceof Statement.Jump jump) {
            switch (jump.kind) {
                case "break" -> line("break;");
                case "continue" -> line("continue;");
                case "discard" -> line("discard;");
                default -> {
                }
            }
        } else if (statement instanceof Statement.Case) {
            throw new IllegalStateException("case outside a switch");
        }
    }

    private void declaration(Statement.Declaration declaration) {
        for (int index = 0; index < declaration.variables.size(); index++) {
            Variable variable = declaration.variables.get(index);
            Expression initializer = declaration.initializers.get(index);
            String name = name(variable);
            if (initializer == null) {
                line("var " + name + ": " + type(variable.type) + ";");
            } else {
                line("var " + name + ": " + type(variable.type) + " = " + value(initializer)
                        + ";");
            }
        }
    }

    private void evaluate(Expression expression) {
        if (expression instanceof Ast.Assignment assignment) {
            assign(assignment);
        } else if (expression instanceof Ast.Unary unary && (unary.operator.equals("++")
                || unary.operator.equals("--") || unary.operator.startsWith("post"))) {
            step(unary, true);
        } else if (expression instanceof Ast.Sequence sequence) {
            evaluate(sequence.first);
            evaluate(sequence.second);
        } else if (expression instanceof Ast.Call call && call.function != null) {
            String text = value(call);
            if (!call.function.hasOutputs()) {
                line(text + ";");
            }
        } else if (expression.constant == null) {
            line("_ = " + value(expression) + ";");
        }
    }

    private void returnStatement(Statement.Return ret) {
        String value = ret.value == null ? null : value(ret.value);
        if (current.hasOutputs()) {
            line("return " + resultValue(current, value) + ";");
        } else {
            line(value == null ? "return;" : "return " + value + ";");
        }
    }

    private void loop(Statement.Loop loop) {
        open("");
        if (loop.init != null) {
            statement(loop.init);
        }
        open("loop");
        if (!loop.testAfter) {
            condition(loop);
        }
        if (loop.body != null) {
            statement(loop.body);
        }
        if (loop.step != null || loop.testAfter) {
            open("continuing");
            if (loop.step != null) {
                evaluate(loop.step);
            }
            if (loop.testAfter) {
                String condition = value(loop.condition);
                line("break if !(" + condition + ");");
            }
            close();
        }
        close();
        close();
    }

    private void condition(Statement.Loop loop) {
        String condition;
        if (loop.conditionDeclaration != null) {
            declaration(loop.conditionDeclaration);
            condition = name(loop.conditionDeclaration.variables.get(0));
        } else if (loop.condition != null) {
            condition = value(loop.condition);
        } else {
            return;
        }
        open("if !(" + condition + ")");
        line("break;");
        close();
    }

    // glsl cases fall through; each wgsl clause gets the following bodies up to a jump
    private void switchStatement(Statement.Switch choice) {
        String selector = value(choice.selector);
        List<List<Expression>> labels = new ArrayList<>();
        List<List<Statement>> bodies = new ArrayList<>();
        for (Statement statement : choice.body) {
            if (statement instanceof Statement.Case label) {
                if (bodies.isEmpty() || !bodies.get(bodies.size() - 1).isEmpty()) {
                    labels.add(new ArrayList<>());
                    bodies.add(new ArrayList<>());
                }
                labels.get(labels.size() - 1).add(label.value);
            } else {
                bodies.get(bodies.size() - 1).add(statement);
            }
        }
        open("switch (" + selector + ")");
        boolean sawDefault = false;
        for (int clause = 0; clause < labels.size(); clause++) {
            StringBuilder head = new StringBuilder("case ");
            boolean first = true;
            for (Expression label : labels.get(clause)) {
                head.append(first ? "" : ", ");
                first = false;
                if (label == null) {
                    head.append("default");
                    sawDefault = true;
                } else {
                    head.append(constant(label.type, label.constant));
                }
            }
            open(head.append(":").toString());
            for (int next = clause; next < bodies.size(); next++) {
                List<Statement> body = bodies.get(next);
                statements(body);
                if (!body.isEmpty() && jumps(body.get(body.size() - 1))) {
                    break;
                }
            }
            close();
        }
        if (!sawDefault) {
            line("default: {}");
        }
        close();
    }

    private static boolean jumps(Statement statement) {
        if (statement instanceof Statement.Jump jump) {
            return !jump.kind.equals("empty");
        }
        if (statement instanceof Statement.Return) {
            return true;
        }
        if (statement instanceof Statement.Compound compound) {
            return !compound.statements.isEmpty()
                    && jumps(compound.statements.get(compound.statements.size() - 1));
        }
        return false;
    }

    // ---- side effects

    boolean hoists(Expression expression) {
        if (expression == null || expression.constant != null && !(expression instanceof Ast.Call)
                && !(expression instanceof Ast.Assignment)) {
            return false;
        }
        if (expression instanceof Ast.Assignment || expression instanceof Ast.Sequence) {
            return true;
        }
        if (expression instanceof Ast.Unary unary) {
            return unary.operator.length() > 1 && !unary.operator.equals("!")
                    || hoists(unary.operand);
        }
        if (expression instanceof Ast.Binary binary) {
            return hoists(binary.left) || hoists(binary.right);
        }
        if (expression instanceof Ast.Conditional conditional) {
            return hoists(conditional.condition) || lowersConditional(conditional);
        }
        if (expression instanceof Ast.Call call) {
            if (call.function != null && call.function.hasOutputs() || call.name.equals("modf")) {
                return true;
            }
            for (Expression argument : call.arguments) {
                if (hoists(argument) || dynamicSampler(argument)) {
                    return true;
                }
            }
            return false;
        }
        if (expression instanceof Ast.Index index) {
            return hoists(index.base) || hoists(index.index) || index.index.constant == null
                    && (index.base.type.isArray() || index.base.type.isMatrix())
                    && !reference(index.base);
        }
        if (expression instanceof Ast.Member member) {
            return hoists(member.base);
        }
        return false;
    }

    private boolean lowersConditional(Ast.Conditional conditional) {
        Type type = conditional.type;
        return !(type.isScalar() || type.isVector()) || hoists(conditional.whenTrue)
                || hoists(conditional.whenFalse) || callsUser(conditional.whenTrue)
                || callsUser(conditional.whenFalse);
    }

    private static boolean callsUser(Expression expression) {
        if (expression instanceof Ast.Call call) {
            if (call.function != null) {
                return true;
            }
            for (Expression argument : call.arguments) {
                if (callsUser(argument)) {
                    return true;
                }
            }
            return false;
        }
        if (expression instanceof Ast.Binary binary) {
            return callsUser(binary.left) || callsUser(binary.right);
        }
        if (expression instanceof Ast.Unary unary) {
            return callsUser(unary.operand);
        }
        if (expression instanceof Ast.Index index) {
            return callsUser(index.base) || callsUser(index.index);
        }
        if (expression instanceof Ast.Member member) {
            return callsUser(member.base);
        }
        if (expression instanceof Ast.Conditional conditional) {
            return callsUser(conditional.condition) || callsUser(conditional.whenTrue)
                    || callsUser(conditional.whenFalse);
        }
        return false;
    }

    // a path into a variable, which wgsl can index at runtime
    private static boolean reference(Expression expression) {
        if (expression instanceof Ast.Name) {
            return true;
        }
        if (expression instanceof Ast.Index index) {
            return reference(index.base);
        }
        if (expression instanceof Ast.Member member) {
            return member.swizzle == null && reference(member.base);
        }
        return false;
    }

    private boolean dynamicSampler(Expression expression) {
        return expression.type.isSampler() && expression instanceof Ast.Index index
                && index.index.constant == null;
    }

    // evaluates the operands in order, keeping earlier ones when a later one hoists
    private List<String> operands(List<Expression> expressions) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < expressions.size(); index++) {
            Expression expression = expressions.get(index);
            if (expression.type.isSampler()) {
                values.add(null);
                continue;
            }
            String value = value(expression);
            boolean later = false;
            for (int next = index + 1; next < expressions.size() && !later; next++) {
                later = hoists(expressions.get(next));
            }
            if (later && expression.constant == null) {
                value = temp(value);
            }
            values.add(value);
        }
        return values;
    }

    // ---- expressions

    String value(Expression expression) {
        if (expression.constant != null && !expression.type.isArray()
                && !expression.type.isStruct() && !(expression instanceof Ast.Assignment)) {
            return constant(expression.type, expression.constant);
        }
        if (expression instanceof Ast.Name name) {
            return nameValue(name.variable);
        }
        if (expression instanceof Ast.Assignment assignment) {
            return assign(assignment);
        }
        if (expression instanceof Ast.Unary unary) {
            if (unary.operator.equals("++") || unary.operator.equals("--")
                    || unary.operator.startsWith("post")) {
                return step(unary, false);
            }
            return unary(unary.operator, unary.type, value(unary.operand));
        }
        if (expression instanceof Ast.Binary binary) {
            return binary(binary);
        }
        if (expression instanceof Ast.Conditional conditional) {
            return conditional(conditional);
        }
        if (expression instanceof Ast.Sequence sequence) {
            evaluate(sequence.first);
            return value(sequence.second);
        }
        if (expression instanceof Ast.Call call) {
            return call(call);
        }
        if (expression instanceof Ast.Index || expression instanceof Ast.Member) {
            UniformPath path = uniform(expression);
            if (path != null) {
                return load(path);
            }
            if (expression instanceof Ast.Index index) {
                return index(index);
            }
            return member((Ast.Member) expression);
        }
        throw new IllegalStateException(expression.getClass().getName());
    }

    private String nameValue(Variable variable) {
        if (variable.constant != null && !variable.type.isArray() && !variable.type.isStruct()) {
            return constant(variable.type, variable.constant);
        }
        if (variable.storage == Ast.UNIFORM) {
            return load(uniformRoot(variable, -1));
        }
        return name(variable);
    }

    private String index(Ast.Index index) {
        List<String> values = operands(List.of(index.base, index.index));
        String base = values.get(0);
        Type type = index.base.type;
        if (index.index.constant == null && (type.isArray() || type.isMatrix())
                && !reference(index.base)) {
            String holder = "gpu_x" + temps++;
            line("var " + holder + " = " + base + ";");
            base = holder;
        }
        return base + "[" + values.get(1) + "]";
    }

    private String member(Ast.Member member) {
        String base = value(member.base);
        if (member.swizzle == null) {
            return base + ".f_" + member.name;
        }
        if (member.base.type.isScalar()) {
            // es 1.00 allows swizzles of scalars
            return member.swizzle.length == 1 ? base
                    : type(member.type) + "(" + base + ")";
        }
        return base + "." + swizzle(member.swizzle);
    }

    private static String swizzle(int[] components) {
        StringBuilder text = new StringBuilder();
        for (int component : components) {
            text.append(XYZW.charAt(component));
        }
        return text.toString();
    }

    // ---- constants

    String constant(Type type, double[] values) {
        if (type.isMatrix()) {
            StringBuilder text = new StringBuilder(type(type)).append('(');
            for (int index = 0; index < values.length; index++) {
                text.append(index == 0 ? "" : ", ").append(scalar(Type.FLOAT, values[index]));
            }
            return text.append(')').toString();
        }
        if (type.isVector()) {
            boolean same = true;
            for (double value : values) {
                same &= value == values[0] && Double.doubleToLongBits(value)
                        == Double.doubleToLongBits(values[0]);
            }
            StringBuilder text = new StringBuilder(type(type)).append('(');
            for (int index = 0; index < (same ? 1 : values.length); index++) {
                text.append(index == 0 ? "" : ", ").append(scalar(type.base, values[index]));
            }
            return text.append(')').toString();
        }
        return scalar(type.base, values[0]);
    }

    static String scalar(int base, double value) {
        switch (base) {
            case Type.BOOL -> {
                return value != 0 ? "true" : "false";
            }
            case Type.INT -> {
                long whole = (long) value;
                if (whole == Integer.MIN_VALUE) {
                    return "i32(-2147483647 - 1)";
                }
                return whole < 0 ? "(" + whole + "i)" : whole + "i";
            }
            case Type.UINT -> {
                return (long) value + "u";
            }
            default -> {
                String text = Literals.f32(value);
                return text.startsWith("-") ? "(" + text + ")" : text;
            }
        }
    }

    // ---- uniforms

    // a path into uniform storage, or an already converted value
    record UniformPath(String text, Type type, boolean rowMajor, boolean stored) {
    }

    private UniformPath uniformRoot(Variable variable, int element) {
        if (variable.block == null) {
            return new UniformPath(program.uniformName(variable.name), variable.type, false,
                    true);
        }
        Ast.Block block = variable.block;
        if (block.instance == null) {
            return new UniformPath(program.blockName(block.name, 0) + ".f_" + variable.name,
                    variable.type, variable.rowMajor, true);
        }
        Type type = block.arraySize == 0 ? variable.type : variable.type.element;
        return new UniformPath(program.blockName(block.name, Math.max(element, 0)), type,
                block.rowMajor, true);
    }

    // the uniform storage behind an index or member chain, or null
    private UniformPath uniform(Expression expression) {
        if (expression instanceof Ast.Name name) {
            Variable variable = name.variable;
            if (variable.storage != Ast.UNIFORM || variable.type.isSampler()) {
                return null;
            }
            if (variable.block != null && variable.block.instance != null
                    && variable.block.arraySize > 0) {
                return null;
            }
            return uniformRoot(variable, -1);
        }
        if (expression instanceof Ast.Index index) {
            if (index.base instanceof Ast.Name name && name.variable.block != null
                    && name.variable.block.instance != null
                    && name.variable.block.arraySize > 0) {
                return uniformRoot(name.variable, (int) index.index.constant[0]);
            }
            UniformPath base = uniform(index.base);
            if (base == null) {
                return null;
            }
            String at = value(index.index);
            return element(base, at, index.index.constant != null);
        }
        if (expression instanceof Ast.Member member) {
            UniformPath base = uniform(member.base);
            if (base == null) {
                return null;
            }
            if (member.swizzle != null) {
                if (!base.stored) {
                    return new UniformPath(base.text + "." + swizzle(member.swizzle),
                            member.type, false, false);
                }
                return new UniformPath(base.text + "." + swizzle(member.swizzle), member.type,
                        base.rowMajor, true);
            }
            if (member.type.isSampler()) {
                return null;
            }
            boolean rowMajor = base.rowMajor;
            Variable blockMember = blockMember(member);
            if (blockMember != null) {
                rowMajor = blockMember.rowMajor;
            }
            return new UniformPath(base.text + ".f_" + member.name, member.type, rowMajor,
                    true);
        }
        return null;
    }

    private static Variable blockMember(Ast.Member member) {
        Expression root = member.base;
        if (root instanceof Ast.Index index) {
            root = index.base;
        }
        if (root instanceof Ast.Name name && name.variable.block != null
                && name.variable.block.instance != null) {
            for (Variable candidate : name.variable.block.members) {
                if (candidate.name.equals(member.name)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private UniformPath element(UniformPath base, String at, boolean constantIndex) {
        Type type = base.type;
        if (!base.stored) {
            return new UniformPath(base.text + "[" + at + "]", indexed(type), false, false);
        }
        if (type.isArray()) {
            Type element = type.element;
            String text = base.text + "[" + at + "]";
            if (element.isScalar() || element.isVector()) {
                text += element.rows == 4 ? "" : "." + XYZW.substring(0, element.rows);
            }
            return new UniformPath(text, element, base.rowMajor, true);
        }
        if (type.isMatrix()) {
            if (!base.rowMajor) {
                String text = base.text + "[" + at + "]" + (type.rows == 2 ? ".xy" : "");
                return new UniformPath(text, type.column(), false, true);
            }
            String matrix = load(base);
            if (!constantIndex) {
                String holder = "gpu_x" + temps++;
                line("var " + holder + " = " + matrix + ";");
                matrix = holder;
            }
            return new UniformPath(matrix + "[" + at + "]", type.column(), false, false);
        }
        return new UniformPath(base.text + "[" + at + "]", type.scalarType(), base.rowMajor,
                true);
    }

    private static Type indexed(Type type) {
        if (type.isArray()) {
            return type.element;
        }
        return type.isMatrix() ? type.column() : type.scalarType();
    }

    // storage form to value form
    String load(UniformPath path) {
        if (!path.stored) {
            return path.text;
        }
        return load(path.type, path.rowMajor, path.text);
    }

    String load(Type type, boolean rowMajor, String text) {
        if (!Std140.converts(type, rowMajor)) {
            return text;
        }
        if (type.isScalar() || type.isVector()) {
            return "(" + text + " != " + Std140.storage(type, false, storageStructs) + "())";
        }
        String storage = Std140.storage(type, rowMajor, storageStructs);
        String name = helper("load " + storage + " " + type(type), helper -> {
            StringBuilder body = new StringBuilder("fn ").append(helper).append("(s: ")
                    .append(storage).append(") -> ").append(type(type)).append(" {\n");
            if (type.isMatrix()) {
                int columns = rowMajor ? type.rows : type.columns;
                int rows = rowMajor ? type.columns : type.rows;
                String stored = "mat" + columns + "x" + rows + "<f32>";
                StringBuilder value = new StringBuilder(stored).append('(');
                for (int column = 0; column < columns; column++) {
                    value.append(column == 0 ? "" : ", ").append("s[").append(column).append(']')
                            .append(rows == 2 ? ".xy" : "");
                }
                value.append(')');
                body.append("  return ").append(rowMajor ? "transpose(" + value + ")" : value)
                        .append(";\n");
            } else if (type.isArray()) {
                body.append("  var r: ").append(type(type)).append(";\n");
                body.append("  for (var i = 0; i < ").append(type.length).append("; i++) {\n");
                Type element = type.element;
                String item = element.isScalar() || element.isVector()
                        ? "s[i]" + (element.rows == 4 ? "" : "." + XYZW.substring(0, element.rows))
                        : "s[i]";
                body.append("    r[i] = ").append(load(element, rowMajor, item))
                        .append(";\n  }\n  return r;\n");
            } else {
                body.append("  return ").append(type(type)).append('(');
                boolean first = true;
                for (Type.Field field : type.fields) {
                    if (Std140.opaque(field.type())) {
                        continue;
                    }
                    body.append(first ? "" : ", ")
                            .append(load(field.type(), rowMajor, "s.f_" + field.name()));
                    first = false;
                }
                body.append(");\n");
            }
            return body.append("}\n").toString();
        });
        return name + "(" + text + ")";
    }

    // ---- assignment

    // a stable reference to an l-value; indices are evaluated once
    private String lvalue(Expression target) {
        if (target instanceof Ast.Name name) {
            return name(name.variable);
        }
        if (target instanceof Ast.Index index) {
            String base = lvalue(index.base);
            String at = index.index.constant != null ? value(index.index)
                    : temp(value(index.index));
            return base + "[" + at + "]";
        }
        Ast.Member member = (Ast.Member) target;
        String base = lvalue(member.base);
        if (member.swizzle == null) {
            return base + ".f_" + member.name;
        }
        return base + "." + swizzle(member.swizzle);
    }

    void storeTo(Expression target, String value) {
        store(target, lvalue(target), value);
    }

    private static boolean multiSwizzle(Expression target) {
        return target instanceof Ast.Member member && member.swizzle != null
                && member.swizzle.length > 1;
    }

    // stores a value into a target; multi-component swizzles store one component at a time
    private void store(Expression target, String reference, String value) {
        if (multiSwizzle(target)) {
            Ast.Member member = (Ast.Member) target;
            String base = reference.substring(0, reference.lastIndexOf('.'));
            String holder = value.matches("[A-Za-z_][A-Za-z_0-9]*") ? value : temp(value);
            for (int index = 0; index < member.swizzle.length; index++) {
                line(base + "." + XYZW.charAt(member.swizzle[index]) + " = " + holder + "."
                        + XYZW.charAt(index) + ";");
            }
            return;
        }
        line(reference + " = " + value + ";");
    }

    private String assign(Ast.Assignment assignment) {
        String value = value(assignment.value);
        if (hoists(assignment.target) && assignment.value.constant == null) {
            value = temp(value);
        }
        String reference = lvalue(assignment.target);
        if (!assignment.operator.equals("=")) {
            String operator = assignment.operator.substring(0, assignment.operator.length() - 1);
            value = binary(operator, assignment.target.type, assignment.value.type,
                    assignment.target.type, reference, value);
        }
        if (multiSwizzle(assignment.target)) {
            String holder = temp(value);
            store(assignment.target, reference, holder);
            return holder;
        }
        store(assignment.target, reference, value);
        return reference;
    }

    private String step(Ast.Unary unary, boolean discarded) {
        Expression target = unary.operand;
        String reference = lvalue(target);
        String operator = unary.operator.contains("+") ? "+" : "-";
        Type type = target.type;
        String one = scalar(type.base, 1);
        String old = unary.operator.startsWith("post") && !discarded ? temp(reference) : null;
        String updated = binary(operator, type, type.scalarType(), type, reference, one);
        if (multiSwizzle(target)) {
            store(target, reference, updated);
        } else {
            line(reference + " = " + updated + ";");
        }
        return old != null ? old : reference;
    }

    // ---- operators

    private String unary(String operator, Type type, String operand) {
        return switch (operator) {
            case "-" -> type.isMatrix() ? "(" + operand + " * -1.0f)"
                    : type.base == Type.UINT ? "(" + type(type) + "() - " + operand + ")"
                    : "(-" + operand + ")";
            case "!" -> "(!" + operand + ")";
            case "~" -> "(~" + operand + ")";
            default -> operand;
        };
    }

    private String binary(Ast.Binary binary) {
        String operator = binary.operator;
        if ((operator.equals("&&") || operator.equals("||")) && hoists(binary.right)) {
            String left = value(binary.left);
            String holder = "gpu_x" + temps++;
            line("var " + holder + " = " + left + ";");
            open("if (" + (operator.equals("&&") ? holder : "!" + holder) + ")");
            line(holder + " = " + value(binary.right) + ";");
            close();
            return holder;
        }
        List<String> values = operands(List.of(binary.left, binary.right));
        return binary(operator, binary.left.type, binary.right.type, binary.type, values.get(0),
                values.get(1));
    }

    String binary(String operator, Type left, Type right, Type result, String a, String b) {
        switch (operator) {
            case "&&", "||" -> {
                return "(" + a + " " + operator + " " + b + ")";
            }
            case "^^" -> {
                return "(" + a + " != " + b + ")";
            }
            case "==", "!=" -> {
                boolean equal = operator.equals("==");
                if (left.isScalar()) {
                    return "(" + a + " " + operator + " " + b + ")";
                }
                if (left.isVector()) {
                    return equal ? "all(" + a + " == " + b + ")" : "any(" + a + " != " + b + ")";
                }
                String test = equality(left) + "(" + a + ", " + b + ")";
                return equal ? test : "(!" + test + ")";
            }
            case "<<", ">>" -> {
                String amount;
                if (left.isVector()) {
                    amount = right.isVector() ? "vec" + left.rows + "<u32>(" + b + ")"
                            : "vec" + left.rows + "<u32>(" + (right.base == Type.UINT ? b
                            : "u32(" + b + ")") + ")";
                } else {
                    amount = right.base == Type.UINT ? b : "u32(" + b + ")";
                }
                return "(" + a + " " + operator + " " + amount + ")";
            }
            case "&", "|", "^" -> {
                return "(" + splat(a, left, result) + " " + operator + " "
                        + splat(b, right, result) + ")";
            }
            default -> {
            }
        }
        boolean matrices = left.isMatrix() || right.isMatrix();
        boolean nativeMatrix = operator.equals("*") || (operator.equals("+")
                || operator.equals("-")) && left.isMatrix() && right.isMatrix();
        if (matrices && !nativeMatrix) {
            return matrixOperation(operator, left, right, result) + "(" + a + ", " + b + ")";
        }
        return "(" + a + " " + operator + " " + b + ")";
    }

    private String splat(String value, Type from, Type to) {
        if (from.isScalar() && to.isVector()) {
            return type(to) + "(" + value + ")";
        }
        return value;
    }

    // component-wise matrix arithmetic, done column by column
    private String matrixOperation(String operator, Type left, Type right, Type result) {
        String signature = "matrix " + operator + " " + type(left) + " " + type(right);
        return helper(signature, name -> {
            StringBuilder body = new StringBuilder("fn ").append(name).append("(a: ")
                    .append(type(left)).append(", b: ").append(type(right)).append(") -> ")
                    .append(type(result)).append(" {\n  return ").append(type(result))
                    .append('(');
            for (int column = 0; column < result.columns; column++) {
                body.append(column == 0 ? "" : ", ").append(left.isMatrix() ? "a[" + column + "]"
                        : "a").append(' ').append(operator).append(' ')
                        .append(right.isMatrix() ? "b[" + column + "]" : "b");
            }
            return body.append(");\n}\n").toString();
        });
    }

    private String equality(Type type) {
        return helper("equal " + type(type), name -> {
            StringBuilder body = new StringBuilder("fn ").append(name).append("(a: ")
                    .append(type(type)).append(", b: ").append(type(type)).append(") -> bool {\n");
            if (type.isArray()) {
                Type element = type.element;
                body.append("  for (var i = 0; i < ").append(type.length).append("; i++) {\n")
                        .append("    if (!").append(binary("==", element, element,
                                Type.BOOL_TYPE, "a[i]", "b[i]")).append(") { return false; }\n")
                        .append("  }\n  return true;\n");
            } else if (type.isMatrix()) {
                body.append("  return true");
                for (int column = 0; column < type.columns; column++) {
                    body.append(" && all(a[").append(column).append("] == b[").append(column)
                            .append("])");
                }
                body.append(";\n");
            } else {
                body.append("  return true");
                for (Type.Field field : type.fields) {
                    body.append(" && ").append(binary("==", field.type(), field.type(),
                            Type.BOOL_TYPE, "a.f_" + field.name(), "b.f_" + field.name()));
                }
                body.append(";\n");
            }
            return body.append("}\n").toString();
        });
    }

    private String conditional(Ast.Conditional conditional) {
        if (!lowersConditional(conditional)) {
            List<String> values = operands(List.of(conditional.condition, conditional.whenTrue,
                    conditional.whenFalse));
            return "select(" + values.get(2) + ", " + values.get(1) + ", " + values.get(0) + ")";
        }
        String condition = value(conditional.condition);
        String holder = tempVar(conditional.type);
        open("if (" + condition + ")");
        line(holder + " = " + value(conditional.whenTrue) + ";");
        close();
        open("else");
        line(holder + " = " + value(conditional.whenFalse) + ";");
        close();
        return holder;
    }

    // ---- calls

    private String call(Ast.Call call) {
        for (Expression argument : call.arguments) {
            if (dynamicSampler(argument) && !samplerOverride.containsKey(argument)) {
                return dynamicSamplerCall(call, argument);
            }
        }
        if (call.constructs != null) {
            return construct(call.constructs, call.arguments, operands(call.arguments));
        }
        if (call.function != null) {
            return userCall(call);
        }
        return Calls.builtin(this, call, operands(call.arguments));
    }

    // a sampler array indexed at runtime: one switch case per element
    private String dynamicSamplerCall(Ast.Call call, Expression sampler) {
        Ast.Index index = (Ast.Index) sampler;
        String selector = temp(value(index.index));
        String holder = call.type.base == Type.VOID ? null : tempVar(call.type);
        open("switch (" + selector + ")");
        for (int element = 0; element < index.base.type.length; element++) {
            open((element == index.base.type.length - 1 ? "case " + element + ", default"
                    : "case " + element) + ":");
            samplerOverride.put(sampler, element);
            String result = value(call);
            samplerOverride.remove(sampler);
            if (holder != null) {
                line(holder + " = " + result + ";");
            }
            close();
        }
        close();
        return holder == null ? "" : holder;
    }

    private String userCall(Ast.Call call) {
        Ast.Function function = call.function;
        List<String> values = new ArrayList<>();
        // l-values of out arguments are fixed before the call
        List<String> targets = new ArrayList<>();
        for (int index = 0; index < call.arguments.size(); index++) {
            Expression argument = call.arguments.get(index);
            int direction = function.parameters.get(index).direction;
            String target = direction == Ast.DIRECTION_IN || argument.type.isSampler() ? null
                    : lvalue(argument);
            targets.add(target);
            String value = null;
            if (direction == Ast.DIRECTION_IN && !argument.type.isSampler()) {
                value = value(argument);
            } else if (direction == Ast.DIRECTION_INOUT) {
                value = target;
            }
            boolean later = false;
            for (int next = index + 1; next < call.arguments.size() && !later; next++) {
                later = hoists(call.arguments.get(next));
            }
            if (later && value != null && argument.constant == null) {
                value = temp(value);
            }
            values.add(value);
        }
        StringBuilder text = new StringBuilder(functionName(function)).append('(');
        boolean first = true;
        for (int index = 0; index < call.arguments.size(); index++) {
            Expression argument = call.arguments.get(index);
            if (function.parameters.get(index).direction == Ast.DIRECTION_OUT) {
                continue;
            }
            text.append(first ? "" : ", ");
            first = false;
            if (argument.type.isSampler()) {
                String[] names = sampler(argument);
                text.append(names[0]).append(", ").append(names[1]);
            } else {
                text.append(values.get(index));
            }
        }
        text.append(')');
        if (!function.hasOutputs()) {
            return text.toString();
        }
        String result = temp(text.toString());
        for (int index = 0; index < call.arguments.size(); index++) {
            if (targets.get(index) != null) {
                store(call.arguments.get(index), targets.get(index), result + ".o" + index);
            }
        }
        return function.result.base == Type.VOID ? "" : result + ".v";
    }

    // texture and sampler names of a sampler expression
    String[] sampler(Expression expression) {
        if (expression instanceof Ast.Name name && name.variable.storage == Ast.PARAMETER) {
            String local = name(name.variable);
            return new String[] {local + "_t", local + "_s"};
        }
        int binding = program.samplerBinding(samplerPath(expression));
        if (expression.type.sampled != Type.FLOAT) {
            return new String[] {"gpu_t" + binding, "gpu_c.wrap[" + binding + "]"};
        }
        return new String[] {"gpu_t" + binding, "gpu_s" + binding};
    }

    private String samplerPath(Expression expression) {
        if (expression instanceof Ast.Name name) {
            return name.variable.name;
        }
        if (expression instanceof Ast.Index index) {
            Integer forced = samplerOverride.get(expression);
            int element = forced != null ? forced : (int) index.index.constant[0];
            return samplerPath(index.base) + "[" + element + "]";
        }
        Ast.Member member = (Ast.Member) expression;
        return samplerPath(member.base) + "." + member.name;
    }

    // ---- constructors

    String construct(Type type, List<Expression> arguments, List<String> values) {
        if (type.isArray() || type.isStruct()) {
            StringBuilder text = new StringBuilder(type(type)).append('(');
            for (int index = 0; index < values.size(); index++) {
                text.append(index == 0 ? "" : ", ").append(values.get(index));
            }
            return text.append(')').toString();
        }
        List<Type> types = new ArrayList<>();
        for (Expression argument : arguments) {
            types.add(argument.type);
        }
        if (type.isScalar()) {
            Type from = types.get(0);
            String first = from.isScalar() ? values.get(0)
                    : from.isVector() ? values.get(0) + ".x" : values.get(0) + "[0].x";
            return from.base == type.base ? first : type(type) + "(" + first + ")";
        }
        boolean helper = type.isMatrix();
        for (Type argument : types) {
            helper |= argument.isMatrix();
        }
        if (type.isMatrix() && types.size() == type.columns) {
            boolean columns = true;
            for (Type argument : types) {
                columns &= argument.equals(type.column());
            }
            helper = !columns;
        } else if (type.isMatrix() && types.size() == type.components()) {
            boolean scalars = true;
            for (Type argument : types) {
                scalars &= argument.equals(Type.FLOAT_TYPE);
            }
            helper = !scalars;
        }
        if (!helper) {
            return vectorConstructor(type, types, values);
        }
        String signature = "construct " + type(type) + types;
        String name = helper(signature, helperName -> constructorHelper(helperName, type, types));
        StringBuilder text = new StringBuilder(name).append('(');
        for (int index = 0; index < values.size(); index++) {
            text.append(index == 0 ? "" : ", ").append(values.get(index));
        }
        return text.append(')').toString();
    }

    private String vectorConstructor(Type type, List<Type> types, List<String> values) {
        if (type.isMatrix()) {
            StringBuilder text = new StringBuilder(type(type)).append('(');
            for (int index = 0; index < values.size(); index++) {
                text.append(index == 0 ? "" : ", ").append(values.get(index));
            }
            return text.append(')').toString();
        }
        if (types.size() == 1 && types.get(0).isScalar()) {
            return type(type) + "(" + convert(values.get(0), types.get(0), type.base) + ")";
        }
        StringBuilder text = new StringBuilder(type(type)).append('(');
        int remaining = type.rows;
        for (int index = 0; index < values.size() && remaining > 0; index++) {
            Type argument = types.get(index);
            String value = values.get(index);
            int take = Math.min(remaining, argument.rows);
            if (argument.isVector() && take < argument.rows) {
                value = value + "." + XYZW.substring(0, take);
            }
            text.append(index == 0 ? "" : ", ").append(convert(value,
                    Type.vector(argument.base, take), type.base));
            remaining -= take;
        }
        return text.append(')').toString();
    }

    private static String convert(String value, Type from, int base) {
        if (from.base == base) {
            return value;
        }
        return type(Type.vector(base, from.rows)) + "(" + value + ")";
    }

    // constructors that need components from matrices, or matrices from mixed pieces
    private String constructorHelper(String name, Type type, List<Type> types) {
        StringBuilder body = new StringBuilder("fn ").append(name).append('(');
        for (int index = 0; index < types.size(); index++) {
            body.append(index == 0 ? "" : ", ").append('a').append(index).append(": ")
                    .append(type(types.get(index)));
        }
        body.append(") -> ").append(type(type)).append(" {\n");
        if (type.isMatrix() && types.size() == 1 && types.get(0).isScalar()) {
            String diagonal = convert("a0", types.get(0), Type.FLOAT);
            body.append("  var m: ").append(type(type)).append(";\n");
            for (int column = 0; column < Math.min(type.columns, type.rows); column++) {
                body.append("  m[").append(column).append("][").append(column).append("] = ")
                        .append(diagonal).append(";\n");
            }
            return body.append("  return m;\n}\n").toString();
        }
        if (type.isMatrix() && types.size() == 1 && types.get(0).isMatrix()) {
            Type from = types.get(0);
            body.append("  var m: ").append(type(type)).append(";\n");
            for (int column = 0; column < type.columns; column++) {
                for (int row = 0; row < type.rows; row++) {
                    String value = column < from.columns && row < from.rows
                            ? "a0[" + column + "][" + row + "]"
                            : column == row ? "1.0f" : "0.0f";
                    body.append("  m[").append(column).append("][").append(row).append("] = ")
                            .append(value).append(";\n");
                }
            }
            return body.append("  return m;\n}\n").toString();
        }
        // flatten every argument to scalars
        List<String> components = new ArrayList<>();
        for (int index = 0; index < types.size(); index++) {
            Type argument = types.get(index);
            String name0 = "a" + index;
            if (argument.isScalar()) {
                components.add(convert(name0, argument, type.base));
            } else if (argument.isVector()) {
                for (int row = 0; row < argument.rows; row++) {
                    components.add(convert(name0 + "." + XYZW.charAt(row),
                            argument.scalarType(), type.base));
                }
            } else {
                for (int column = 0; column < argument.columns; column++) {
                    for (int row = 0; row < argument.rows; row++) {
                        components.add(convert(name0 + "[" + column + "][" + row + "]",
                                Type.FLOAT_TYPE, type.base));
                    }
                }
            }
        }
        body.append("  return ").append(type(type)).append('(');
        int count = type.components();
        for (int index = 0; index < count; index++) {
            body.append(index == 0 ? "" : ", ").append(components.get(index));
        }
        return body.append(");\n}\n").toString();
    }
}
