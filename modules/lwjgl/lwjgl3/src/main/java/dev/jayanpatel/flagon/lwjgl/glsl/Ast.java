package dev.jayanpatel.flagon.lwjgl.glsl;

import java.util.List;
import java.util.Map;

final class Ast {
    private Ast() {
    }

    // storage: in, out, uniform, buffer, const, shared or null
    // direction: in, out or inout for parameters
    record Qualifiers(Token at, String storage, Map<String, Expr> layout, String interpolation,
            boolean centroid, boolean invariant, boolean readonly, boolean writeonly,
            String direction) {
        static Qualifiers none(Token at) {
            return new Qualifiers(at, null, Map.of(), null, false, false, false, false, null);
        }

        boolean is(String value) {
            return value.equals(storage);
        }
    }

    // a null entry in arrays is an unsized dimension
    record TypeSpec(Token at, String name, Struct struct, List<Expr> arrays) {
    }

    record Member(Qualifiers qualifiers, TypeSpec type, Token name, List<Expr> arrays) {
    }

    record Struct(Token name, List<Member> members) {
    }

    record Declarator(Token name, List<Expr> arrays, Expr init) {
    }

    record Param(Qualifiers qualifiers, TypeSpec type, Token name, List<Expr> arrays) {
    }

    sealed interface Decl {
    }

    record Variables(Qualifiers qualifiers, TypeSpec type, List<Declarator> declarators)
            implements Decl {
    }

    record Block(Qualifiers qualifiers, Token name, List<Member> members, Token instance,
            List<Expr> arrays) implements Decl {
    }

    record Function(Token at, TypeSpec result, Token name, List<Param> params, Compound body)
            implements Decl {
    }

    // layout(...) in; and invariant gl_Position;
    record Qualifier(Qualifiers qualifiers, List<Token> names) implements Decl {
    }

    sealed interface Stmt {
    }

    record Compound(Token at, List<Stmt> statements, boolean scoped) implements Stmt {
    }

    record Declaration(Variables variables) implements Stmt {
    }

    record ExprStmt(Expr expr) implements Stmt {
    }

    record If(Token at, Expr condition, Stmt then, Stmt otherwise) implements Stmt {
    }

    record For(Token at, Stmt init, Expr condition, Expr step, Stmt body) implements Stmt {
    }

    record While(Token at, Expr condition, Stmt body) implements Stmt {
    }

    record DoWhile(Token at, Stmt body, Expr condition) implements Stmt {
    }

    record Switch(Token at, Expr selector, List<Stmt> body) implements Stmt {
    }

    // value is null for default
    record Case(Token at, Expr value) implements Stmt {
    }

    record Jump(Token at) implements Stmt {
    }

    record Return(Token at, Expr value) implements Stmt {
    }

    sealed interface Expr {
        Token at();
    }

    record Literal(Token at, Scalar kind, Object value) implements Expr {
    }

    record Name(Token at) implements Expr {
    }

    record Binary(Token at, Expr left, Expr right) implements Expr {
    }

    record Unary(Token at, Expr operand, boolean postfix) implements Expr {
    }

    record Assign(Token at, Expr target, Expr value) implements Expr {
    }

    record Ternary(Token at, Expr condition, Expr whenTrue, Expr whenFalse) implements Expr {
    }

    record Sequence(Token at, List<Expr> parts) implements Expr {
    }

    record Index(Token at, Expr base, Expr index) implements Expr {
    }

    record Field(Token at, Expr base, Token name) implements Expr {
    }

    // constructor when type is set, else a call of name
    record Call(Token at, TypeSpec type, List<Expr> arguments) implements Expr {
    }

    // x.length()
    record Length(Token at, Expr base) implements Expr {
    }

    enum Scalar { BOOL, INT, UINT, FLOAT, DOUBLE }
}
