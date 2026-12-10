package dev.jayanpatel.flagon.lwjgl;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

// checks our classes against the real lwjgl jars, never loading them
final class RealSurface {
    // from Struct and Pointer.Default, in the core jar
    private static final Set<String> INHERITED = Set.of("free()V", "address()J");

    private RealSurface() {
    }

    static ClassModel parse(String jarProperty, Class<?> ours) throws IOException {
        try (ZipFile jar = new ZipFile(System.getProperty(jarProperty))) {
            var entry = jar.getEntry(ours.getName().replace('.', '/') + ".class");
            if (entry == null) {
                throw new IllegalStateException(ours.getName() + " is not in " + jarProperty);
            }
            return ClassFile.of().parse(jar.getInputStream(entry).readAllBytes());
        }
    }

    // public members here that the real class lacks or types differently
    static List<String> strays(ClassModel real, Class<?> ours) throws IllegalAccessException {
        Set<String> methods = new HashSet<>();
        for (MethodModel method : real.methods()) {
            if ((method.flags().flagsMask() & ClassFile.ACC_PUBLIC) != 0) {
                methods.add(method.methodName().stringValue() + method.methodType().stringValue()
                        + staticOf(method.flags().flagsMask()));
            }
        }
        Map<String, Object> fields = new HashMap<>();
        for (FieldModel field : real.fields()) {
            Object value = field.findAttribute(Attributes.constantValue())
                    .map(constant -> constant.constant().constantValue()).orElse(null);
            fields.put(field.fieldName().stringValue() + field.fieldType().stringValue(), value);
        }
        List<String> strays = new ArrayList<>();
        for (Method method : ours.getDeclaredMethods()) {
            check(method, method.getName(), method.getReturnType(), methods, strays);
        }
        for (Constructor<?> constructor : ours.getDeclaredConstructors()) {
            check(constructor, "<init>", void.class, methods, strays);
        }
        for (Field field : ours.getDeclaredFields()) {
            if (!Modifier.isPublic(field.getModifiers())) {
                continue;
            }
            String key = field.getName() + field.getType().descriptorString();
            if (!fields.containsKey(key)) {
                strays.add(ours.getSimpleName() + "." + key);
            } else if (fields.get(key) != null && !fields.get(key).equals(field.get(null))) {
                strays.add(ours.getSimpleName() + "." + field.getName() + " = " + field.get(null)
                        + ", real " + fields.get(key));
            }
        }
        return strays;
    }

    // real constants missing here
    static List<String> missingConstants(ClassModel real, Class<?> ours) {
        List<String> missing = new ArrayList<>();
        for (FieldModel field : real.fields()) {
            String name = field.fieldName().stringValue();
            if (field.findAttribute(Attributes.constantValue()).isPresent()) {
                try {
                    ours.getDeclaredField(name);
                } catch (NoSuchFieldException absent) {
                    missing.add(ours.getSimpleName() + "." + name);
                }
            }
        }
        return missing;
    }

    // real public static fields missing here, constant or not
    static List<String> missingFields(ClassModel real, Class<?> ours) {
        List<String> missing = new ArrayList<>();
        for (FieldModel field : real.fields()) {
            int flags = field.flags().flagsMask();
            if ((flags & ClassFile.ACC_PUBLIC) != 0 && (flags & ClassFile.ACC_STATIC) != 0) {
                try {
                    ours.getDeclaredField(field.fieldName().stringValue());
                } catch (NoSuchFieldException absent) {
                    missing.add(ours.getSimpleName() + "." + field.fieldName().stringValue());
                }
            }
        }
        return missing;
    }

    private static void check(Executable member, String name, Class<?> returned,
                              Set<String> real, List<String> strays) {
        int flags = member.getModifiers();
        if (!Modifier.isPublic(flags) || member.isSynthetic()) {
            return;
        }
        String form = name + MethodType.methodType(returned, member.getParameterTypes())
                .toMethodDescriptorString() + staticOf(flags & Modifier.STATIC);
        if (!real.contains(form) && !INHERITED.contains(form)) {
            strays.add(member.getDeclaringClass().getSimpleName() + "." + form);
        }
    }

    private static String staticOf(int flags) {
        return (flags & ClassFile.ACC_STATIC) != 0 ? " static" : "";
    }
}
