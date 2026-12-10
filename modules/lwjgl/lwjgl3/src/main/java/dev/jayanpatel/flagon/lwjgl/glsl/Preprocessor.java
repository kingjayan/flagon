package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Token.Kind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Preprocessor {
    private static final int MAX_INCLUDE_DEPTH = 64;

    private record Macro(String name, List<String> parameters, List<Token> body) {
        boolean function() {
            return parameters != null;
        }
    }

    // one #if group: whether its lines are kept, whether a branch was taken, whether #else was seen
    private static final class Group {
        final boolean outerActive;
        boolean active;
        boolean taken;
        boolean elseSeen;

        Group(boolean outerActive, boolean condition) {
            this.outerActive = outerActive;
            this.active = outerActive && condition;
            this.taken = condition;
        }
    }

    private final Compiler.Includer includer;
    private final Map<String, Macro> macros = new HashMap<>();
    private final List<Token> output = new ArrayList<>();
    private int version = 100;
    private String profile = "";
    private boolean versionSeen;

    Preprocessor(Compiler.Includer includer, Map<String, String> defines) {
        this.includer = includer;
        define("GL_core_profile", "1");
        define("VULKAN", "100");
        define("GL_GOOGLE_include_directive", "1");
        define("GL_GOOGLE_cpp_style_line_directive", "1");
        define("GL_ARB_separate_shader_objects", "1");
        define("GL_ARB_shading_language_420pack", "1");
        define("GL_ARB_explicit_attrib_location", "1");
        define("GL_ARB_explicit_uniform_location", "1");
        defines.forEach(this::define);
    }

    int version() {
        return version;
    }

    String profile() {
        return profile;
    }

    private void define(String name, String value) {
        macros.put(name, new Macro(name, null, Lexer.tokens(value, "<command line>")));
    }

    List<Token> run(String text, String file) {
        source(text, file, 0);
        return output;
    }

    private void source(String text, String file, int depth) {
        List<Token> tokens = Lexer.tokens(text, file);
        Deque<Group> groups = new ArrayDeque<>();
        List<Token> pending = new ArrayList<>();
        int lineShift = 0;
        int index = 0;
        while (index < tokens.size()) {
            int end = index + 1;
            while (end < tokens.size() && !tokens.get(end).lineStart()) {
                end++;
            }
            List<Token> line = shift(tokens.subList(index, end), lineShift);
            index = end;
            boolean active = groups.isEmpty() || groups.peek().active;
            Token first = line.getFirst();
            if (!first.is("#") || !first.lineStart()) {
                if (active) {
                    pending.addAll(line);
                }
                continue;
            }
            if (line.size() == 1) {
                continue;
            }
            Token directive = line.get(1);
            List<Token> rest = line.subList(2, line.size());
            switch (directive.text()) {
                case "if" -> groups.push(new Group(active,
                        active && evaluate(directive, rest) != 0));
                case "ifdef", "ifndef" -> {
                    Token name = name(directive, rest);
                    boolean defined = macros.containsKey(name.text());
                    groups.push(new Group(active, defined == directive.text().equals("ifdef")));
                }
                case "elif" -> {
                    Group group = group(groups, directive);
                    if (group.elseSeen) {
                        throw new GlslException(directive, "#elif after #else");
                    }
                    group.active = group.outerActive && !group.taken
                            && evaluate(directive, rest) != 0;
                    group.taken |= group.active;
                }
                case "else" -> {
                    Group group = group(groups, directive);
                    if (group.elseSeen) {
                        throw new GlslException(directive, "#else after #else");
                    }
                    group.elseSeen = true;
                    group.active = group.outerActive && !group.taken;
                    group.taken = true;
                }
                case "endif" -> group(groups, directive);
                default -> {
                    if (!active) {
                        continue;
                    }
                    flush(pending);
                    switch (directive.text()) {
                        case "define" -> define(directive, rest);
                        case "undef" -> macros.remove(name(directive, rest).text());
                        case "version" -> version(directive, rest);
                        case "extension", "pragma" -> {
                        }
                        case "line" -> {
                            List<Token> expanded = expand(rest, Set.of());
                            if (expanded.isEmpty() || expanded.getFirst().kind() != Kind.NUMBER) {
                                throw new GlslException(directive, "#line needs a line number");
                            }
                            int physical = directive.line() - lineShift;
                            lineShift = Integer.parseInt(expanded.getFirst().text()) - physical - 1;
                        }
                        case "include" -> include(directive, rest, depth);
                        case "error" -> throw new GlslException(directive,
                                "'#error' : " + join(rest));
                        default -> throw new GlslException(directive,
                                "'#" + directive.text() + "' : invalid directive");
                    }
                }
            }
            if (groups.isEmpty() || !groups.peek().active) {
                flush(pending);
            }
        }
        if (!groups.isEmpty()) {
            throw new GlslException(file, tokens.getLast().line(), "missing #endif");
        }
        flush(pending);
    }

    private static List<Token> shift(List<Token> line, int lineShift) {
        if (lineShift == 0) {
            return line;
        }
        List<Token> shifted = new ArrayList<>(line.size());
        for (Token token : line) {
            shifted.add(new Token(token.kind(), token.text(), token.file(),
                    token.line() + lineShift, token.spaced(), token.lineStart(), false));
        }
        return shifted;
    }

    private void flush(List<Token> pending) {
        if (!pending.isEmpty()) {
            output.addAll(expand(pending, Set.of()));
            pending.clear();
        }
    }

    private static Group group(Deque<Group> groups, Token directive) {
        if (groups.isEmpty()) {
            throw new GlslException(directive, "'#" + directive.text() + "' : unexpected");
        }
        return directive.text().equals("endif") ? groups.pop() : groups.peek();
    }

    private static Token name(Token directive, List<Token> rest) {
        if (rest.isEmpty() || rest.getFirst().kind() != Kind.IDENT) {
            throw new GlslException(directive, "'#" + directive.text() + "' : needs a name");
        }
        return rest.getFirst();
    }

    private static String join(List<Token> tokens) {
        StringBuilder out = new StringBuilder();
        for (Token token : tokens) {
            if (token.spaced() && out.length() > 0) {
                out.append(' ');
            }
            out.append(token.text());
        }
        return out.toString();
    }

    private void version(Token directive, List<Token> rest) {
        if (versionSeen || !output.isEmpty()) {
            throw new GlslException(directive, "'#version' : must come first");
        }
        versionSeen = true;
        if (rest.isEmpty() || rest.getFirst().kind() != Kind.NUMBER) {
            throw new GlslException(directive, "'#version' : needs a number");
        }
        version = Integer.parseInt(rest.getFirst().text());
        profile = rest.size() > 1 ? rest.get(1).text() : version >= 150 ? "core" : "";
        if (profile.equals("es")) {
            throw new GlslException(directive, "'#version' : es shaders are not supported");
        }
        define("__VERSION__", Integer.toString(version));
    }

    private void define(Token directive, List<Token> rest) {
        Token name = name(directive, rest);
        if (name.text().startsWith("GL_") || name.text().contains("__")) {
            throw new GlslException(name, "'#define' : reserved name " + name.text());
        }
        int at = 1;
        List<String> parameters = null;
        if (at < rest.size() && rest.get(at).is("(") && !rest.get(at).spaced()) {
            parameters = new ArrayList<>();
            at++;
            while (at < rest.size() && !rest.get(at).is(")")) {
                Token parameter = rest.get(at++);
                if (parameter.kind() != Kind.IDENT) {
                    throw new GlslException(parameter, "'#define' : bad parameter");
                }
                parameters.add(parameter.text());
                if (at < rest.size() && rest.get(at).is(",")) {
                    at++;
                }
            }
            if (at >= rest.size()) {
                throw new GlslException(name, "'#define' : missing )");
            }
            at++;
        }
        Macro macro = new Macro(name.text(), parameters,
                List.copyOf(rest.subList(at, rest.size())));
        Macro old = macros.get(name.text());
        if (old != null && !same(old, macro)) {
            throw new GlslException(name, "'#define' : " + name.text() + " redefined");
        }
        macros.put(name.text(), macro);
    }

    private static boolean same(Macro a, Macro b) {
        if (a.function() != b.function() || a.function() && !a.parameters.equals(b.parameters)
                || a.body.size() != b.body.size()) {
            return false;
        }
        for (int i = 0; i < a.body.size(); i++) {
            if (!a.body.get(i).text().equals(b.body.get(i).text())) {
                return false;
            }
        }
        return true;
    }

    private void include(Token directive, List<Token> rest, int depth) {
        if (includer == null) {
            throw new GlslException(directive, "'#include' : no include handler");
        }
        if (depth >= MAX_INCLUDE_DEPTH) {
            throw new GlslException(directive, "'#include' : too deep");
        }
        List<Token> header = rest.isEmpty() || rest.getFirst().is("<") ? rest
                : expand(rest, Set.of());
        String name;
        boolean relative;
        String joined = join(header);
        if (joined.length() >= 2 && joined.startsWith("<") && joined.endsWith(">")) {
            name = joined.substring(1, joined.length() - 1);
            relative = false;
        } else if (header.size() == 1 && header.getFirst().kind() == Kind.STRING) {
            name = joined.substring(1, joined.length() - 1);
            relative = true;
        } else {
            throw new GlslException(directive, "'#include' : expected \"name\" or <name>");
        }
        Compiler.Source included = includer.include(name, relative, directive.file(), depth + 1);
        if (included.name().isEmpty()) {
            throw new GlslException(directive, "'#include' : " + included.text());
        }
        source(included.text(), included.name(), depth + 1);
    }

    // ---- #if

    private long evaluate(Token directive, List<Token> rest) {
        List<Token> resolved = new ArrayList<>();
        for (int at = 0; at < rest.size(); at++) {
            Token token = rest.get(at);
            if (!token.ident("defined")) {
                resolved.add(token);
                continue;
            }
            boolean parens = at + 1 < rest.size() && rest.get(at + 1).is("(");
            int nameAt = at + (parens ? 2 : 1);
            if (nameAt >= rest.size() || rest.get(nameAt).kind() != Kind.IDENT
                    || parens && (nameAt + 1 >= rest.size() || !rest.get(nameAt + 1).is(")"))) {
                throw new GlslException(token, "'defined' : needs a name");
            }
            boolean defined = macros.containsKey(rest.get(nameAt).text());
            resolved.add(new Token(Kind.NUMBER, defined ? "1" : "0", token.file(), token.line(),
                    true, false, false));
            at = nameAt + (parens ? 1 : 0);
        }
        List<Token> expanded = expand(resolved, Set.of());
        if (expanded.isEmpty()) {
            throw new GlslException(directive, "'#" + directive.text() + "' : no expression");
        }
        Condition condition = new Condition(expanded, directive);
        long value = condition.ternary();
        if (condition.at < expanded.size()) {
            throw new GlslException(expanded.get(condition.at), "'#if' : unexpected token");
        }
        return value;
    }

    private static final class Condition {
        private final List<Token> tokens;
        private final Token directive;
        int at;

        Condition(List<Token> tokens, Token directive) {
            this.tokens = tokens;
            this.directive = directive;
        }

        private boolean accept(String text) {
            if (at < tokens.size() && tokens.get(at).is(text)) {
                at++;
                return true;
            }
            return false;
        }

        long ternary() {
            long condition = binary(0);
            if (accept("?")) {
                long whenTrue = ternary();
                if (!accept(":")) {
                    throw new GlslException(directive, "'#if' : missing :");
                }
                long whenFalse = ternary();
                return condition != 0 ? whenTrue : whenFalse;
            }
            return condition;
        }

        private static final String[][] LEVELS = {
            {"||"}, {"&&"}, {"|"}, {"^"}, {"&"}, {"==", "!="}, {"<", ">", "<=", ">="},
            {"<<", ">>"}, {"+", "-"}, {"*", "/", "%"},
        };

        long binary(int level) {
            if (level == LEVELS.length) {
                return unary();
            }
            long left = binary(level + 1);
            outer:
            while (true) {
                for (String op : LEVELS[level]) {
                    if (accept(op)) {
                        long right = binary(level + 1);
                        left = apply(op, left, right);
                        continue outer;
                    }
                }
                return left;
            }
        }

        private long apply(String op, long left, long right) {
            return switch (op) {
                case "||" -> left != 0 || right != 0 ? 1 : 0;
                case "&&" -> left != 0 && right != 0 ? 1 : 0;
                case "|" -> left | right;
                case "^" -> left ^ right;
                case "&" -> left & right;
                case "==" -> left == right ? 1 : 0;
                case "!=" -> left != right ? 1 : 0;
                case "<" -> left < right ? 1 : 0;
                case ">" -> left > right ? 1 : 0;
                case "<=" -> left <= right ? 1 : 0;
                case ">=" -> left >= right ? 1 : 0;
                case "<<" -> (int) left << right;
                case ">>" -> (int) left >> right;
                case "+" -> (int) (left + right);
                case "-" -> (int) (left - right);
                case "*" -> (int) (left * right);
                default -> {
                    if (right == 0) {
                        throw new GlslException(directive, "'#if' : division by zero");
                    }
                    yield op.equals("/") ? (int) (left / right) : (int) (left % right);
                }
            };
        }

        long unary() {
            if (accept("-")) {
                return -unary();
            }
            if (accept("+")) {
                return unary();
            }
            if (accept("!")) {
                return unary() == 0 ? 1 : 0;
            }
            if (accept("~")) {
                return ~unary();
            }
            if (accept("(")) {
                long value = ternary();
                if (!accept(")")) {
                    throw new GlslException(directive, "'#if' : missing )");
                }
                return value;
            }
            if (at >= tokens.size()) {
                throw new GlslException(directive, "'#if' : expression ends early");
            }
            Token token = tokens.get(at++);
            if (token.kind() == Kind.IDENT) {
                return 0;
            }
            if (token.kind() != Kind.NUMBER) {
                throw new GlslException(token, "'#if' : unexpected '" + token.text() + "'");
            }
            return integer(token);
        }
    }

    static long integer(Token token) {
        String text = token.text();
        if (text.endsWith("u") || text.endsWith("U")) {
            text = text.substring(0, text.length() - 1);
        }
        try {
            if (text.startsWith("0x") || text.startsWith("0X")) {
                return Long.parseLong(text.substring(2), 16);
            }
            if (text.length() > 1 && text.startsWith("0")) {
                return Long.parseLong(text.substring(1), 8);
            }
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new GlslException(token, "'" + token.text() + "' : bad integer");
        }
    }

    // ---- macro expansion

    private List<Token> expand(List<Token> in, Set<String> disabled) {
        List<Token> out = new ArrayList<>();
        for (int at = 0; at < in.size(); at++) {
            Token token = in.get(at);
            if (token.kind() != Kind.IDENT || token.painted()) {
                out.add(token);
                continue;
            }
            switch (token.text()) {
                case "__LINE__" -> {
                    out.add(number(Integer.toString(token.line()), token));
                    continue;
                }
                case "__FILE__" -> {
                    out.add(number("0", token));
                    continue;
                }
                default -> {
                }
            }
            Macro macro = macros.get(token.text());
            if (macro == null) {
                out.add(token);
                continue;
            }
            if (disabled.contains(macro.name)) {
                out.add(token.paint());
                continue;
            }
            Set<String> inner = new HashSet<>(disabled);
            inner.add(macro.name);
            if (!macro.function()) {
                List<Token> body = substitute(macro, List.of(), List.of(), token);
                out.addAll(expand(body, inner));
                continue;
            }
            if (at + 1 >= in.size() || !in.get(at + 1).is("(")) {
                out.add(token);
                continue;
            }
            List<List<Token>> arguments = new ArrayList<>();
            int end = arguments(in, at + 1, arguments, token);
            if (arguments.size() == 1 && arguments.getFirst().isEmpty()
                    && macro.parameters.isEmpty()) {
                arguments.clear();
            }
            if (arguments.size() != macro.parameters.size()) {
                throw new GlslException(token, "'" + macro.name + "' : wrong number of arguments");
            }
            List<List<Token>> expanded = new ArrayList<>();
            for (List<Token> argument : arguments) {
                expanded.add(expand(argument, disabled));
            }
            out.addAll(expand(substitute(macro, arguments, expanded, token), inner));
            at = end;
        }
        return out;
    }

    private static Token number(String text, Token at) {
        return new Token(Kind.NUMBER, text, at.file(), at.line(), at.spaced(), false, false);
    }

    // collects the arguments of a call that opens at index; returns the index of the closing )
    private static int arguments(List<Token> in, int open, List<List<Token>> into, Token call) {
        int depth = 0;
        List<Token> current = new ArrayList<>();
        for (int at = open + 1; at < in.size(); at++) {
            Token token = in.get(at);
            if (token.is("(")) {
                depth++;
            } else if (token.is(")")) {
                if (depth-- == 0) {
                    into.add(current);
                    return at;
                }
            } else if (token.is(",") && depth == 0) {
                into.add(current);
                current = new ArrayList<>();
                continue;
            }
            current.add(token);
        }
        throw new GlslException(call, "'" + call.text() + "' : missing ) in macro call");
    }

    private static List<Token> substitute(Macro macro, List<List<Token>> raw,
            List<List<Token>> expanded, Token call) {
        List<Token> out = new ArrayList<>();
        List<Token> body = macro.body;
        for (int at = 0; at < body.size(); at++) {
            Token token = body.get(at);
            boolean pasteBefore = at > 0 && body.get(at - 1).is("##");
            boolean pasteAfter = at + 1 < body.size() && body.get(at + 1).is("##");
            if (token.is("##")) {
                continue;
            }
            int parameter = macro.function() && token.kind() == Kind.IDENT
                    ? macro.parameters.indexOf(token.text()) : -1;
            List<Token> replacement = parameter < 0 ? List.of(token)
                    : pasteBefore || pasteAfter ? raw.get(parameter) : expanded.get(parameter);
            boolean first = true;
            for (Token piece : replacement) {
                Token placed = piece.at(call.file(), call.line());
                if (first) {
                    placed = placed.spaced(at == 0 ? call.spaced() : token.spaced());
                }
                if (first && pasteBefore && !out.isEmpty()) {
                    Token left = out.removeLast();
                    Token pasted = Lexer.single(left.text() + piece.text(), left);
                    if (pasted == null) {
                        throw new GlslException(call, "'##' : bad token " + left.text()
                                + piece.text());
                    }
                    placed = pasted;
                }
                out.add(placed);
                first = false;
            }
        }
        return out;
    }
}
