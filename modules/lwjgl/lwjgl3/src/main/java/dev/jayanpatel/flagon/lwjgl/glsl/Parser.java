package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Assign;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Binary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Block;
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
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Function;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.If;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Index;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Jump;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Length;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Literal;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Member;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Name;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Param;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Qualifier;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Qualifiers;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Return;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Sequence;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Stmt;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Struct;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Switch;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Ternary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.TypeSpec;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Unary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Variables;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.While;
import dev.jayanpatel.flagon.lwjgl.glsl.Token.Kind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Parser {
    private static final Set<String> STORAGE = Set.of("const", "uniform", "buffer", "shared", "in",
            "out", "inout", "attribute", "varying");
    private static final Set<String> QUALIFIERS = Set.of("layout", "flat", "smooth",
            "noperspective", "centroid", "invariant", "precise", "highp", "mediump", "lowp",
            "readonly", "writeonly", "coherent", "volatile", "restrict", "sample", "patch");
    private static final String[][] BINARY = {
        {"||"}, {"^^"}, {"&&"}, {"|"}, {"^"}, {"&"}, {"==", "!="}, {"<", ">", "<=", ">="},
        {"<<", ">>"}, {"+", "-"}, {"*", "/", "%"},
    };
    private static final Set<String> ASSIGNMENTS = Set.of("=", "+=", "-=", "*=", "/=", "%=",
            "<<=", ">>=", "&=", "^=", "|=");

    private final List<Token> tokens;
    private final Set<String> structs = new HashSet<>();
    private int at;

    private Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    static List<Decl> parse(List<Token> tokens) {
        return new Parser(tokens).unit();
    }

    // ---- tokens

    private Token peek(int ahead) {
        int index = at + ahead;
        if (index < tokens.size()) {
            return tokens.get(index);
        }
        Token last = tokens.isEmpty() ? null : tokens.getLast();
        return new Token(Kind.END, "end of file", last == null ? "" : last.file(),
                last == null ? 1 : last.line(), true, false, false);
    }

    private Token next() {
        Token token = peek(0);
        at++;
        return token;
    }

    private boolean accept(String punctuation) {
        if (peek(0).is(punctuation)) {
            at++;
            return true;
        }
        return false;
    }

    private Token expect(String punctuation) {
        Token token = peek(0);
        if (!token.is(punctuation)) {
            throw new GlslException(token, "'" + token.text() + "' : syntax error, expected '"
                    + punctuation + "'");
        }
        at++;
        return token;
    }

    private Token identifier() {
        Token token = peek(0);
        if (token.kind() != Kind.IDENT || Types.isKeyword(token.text())) {
            throw new GlslException(token, "'" + token.text()
                    + "' : syntax error, expected a name");
        }
        at++;
        return token;
    }

    private boolean typeName(Token token) {
        return token.kind() == Kind.IDENT
                && (Types.isBuiltin(token.text()) || structs.contains(token.text())
                        || token.text().equals("struct"));
    }

    private boolean qualifier(Token token) {
        return token.kind() == Kind.IDENT
                && (STORAGE.contains(token.text()) || QUALIFIERS.contains(token.text()));
    }

    // ---- declarations

    private List<Decl> unit() {
        List<Decl> declarations = new ArrayList<>();
        while (peek(0).kind() != Kind.END) {
            if (accept(";")) {
                continue;
            }
            if (peek(0).ident("precision")) {
                skipPrecision();
                continue;
            }
            declarations.add(external());
        }
        return declarations;
    }

    private void skipPrecision() {
        while (!next().is(";")) {
            if (peek(0).kind() == Kind.END) {
                throw new GlslException(peek(0), "precision statement does not end");
            }
        }
    }

    private Decl external() {
        Qualifiers qualifiers = qualifiers(false);
        Token start = peek(0);
        if (qualifiers.storage() != null && !typeName(start) && start.kind() == Kind.IDENT
                && peek(1).is("{")) {
            return block(qualifiers);
        }
        if (start.is(";") || start.kind() == Kind.IDENT && !typeName(start)
                && (peek(1).is(";") || peek(1).is(","))) {
            List<Token> names = new ArrayList<>();
            while (!accept(";")) {
                names.add(identifier());
                accept(",");
            }
            return new Qualifier(qualifiers, names);
        }
        TypeSpec type = type();
        if (peek(0).kind() == Kind.IDENT && peek(1).is("(")) {
            return function(type);
        }
        return variables(qualifiers, type);
    }

    private Function function(TypeSpec result) {
        Token name = identifier();
        expect("(");
        List<Param> params = new ArrayList<>();
        if (peek(0).ident("void") && peek(1).is(")")) {
            next();
        }
        while (!accept(")")) {
            Qualifiers qualifiers = qualifiers(true);
            TypeSpec type = type();
            Token paramName = peek(0).kind() == Kind.IDENT && !Types.isKeyword(peek(0).text())
                    ? next() : null;
            List<Expr> arrays = paramName != null ? arrays() : List.of();
            params.add(new Param(qualifiers, type, paramName, arrays));
            if (!peek(0).is(")")) {
                expect(",");
            }
        }
        Compound body = accept(";") ? null : compound(false);
        return new Function(name, result, name, params, body);
    }

    private Block block(Qualifiers qualifiers) {
        Token name = next();
        expect("{");
        List<Member> members = members();
        Token instance = null;
        List<Expr> arrays = List.of();
        if (peek(0).kind() == Kind.IDENT) {
            instance = identifier();
            arrays = arrays();
        }
        expect(";");
        return new Block(qualifiers, name, members, instance, arrays);
    }

    private List<Member> members() {
        List<Member> members = new ArrayList<>();
        while (!accept("}")) {
            Qualifiers qualifiers = qualifiers(false);
            TypeSpec type = type();
            do {
                Token name = identifier();
                members.add(new Member(qualifiers, type, name, arrays()));
            } while (accept(","));
            expect(";");
        }
        return members;
    }

    private Variables variables(Qualifiers qualifiers, TypeSpec type) {
        List<Declarator> declarators = new ArrayList<>();
        if (!accept(";")) {
            do {
                Token name = identifier();
                List<Expr> arrays = arrays();
                Expr init = accept("=") ? assignment() : null;
                declarators.add(new Declarator(name, arrays, init));
            } while (accept(","));
            expect(";");
        }
        return new Variables(qualifiers, type, declarators);
    }

    private Qualifiers qualifiers(boolean parameter) {
        Token first = peek(0);
        String storage = null;
        String direction = null;
        String interpolation = null;
        Map<String, Expr> layout = new LinkedHashMap<>();
        boolean centroid = false;
        boolean invariant = false;
        boolean readonly = false;
        boolean writeonly = false;
        while (qualifier(peek(0))) {
            Token token = next();
            switch (token.text()) {
                case "layout" -> layout(layout);
                case "flat", "smooth", "noperspective" -> interpolation = token.text();
                case "centroid" -> centroid = true;
                case "invariant" -> invariant = true;
                case "readonly" -> readonly = true;
                case "writeonly" -> writeonly = true;
                case "in", "out", "inout" -> {
                    if (parameter) {
                        direction = token.text();
                    } else if (token.text().equals("inout")) {
                        throw new GlslException(token, "'inout' : only for parameters");
                    } else {
                        storage = token.text();
                    }
                }
                case "attribute" -> storage = "in";
                case "varying" -> storage = "varying";
                case "const", "uniform", "buffer", "shared" -> {
                    if (parameter && token.text().equals("const")) {
                        continue;
                    }
                    storage = token.text();
                }
                default -> {
                }
            }
        }
        return new Qualifiers(first, storage, layout, interpolation, centroid, invariant, readonly,
                writeonly, direction);
    }

    private void layout(Map<String, Expr> layout) {
        expect("(");
        do {
            Token id = next();
            if (id.kind() != Kind.IDENT) {
                throw new GlslException(id, "'" + id.text() + "' : bad layout qualifier");
            }
            layout.put(id.text(), accept("=") ? conditional() : null);
        } while (accept(","));
        expect(")");
    }

    private TypeSpec type() {
        Token token = peek(0);
        while (token.ident("highp") || token.ident("mediump") || token.ident("lowp")) {
            next();
            token = peek(0);
        }
        if (token.ident("struct")) {
            next();
            Token name = peek(0).kind() == Kind.IDENT ? identifier() : null;
            expect("{");
            Struct struct = new Struct(name != null ? name : token, members());
            if (name != null) {
                structs.add(name.text());
            }
            return new TypeSpec(token, name != null ? name.text() : null, struct, arrays());
        }
        if (!typeName(token)) {
            throw new GlslException(token, "'" + token.text()
                    + "' : syntax error, expected a type");
        }
        next();
        return new TypeSpec(token, token.text(), null, arrays());
    }

    private List<Expr> arrays() {
        if (!peek(0).is("[")) {
            return List.of();
        }
        List<Expr> arrays = new ArrayList<>();
        while (accept("[")) {
            arrays.add(accept("]") ? null : expressionThen("]"));
        }
        return arrays;
    }

    private Expr expressionThen(String close) {
        Expr expr = expression();
        expect(close);
        return expr;
    }

    // ---- statements

    private Compound compound(boolean scoped) {
        Token open = expect("{");
        List<Stmt> statements = new ArrayList<>();
        while (!accept("}")) {
            statements.add(statement());
        }
        return new Compound(open, statements, scoped);
    }

    private boolean declarationStart() {
        Token token = peek(0);
        if (qualifier(token) || token.ident("struct")) {
            return true;
        }
        if (!typeName(token)) {
            return false;
        }
        Token after = peek(1);
        if (after.kind() == Kind.IDENT) {
            return true;
        }
        if (!after.is("[")) {
            return false;
        }
        int depth = 0;
        for (int ahead = 1; ; ahead++) {
            Token look = peek(ahead);
            if (look.kind() == Kind.END) {
                return false;
            }
            if (look.is("[")) {
                depth++;
            } else if (look.is("]") && --depth == 0) {
                Token next = peek(ahead + 1);
                if (!next.is("[")) {
                    return next.kind() == Kind.IDENT;
                }
            }
        }
    }

    private Stmt statement() {
        Token token = peek(0);
        if (token.is("{")) {
            return compound(true);
        }
        if (token.is(";")) {
            next();
            return new Compound(token, List.of(), false);
        }
        if (token.ident("precision")) {
            skipPrecision();
            return new Compound(token, List.of(), false);
        }
        if (token.kind() == Kind.IDENT) {
            switch (token.text()) {
                case "if" -> {
                    next();
                    expect("(");
                    Expr condition = expressionThen(")");
                    Stmt then = statement();
                    Stmt otherwise = null;
                    if (peek(0).ident("else")) {
                        next();
                        otherwise = statement();
                    }
                    return new If(token, condition, then, otherwise);
                }
                case "for" -> {
                    next();
                    expect("(");
                    Stmt init = peek(0).is(";") ? null : declarationStart()
                            ? new Declaration(variables(qualifiers(false), type()))
                            : new ExprStmt(expressionThen(";"));
                    if (init == null) {
                        expect(";");
                    }
                    Expr condition = peek(0).is(";") ? null : expression();
                    expect(";");
                    Expr step = peek(0).is(")") ? null : expression();
                    expect(")");
                    return new For(token, init, condition, step, statement());
                }
                case "while" -> {
                    next();
                    expect("(");
                    Expr condition = expressionThen(")");
                    return new While(token, condition, statement());
                }
                case "do" -> {
                    next();
                    Stmt body = statement();
                    if (!next().ident("while")) {
                        throw new GlslException(token, "'do' : expected while");
                    }
                    expect("(");
                    Expr condition = expressionThen(")");
                    expect(";");
                    return new DoWhile(token, body, condition);
                }
                case "switch" -> {
                    next();
                    expect("(");
                    Expr selector = expressionThen(")");
                    expect("{");
                    List<Stmt> body = new ArrayList<>();
                    while (!accept("}")) {
                        body.add(statement());
                    }
                    return new Switch(token, selector, body);
                }
                case "case" -> {
                    next();
                    Expr value = expression();
                    expect(":");
                    return new Case(token, value);
                }
                case "default" -> {
                    next();
                    expect(":");
                    return new Case(token, null);
                }
                case "break", "continue", "discard" -> {
                    next();
                    expect(";");
                    return new Jump(token);
                }
                case "return" -> {
                    next();
                    Expr value = peek(0).is(";") ? null : expression();
                    expect(";");
                    return new Return(token, value);
                }
                default -> {
                }
            }
        }
        if (declarationStart()) {
            return new Declaration(variables(qualifiers(false), type()));
        }
        return new ExprStmt(expressionThen(";"));
    }

    // ---- expressions

    private Expr expression() {
        Expr first = assignment();
        if (!peek(0).is(",")) {
            return first;
        }
        List<Expr> parts = new ArrayList<>();
        parts.add(first);
        while (accept(",")) {
            parts.add(assignment());
        }
        return new Sequence(first.at(), parts);
    }

    private Expr assignment() {
        Expr target = conditional();
        Token op = peek(0);
        if (op.kind() == Kind.PUNCT && ASSIGNMENTS.contains(op.text())) {
            next();
            return new Assign(op, target, assignment());
        }
        return target;
    }

    private Expr conditional() {
        Expr condition = binary(0);
        Token question = peek(0);
        if (!accept("?")) {
            return condition;
        }
        Expr whenTrue = expression();
        expect(":");
        return new Ternary(question, condition, whenTrue, assignment());
    }

    private Expr binary(int level) {
        if (level == BINARY.length) {
            return unary();
        }
        Expr left = binary(level + 1);
        outer:
        while (true) {
            for (String op : BINARY[level]) {
                Token token = peek(0);
                if (token.is(op)) {
                    next();
                    left = new Binary(token, left, binary(level + 1));
                    continue outer;
                }
            }
            return left;
        }
    }

    private Expr unary() {
        Token token = peek(0);
        if (token.is("++") || token.is("--") || token.is("+") || token.is("-") || token.is("!")
                || token.is("~")) {
            next();
            return new Unary(token, unary(), false);
        }
        return postfix(primary());
    }

    private Expr postfix(Expr expr) {
        while (true) {
            Token token = peek(0);
            if (accept("[")) {
                expr = new Index(token, expr, expressionThen("]"));
            } else if (accept(".")) {
                Token name = next();
                if (name.kind() != Kind.IDENT) {
                    throw new GlslException(name, "'" + name.text() + "' : expected a field");
                }
                if (name.text().equals("length") && peek(0).is("(")) {
                    expect("(");
                    expect(")");
                    expr = new Length(name, expr);
                } else {
                    expr = new Field(name, expr, name);
                }
            } else if (token.is("++") || token.is("--")) {
                next();
                expr = new Unary(token, expr, true);
            } else {
                return expr;
            }
        }
    }

    private Expr primary() {
        Token token = peek(0);
        if (accept("(")) {
            return expressionThen(")");
        }
        if (token.kind() == Kind.NUMBER) {
            next();
            return literal(token);
        }
        if (token.ident("true") || token.ident("false")) {
            next();
            return new Literal(token, Scalar.BOOL, token.text().equals("true"));
        }
        if (typeName(token) && !token.ident("struct")) {
            TypeSpec type = type();
            return new Call(token, type, arguments());
        }
        if (token.kind() == Kind.IDENT && !Types.isKeyword(token.text())) {
            next();
            if (peek(0).is("(")) {
                return new Call(token, null, arguments());
            }
            return new Name(token);
        }
        throw new GlslException(token, "'" + token.text() + "' : syntax error");
    }

    private List<Expr> arguments() {
        expect("(");
        List<Expr> arguments = new ArrayList<>();
        if (peek(0).ident("void") && peek(1).is(")")) {
            next();
        }
        while (!accept(")")) {
            arguments.add(assignment());
            if (!peek(0).is(")")) {
                expect(",");
            }
        }
        return arguments;
    }

    static Literal literal(Token token) {
        String text = token.text();
        String lower = text.toLowerCase();
        boolean hex = lower.startsWith("0x");
        try {
            if (lower.endsWith("lf")) {
                return new Literal(token, Scalar.DOUBLE,
                        Double.parseDouble(text.substring(0, text.length() - 2)));
            }
            if (!hex && (lower.contains(".") || lower.contains("e") || lower.endsWith("f"))) {
                String digits = lower.endsWith("f") ? text.substring(0, text.length() - 1) : text;
                return new Literal(token, Scalar.FLOAT, Float.parseFloat(digits));
            }
        } catch (NumberFormatException e) {
            throw new GlslException(token, "'" + text + "' : bad number");
        }
        boolean unsigned = lower.endsWith("u");
        long value = Preprocessor.integer(token);
        if (value > 0xFFFFFFFFL) {
            throw new GlslException(token, "'" + text + "' : integer too big");
        }
        return new Literal(token, unsigned ? Scalar.UINT : Scalar.INT, (int) value);
    }
}
