package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Assign;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Binary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Call;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Case;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Compound;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Decl;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Declaration;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Declarator;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.DoWhile;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Expr;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.ExprStmt;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Field;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.For;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.If;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Index;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Jump;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Length;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Literal;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Name;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Param;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Qualifier;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Qualifiers;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Return;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Sequence;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Stmt;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Switch;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Ternary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.TypeSpec;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Unary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Variables;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.While;
import dev.jayanpatel.flagon.lwjgl.glsl.Builder.Layout;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Array;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Basic;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Member;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Struct;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Vector;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// checks the syntax tree and writes it as spir-v
final class Generator {
    record Value(Type type, int id, Object constant) {
    }

    // a place to read or write: a variable, an access chain into it, and an optional swizzle
    record LValue(Type target, int base, int storage, Layout layout, int[] chain, int[] swizzle,
            boolean writable) {
        Type type() {
            return swizzle == null ? target : Type.of(Type.scalar(target), swizzle.length);
        }
    }

    sealed interface Symbol {
    }

    // pointer is 0 for a folded constant
    record Var(Type type, int pointer, int storage, Layout layout, boolean writable,
            Value constant) implements Symbol {
    }

    // a member of a block declared without an instance name
    record BlockField(Var block, int member, Type type) implements Symbol {
    }

    static final class Fn {
        final String name;
        final Type result;
        final List<Type> params;
        final List<String> directions;
        final int id;
        final Set<Fn> calls = new LinkedHashSet<>();
        final Set<Integer> uses = new HashSet<>();
        Words words;

        Fn(String name, Type result, List<Type> params, List<String> directions, int id) {
            this.name = name;
            this.result = result;
            this.params = params;
            this.directions = directions;
            this.id = id;
        }
    }

    private record Resource(int variable, int set, int binding) {
    }

    private record Pending(Var var, Expr init) {
    }

    private record Loop(int merge, int continueTarget) {
    }

    // thrown while folding when an expression needs code
    private static final class NotConstant extends RuntimeException {
        private static final long serialVersionUID = 1L;

        NotConstant() {
            super(null, null, false, false);
        }
    }

    private static final NotConstant NOT_CONSTANT = new NotConstant();

    final Builder spv = new Builder();
    final Compiler.Stage stage;
    final int version;
    private final boolean autoBind;
    private final Builtins builtins;
    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();
    private final Map<String, List<Fn>> functions = new HashMap<>();
    private final Map<String, Struct> structs = new HashMap<>();
    private final List<Resource> resources = new ArrayList<>();
    private final List<Integer> interfaceIds = new ArrayList<>();
    private final List<Pending> pending = new ArrayList<>();
    private final List<Fn> defined = new ArrayList<>();
    private final Deque<Loop> loops = new ArrayDeque<>();
    private final Deque<Integer> breaks = new ArrayDeque<>();
    private final int[] localSize = {1, 1, 1};
    private final Map<Integer, Integer> intValues = new HashMap<>();
    private Words mainHeader;
    private Words mainVars;
    private Words mainCode;

    // the function being written; code is null outside functions, so every value is a constant
    private Fn fn;
    private Words code;
    private Words vars;
    private boolean terminated;

    Generator(Compiler.Stage stage, int version, boolean autoBind) {
        this.stage = stage;
        this.version = version;
        this.autoBind = autoBind;
        this.builtins = new Builtins(this);
        scopes.push(new HashMap<>());
    }

    int[] generate(List<Decl> unit, String entryPoint) {
        for (Decl decl : unit) {
            switch (decl) {
                case Variables variables -> variables(variables, true);
                case Ast.Block block -> block(block);
                case Ast.Function function -> function(function);
                case Qualifier qualifier -> qualifier(qualifier);
            }
        }
        Fn main = null;
        for (Fn candidate : functions.getOrDefault("main", List.of())) {
            if (candidate.params.isEmpty() && candidate.words != null) {
                main = candidate;
            }
        }
        if (main == null) {
            throw new GlslException("", 0, "missing entry point: main()");
        }
        initializeGlobals(main);
        Set<Fn> reachable = new LinkedHashSet<>();
        reach(main, reachable);
        Set<Integer> used = new HashSet<>();
        for (Fn function : reachable) {
            used.addAll(function.uses);
        }
        bindResources(used);
        for (Fn function : defined) {
            if (reachable.contains(function)) {
                spv.functions.addAll(function.words);
            }
        }
        int model = switch (stage) {
            case VERTEX -> Op.VERTEX;
            case FRAGMENT -> Op.FRAGMENT;
            case COMPUTE -> Op.GL_COMPUTE;
        };
        spv.entryPoint(model, main.id, entryPoint, interfaceIds);
        switch (stage) {
            case FRAGMENT -> {
                spv.modes.op(Op.EXECUTION_MODE, main.id, Op.ORIGIN_UPPER_LEFT);
                if (builtins.writesDepth()) {
                    spv.modes.op(Op.EXECUTION_MODE, main.id, Op.DEPTH_REPLACING);
                }
            }
            case COMPUTE -> spv.modes.op(Op.EXECUTION_MODE, main.id, Op.LOCAL_SIZE, localSize[0],
                    localSize[1], localSize[2]);
            default -> {
            }
        }
        return spv.assemble(1, 0, version);
    }

    private static void reach(Fn function, Set<Fn> into) {
        if (into.add(function)) {
            for (Fn callee : function.calls) {
                reach(callee, into);
            }
        }
    }

    // ---- emitting

    int type(Type type) {
        return spv.type(type);
    }

    int emit(int opcode, Type result, int... operands) {
        if (code == null) {
            throw NOT_CONSTANT;
        }
        int id = spv.id();
        code.op(opcode, Builder.prepend(type(result), Builder.prepend(id, operands)));
        return id;
    }

    void emitVoid(int opcode, int... operands) {
        if (code == null) {
            throw NOT_CONSTANT;
        }
        code.op(opcode, operands);
    }

    Value value(Type type, int id) {
        return new Value(type, id, null);
    }

    Value op(int opcode, Type result, int... operands) {
        return value(result, emit(opcode, result, operands));
    }

    Value ext(int instruction, Type result, int... operands) {
        int[] all = Builder.prepend(spv.std450(), Builder.prepend(instruction, operands));
        return value(result, emit(Op.EXT_INST, result, all));
    }

    Value constant(Type type, Object components) {
        return new Value(type, constantId(type, components), components);
    }

    private int constantId(Type type, Object components) {
        switch (type) {
            case Basic basic -> {
                return switch (components) {
                    case boolean[] b -> spv.bool(b[0]);
                    case int[] i -> spv.constant(basic.scalar(), i[0]);
                    default -> basic.scalar() == Scalar.DOUBLE
                            ? spv.constantDouble(((double[]) components)[0])
                            : spv.constant(Scalar.FLOAT,
                                    Float.floatToRawIntBits((float) ((double[]) components)[0]));
                };
            }
            case Vector vector -> {
                int[] parts = new int[vector.size()];
                Type component = Type.of(vector.scalar(), 1);
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = constantId(component, Fold.pick(components, new int[] {i}));
                }
                return spv.composite(type(type), parts);
            }
            case Matrix matrix -> {
                int[] parts = new int[matrix.columns()];
                for (int c = 0; c < parts.length; c++) {
                    int[] indices = new int[matrix.rows()];
                    for (int r = 0; r < indices.length; r++) {
                        indices[r] = c * matrix.rows() + r;
                    }
                    parts[c] = constantId(matrix.column(), Fold.pick(components, indices));
                }
                return spv.composite(type(type), parts);
            }
            default -> throw new IllegalArgumentException(Type.name(type));
        }
    }

    Value intConstant(int value) {
        Value constant = constant(Type.INT, new int[] {value});
        intValues.put(constant.id(), value);
        return constant;
    }

    Value floatConstant(Type type, double value) {
        Scalar scalar = Type.scalar(type);
        Object component = switch (scalar) {
            case BOOL -> new boolean[] {value != 0};
            case INT, UINT -> new int[] {(int) value};
            default -> new double[] {value};
        };
        return constant(type, Fold.splat(component, Type.count(type)));
    }

    private void label(int id) {
        code.op(Op.LABEL, id);
        terminated = false;
    }

    private void branch(int target) {
        if (!terminated) {
            code.op(Op.BRANCH, target);
            terminated = true;
        }
    }

    // a function variable, declared at the top of the function
    int local(Type type, String name) {
        if (vars == null) {
            throw NOT_CONSTANT;
        }
        int id = spv.id();
        vars.op(Op.VARIABLE, spv.pointer(Op.FUNCTION_STORAGE, type, Layout.NONE), id,
                Op.FUNCTION_STORAGE);
        if (name != null) {
            spv.name(id, name);
        }
        return id;
    }

    void store(int pointer, int value) {
        emitVoid(Op.STORE, pointer, value);
    }

    Value load(Type type, int pointer, Layout layout) {
        Value loaded = value(type, emit(Op.LOAD, type, pointer));
        if (layout != Layout.NONE && (type instanceof Array || type instanceof Struct)) {
            return relayout(loaded, layout, Layout.NONE);
        }
        return loaded;
    }

    // rebuilds an aggregate whose type id differs only in layout decorations
    private Value relayout(Value value, Layout from, Layout to) {
        int target = spv.type(value.type(), to);
        switch (value.type()) {
            case Array array -> {
                int[] parts = new int[array.length()];
                for (int i = 0; i < parts.length; i++) {
                    int element = emitRaw(Op.COMPOSITE_EXTRACT, spv.type(array.element(), from),
                            value.id(), i);
                    parts[i] = relayout(value(array.element(), element), from, to).id();
                }
                return value(value.type(), emitRaw(Op.COMPOSITE_CONSTRUCT, target, parts));
            }
            case Struct struct -> {
                int[] parts = new int[struct.members.size()];
                for (int i = 0; i < parts.length; i++) {
                    Type member = struct.members.get(i).type();
                    int part = emitRaw(Op.COMPOSITE_EXTRACT, spv.type(member, from), value.id(), i);
                    parts[i] = relayout(value(member, part), from, to).id();
                }
                return value(value.type(), emitRaw(Op.COMPOSITE_CONSTRUCT, target, parts));
            }
            default -> {
                return value;
            }
        }
    }

    int emitRaw(int opcode, int typeId, int... operands) {
        if (code == null) {
            throw NOT_CONSTANT;
        }
        int id = spv.id();
        code.op(opcode, Builder.prepend(typeId, Builder.prepend(id, operands)));
        return id;
    }

    // ---- scopes

    private void declare(Token name, Symbol symbol) {
        Map<String, Symbol> scope = scopes.peek();
        if (scope.containsKey(name.text())) {
            throw new GlslException(name, "'" + name.text() + "' : redefinition");
        }
        if (name.text().startsWith("gl_")) {
            throw new GlslException(name, "'" + name.text() + "' : reserved built-in name");
        }
        scope.put(name.text(), symbol);
    }

    private Symbol lookup(Token name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol symbol = scope.get(name.text());
            if (symbol != null) {
                return symbol;
            }
        }
        Symbol builtin = builtins.variable(name);
        if (builtin != null) {
            scopes.getLast().put(name.text(), builtin);
            return builtin;
        }
        throw new GlslException(name, "'" + name.text() + "' : undeclared identifier");
    }

    // a global variable that is part of the entry point interface when it is an input or output
    int global(Type type, int storage, Layout layout, String name) {
        int id = spv.id();
        spv.globals.op(Op.VARIABLE, spv.pointer(storage, type, layout), id, storage);
        if (name != null) {
            spv.name(id, name);
        }
        if (storage == Op.INPUT || storage == Op.OUTPUT) {
            interfaceIds.add(id);
        }
        return id;
    }

    // ---- types

    Type resolve(TypeSpec spec, List<Expr> extraArrays) {
        Type base;
        if (spec.struct() != null) {
            base = struct(spec.struct());
        } else {
            base = Types.builtin(spec.name());
            if (base == null) {
                base = structs.get(spec.name());
            }
            if (base == null) {
                throw new GlslException(spec.at(), "'" + spec.name() + "' : unknown type");
            }
        }
        base = arrays(base, spec.arrays());
        return arrays(base, extraArrays);
    }

    private Type arrays(Type base, List<Expr> sizes) {
        Type type = base;
        for (int i = sizes.size() - 1; i >= 0; i--) {
            Expr size = sizes.get(i);
            type = new Array(type, size == null ? 0 : arraySize(size));
        }
        return type;
    }

    private int arraySize(Expr size) {
        int value = constantInt(size, "array size");
        if (value <= 0) {
            throw new GlslException(size.at(), "array size must be a positive integer");
        }
        return value;
    }

    int constantInt(Expr expr, String what) {
        Words savedCode = code;
        Words savedVars = vars;
        code = null;
        vars = null;
        try {
            Value value = rvalue(expr);
            if (value.constant() instanceof int[] ints && ints.length == 1) {
                return ints[0];
            }
        } catch (NotConstant e) {
            // falls through to the error
        } finally {
            code = savedCode;
            vars = savedVars;
        }
        throw new GlslException(expr.at(), what + " must be a constant integer expression");
    }

    private Struct struct(Ast.Struct declaration) {
        List<Member> members = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (Ast.Member member : declaration.members()) {
            Type type = resolve(member.type(), member.arrays());
            if (!names.add(member.name().text())) {
                throw new GlslException(member.name(), "'" + member.name().text()
                        + "' : redefinition of a member");
            }
            members.add(new Member(member.name().text(), type, rowMajor(member.qualifiers(), false),
                    layoutInt(member.qualifiers(), "offset", -1)));
        }
        Struct struct = new Struct(declaration.name().text(), members);
        if (declaration.name().kind() == Token.Kind.IDENT) {
            structs.put(struct.name, struct);
        }
        return struct;
    }

    private boolean rowMajor(Qualifiers qualifiers, boolean fallback) {
        if (qualifiers.layout().containsKey("row_major")) {
            return true;
        }
        return !qualifiers.layout().containsKey("column_major") && fallback;
    }

    private int layoutInt(Qualifiers qualifiers, String id, int fallback) {
        if (!qualifiers.layout().containsKey(id)) {
            return fallback;
        }
        Expr value = qualifiers.layout().get(id);
        if (value == null) {
            throw new GlslException(qualifiers.at(), "'" + id + "' : needs a value");
        }
        return constantInt(value, "'" + id + "'");
    }

    // ---- declarations

    private void qualifier(Qualifier declaration) {
        Qualifiers qualifiers = declaration.qualifiers();
        if (declaration.names().isEmpty()) {
            if (qualifiers.is("in") && stage == Compiler.Stage.COMPUTE) {
                localSize[0] = layoutInt(qualifiers, "local_size_x", localSize[0]);
                localSize[1] = layoutInt(qualifiers, "local_size_y", localSize[1]);
                localSize[2] = layoutInt(qualifiers, "local_size_z", localSize[2]);
            }
            return;
        }
        for (Token name : declaration.names()) {
            Symbol symbol = lookup(name);
            if (qualifiers.invariant() && symbol instanceof Var var && var.pointer() != 0) {
                spv.decorate(var.pointer(), Op.INVARIANT);
            }
        }
    }

    private void variables(Variables declaration, boolean global) {
        Qualifiers qualifiers = declaration.qualifiers();
        if (declaration.declarators().isEmpty()) {
            resolve(declaration.type(), List.of());
            return;
        }
        for (Declarator declarator : declaration.declarators()) {
            Type type = resolve(declaration.type(), declarator.arrays());
            if (type instanceof Array array && array.length() == 0 && declarator.init() != null) {
                Value init = rvalue(declarator.init());
                if (init.type() instanceof Array sized) {
                    type = new Array(array.element(), sized.length());
                }
            }
            if (global) {
                globalVariable(qualifiers, type, declarator);
            } else {
                localVariable(qualifiers, type, declarator);
            }
        }
    }

    private void localVariable(Qualifiers qualifiers, Type type, Declarator declarator) {
        if (qualifiers.storage() != null && !qualifiers.is("const")) {
            throw new GlslException(declarator.name(), "'" + qualifiers.storage()
                    + "' : not allowed in a function");
        }
        Value init = declarator.init() == null ? null
                : convert(rvalue(declarator.init()), type, declarator.init().at());
        if (qualifiers.is("const")) {
            if (init == null) {
                throw new GlslException(declarator.name(), "'const' : needs an initializer");
            }
            if (init.constant() != null) {
                declare(declarator.name(), new Var(type, 0, Op.FUNCTION_STORAGE, Layout.NONE,
                        false, init));
                return;
            }
        }
        int pointer = local(type, declarator.name().text());
        if (init != null) {
            store(pointer, init.id());
        }
        declare(declarator.name(), new Var(type, pointer, Op.FUNCTION_STORAGE, Layout.NONE,
                !qualifiers.is("const"), null));
    }

    private void globalVariable(Qualifiers qualifiers, Type type, Declarator declarator) {
        Token name = declarator.name();
        String storage = qualifiers.storage();
        if (storage == null || storage.equals("const")) {
            Value init = null;
            if (declarator.init() != null) {
                try {
                    init = convert(rvalue(declarator.init()), type, declarator.init().at());
                } catch (NotConstant e) {
                    init = null;
                }
            }
            if ("const".equals(storage) && declarator.init() == null) {
                throw new GlslException(name, "'const' : needs an initializer");
            }
            if ("const".equals(storage) && init != null) {
                declare(name, new Var(type, 0, Op.PRIVATE, Layout.NONE, false, init));
                return;
            }
            int id = spv.id();
            int pointer = spv.pointer(Op.PRIVATE, type, Layout.NONE);
            if (init != null) {
                spv.globals.op(Op.VARIABLE, pointer, id, Op.PRIVATE, init.id());
            } else {
                spv.globals.op(Op.VARIABLE, pointer, id, Op.PRIVATE);
            }
            spv.name(id, name.text());
            Var var = new Var(type, id, Op.PRIVATE, Layout.NONE, !"const".equals(storage), null);
            declare(name, var);
            if (init == null && declarator.init() != null) {
                pending.add(new Pending(var, declarator.init()));
            }
            return;
        }
        if (declarator.init() != null) {
            throw new GlslException(name, "'" + storage + "' : cannot have an initializer");
        }
        switch (storage) {
            case "in", "out", "varying" -> {
                boolean input = storage.equals("in")
                        || storage.equals("varying") && stage == Compiler.Stage.FRAGMENT;
                if (stage == Compiler.Stage.COMPUTE) {
                    throw new GlslException(name, "'" + storage + "' : not in compute shaders");
                }
                int id = global(type, input ? Op.INPUT : Op.OUTPUT, Layout.NONE, name.text());
                location(qualifiers, id, name);
                interpolation(qualifiers, id, type, input);
                declare(name, new Var(type, id, input ? Op.INPUT : Op.OUTPUT, Layout.NONE, !input,
                        null));
            }
            case "uniform" -> {
                if (!Type.opaque(type)) {
                    throw new GlslException(name, "'" + name.text()
                            + "' : non-opaque uniforms outside a block are not allowed for Vulkan");
                }
                int id = global(type, Op.UNIFORM_CONSTANT, Layout.NONE, name.text());
                resource(qualifiers, id);
                declare(name, new Var(type, id, Op.UNIFORM_CONSTANT, Layout.NONE, false, null));
            }
            case "shared" -> {
                if (stage != Compiler.Stage.COMPUTE) {
                    throw new GlslException(name, "'shared' : only in compute shaders");
                }
                int id = global(type, Op.WORKGROUP, Layout.NONE, name.text());
                declare(name, new Var(type, id, Op.WORKGROUP, Layout.NONE, true, null));
            }
            default -> throw new GlslException(name, "'" + storage + "' : not allowed here");
        }
    }

    private void location(Qualifiers qualifiers, int id, Token name) {
        int location = layoutInt(qualifiers, "location", -1);
        if (location < 0) {
            throw new GlslException(name, "'" + name.text()
                    + "' : SPIR-V requires location for user input/output");
        }
        spv.decorate(id, Op.LOCATION, location);
    }

    private void interpolation(Qualifiers qualifiers, int id, Type type, boolean input) {
        if (qualifiers.interpolation() != null) {
            switch (qualifiers.interpolation()) {
                case "flat" -> spv.decorate(id, Op.FLAT);
                case "noperspective" -> spv.decorate(id, Op.NO_PERSPECTIVE);
                default -> {
                }
            }
        } else if (input && stage == Compiler.Stage.FRAGMENT && Type.integral(innermost(type))) {
            throw new GlslException(qualifiers.at(),
                    "integer fragment inputs must be qualified as flat");
        }
        if (qualifiers.centroid()) {
            spv.decorate(id, Op.CENTROID);
        }
    }

    private static Type innermost(Type type) {
        while (type instanceof Array array) {
            type = array.element();
        }
        return type;
    }

    private void resource(Qualifiers qualifiers, int id) {
        int set = layoutInt(qualifiers, "set", 0);
        int binding = layoutInt(qualifiers, "binding", -1);
        resources.add(new Resource(id, set, binding));
    }

    // explicit bindings first, then free slots for the used resources in declaration order; as
    // glslang, unused resources keep binding 0
    private void bindResources(Set<Integer> used) {
        Map<Integer, Set<Integer>> taken = new HashMap<>();
        for (Resource resource : resources) {
            if (resource.binding() >= 0) {
                taken.computeIfAbsent(resource.set(), key -> new HashSet<>())
                        .add(resource.binding());
            }
        }
        for (Resource resource : resources) {
            int binding = resource.binding();
            if (binding < 0) {
                binding = 0;
                if (autoBind && used.contains(resource.variable())) {
                    Set<Integer> slots = taken.computeIfAbsent(resource.set(),
                            key -> new HashSet<>());
                    while (slots.contains(binding)) {
                        binding++;
                    }
                    slots.add(binding);
                }
            }
            spv.decorate(resource.variable(), Op.BINDING, binding);
            spv.decorate(resource.variable(), Op.DESCRIPTOR_SET, resource.set());
        }
    }

    private void block(Ast.Block declaration) {
        Qualifiers qualifiers = declaration.qualifiers();
        String storage = qualifiers.storage();
        if (declaration.name().text().equals("gl_PerVertex")) {
            return;
        }
        boolean pushConstant = qualifiers.layout().containsKey("push_constant");
        boolean buffer = "buffer".equals(storage);
        Layout layout;
        int storageClass;
        switch (storage) {
            case "uniform" -> {
                layout = pushConstant || qualifiers.layout().containsKey("std430") ? Layout.STD430
                        : Layout.STD140;
                storageClass = pushConstant ? Op.PUSH_CONSTANT : Op.UNIFORM;
            }
            case "buffer" -> {
                layout = qualifiers.layout().containsKey("std140") ? Layout.STD140 : Layout.STD430;
                storageClass = Op.UNIFORM;
            }
            case "in", "out" -> {
                layout = Layout.NONE;
                storageClass = storage.equals("in") ? Op.INPUT : Op.OUTPUT;
            }
            default -> throw new GlslException(declaration.name(), "'" + storage
                    + "' : not allowed for a block");
        }
        boolean blockRowMajor = rowMajor(qualifiers, false);
        List<Member> members = new ArrayList<>();
        for (Ast.Member member : declaration.members()) {
            Type type = resolve(member.type(), member.arrays());
            if (Type.opaque(type)) {
                throw new GlslException(member.name(), "'" + member.name().text()
                        + "' : opaque types are not allowed in a block");
            }
            members.add(new Member(member.name().text(), type,
                    rowMajor(member.qualifiers(), blockRowMajor),
                    layoutInt(member.qualifiers(), "offset", -1)));
        }
        Struct struct = new Struct(declaration.name().text(), members);
        Type type = arrays(struct, declaration.arrays());
        int structId = spv.type(struct, layout);
        spv.decorate(structId, buffer ? Op.BUFFER_BLOCK : Op.BLOCK);
        String instance = declaration.instance() != null ? declaration.instance().text() : "";
        int id = global(type, storageClass, layout, instance);
        if (storageClass == Op.UNIFORM) {
            resource(qualifiers, id);
        } else if (storageClass == Op.INPUT || storageClass == Op.OUTPUT) {
            location(qualifiers, id, declaration.name());
        }
        if (buffer && qualifiers.readonly()) {
            for (int i = 0; i < members.size(); i++) {
                spv.memberDecorate(structId, i, Op.NON_WRITABLE);
            }
        }
        Var var = new Var(type, id, storageClass, layout,
                storageClass == Op.OUTPUT || buffer && !qualifiers.readonly(), null);
        if (declaration.instance() != null) {
            declare(declaration.instance(), var);
            return;
        }
        for (int i = 0; i < members.size(); i++) {
            Ast.Member member = declaration.members().get(i);
            declare(member.name(), new BlockField(var, i, members.get(i).type()));
        }
    }

    // ---- functions

    private void function(Ast.Function declaration) {
        Type result = resolve(declaration.result(), List.of());
        List<Type> params = new ArrayList<>();
        List<String> directions = new ArrayList<>();
        for (Param param : declaration.params()) {
            params.add(resolve(param.type(), param.arrays()));
            String direction = param.qualifiers().direction();
            directions.add(direction == null ? "in" : direction);
        }
        String name = declaration.name().text();
        if (Builtins.isBuiltin(name)) {
            throw new GlslException(declaration.name(), "'" + name
                    + "' : cannot redefine a built-in function");
        }
        Fn function = null;
        for (Fn candidate : functions.computeIfAbsent(name, key -> new ArrayList<>())) {
            if (candidate.params.equals(params)) {
                if (!candidate.result.equals(result)) {
                    throw new GlslException(declaration.name(), "'" + name
                            + "' : overloads differ only in return type");
                }
                function = candidate;
            }
        }
        if (function == null) {
            function = new Fn(name, result, params, directions, spv.id());
            functions.get(name).add(function);
            spv.name(function.id, name);
        }
        if (declaration.body() == null) {
            return;
        }
        if (function.words != null) {
            throw new GlslException(declaration.name(), "'" + name
                    + "' : function already has a body");
        }
        if (name.equals("main") && (!params.isEmpty() || result != Type.VOID)) {
            throw new GlslException(declaration.name(), "'main' : must be void main()");
        }
        body(function, declaration);
    }

    private int paramType(Type type, String direction) {
        if (Type.opaque(type)) {
            return spv.pointer(Op.UNIFORM_CONSTANT, type, Layout.NONE);
        }
        return direction.equals("in") ? type(type)
                : spv.pointer(Op.FUNCTION_STORAGE, type, Layout.NONE);
    }

    private void body(Fn function, Ast.Function declaration) {
        int[] paramTypes = new int[function.params.size()];
        for (int i = 0; i < paramTypes.length; i++) {
            paramTypes[i] = paramType(function.params.get(i), function.directions.get(i));
        }
        Words header = new Words();
        header.op(Op.FUNCTION, type(function.result), function.id, 0,
                spv.functionType(type(function.result), paramTypes));
        fn = function;
        code = new Words();
        vars = new Words();
        terminated = false;
        scopes.push(new HashMap<>());
        for (int i = 0; i < paramTypes.length; i++) {
            Param param = declaration.params().get(i);
            Type type = function.params.get(i);
            int id = spv.id();
            header.op(Op.FUNCTION_PARAMETER, paramTypes[i], id);
            if (param.name() == null) {
                continue;
            }
            spv.name(id, param.name().text());
            Var var;
            if (Type.opaque(type)) {
                var = new Var(type, id, Op.UNIFORM_CONSTANT, Layout.NONE, false, null);
            } else if (function.directions.get(i).equals("in")) {
                int copy = local(type, param.name().text());
                store(copy, id);
                var = new Var(type, copy, Op.FUNCTION_STORAGE, Layout.NONE, true, null);
            } else {
                var = new Var(type, id, Op.FUNCTION_STORAGE, Layout.NONE, true, null);
            }
            declare(param.name(), var);
        }
        int entry = spv.id();
        header.op(Op.LABEL, entry);
        statements(declaration.body().statements());
        if (!terminated) {
            if (function.result != Type.VOID) {
                emitVoid(Op.UNREACHABLE);
            } else {
                emitVoid(Op.RETURN);
            }
        }
        scopes.pop();
        function.words = new Words();
        function.words.addAll(header);
        function.words.addAll(vars);
        function.words.addAll(code);
        function.words.op(Op.FUNCTION_END);
        defined.add(function);
        if (function.name.equals("main")) {
            mainHeader = header;
            mainVars = vars;
            mainCode = code;
        }
        fn = null;
        code = null;
        vars = null;
    }

    // global initializers that need code run first in main
    private void initializeGlobals(Fn main) {
        if (pending.isEmpty()) {
            return;
        }
        fn = main;
        vars = mainVars;
        code = new Words();
        terminated = false;
        for (Pending init : pending) {
            Value value = convert(rvalue(init.init()), init.var().type(), init.init().at());
            store(init.var().pointer(), value.id());
        }
        Words prologue = code;
        main.words = new Words();
        main.words.addAll(mainHeader);
        main.words.addAll(mainVars);
        main.words.addAll(prologue);
        main.words.addAll(mainCode);
        main.words.op(Op.FUNCTION_END);
        fn = null;
        code = null;
        vars = null;
    }

    // ---- statements

    private void statements(List<Stmt> statements) {
        for (Stmt statement : statements) {
            if (terminated) {
                return;
            }
            statement(statement);
        }
    }

    private void statement(Stmt statement) {
        switch (statement) {
            case Compound compound -> {
                if (compound.scoped()) {
                    scopes.push(new HashMap<>());
                }
                statements(compound.statements());
                if (compound.scoped()) {
                    scopes.pop();
                }
            }
            case Declaration declaration -> variables(declaration.variables(), false);
            case ExprStmt expr -> discardValue(expr.expr());
            case If branch -> ifStatement(branch);
            case For loop -> forStatement(loop);
            case While loop -> whileStatement(loop);
            case DoWhile loop -> doWhile(loop);
            case Switch choice -> switchStatement(choice);
            case Case label -> throw new GlslException(label.at(), "'case' : outside a switch");
            case Jump jump -> jump(jump);
            case Return ret -> returnStatement(ret);
        }
    }

    private void discardValue(Expr expr) {
        rvalue(expr);
    }

    private Value condition(Expr expr) {
        Value value = rvalue(expr);
        if (value.type() != Type.BOOL) {
            throw new GlslException(expr.at(), "boolean expression expected");
        }
        return value;
    }

    private void ifStatement(If branch) {
        Value condition = condition(branch.condition());
        if (condition.constant() instanceof boolean[] known) {
            Stmt taken = known[0] ? branch.then() : branch.otherwise();
            if (taken != null) {
                scoped(taken);
            }
            return;
        }
        int then = spv.id();
        int merge = spv.id();
        int otherwise = branch.otherwise() != null ? spv.id() : merge;
        emitVoid(Op.SELECTION_MERGE, merge, 0);
        emitVoid(Op.BRANCH_CONDITIONAL, condition.id(), then, otherwise);
        label(then);
        scoped(branch.then());
        boolean thenEnds = terminated;
        branch(merge);
        boolean otherwiseEnds = false;
        if (branch.otherwise() != null) {
            label(otherwise);
            scoped(branch.otherwise());
            otherwiseEnds = terminated;
            branch(merge);
        }
        label(merge);
        if (thenEnds && otherwiseEnds) {
            emitVoid(Op.UNREACHABLE);
            terminated = true;
        }
    }

    private void scoped(Stmt statement) {
        scopes.push(new HashMap<>());
        statement(statement);
        scopes.pop();
    }

    private void forStatement(For loop) {
        scopes.push(new HashMap<>());
        if (loop.init() != null) {
            statement(loop.init());
        }
        loopBody(loop.condition(), loop.step(), loop.body(), false);
        scopes.pop();
    }

    private void whileStatement(While loop) {
        loopBody(loop.condition(), null, loop.body(), false);
    }

    private void doWhile(DoWhile loop) {
        loopBody(loop.condition(), null, loop.body(), true);
    }

    private void loopBody(Expr test, Expr step, Stmt body, boolean testAfter) {
        int header = spv.id();
        int merge = spv.id();
        int continueTarget = spv.id();
        int bodyLabel = spv.id();
        branch(header);
        label(header);
        emitVoid(Op.LOOP_MERGE, merge, continueTarget, 0);
        if (test == null || testAfter) {
            branch(bodyLabel);
        } else {
            int check = spv.id();
            branch(check);
            label(check);
            Value condition = condition(test);
            emitVoid(Op.BRANCH_CONDITIONAL, condition.id(), bodyLabel, merge);
            terminated = true;
        }
        label(bodyLabel);
        loops.push(new Loop(merge, continueTarget));
        breaks.push(merge);
        scoped(body);
        breaks.pop();
        loops.pop();
        branch(continueTarget);
        label(continueTarget);
        if (step != null) {
            discardValue(step);
        }
        if (testAfter) {
            Value condition = condition(test);
            emitVoid(Op.BRANCH_CONDITIONAL, condition.id(), header, merge);
            terminated = true;
        } else {
            branch(header);
        }
        label(merge);
    }

    private void switchStatement(Switch choice) {
        Value selector = rvalue(choice.selector());
        if (selector.type() != Type.INT && selector.type() != Type.UINT) {
            throw new GlslException(choice.at(), "'switch' : needs a scalar integer");
        }
        int merge = spv.id();
        Map<Integer, Integer> labels = new LinkedHashMap<>();
        List<Integer> segmentLabels = new ArrayList<>();
        List<List<Stmt>> segments = new ArrayList<>();
        int fallback = merge;
        for (Stmt statement : choice.body()) {
            if (statement instanceof Case label) {
                if (segments.isEmpty() || !segments.getLast().isEmpty()) {
                    segmentLabels.add(spv.id());
                    segments.add(new ArrayList<>());
                }
                int target = segmentLabels.getLast();
                if (label.value() == null) {
                    if (fallback != merge) {
                        throw new GlslException(label.at(), "'default' : more than one");
                    }
                    fallback = target;
                } else {
                    int value = constantInt(label.value(), "'case' label");
                    if (labels.put(value, target) != null) {
                        throw new GlslException(label.at(), "'case' : duplicate label " + value);
                    }
                }
            } else {
                if (segments.isEmpty()) {
                    throw new GlslException(choice.at(), "'switch' : statement before a case");
                }
                segments.getLast().add(statement);
            }
        }
        emitVoid(Op.SELECTION_MERGE, merge, 0);
        int[] operands = new int[2 + labels.size() * 2];
        operands[0] = selector.id();
        operands[1] = fallback;
        int at = 2;
        for (Map.Entry<Integer, Integer> entry : labels.entrySet()) {
            operands[at++] = entry.getKey();
            operands[at++] = entry.getValue();
        }
        emitVoid(Op.SWITCH, operands);
        terminated = true;
        breaks.push(merge);
        scopes.push(new HashMap<>());
        for (int i = 0; i < segments.size(); i++) {
            label(segmentLabels.get(i));
            statements(segments.get(i));
            branch(i + 1 < segments.size() ? segmentLabels.get(i + 1) : merge);
        }
        scopes.pop();
        breaks.pop();
        label(merge);
    }

    private void jump(Jump jump) {
        switch (jump.at().text()) {
            case "break" -> {
                if (breaks.isEmpty()) {
                    throw new GlslException(jump.at(), "'break' : outside a loop or switch");
                }
                branch(breaks.peek());
            }
            case "continue" -> {
                if (loops.isEmpty()) {
                    throw new GlslException(jump.at(), "'continue' : outside a loop");
                }
                branch(loops.peek().continueTarget());
            }
            default -> {
                if (stage != Compiler.Stage.FRAGMENT) {
                    throw new GlslException(jump.at(), "'discard' : only in fragment shaders");
                }
                emitVoid(Op.KILL);
                terminated = true;
            }
        }
    }

    private void returnStatement(Return ret) {
        if (ret.value() == null) {
            if (fn.result != Type.VOID) {
                throw new GlslException(ret.at(), "'return' : needs a value");
            }
            emitVoid(Op.RETURN);
        } else {
            if (fn.result == Type.VOID) {
                throw new GlslException(ret.at(), "'return' : void function cannot return a value");
            }
            Value value = convert(rvalue(ret.value()), fn.result, ret.at());
            emitVoid(Op.RETURN_VALUE, value.id());
        }
        terminated = true;
    }

    // ---- references

    // an expression as an lvalue when it names storage, else as a value
    Object ref(Expr expr) {
        return switch (expr) {
            case Name name -> nameRef(name);
            case Index index -> indexRef(index);
            case Field field -> fieldRef(field);
            default -> rvalue(expr);
        };
    }

    private Object nameRef(Name name) {
        Symbol symbol = lookup(name.at());
        if (fn != null) {
            fn.uses.add(switch (symbol) {
                case Var var -> var.pointer();
                case BlockField field -> field.block().pointer();
            });
        }
        return switch (symbol) {
            case Var var -> var.constant() != null ? var.constant()
                    : new LValue(var.type(), var.pointer(), var.storage(), var.layout(), new int[0],
                            null, var.writable());
            case BlockField field -> new LValue(field.type(), field.block().pointer(),
                    field.block().storage(), field.block().layout(),
                    new int[] {intConstant(field.member()).id()}, null, field.block().writable());
        };
    }

    private Object indexRef(Index index) {
        Object base = ref(index.base());
        Value at = rvalue(index.index());
        if (!Type.integral(at.type()) || Type.size(at.type()) != 1) {
            throw new GlslException(index.at(), "'[' : index must be a scalar integer");
        }
        Type baseType = base instanceof LValue lvalue ? lvalue.type() : ((Value) base).type();
        Type element = switch (baseType) {
            case Array array -> array.element();
            case Matrix matrix -> matrix.column();
            case Vector vector -> Type.of(vector.scalar(), 1);
            default -> throw new GlslException(index.at(), "'[' : cannot index "
                    + Type.name(baseType));
        };
        int bound = switch (baseType) {
            case Array array -> array.length();
            case Matrix matrix -> matrix.columns();
            case Vector vector -> vector.size();
            default -> 0;
        };
        if (at.constant() instanceof int[] known && bound > 0
                && (known[0] < 0 || known[0] >= bound)) {
            throw new GlslException(index.at(), "'[' : index " + known[0] + " out of range");
        }
        if (base instanceof LValue lvalue) {
            if (lvalue.swizzle() != null) {
                if (at.constant() instanceof int[] known) {
                    return new LValue(lvalue.target(), lvalue.base(), lvalue.storage(),
                            lvalue.layout(), lvalue.chain(),
                            new int[] {lvalue.swizzle()[known[0]]}, lvalue.writable());
                }
                Value vector = loadRef(lvalue);
                return op(Op.VECTOR_EXTRACT_DYNAMIC, element, vector.id(), at.id());
            }
            int[] chain = Arrays.copyOf(lvalue.chain(), lvalue.chain().length + 1);
            chain[chain.length - 1] = at.id();
            return new LValue(element, lvalue.base(), lvalue.storage(), lvalue.layout(), chain,
                    null, lvalue.writable());
        }
        Value value = (Value) base;
        if (at.constant() instanceof int[] known) {
            return extract(value, element, known[0]);
        }
        if (value.type() instanceof Vector) {
            return op(Op.VECTOR_EXTRACT_DYNAMIC, element, value.id(), at.id());
        }
        int temporary = local(value.type(), null);
        store(temporary, value.id());
        int pointer = emitRaw(Op.ACCESS_CHAIN, spv.pointer(Op.FUNCTION_STORAGE, element,
                Layout.NONE), temporary, at.id());
        return load(element, pointer, Layout.NONE);
    }

    Value extract(Value value, Type element, int index) {
        if (value.constant() instanceof Construct.Composite composite) {
            return composite.parts()[index];
        }
        if (value.constant() != null) {
            int width = value.type() instanceof Matrix matrix ? matrix.rows() : 1;
            int[] indices = new int[width];
            for (int i = 0; i < width; i++) {
                indices[i] = index * width + i;
            }
            return constant(element, Fold.pick(value.constant(), indices));
        }
        return op(Op.COMPOSITE_EXTRACT, element, value.id(), index);
    }

    private Object fieldRef(Field field) {
        Object base = ref(field.base());
        Type baseType = base instanceof LValue lvalue ? lvalue.type() : ((Value) base).type();
        String name = field.name().text();
        if (baseType instanceof Struct struct) {
            int member = struct.member(name);
            if (member < 0) {
                throw new GlslException(field.name(), "'" + name + "' : no such field in "
                        + struct.name);
            }
            Type type = struct.members.get(member).type();
            if (base instanceof LValue lvalue) {
                int[] chain = Arrays.copyOf(lvalue.chain(), lvalue.chain().length + 1);
                chain[chain.length - 1] = intConstant(member).id();
                return new LValue(type, lvalue.base(), lvalue.storage(), lvalue.layout(), chain,
                        null, lvalue.writable());
            }
            return op(Op.COMPOSITE_EXTRACT, type, ((Value) base).id(), member);
        }
        int size = Type.size(baseType);
        if (size == 0) {
            throw new GlslException(field.name(), "'" + name + "' : cannot select from "
                    + Type.name(baseType));
        }
        int[] swizzle = swizzle(field.name(), size);
        if (base instanceof LValue lvalue) {
            int[] composed = swizzle;
            if (lvalue.swizzle() != null) {
                composed = new int[swizzle.length];
                for (int i = 0; i < swizzle.length; i++) {
                    composed[i] = lvalue.swizzle()[swizzle[i]];
                }
            }
            if (size == 1) {
                return shuffle(loadRef(lvalue), swizzle);
            }
            return new LValue(lvalue.target(), lvalue.base(), lvalue.storage(), lvalue.layout(),
                    lvalue.chain(), composed, lvalue.writable() && distinct(composed));
        }
        return shuffle((Value) base, swizzle);
    }

    private static boolean distinct(int[] components) {
        Set<Integer> seen = new HashSet<>();
        for (int component : components) {
            if (!seen.add(component)) {
                return false;
            }
        }
        return true;
    }

    private static final String[] SWIZZLE_SETS = {"xyzw", "rgba", "stpq"};

    private static int[] swizzle(Token name, int size) {
        String text = name.text();
        if (text.length() > 4) {
            throw new GlslException(name, "'" + text + "' : swizzle too long");
        }
        for (String set : SWIZZLE_SETS) {
            if (set.indexOf(text.charAt(0)) < 0) {
                continue;
            }
            int[] out = new int[text.length()];
            for (int i = 0; i < out.length; i++) {
                out[i] = set.indexOf(text.charAt(i));
                if (out[i] < 0 || out[i] >= size) {
                    throw new GlslException(name, "'" + text + "' : bad swizzle");
                }
            }
            return out;
        }
        throw new GlslException(name, "'" + text + "' : bad swizzle");
    }

    Value shuffle(Value value, int[] components) {
        Scalar scalar = Type.scalar(value.type());
        Type result = Type.of(scalar, components.length);
        if (value.constant() != null) {
            return constant(result, Fold.pick(value.constant(), components));
        }
        if (Type.size(value.type()) == 1) {
            if (components.length == 1) {
                return value;
            }
            int[] parts = new int[components.length];
            Arrays.fill(parts, value.id());
            return op(Op.COMPOSITE_CONSTRUCT, result, parts);
        }
        if (components.length == 1) {
            return op(Op.COMPOSITE_EXTRACT, result, value.id(), components[0]);
        }
        return op(Op.VECTOR_SHUFFLE, result, Builder.prepend(value.id(),
                Builder.prepend(value.id(), components)));
    }

    int chainPointer(LValue lvalue) {
        if (lvalue.chain().length == 0) {
            return lvalue.base();
        }
        int pointerType = spv.pointer(lvalue.storage(), lvalue.target(), lvalue.layout());
        return emitRaw(Op.ACCESS_CHAIN, pointerType,
                Builder.prepend(lvalue.base(), lvalue.chain()));
    }

    Value loadRef(LValue lvalue) {
        Value whole = load(lvalue.target(), chainPointer(lvalue), lvalue.layout());
        return lvalue.swizzle() == null ? whole : shuffle(whole, lvalue.swizzle());
    }

    void storeRef(LValue lvalue, Value value, Token at) {
        if (!lvalue.writable()) {
            throw new GlslException(at, "'" + at.text() + "' : l-value required");
        }
        Value converted = convert(value, lvalue.type(), at);
        builtins.written(lvalue.base());
        if (lvalue.swizzle() == null) {
            int id = converted.id();
            if (lvalue.layout() != Layout.NONE
                    && (lvalue.target() instanceof Array || lvalue.target() instanceof Struct)) {
                id = relayout(converted, Layout.NONE, lvalue.layout()).id();
            }
            store(chainPointer(lvalue), id);
            return;
        }
        if (lvalue.swizzle().length == 1) {
            int[] chain = Arrays.copyOf(lvalue.chain(), lvalue.chain().length + 1);
            chain[chain.length - 1] = intConstant(lvalue.swizzle()[0]).id();
            int pointerType = spv.pointer(lvalue.storage(), lvalue.type(), lvalue.layout());
            int pointer = emitRaw(Op.ACCESS_CHAIN, pointerType,
                    Builder.prepend(lvalue.base(), chain));
            store(pointer, converted.id());
            return;
        }
        int pointer = chainPointer(lvalue);
        Value old = load(lvalue.target(), pointer, Layout.NONE);
        int size = Type.size(lvalue.target());
        int[] selection = new int[size];
        for (int i = 0; i < size; i++) {
            selection[i] = i;
        }
        for (int i = 0; i < lvalue.swizzle().length; i++) {
            selection[lvalue.swizzle()[i]] = size + i;
        }
        Value merged = op(Op.VECTOR_SHUFFLE, lvalue.target(), Builder.prepend(old.id(),
                Builder.prepend(converted.id(), selection)));
        store(pointer, merged.id());
    }

    // ---- expressions

    Value rvalue(Expr expr) {
        return switch (expr) {
            case Literal literal -> literal(literal);
            case Name name -> asValue(nameRef(name));
            case Index index -> asValue(indexRef(index));
            case Field field -> asValue(fieldRef(field));
            case Binary binary -> binary(binary);
            case Unary unary -> unary(unary);
            case Assign assign -> assign(assign);
            case Ternary ternary -> ternary(ternary);
            case Sequence sequence -> {
                for (int i = 0; i < sequence.parts().size() - 1; i++) {
                    discardValue(sequence.parts().get(i));
                }
                yield rvalue(sequence.parts().getLast());
            }
            case Call call -> call.type() != null ? constructor(call) : callValue(call);
            case Length length -> length(length);
        };
    }

    private Value asValue(Object ref) {
        return ref instanceof LValue lvalue ? loadRef(lvalue) : (Value) ref;
    }

    private Value literal(Literal literal) {
        return switch (literal.kind()) {
            case BOOL -> constant(Type.BOOL, new boolean[] {(Boolean) literal.value()});
            case INT -> constant(Type.INT, new int[] {(Integer) literal.value()});
            case UINT -> constant(Type.UINT, new int[] {(Integer) literal.value()});
            case FLOAT -> constant(Type.FLOAT, new double[] {(Float) literal.value()});
            case DOUBLE -> constant(Type.DOUBLE, new double[] {(Double) literal.value()});
        };
    }

    private Value length(Length length) {
        Object base = ref(length.base());
        Type type = base instanceof LValue lvalue ? lvalue.type() : ((Value) base).type();
        int count = switch (type) {
            case Array array -> array.length();
            case Vector vector -> vector.size();
            case Matrix matrix -> matrix.columns();
            default -> throw new GlslException(length.at(), "'length' : needs an array");
        };
        if (count > 0) {
            return intConstant(count);
        }
        LValue lvalue = (LValue) base;
        if (lvalue.chain().length != 1) {
            throw new GlslException(length.at(),
                    "'length' : unsized array must end a buffer block");
        }
        Value unsigned = op(Op.ARRAY_LENGTH, Type.UINT, lvalue.base(),
                intValues.get(lvalue.chain()[0]));
        return op(Op.BITCAST, Type.INT, unsigned.id());
    }

    private Value assign(Assign assign) {
        Object target = ref(assign.target());
        if (!(target instanceof LValue lvalue)) {
            throw new GlslException(assign.at(), "'" + assign.at().text() + "' : l-value required");
        }
        Value value;
        if (assign.at().text().equals("=")) {
            value = rvalue(assign.value());
        } else {
            String op = assign.at().text().substring(0, assign.at().text().length() - 1);
            value = arithmetic(op, loadRef(lvalue), rvalue(assign.value()), assign.at());
        }
        Value converted = convert(value, lvalue.type(), assign.at());
        storeRef(lvalue, converted, assign.at());
        return converted;
    }

    private Value unary(Unary unary) {
        String op = unary.at().text();
        if (op.equals("++") || op.equals("--")) {
            Object target = ref(unary.operand());
            if (!(target instanceof LValue lvalue) || !Type.numeric(lvalue.type())) {
                throw new GlslException(unary.at(), "'" + op + "' : l-value required");
            }
            Value old = loadRef(lvalue);
            Value one = floatConstant(old.type(), 1);
            Value updated = arithmetic(op.equals("++") ? "+" : "-", old, one, unary.at());
            storeRef(lvalue, updated, unary.at());
            return unary.postfix() ? old : updated;
        }
        Value operand = rvalue(unary.operand());
        Type type = operand.type();
        switch (op) {
            case "+" -> {
                if (!Type.numeric(type)) {
                    throw wrongOperand(unary.at(), type);
                }
                return operand;
            }
            case "-" -> {
                if (!Type.numeric(type)) {
                    throw wrongOperand(unary.at(), type);
                }
                if (operand.constant() != null) {
                    return constant(type, Fold.negate(operand.constant(), Type.scalar(type)));
                }
                if (type instanceof Matrix matrix) {
                    return perColumn(matrix,
                            column -> op(Op.F_NEGATE, matrix.column(), column.id()), operand);
                }
                return op(Type.floating(type) ? Op.F_NEGATE : Op.S_NEGATE, type, operand.id());
            }
            case "!" -> {
                if (type != Type.BOOL) {
                    throw wrongOperand(unary.at(), type);
                }
                if (operand.constant() != null) {
                    return constant(type, Fold.not(operand.constant()));
                }
                return op(Op.LOGICAL_NOT, type, operand.id());
            }
            default -> {
                if (!Type.integral(type)) {
                    throw wrongOperand(unary.at(), type);
                }
                if (operand.constant() != null) {
                    return constant(type, Fold.not(operand.constant()));
                }
                return op(Op.NOT, type, operand.id());
            }
        }
    }

    private static GlslException wrongOperand(Token at, Type type) {
        return new GlslException(at, "'" + at.text() + "' : wrong operand type, no operation '"
                + at.text() + "' exists that takes an operand of type " + Type.name(type));
    }

    interface ColumnOp {
        Value apply(Value column);
    }

    Value perColumn(Matrix result, ColumnOp op, Value value) {
        Matrix source = (Matrix) value.type();
        int[] columns = new int[source.columns()];
        for (int c = 0; c < columns.length; c++) {
            columns[c] = op.apply(op(Op.COMPOSITE_EXTRACT, source.column(), value.id(), c)).id();
        }
        return op(Op.COMPOSITE_CONSTRUCT, result, columns);
    }

    private Value binary(Binary binary) {
        String op = binary.at().text();
        if (op.equals("&&") || op.equals("||")) {
            return logical(binary, op);
        }
        Value left = rvalue(binary.left());
        Value right = rvalue(binary.right());
        return switch (op) {
            case "==", "!=" -> equality(op, left, right, binary.at());
            case "<", ">", "<=", ">=" -> comparison(op, left, right, binary.at());
            case "^^" -> {
                if (left.type() != Type.BOOL || right.type() != Type.BOOL) {
                    throw incompatible(binary.at(), left, right);
                }
                if (left.constant() != null && right.constant() != null) {
                    yield constant(Type.BOOL, Fold.binary("^^", left.constant(), right.constant(),
                            Scalar.BOOL));
                }
                yield op(Op.LOGICAL_NOT_EQUAL, Type.BOOL, left.id(), right.id());
            }
            default -> arithmetic(op, left, right, binary.at());
        };
    }

    private Value logical(Binary binary, String op) {
        Value left = condition(binary.left());
        boolean and = op.equals("&&");
        if (left.constant() instanceof boolean[] known) {
            if (known[0] != and) {
                return left;
            }
            return condition(binary.right());
        }
        if (Purity.pure(binary.right())) {
            Value right = condition(binary.right());
            return op(and ? Op.LOGICAL_AND : Op.LOGICAL_OR, Type.BOOL, left.id(), right.id());
        }
        int result = local(Type.BOOL, null);
        store(result, left.id());
        int evaluate = spv.id();
        int merge = spv.id();
        emitVoid(Op.SELECTION_MERGE, merge, 0);
        emitVoid(Op.BRANCH_CONDITIONAL, left.id(), and ? evaluate : merge, and ? merge : evaluate);
        label(evaluate);
        Value right = condition(binary.right());
        store(result, right.id());
        branch(merge);
        label(merge);
        return load(Type.BOOL, result, Layout.NONE);
    }

    private static GlslException incompatible(Token at, Value left, Value right) {
        return new GlslException(at, "'" + at.text()
                + "' : wrong operand types: no operation '" + at.text()
                + "' exists that takes a left-hand operand of type '" + Type.name(left.type())
                + "' and a right operand of type '" + Type.name(right.type())
                + "' (or there is no acceptable conversion)");
    }

    // converts both sides to a common scalar kind
    private Value[] balance(Value left, Value right, Token at) {
        Scalar a = Type.scalar(left.type());
        Scalar b = Type.scalar(right.type());
        if (a == null || b == null) {
            if (left.type().equals(right.type())) {
                return new Value[] {left, right};
            }
            throw incompatible(at, left, right);
        }
        if (a == b) {
            return new Value[] {left, right};
        }
        if (canConvert(a, b)) {
            return new Value[] {convertScalar(left, b), right};
        }
        if (canConvert(b, a)) {
            return new Value[] {left, convertScalar(right, a)};
        }
        throw incompatible(at, left, right);
    }

    boolean canConvert(Scalar from, Scalar to) {
        return from == to || switch (to) {
            case UINT -> from == Scalar.INT && version >= 400;
            case FLOAT -> from == Scalar.INT || from == Scalar.UINT;
            case DOUBLE -> from == Scalar.INT || from == Scalar.UINT || from == Scalar.FLOAT;
            default -> false;
        };
    }

    boolean canConvert(Type from, Type to) {
        if (from.equals(to)) {
            return true;
        }
        Scalar a = Type.scalar(from);
        Scalar b = Type.scalar(to);
        return a != null && b != null && Type.withScalar(from, b).equals(to) && canConvert(a, b);
    }

    // implicit conversion for assignment, arguments and returns
    Value convert(Value value, Type to, Token at) {
        if (value.type().equals(to)) {
            return value;
        }
        if (canConvert(value.type(), to)) {
            return convertScalar(value, Type.scalar(to));
        }
        throw new GlslException(at, "'" + at.text() + "' : cannot convert from '"
                + Type.name(value.type()) + "' to '" + Type.name(to) + "'");
    }

    // explicit or implicit change of component kind, same shape
    Value convertScalar(Value value, Scalar to) {
        Scalar from = Type.scalar(value.type());
        Type result = Type.withScalar(value.type(), to);
        if (from == to) {
            return value;
        }
        if (value.constant() != null) {
            return constant(result, Fold.convertFrom(value.constant(), from, to));
        }
        if (value.type() instanceof Matrix) {
            return perColumn((Matrix) result, column -> convertScalar(column, to), value);
        }
        int id = value.id();
        return switch (to) {
            case BOOL -> {
                Value zero = floatConstant(value.type(), 0);
                int compare = Type.floating(value.type()) ? Op.F_UNORD_NOT_EQUAL : Op.I_NOT_EQUAL;
                yield op(compare, result, id, zero.id());
            }
            case FLOAT, DOUBLE -> switch (from) {
                case INT -> op(Op.CONVERT_S_TO_F, result, id);
                case UINT -> op(Op.CONVERT_U_TO_F, result, id);
                case BOOL -> select(value, floatConstant(result, 1), floatConstant(result, 0));
                default -> op(Op.F_CONVERT, result, id);
            };
            case INT -> switch (from) {
                case UINT -> op(Op.BITCAST, result, id);
                case BOOL -> select(value, floatConstant(result, 1), floatConstant(result, 0));
                default -> op(Op.CONVERT_F_TO_S, result, id);
            };
            case UINT -> switch (from) {
                case INT -> op(Op.BITCAST, result, id);
                case BOOL -> select(value, floatConstant(result, 1), floatConstant(result, 0));
                default -> op(Op.CONVERT_F_TO_U, result, id);
            };
        };
    }

    Value select(Value condition, Value whenTrue, Value whenFalse) {
        return op(Op.SELECT, whenTrue.type(), condition.id(), whenTrue.id(), whenFalse.id());
    }

    // a scalar repeated to fill a vector
    Value splat(Value scalar, Type vector) {
        int size = Type.size(vector);
        if (size == 1 || scalar.type().equals(vector)) {
            return scalar;
        }
        if (scalar.constant() != null) {
            return constant(vector, Fold.splat(scalar.constant(), size));
        }
        int[] parts = new int[size];
        Arrays.fill(parts, scalar.id());
        return op(Op.COMPOSITE_CONSTRUCT, vector, parts);
    }

    private Value equality(String op, Value left, Value right, Token at) {
        Value[] both = balance(left, right, at);
        left = both[0];
        right = both[1];
        if (!left.type().equals(right.type()) || Type.opaque(left.type())) {
            throw incompatible(at, left, right);
        }
        Value equal = equal(left, right);
        if (op.equals("==")) {
            return equal;
        }
        if (equal.constant() != null) {
            return constant(Type.BOOL, Fold.not(equal.constant()));
        }
        return op(Op.LOGICAL_NOT, Type.BOOL, equal.id());
    }

    // whole-value equality as one bool
    private Value equal(Value left, Value right) {
        Type type = left.type();
        if (Type.scalar(type) != null && left.constant() != null && right.constant() != null) {
            Object components = Fold.binary("==", left.constant(), right.constant(),
                    Type.scalar(type));
            return constant(Type.BOOL, new boolean[] {Fold.allTrue(components)});
        }
        switch (type) {
            case Basic basic -> {
                return op(compareOp("==", basic.scalar()), Type.BOOL, left.id(), right.id());
            }
            case Vector vector -> {
                Type bools = Type.of(Scalar.BOOL, vector.size());
                Value each = op(compareOp("==", vector.scalar()), bools, left.id(), right.id());
                return op(Op.ALL, Type.BOOL, each.id());
            }
            default -> {
                int parts = switch (type) {
                    case Matrix matrix -> matrix.columns();
                    case Array array -> array.length();
                    case Struct struct -> struct.members.size();
                    default -> 0;
                };
                Value all = null;
                for (int i = 0; i < parts; i++) {
                    Type part = switch (type) {
                        case Matrix matrix -> matrix.column();
                        case Array array -> array.element();
                        default -> ((Struct) type).members.get(i).type();
                    };
                    Value same = equal(op(Op.COMPOSITE_EXTRACT, part, left.id(), i),
                            op(Op.COMPOSITE_EXTRACT, part, right.id(), i));
                    all = all == null ? same : op(Op.LOGICAL_AND, Type.BOOL, all.id(), same.id());
                }
                return all;
            }
        }
    }

    static int compareOp(String op, Scalar scalar) {
        boolean floating = scalar == Scalar.FLOAT || scalar == Scalar.DOUBLE;
        boolean unsigned = scalar == Scalar.UINT;
        if (scalar == Scalar.BOOL) {
            return op.equals("==") ? Op.LOGICAL_EQUAL : Op.LOGICAL_NOT_EQUAL;
        }
        return switch (op) {
            case "==" -> floating ? Op.F_ORD_EQUAL : Op.I_EQUAL;
            case "!=" -> floating ? Op.F_UNORD_NOT_EQUAL : Op.I_NOT_EQUAL;
            case "<" -> floating ? Op.F_ORD_LESS_THAN : unsigned ? Op.U_LESS_THAN : Op.S_LESS_THAN;
            case ">" -> floating ? Op.F_ORD_GREATER_THAN
                    : unsigned ? Op.U_GREATER_THAN : Op.S_GREATER_THAN;
            case "<=" -> floating ? Op.F_ORD_LESS_THAN_EQUAL
                    : unsigned ? Op.U_LESS_THAN_EQUAL : Op.S_LESS_THAN_EQUAL;
            default -> floating ? Op.F_ORD_GREATER_THAN_EQUAL
                    : unsigned ? Op.U_GREATER_THAN_EQUAL : Op.S_GREATER_THAN_EQUAL;
        };
    }

    private Value comparison(String op, Value left, Value right, Token at) {
        if (!(left.type() instanceof Basic) || !(right.type() instanceof Basic)
                || !Type.numeric(left.type()) || !Type.numeric(right.type())) {
            throw incompatible(at, left, right);
        }
        Value[] both = balance(left, right, at);
        Scalar scalar = Type.scalar(both[0].type());
        if (both[0].constant() != null && both[1].constant() != null) {
            return constant(Type.BOOL, Fold.binary(op, both[0].constant(), both[1].constant(),
                    scalar));
        }
        return op(compareOp(op, scalar), Type.BOOL, both[0].id(), both[1].id());
    }

    Value arithmetic(String op, Value left, Value right, Token at) {
        if (!Type.numeric(left.type()) || !Type.numeric(right.type())) {
            throw incompatible(at, left, right);
        }
        Value[] both = balance(left, right, at);
        left = both[0];
        right = both[1];
        Scalar scalar = Type.scalar(left.type());
        boolean floating = scalar == Scalar.FLOAT || scalar == Scalar.DOUBLE;
        boolean bitwise = switch (op) {
            case "%", "&", "|", "^", "<<", ">>" -> true;
            default -> false;
        };
        if (bitwise && floating) {
            throw incompatible(at, left, right);
        }
        if (op.equals("<<") || op.equals(">>")) {
            return shift(op, left, right, at);
        }
        if (op.equals("*") && (left.type() instanceof Matrix || right.type() instanceof Matrix)) {
            return Linear.multiply(this, left, right, at);
        }
        Type result = left.type();
        if (left.type() instanceof Matrix || right.type() instanceof Matrix) {
            return Linear.componentWise(this, op, left, right, at);
        }
        int leftSize = Type.size(left.type());
        int rightSize = Type.size(right.type());
        if (leftSize != rightSize) {
            if (leftSize != 1 && rightSize != 1) {
                throw incompatible(at, left, right);
            }
            result = leftSize > rightSize ? left.type() : right.type();
            if (op.equals("*") && floating) {
                Value vector = leftSize > rightSize ? left : right;
                Value scale = leftSize > rightSize ? right : left;
                if (vector.constant() == null || scale.constant() == null) {
                    return op(Op.VECTOR_TIMES_SCALAR, result, vector.id(), scale.id());
                }
            }
            left = splat(left, result);
            right = splat(right, result);
        }
        if (left.constant() != null && right.constant() != null) {
            Object folded = Fold.binary(op, left.constant(), right.constant(), scalar);
            if (folded != null) {
                return constant(result, folded);
            }
        }
        boolean unsigned = scalar == Scalar.UINT;
        int opcode = switch (op) {
            case "+" -> floating ? Op.F_ADD : Op.I_ADD;
            case "-" -> floating ? Op.F_SUB : Op.I_SUB;
            case "*" -> floating ? Op.F_MUL : Op.I_MUL;
            case "/" -> floating ? Op.F_DIV : unsigned ? Op.U_DIV : Op.S_DIV;
            case "%" -> unsigned ? Op.U_MOD : Op.S_MOD;
            case "&" -> Op.BITWISE_AND;
            case "|" -> Op.BITWISE_OR;
            case "^" -> Op.BITWISE_XOR;
            default -> throw new GlslException(at, "'" + op + "' : unknown operator");
        };
        return op(opcode, result, left.id(), right.id());
    }

    private Value shift(String op, Value left, Value right, Token at) {
        int leftSize = Type.size(left.type());
        int rightSize = Type.size(right.type());
        if (rightSize != 1 && rightSize != leftSize) {
            throw incompatible(at, left, right);
        }
        if (rightSize == 1 && leftSize > 1) {
            right = splat(right, Type.withScalar(left.type(), Type.scalar(right.type())));
        }
        if (left.constant() != null && right.constant() != null) {
            return constant(left.type(), Fold.binary(op, left.constant(), right.constant(),
                    Type.scalar(left.type())));
        }
        int opcode = op.equals("<<") ? Op.SHIFT_LEFT_LOGICAL
                : Type.scalar(left.type()) == Scalar.UINT ? Op.SHIFT_RIGHT_LOGICAL
                        : Op.SHIFT_RIGHT_ARITHMETIC;
        return op(opcode, left.type(), left.id(), right.id());
    }

    private Value ternary(Ternary ternary) {
        Value condition = condition(ternary.condition());
        if (condition.constant() instanceof boolean[] known) {
            return rvalue(known[0] ? ternary.whenTrue() : ternary.whenFalse());
        }
        if (Purity.pure(ternary.whenTrue()) && Purity.pure(ternary.whenFalse())) {
            Value[] both = balance(rvalue(ternary.whenTrue()), rvalue(ternary.whenFalse()),
                    ternary.at());
            if (!both[0].type().equals(both[1].type())) {
                throw incompatible(ternary.at(), both[0], both[1]);
            }
            Type type = both[0].type();
            if (type instanceof Basic || type instanceof Vector) {
                Value test = Type.size(type) > 1 ? splat(condition, Type.of(Scalar.BOOL,
                        Type.size(type))) : condition;
                return select(test, both[0], both[1]);
            }
        }
        int whenTrue = spv.id();
        int whenFalse = spv.id();
        int merge = spv.id();
        emitVoid(Op.SELECTION_MERGE, merge, 0);
        emitVoid(Op.BRANCH_CONDITIONAL, condition.id(), whenTrue, whenFalse);
        label(whenTrue);
        Value first = rvalue(ternary.whenTrue());
        int resultVar = local(first.type(), null);
        store(resultVar, first.id());
        branch(merge);
        label(whenFalse);
        Value second = convert(rvalue(ternary.whenFalse()), first.type(), ternary.at());
        store(resultVar, second.id());
        branch(merge);
        label(merge);
        return load(first.type(), resultVar, Layout.NONE);
    }

    // ---- calls

    private Value callValue(Call call) {
        String name = call.at().text();
        List<Fn> candidates = functions.get(name);
        if (candidates == null) {
            if (Builtins.isBuiltin(name)) {
                return builtins.call(call.at(), call.arguments());
            }
            if (structs.containsKey(name)) {
                return constructor(new Call(call.at(), new TypeSpec(call.at(), name, null,
                        List.of()), call.arguments()));
            }
            throw new GlslException(call.at(), "'" + name
                    + "' : no matching overloaded function found");
        }
        List<Object> arguments = new ArrayList<>();
        List<Type> types = new ArrayList<>();
        for (Expr argument : call.arguments()) {
            Object ref = ref(argument);
            arguments.add(ref);
            types.add(ref instanceof LValue lvalue ? lvalue.type() : ((Value) ref).type());
        }
        Fn target = overload(call.at(), candidates, types);
        if (fn != null) {
            fn.calls.add(target);
        }
        int[] operands = new int[arguments.size()];
        List<Runnable> writeBacks = new ArrayList<>();
        for (int i = 0; i < operands.length; i++) {
            Object argument = arguments.get(i);
            Type type = target.params.get(i);
            String direction = target.directions.get(i);
            Token at = call.arguments().get(i).at();
            if (Type.opaque(type)) {
                if (!(argument instanceof LValue lvalue)) {
                    throw new GlslException(at, "'" + name
                            + "' : opaque argument must be a variable");
                }
                operands[i] = chainPointer(lvalue);
            } else if (direction.equals("in")) {
                operands[i] = convert(asValue(argument), type, at).id();
            } else {
                if (!(argument instanceof LValue lvalue) || !lvalue.writable()) {
                    throw new GlslException(at, "'" + name + "' : out argument must be an l-value");
                }
                int temporary = local(type, null);
                if (direction.equals("inout")) {
                    store(temporary, convert(loadRef(lvalue), type, at).id());
                }
                operands[i] = temporary;
                writeBacks.add(() -> storeRef(lvalue, load(type, temporary, Layout.NONE), at));
            }
        }
        Value result = op(Op.FUNCTION_CALL, target.result, Builder.prepend(target.id, operands));
        for (Runnable writeBack : writeBacks) {
            writeBack.run();
        }
        return result;
    }

    private Fn overload(Token at, List<Fn> candidates, List<Type> types) {
        Fn best = null;
        int bestConversions = Integer.MAX_VALUE;
        boolean tie = false;
        for (Fn candidate : candidates) {
            if (candidate.params.size() != types.size()) {
                continue;
            }
            int conversions = 0;
            boolean fits = true;
            for (int i = 0; i < types.size() && fits; i++) {
                Type param = candidate.params.get(i);
                if (types.get(i).equals(param)) {
                    continue;
                }
                boolean in = candidate.directions.get(i).equals("in");
                fits = in ? canConvert(types.get(i), param) : canConvert(param, types.get(i));
                conversions++;
            }
            if (!fits) {
                continue;
            }
            if (conversions < bestConversions) {
                best = candidate;
                bestConversions = conversions;
                tie = false;
            } else if (conversions == bestConversions) {
                tie = true;
            }
        }
        if (best == null) {
            throw new GlslException(at, "'" + at.text()
                    + "' : no matching overloaded function found");
        }
        if (tie) {
            throw new GlslException(at, "'" + at.text() + "' : ambiguous function call");
        }
        return best;
    }

    private Value constructor(Call call) {
        Type type = resolve(call.type(), List.of());
        List<Value> arguments = new ArrayList<>();
        for (Expr argument : call.arguments()) {
            arguments.add(rvalue(argument));
        }
        if (type instanceof Array array && array.length() == 0) {
            type = new Array(array.element(), arguments.size());
        }
        return Construct.build(this, type, arguments, call.at());
    }

    Words code() {
        return code;
    }
}
