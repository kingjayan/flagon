package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// the glsl es preprocessor: macros, conditionals, #version and #extension
final class Preprocessor {
    static final String[] EXTENSIONS = {
        "GL_OES_standard_derivatives", "GL_EXT_shader_texture_lod", "GL_EXT_frag_depth",
        "GL_EXT_draw_buffers", "GL_OES_texture_3D", "GL_EXT_shadow_samplers",
    };

    private static final class Macro {
        final List<String> parameters;
        final List<Token> body;

        Macro(List<String> parameters, List<Token> body) {
            this.parameters = parameters;
            this.body = body;
        }
    }

    private final Map<String, Macro> macros = new HashMap<>();
    final Set<String> extensions = new HashSet<>();
    int version = 100;
    private int currentLine;

    private Preprocessor() {
        for (String extension : EXTENSIONS) {
            define(extension, "1");
        }
        define("GL_ES", "1");
        define("GL_FRAGMENT_PRECISION_HIGH", "1");
    }

    private void define(String name, String value) {
        macros.put(name, new Macro(null, Lexer.tokens(value, 0)));
    }

    static Preprocessor run(String source, List<Token> out) {
        Preprocessor preprocessor = new Preprocessor();
        preprocessor.process(source, out);
        return preprocessor;
    }

    private void process(String source, List<Token> out) {
        // each entry: whether this level emits, whether a branch was taken, whether #else seen
        Deque<boolean[]> conditions = new ArrayDeque<>();
        boolean versioned = false;
        boolean anything = false;
        for (Lexer.Line line : Lexer.lines(source)) {
            currentLine = line.number;
            boolean emitting = conditions.isEmpty() || conditions.peek()[0];
            if (!line.directive()) {
                if (emitting && !line.tokens.isEmpty()) {
                    anything = true;
                    out.addAll(expand(line.tokens, new HashSet<>()));
                }
                continue;
            }
            List<Token> tokens = line.tokens.subList(1, line.tokens.size());
            if (tokens.isEmpty()) {
                continue;
            }
            String name = tokens.get(0).text;
            List<Token> rest = tokens.subList(1, tokens.size());
            switch (name) {
                case "if" -> {
                    boolean parent = emitting;
                    boolean value = parent && evaluate(rest) != 0;
                    conditions.push(new boolean[] {value, value, false, parent});
                }
                case "ifdef", "ifndef" -> {
                    if (rest.isEmpty()) {
                        throw new ShaderError(line.number, "'#" + name + "' : missing name");
                    }
                    boolean parent = emitting;
                    boolean defined = macros.containsKey(rest.get(0).text);
                    boolean value = parent && (name.equals("ifdef") == defined);
                    conditions.push(new boolean[] {value, value, false, parent});
                }
                case "elif" -> {
                    boolean[] top = top(conditions, line.number, name);
                    if (top[2]) {
                        throw new ShaderError(line.number, "'#elif' : after #else");
                    }
                    boolean value = top[3] && !top[1] && evaluate(rest) != 0;
                    top[0] = value;
                    top[1] |= value;
                }
                case "else" -> {
                    boolean[] top = top(conditions, line.number, name);
                    if (top[2]) {
                        throw new ShaderError(line.number, "'#else' : after #else");
                    }
                    top[2] = true;
                    top[0] = top[3] && !top[1];
                    top[1] = true;
                }
                case "endif" -> {
                    top(conditions, line.number, name);
                    conditions.pop();
                }
                default -> {
                    if (emitting) {
                        if (name.equals("version")) {
                            if (versioned || anything) {
                                throw new ShaderError(line.number,
                                        "'#version' : must occur first in the shader");
                            }
                            versioned = true;
                        }
                        anything |= !name.equals("version");
                        directive(name, rest, line.number);
                    }
                }
            }
        }
        if (!conditions.isEmpty()) {
            throw new ShaderError(currentLine, "'#endif' : missing");
        }
    }

    private static boolean[] top(Deque<boolean[]> conditions, int line, String name) {
        if (conditions.isEmpty()) {
            throw new ShaderError(line, "'#" + name + "' : unexpected");
        }
        return conditions.peek();
    }

    private void directive(String name, List<Token> rest, int line) {
        switch (name) {
            case "version" -> {
                if (rest.isEmpty() || rest.get(0).kind != Token.INT) {
                    throw new ShaderError(line, "'#version' : bad version");
                }
                version = Integer.parseInt(rest.get(0).text);
                if (version != 100 && version != 300) {
                    throw new ShaderError(line, "'#version' : version " + version
                            + " is not supported");
                }
                if (version == 300 && (rest.size() < 2 || !rest.get(1).text.equals("es"))) {
                    throw new ShaderError(line, "'#version' : 300 needs 'es'");
                }
            }
            case "define" -> {
                if (rest.isEmpty() || rest.get(0).kind != Token.IDENTIFIER) {
                    throw new ShaderError(line, "'#define' : missing name");
                }
                String macro = rest.get(0).text;
                if (macro.startsWith("GL_") || macro.contains("__")) {
                    throw new ShaderError(line, "'#define' : '" + macro + "' is reserved");
                }
                List<String> parameters = null;
                int bodyStart = 1;
                if (rest.size() > 1 && rest.get(1).is("(") && !rest.get(1).spaced) {
                    parameters = new ArrayList<>();
                    int at = 2;
                    while (at < rest.size() && !rest.get(at).is(")")) {
                        if (!rest.get(at).is(",")) {
                            parameters.add(rest.get(at).text);
                        }
                        at++;
                    }
                    bodyStart = at + 1;
                }
                macros.put(macro, new Macro(parameters,
                        new ArrayList<>(rest.subList(Math.min(bodyStart, rest.size()),
                                rest.size()))));
            }
            case "undef" -> {
                if (!rest.isEmpty()) {
                    macros.remove(rest.get(0).text);
                }
            }
            case "extension" -> {
                if (rest.size() >= 3) {
                    String extension = rest.get(0).text;
                    String behavior = rest.get(2).text;
                    if (!extension.equals("all") && !behavior.equals("disable")) {
                        boolean known = false;
                        for (String supported : EXTENSIONS) {
                            known |= supported.equals(extension);
                        }
                        if (!known && behavior.equals("require")) {
                            throw new ShaderError(line, "'" + extension
                                    + "' : extension is not supported");
                        }
                        extensions.add(extension);
                    }
                }
            }
            case "error" -> {
                StringBuilder message = new StringBuilder();
                for (Token token : rest) {
                    message.append(token.text).append(' ');
                }
                throw new ShaderError(line, "'#error' : " + message.toString().trim());
            }
            case "pragma", "line" -> {
            }
            default -> throw new ShaderError(line, "'#" + name + "' : invalid directive");
        }
    }

    private List<Token> expand(List<Token> tokens, Set<String> active) {
        List<Token> out = new ArrayList<>();
        for (int at = 0; at < tokens.size(); at++) {
            Token token = tokens.get(at);
            if (token.kind != Token.IDENTIFIER) {
                out.add(token);
                continue;
            }
            if (token.text.equals("__LINE__")) {
                out.add(new Token(Token.INT, Integer.toString(currentLine), token.line,
                        token.spaced));
                continue;
            }
            if (token.text.equals("__VERSION__")) {
                out.add(new Token(Token.INT, Integer.toString(version), token.line, token.spaced));
                continue;
            }
            if (token.text.equals("__FILE__")) {
                out.add(new Token(Token.INT, "0", token.line, token.spaced));
                continue;
            }
            Macro macro = macros.get(token.text);
            if (macro == null || active.contains(token.text)) {
                out.add(token);
                continue;
            }
            Set<String> inner = new HashSet<>(active);
            inner.add(token.text);
            if (macro.parameters == null) {
                out.addAll(relined(expand(macro.body, inner), token.line));
                continue;
            }
            if (at + 1 >= tokens.size() || !tokens.get(at + 1).is("(")) {
                out.add(token);
                continue;
            }
            List<List<Token>> arguments = new ArrayList<>();
            List<Token> argument = new ArrayList<>();
            int depth = 0;
            int cursor = at + 2;
            for (; cursor < tokens.size(); cursor++) {
                Token next = tokens.get(cursor);
                if (next.is("(")) {
                    depth++;
                } else if (next.is(")")) {
                    if (depth == 0) {
                        break;
                    }
                    depth--;
                } else if (next.is(",") && depth == 0) {
                    arguments.add(argument);
                    argument = new ArrayList<>();
                    continue;
                }
                argument.add(next);
            }
            if (cursor >= tokens.size()) {
                throw new ShaderError(token.line, "'" + token.text + "' : unterminated macro call");
            }
            if (!argument.isEmpty() || !arguments.isEmpty() || !macro.parameters.isEmpty()) {
                arguments.add(argument);
            }
            if (arguments.size() != macro.parameters.size()) {
                throw new ShaderError(token.line, "'" + token.text
                        + "' : wrong number of macro arguments");
            }
            List<Token> body = new ArrayList<>();
            for (int index = 0; index < macro.body.size(); index++) {
                Token part = macro.body.get(index);
                int parameter = macro.parameters.indexOf(part.text);
                if (part.kind == Token.IDENTIFIER && parameter >= 0) {
                    body.addAll(expand(arguments.get(parameter), active));
                } else {
                    body.add(part);
                }
            }
            out.addAll(relined(expand(pasted(body), inner), token.line));
            at = cursor;
        }
        return out;
    }

    // token pasting with ##
    private static List<Token> pasted(List<Token> body) {
        List<Token> out = new ArrayList<>();
        for (int index = 0; index < body.size(); index++) {
            Token token = body.get(index);
            if (token.is("##") && !out.isEmpty() && index + 1 < body.size()) {
                Token left = out.remove(out.size() - 1);
                Token right = body.get(++index);
                String text = left.text + right.text;
                out.addAll(Lexer.tokens(text, left.line));
            } else {
                out.add(token);
            }
        }
        return out;
    }

    private static List<Token> relined(List<Token> tokens, int line) {
        List<Token> out = new ArrayList<>(tokens.size());
        for (Token token : tokens) {
            out.add(token.at(line));
        }
        return out;
    }

    // #if expressions in c integer arithmetic
    private long evaluate(List<Token> raw) {
        List<Token> tokens = new ArrayList<>();
        for (int at = 0; at < raw.size(); at++) {
            Token token = raw.get(at);
            if (token.is("defined")) {
                boolean parenthesized = at + 1 < raw.size() && raw.get(at + 1).is("(");
                int nameAt = parenthesized ? at + 2 : at + 1;
                if (nameAt >= raw.size()) {
                    throw new ShaderError(currentLine, "'defined' : missing name");
                }
                boolean defined = macros.containsKey(raw.get(nameAt).text);
                tokens.add(new Token(Token.INT, defined ? "1" : "0", token.line, true));
                at = parenthesized ? nameAt + 1 : nameAt;
            } else {
                tokens.add(token);
            }
        }
        List<Token> expanded = expand(tokens, new HashSet<>());
        int[] cursor = {0};
        long value = ternary(expanded, cursor);
        if (cursor[0] != expanded.size()) {
            throw new ShaderError(currentLine, "'#if' : bad expression");
        }
        return value;
    }

    private long ternary(List<Token> tokens, int[] at) {
        long condition = binary(tokens, at, 0);
        if (at[0] < tokens.size() && tokens.get(at[0]).is("?")) {
            at[0]++;
            long yes = ternary(tokens, at);
            expect(tokens, at, ":");
            long no = ternary(tokens, at);
            return condition != 0 ? yes : no;
        }
        return condition;
    }

    private static final String[][] LEVELS = {
        {"||"}, {"&&"}, {"|"}, {"^"}, {"&"}, {"==", "!="}, {"<", ">", "<=", ">="},
        {"<<", ">>"}, {"+", "-"}, {"*", "/", "%"},
    };

    private long binary(List<Token> tokens, int[] at, int level) {
        if (level == LEVELS.length) {
            return unary(tokens, at);
        }
        long left = binary(tokens, at, level + 1);
        while (at[0] < tokens.size()) {
            String operator = tokens.get(at[0]).text;
            boolean matched = false;
            for (String candidate : LEVELS[level]) {
                matched |= candidate.equals(operator) && tokens.get(at[0]).kind == Token.PUNCT;
            }
            if (!matched) {
                break;
            }
            at[0]++;
            long right = binary(tokens, at, level + 1);
            left = switch (operator) {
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
                case "<<" -> left << right;
                case ">>" -> left >> right;
                case "+" -> left + right;
                case "-" -> left - right;
                case "*" -> left * right;
                case "/" -> {
                    if (right == 0) {
                        throw new ShaderError(currentLine, "'#if' : division by zero");
                    }
                    yield left / right;
                }
                default -> {
                    if (right == 0) {
                        throw new ShaderError(currentLine, "'#if' : division by zero");
                    }
                    yield left % right;
                }
            };
        }
        return left;
    }

    private long unary(List<Token> tokens, int[] at) {
        if (at[0] >= tokens.size()) {
            throw new ShaderError(currentLine, "'#if' : missing operand");
        }
        Token token = tokens.get(at[0]++);
        switch (token.text) {
            case "-" -> {
                return -unary(tokens, at);
            }
            case "+" -> {
                return unary(tokens, at);
            }
            case "!" -> {
                return unary(tokens, at) == 0 ? 1 : 0;
            }
            case "~" -> {
                return ~unary(tokens, at);
            }
            case "(" -> {
                long value = ternary(tokens, at);
                expect(tokens, at, ")");
                return value;
            }
            default -> {
            }
        }
        if (token.kind == Token.INT || token.kind == Token.UINT) {
            return Literals.integer(token.text);
        }
        if (token.kind == Token.IDENTIFIER) {
            // an undefined name is zero
            return 0;
        }
        throw new ShaderError(currentLine, "'#if' : unexpected '" + token.text + "'");
    }

    private void expect(List<Token> tokens, int[] at, String text) {
        if (at[0] >= tokens.size() || !tokens.get(at[0]).is(text)) {
            throw new ShaderError(currentLine, "'#if' : missing '" + text + "'");
        }
        at[0]++;
    }
}
