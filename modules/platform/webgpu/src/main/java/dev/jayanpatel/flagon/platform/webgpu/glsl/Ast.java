package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.ArrayList;
import java.util.List;

// the checked syntax tree of one glsl es shader
public final class Ast {
    private Ast() {
    }

    public abstract static class Node {
        public final int line;

        Node(int line) {
            this.line = line;
        }
    }

    // storage qualifiers
    public static final int LOCAL = 0;
    public static final int CONST = 1;
    public static final int IN = 2;
    public static final int OUT = 3;
    public static final int UNIFORM = 4;
    public static final int PARAMETER = 5;
    // built-in variables with no declaration
    public static final int BUILTIN = 6;

    // parameter directions
    public static final int DIRECTION_IN = 0;
    public static final int DIRECTION_OUT = 1;
    public static final int DIRECTION_INOUT = 2;

    // interpolation
    public static final int SMOOTH = 0;
    public static final int FLAT = 1;
    public static final int CENTROID = 2;

    public static final class Variable {
        public final String name;
        public final Type type;
        public final int storage;
        public int direction = DIRECTION_IN;
        public int interpolation = SMOOTH;
        public boolean invariant;
        public boolean readOnly;
        // matrices in a uniform block stored by rows
        public boolean rowMajor;
        public int location = -1;
        public boolean global;
        // set for members of a uniform block
        public Block block;
        // a folded constant value, for const variables with constant initializers
        public double[] constant;
        // the wgsl name, set by the writer
        public String wgsl;
        public boolean used;
        public boolean written;

        public Variable(String name, Type type, int storage) {
            this.name = name;
            this.type = type;
            this.storage = storage;
        }
    }

    // a uniform block
    public static final class Block {
        public final String name;
        public final String instance;
        // 0 when the block is not an array
        public final int arraySize;
        public final List<Variable> members = new ArrayList<>();
        public boolean rowMajor;
        public int binding = -1;
        public boolean used;

        Block(String name, String instance, int arraySize) {
            this.name = name;
            this.instance = instance;
            this.arraySize = arraySize;
        }
    }

    public static final class Function {
        public final String name;
        public final Type result;
        public final List<Variable> parameters;
        public Statement.Compound body;
        public String wgsl;
        public boolean used;
        // calls from this function, filled while checking
        public final List<Function> calls = new ArrayList<>();
        public final int line;

        Function(String name, Type result, List<Variable> parameters, int line) {
            this.name = name;
            this.result = result;
            this.parameters = parameters;
            this.line = line;
        }

        public boolean hasOutputs() {
            for (Variable parameter : parameters) {
                if (parameter.direction != DIRECTION_IN) {
                    return true;
                }
            }
            return false;
        }

        String signature() {
            StringBuilder out = new StringBuilder(name).append('(');
            for (int index = 0; index < parameters.size(); index++) {
                out.append(index == 0 ? "" : ",").append(parameters.get(index).type.glsl());
            }
            return out.append(')').toString();
        }
    }

    // a global declaration in source order
    public static final class Global {
        public final Variable variable;
        public final Expression initializer;
        public final Function function;
        public final Type struct;

        Global(Variable variable, Expression initializer, Function function, Type struct) {
            this.variable = variable;
            this.initializer = initializer;
            this.function = function;
            this.struct = struct;
        }
    }

    public static final class Shader {
        public final boolean vertex;
        public final int version;
        public final List<Global> globals = new ArrayList<>();
        public final List<Block> blocks = new ArrayList<>();
        public final List<Variable> builtins = new ArrayList<>();
        // every struct type, local ones included
        public final List<Type> structs = new ArrayList<>();
        public Function main;

        Shader(boolean vertex, int version) {
            this.vertex = vertex;
            this.version = version;
        }

        public Variable builtin(String name) {
            for (Variable variable : builtins) {
                if (variable.name.equals(name)) {
                    return variable;
                }
            }
            return null;
        }
    }

    public abstract static class Expression extends Node {
        public Type type;
        // folded value, one entry per scalar component, or null
        public double[] constant;

        Expression(int line) {
            super(line);
        }
    }

    public static final class Literal extends Expression {
        Literal(int line, Type type, double value) {
            super(line);
            this.type = type;
            this.constant = new double[] {value};
        }
    }

    public static final class Name extends Expression {
        public final Variable variable;

        Name(int line, Variable variable) {
            super(line);
            this.variable = variable;
            this.type = variable.type;
            this.constant = variable.constant;
        }
    }

    public static final class Binary extends Expression {
        public final String operator;
        public final Expression left;
        public final Expression right;

        Binary(int line, String operator, Expression left, Expression right) {
            super(line);
            this.operator = operator;
            this.left = left;
            this.right = right;
        }
    }

    // prefix operators keep their text; postfix ones are "post++" and "post--"
    public static final class Unary extends Expression {
        public final String operator;
        public final Expression operand;

        Unary(int line, String operator, Expression operand) {
            super(line);
            this.operator = operator;
            this.operand = operand;
        }
    }

    public static final class Assignment extends Expression {
        public final String operator;
        public final Expression target;
        public final Expression value;

        Assignment(int line, String operator, Expression target, Expression value) {
            super(line);
            this.operator = operator;
            this.target = target;
            this.value = value;
        }
    }

    public static final class Conditional extends Expression {
        public final Expression condition;
        public final Expression whenTrue;
        public final Expression whenFalse;

        Conditional(int line, Expression condition, Expression whenTrue, Expression whenFalse) {
            super(line);
            this.condition = condition;
            this.whenTrue = whenTrue;
            this.whenFalse = whenFalse;
        }
    }

    public static final class Sequence extends Expression {
        public final Expression first;
        public final Expression second;

        Sequence(int line, Expression first, Expression second) {
            super(line);
            this.first = first;
            this.second = second;
        }
    }

    // a user function call, a built-in call or a constructor
    public static final class Call extends Expression {
        public final String name;
        public final List<Expression> arguments;
        public Function function;
        // the constructed type, for constructors
        public Type constructs;

        Call(int line, String name, List<Expression> arguments) {
            super(line);
            this.name = name;
            this.arguments = arguments;
        }

        public boolean builtin() {
            return function == null && constructs == null;
        }
    }

    public static final class Index extends Expression {
        public final Expression base;
        public final Expression index;

        Index(int line, Expression base, Expression index) {
            super(line);
            this.base = base;
            this.index = index;
        }
    }

    // a struct field or a swizzle
    public static final class Member extends Expression {
        public final Expression base;
        public final String name;
        // swizzle components as 0..3, or null for a field
        public int[] swizzle;

        Member(int line, Expression base, String name) {
            super(line);
            this.base = base;
            this.name = name;
        }
    }

    public abstract static class Statement extends Node {
        Statement(int line) {
            super(line);
        }

        public static final class Compound extends Statement {
            public final List<Statement> statements = new ArrayList<>();

            Compound(int line) {
                super(line);
            }
        }

        public static final class Declaration extends Statement {
            public final List<Variable> variables = new ArrayList<>();
            public final List<Expression> initializers = new ArrayList<>();

            Declaration(int line) {
                super(line);
            }
        }

        public static final class Evaluate extends Statement {
            public final Expression expression;

            Evaluate(int line, Expression expression) {
                super(line);
                this.expression = expression;
            }
        }

        public static final class If extends Statement {
            public final Expression condition;
            public final Statement whenTrue;
            public final Statement whenFalse;

            If(int line, Expression condition, Statement whenTrue, Statement whenFalse) {
                super(line);
                this.condition = condition;
                this.whenTrue = whenTrue;
                this.whenFalse = whenFalse;
            }
        }

        // for, while and do-while; a condition may declare a variable
        public static final class Loop extends Statement {
            public final Statement init;
            public final Declaration conditionDeclaration;
            public final Expression condition;
            public final Expression step;
            public final Statement body;
            public final boolean testAfter;

            Loop(int line, Statement init, Declaration conditionDeclaration, Expression condition,
                 Expression step, Statement body, boolean testAfter) {
                super(line);
                this.init = init;
                this.conditionDeclaration = conditionDeclaration;
                this.condition = condition;
                this.step = step;
                this.body = body;
                this.testAfter = testAfter;
            }
        }

        public static final class Switch extends Statement {
            public final Expression selector;
            public final List<Statement> body;

            Switch(int line, Expression selector, List<Statement> body) {
                super(line);
                this.selector = selector;
                this.body = body;
            }
        }

        // a case label; value is null for default
        public static final class Case extends Statement {
            public final Expression value;

            Case(int line, Expression value) {
                super(line);
                this.value = value;
            }
        }

        // break, continue, discard and empty statements
        public static final class Jump extends Statement {
            public final String kind;

            Jump(int line, String kind) {
                super(line);
                this.kind = kind;
            }
        }

        public static final class Return extends Statement {
            public final Expression value;

            Return(int line, Expression value) {
                super(line);
                this.value = value;
            }
        }
    }
}
