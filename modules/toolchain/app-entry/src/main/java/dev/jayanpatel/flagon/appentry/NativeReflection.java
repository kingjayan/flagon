package dev.jayanpatel.flagon.appentry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.jar.JarEntry;

// graalvm reflection metadata, as lines of class or class#member
final class NativeReflection {
    private NativeReflection() {
    }

    private static final List<String> JDK = List.of("java.", "javax.", "jdk.", "sun.", "com.sun.");

    private static final Map<String, String> EVERY = Map.of(
            "allDeclaredFields", "*fields", "allPublicFields", "*fields",
            "allDeclaredMethods", "*methods", "allPublicMethods", "*methods",
            "allDeclaredConstructors", "*constructors", "allPublicConstructors", "*constructors");

    static List<String> listed(OpenJars jars) throws IOException {
        TreeSet<String> lines = new TreeSet<>();
        for (OpenJars.Opened opened : jars.all()) {
            for (JarEntry entry : opened.entries()) {
                String name = entry.getName();
                if (name.startsWith("META-INF/native-image/")
                        && (name.endsWith("/reflect-config.json")
                        || name.endsWith("/reachability-metadata.json"))) {
                    try (var in = opened.jar().getInputStream(entry)) {
                        String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        lines.addAll(lines(new Json(text).value()));
                    }
                }
            }
        }
        return List.copyOf(lines);
    }

    static List<String> lines(Object metadata) {
        Object types = metadata instanceof Map<?, ?> sections
                ? sections.get("reflection") : metadata;
        List<String> lines = new ArrayList<>();
        if (!(types instanceof List<?> entries)) {
            return lines;
        }
        for (Object listed : entries) {
            if (!(listed instanceof Map<?, ?> entry) || entry.containsKey("condition")) {
                // a condition needs reachability, which the build does not know yet
                continue;
            }
            Object named = entry.containsKey("name") ? entry.get("name") : entry.get("type");
            if (!(named instanceof String raw)) {
                continue;
            }
            String type = typeName(raw);
            if (JDK.stream().anyMatch(type::startsWith)) {
                continue;
            }
            lines.add(type);
            EVERY.forEach((flag, members) -> {
                if (Boolean.TRUE.equals(entry.get(flag))) {
                    lines.add(type + "#" + members);
                }
            });
            for (Map<?, ?> field : maps(entry.get("fields"))) {
                lines.add(type + "#" + field.get("name"));
            }
            for (Map<?, ?> method : maps(entry.get("methods"))) {
                String member = type + "#" + method.get("name");
                if (method.get("parameterTypes") instanceof List<?> parameters) {
                    List<String> names = new ArrayList<>();
                    for (Object parameter : parameters) {
                        names.add(typeName((String) parameter));
                    }
                    member += "(" + String.join(",", names) + ")";
                }
                lines.add(member);
            }
        }
        return lines;
    }

    private static List<Map<?, ?>> maps(Object listed) {
        List<Map<?, ?>> maps = new ArrayList<>();
        if (listed instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> map) {
                    maps.add(map);
                }
            }
        }
        return maps;
    }

    // [Ljava.lang.String; and [I as source names
    static String typeName(String name) {
        int depth = 0;
        while (depth < name.length() && name.charAt(depth) == '[') {
            depth++;
        }
        if (depth == 0) {
            return name;
        }
        String element = name.substring(depth);
        String component = switch (element) {
            case "Z" -> "boolean";
            case "B" -> "byte";
            case "C" -> "char";
            case "S" -> "short";
            case "I" -> "int";
            case "J" -> "long";
            case "F" -> "float";
            case "D" -> "double";
            default -> element.substring(1, element.length() - 1);
        };
        return component + "[]".repeat(depth);
    }

    private static final class Json {
        private final String text;
        private int at;

        Json(String text) {
            this.text = text;
        }

        Object value() {
            skip();
            char next = text.charAt(at);
            switch (next) {
                case '{' -> {
                    Map<String, Object> object = new LinkedHashMap<>();
                    at++;
                    while (more('}')) {
                        String key = string();
                        skip();
                        expect(':');
                        object.put(key, value());
                    }
                    return object;
                }
                case '[' -> {
                    List<Object> array = new ArrayList<>();
                    at++;
                    while (more(']')) {
                        array.add(value());
                    }
                    return array;
                }
                case '"' -> {
                    return string();
                }
                default -> {
                    int start = at;
                    while (at < text.length() && ",}] \t\r\n".indexOf(text.charAt(at)) < 0) {
                        at++;
                    }
                    String word = text.substring(start, at);
                    return switch (word) {
                        case "true" -> Boolean.TRUE;
                        case "false" -> Boolean.FALSE;
                        case "null" -> null;
                        default -> Double.valueOf(word);
                    };
                }
            }
        }

        // skips a comma; false at the closing bracket
        private boolean more(char close) {
            skip();
            if (text.charAt(at) == ',') {
                at++;
                skip();
            }
            if (text.charAt(at) == close) {
                at++;
                return false;
            }
            return true;
        }

        private String string() {
            expect('"');
            StringBuilder string = new StringBuilder();
            while (text.charAt(at) != '"') {
                char next = text.charAt(at++);
                if (next != '\\') {
                    string.append(next);
                    continue;
                }
                char escaped = text.charAt(at++);
                switch (escaped) {
                    case 'n' -> string.append('\n');
                    case 't' -> string.append('\t');
                    case 'r' -> string.append('\r');
                    case 'b' -> string.append('\b');
                    case 'f' -> string.append('\f');
                    case 'u' -> {
                        string.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                        at += 4;
                    }
                    default -> string.append(escaped);
                }
            }
            at++;
            return string.toString();
        }

        private void expect(char wanted) {
            if (text.charAt(at) != wanted) {
                throw new IllegalArgumentException("expected " + wanted + " at " + at);
            }
            at++;
        }

        private void skip() {
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
                at++;
            }
        }
    }
}
