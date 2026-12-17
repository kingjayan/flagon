package dev.jayanpatel.flagon.reflect;

import org.teavm.extension.introspect.IntrospectClass;
import org.teavm.extension.introspect.IntrospectField;
import org.teavm.extension.introspect.IntrospectMember;
import org.teavm.extension.introspect.IntrospectParameter;
import org.teavm.extension.introspect.IntrospectMethod;
import org.teavm.extension.spi.GlobMatch;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

import org.teavm.extension.resource.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class ReflectableClasses extends SimpleReflectionPolicy {
    private IntrospectClass<?> externalizable;

    public static final String PATTERNS = "flagon.reflect.classes";
    public static final String PROXIES = "flagon.reflect.proxies";
    public static final String CONSTRUCTED = "META-INF/flagon/constructed.txt";
    public static final String CONVERTED = "flagon.reflect.converted";
    public static final String SERIALIZED = "flagon.reflect.serializable";
    public static final String PRESERVED = "META-INF/flagon/preserved.txt";
    public static final String SCANNED = "flagon.preserve";
    public static final String REFLECTED = "META-INF/flagon/reflected.txt";

    private static final String UNCONSTRUCTED = "dev.jayanpatel.flagon.serial.Unconstructed";
    private static final Set<String> SERIAL_STATICS = Set.of("serialVersionUID",
            "serialPersistentFields");
    private static final Set<String> SERIAL_METHODS = Set.of("writeObject", "readObject",
            "readObjectNoData", "writeReplace", "readResolve", "$flagon$reflection");
    // these read the subclass's generic superclass; netty's TypeParameterMatcher picks
    // the messages a handler takes
    public static final List<String> TYPE_CAPTURES = List.of(
            "com.google.common.reflect.TypeCapture", "com.google.gson.reflect.TypeToken",
            "com.fasterxml.jackson.core.type.TypeReference",
            "io.netty.handler.codec.MessageToByteEncoder",
            "io.netty.handler.codec.MessageToMessageEncoder",
            "io.netty.handler.codec.MessageToMessageDecoder",
            "io.netty.handler.codec.MessageToMessageCodec",
            "io.netty.handler.codec.ByteToMessageCodec",
            "io.netty.channel.SimpleChannelInboundHandler",
            "io.netty.channel.SimpleUserEventChannelHandler",
            "io.netty.resolver.AbstractAddressResolver");

    @Override
    protected void setup() {
        keep(selectClasses(present(type -> type.hasAnnotation(Reflectable.class))));
        for (String pattern : patterns(PATTERNS)) {
            keep(selectClasses(present(type -> GlobMatch.match(pattern, type.name()))));
        }
        for (String pattern : patterns(PROXIES)) {
            selectClasses(present(type -> type.isInterface()
                    && GlobMatch.match(pattern, type.name())))
                    .foundByName()
                    .proxyable();
        }

        for (String pattern : patterns(CONVERTED)) {
            selectClasses(present(type -> GlobMatch.match(pattern, type.name())))
                    .foundByName()
                    .reflectableMethods(ReflectableClasses::convertsFromText);
        }

        // classpath scans load every listed class
        for (String pattern : patterns(SCANNED)) {
            selectClasses(present(type -> GlobMatch.match(pattern, type.name()))).foundByName();
        }

        Set<String> preserved = listed(PRESERVED);
        if (!preserved.isEmpty()) {
            selectClasses(present(type -> preserved.contains(type.name())))
                    .foundByName()
                    .reflectableMethods(method -> Modifier.isStatic(method.modifiers()));
        }

        Map<String, Set<String>> reflected = members(listed(REFLECTED));
        if (!reflected.isEmpty()) {
            selectClasses(present(type -> reflected.containsKey(type.name())))
                    .foundByName()
                    .reflectableMembers(member -> listsMember(
                            reflected.get(member.declaringClass().name()), member));
        }

        IntrospectClass<?> serializable = environment().findClass("java.io.Serializable");
        externalizable = environment().findClass("java.io.Externalizable");
        List<String> serialized = serialized(environment().property(SERIALIZED));
        if (serializable != null && !serialized.isEmpty()) {
            selectClasses(present(type -> !type.isInterface() && !jdk(type.name())
                    && serializable.isAssignableFrom(type)
                    && serialized.stream().anyMatch(glob -> GlobMatch.match(glob, type.name()))))
                    .foundByName()
                    .reflectableMembers(this::serializes);
        }
        for (String capture : TYPE_CAPTURES) {
            IntrospectClass<?> base = environment().findClass(capture);
            if (base != null) {
                selectClasses(present(base::isAssignableFrom))
                        .reflectableMethods(method -> method.name().equals("$flagon$reflection"));
            }
        }
        selectClasses(present(type -> type.name().equals("java.lang.Throwable")))
                .reflectableMembers(member -> member.name().equals("message")
                        || member.name().equals("cause"));

        Set<String> constructed = listed(CONSTRUCTED);
        if (!constructed.isEmpty()) {
            selectClasses(present(type -> constructed.contains(type.name())))
                    .foundByName()
                    .reflectableMethods(IntrospectMethod::isConstructor);
        }
    }

    private static Predicate<IntrospectClass<?>> present(Predicate<IntrospectClass<?>> test) {
        return type -> type != null && test.test(type);
    }

    private boolean serializes(IntrospectMember member) {
        // enum constants go by name only
        if (isEnum(member.declaringClass())) {
            return false;
        }
        if (member instanceof IntrospectField field) {
            return !Modifier.isStatic(field.modifiers()) || SERIAL_STATICS.contains(field.name());
        }
        IntrospectMethod method = (IntrospectMethod) member;
        if (!method.isConstructor()) {
            return SERIAL_METHODS.contains(method.name());
        }
        IntrospectClass<?> owner = method.declaringClass();
        List<? extends IntrospectParameter> parameters = method.parameters();
        if (owner.isRecord()) {
            return true;
        }
        if (parameters.isEmpty()) {
            return externalizable != null && externalizable.isAssignableFrom(owner);
        }
        return parameters.size() == 1 && UNCONSTRUCTED.equals(parameters.get(0).type().name());
    }

    private static boolean isEnum(IntrospectClass<?> type) {
        IntrospectClass<?> parent = type.superclass();
        return type.isEnum() || parent != null && parent.isEnum();
    }

    private static boolean jdk(String name) {
        return name.startsWith("java.") || name.startsWith("javax.") || name.startsWith("jdk.")
                || name.startsWith("sun.") || name.startsWith("org.teavm.");
    }

    private static boolean convertsFromText(IntrospectMethod method) {
        if (!Modifier.isPublic(method.modifiers()) || method.parameters().size() != 1
                || !"java.lang.String".equals(method.parameters().get(0).type().name())) {
            return false;
        }
        return method.isConstructor()
                || Modifier.isStatic(method.modifiers()) && "valueOf".equals(method.name());
    }

    // class or class#member lines, as app-entry writes them from graalvm metadata
    private static Map<String, Set<String>> members(Set<String> lines) {
        Map<String, Set<String>> members = new HashMap<>();
        for (String line : lines) {
            int hash = line.indexOf('#');
            String type = hash < 0 ? line : line.substring(0, hash);
            Set<String> named = members.computeIfAbsent(type, unused -> new HashSet<>());
            if (hash >= 0) {
                named.add(line.substring(hash + 1));
            }
        }
        return members;
    }

    private static boolean listsMember(Set<String> named, IntrospectMember member) {
        if (named == null) {
            return false;
        }
        if (member instanceof IntrospectField field) {
            return named.contains("*fields") || named.contains(field.name());
        }
        IntrospectMethod method = (IntrospectMethod) member;
        String name = method.isConstructor() ? "<init>" : method.name();
        StringBuilder signature = new StringBuilder(name).append('(');
        for (IntrospectParameter parameter : method.parameters()) {
            if (signature.charAt(signature.length() - 1) != '(') {
                signature.append(',');
            }
            signature.append(typeName(parameter.type()));
        }
        return named.contains(method.isConstructor() ? "*constructors" : "*methods")
                || named.contains(name) || named.contains(signature.append(')').toString());
    }

    private static String typeName(IntrospectClass<?> type) {
        return type.isArray() ? typeName(type.componentType()) + "[]" : type.name();
    }

    private static void keep(ClassPolicy chosen) {
        chosen.foundByName().reflectableMembers(member -> true);
    }

    private List<String> patterns(String property) {
        return globs(environment().property(property));
    }

    // unset serializes every class
    private static List<String> serialized(String listed) {
        return listed == null ? List.of("**") : globs(listed);
    }

    private static List<String> globs(String listed) {
        List<String> patterns = new ArrayList<>();
        if (listed == null) {
            return patterns;
        }
        for (String pattern : listed.split("[,\\s]+")) {
            if (!pattern.isEmpty()) {
                patterns.add(pattern);
            }
        }
        return patterns;
    }

    private Set<String> listed(String resource) {
        Set<String> classes = new LinkedHashSet<>();
        Iterator<Resource> lists = environment().resources(resource);
        while (lists.hasNext()) {
            try (InputStream list = lists.next().open()) {
                for (String line : new String(list.readAllBytes(), StandardCharsets.UTF_8)
                        .split("\\R")) {
                    if (!line.isBlank()) {
                        classes.add(line.trim());
                    }
                }
            } catch (IOException unreadable) {
                throw new UncheckedIOException("cannot read " + resource, unreadable);
            }
        }
        return classes;
    }
}
