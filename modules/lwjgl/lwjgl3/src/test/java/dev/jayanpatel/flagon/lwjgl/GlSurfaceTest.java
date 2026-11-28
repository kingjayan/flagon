package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

/**
 * checks the desktop gl classes against lwjgl 3's: a call made here under any name has every
 * lwjgl 3 form, reachable from the same class, and every constant has lwjgl's value.
 */
class GlSurfaceTest {

    private static final String[] VERSIONS =
            {"11", "12", "13", "14", "15", "20", "21", "30", "31", "32", "33"};

    /** calls whose names look like a call made here but are other calls */
    private static final Set<String> OTHER = Set.of(
            // per draw buffer state, which webgl2 has only through an extension
            "glColorMaski", "glEnablei", "glDisablei", "glIsEnabledi", "glGetBooleani",
            "glGetBooleani_v");

    @Test
    void everyFormOfACallMadeHere() throws Exception {
        List<String> missing = new ArrayList<>();
        try (ZipFile jar = new ZipFile(System.getProperty("flagon.opengl"))) {
            for (String version : VERSIONS) {
                for (String suffix : new String[] {"C", ""}) {
                    String simple = "GL" + version + suffix;
                    var entry = jar.getEntry("org/lwjgl/opengl/" + simple + ".class");
                    ClassModel real = ClassFile.of().parse(
                            jar.getInputStream(entry).readAllBytes());
                    compare(simple, real, missing);
                }
            }
        }
        assertEquals(List.of(), missing);
    }

    private static void compare(String simple, ClassModel real, List<String> missing)
            throws Exception {
        Class<?> ours = Class.forName("org.lwjgl.opengl." + simple);
        Set<String> forms = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Method method : ours.getMethods()) {
            if (Modifier.isStatic(method.getModifiers())) {
                forms.add(method.getName() + MethodType.methodType(method.getReturnType(),
                        method.getParameterTypes()).toMethodDescriptorString());
                names.add(method.getName());
            }
        }
        for (MethodModel method : real.methods()) {
            String name = method.methodName().stringValue();
            int flags = method.flags().flagsMask();
            if ((flags & ClassFile.ACC_PUBLIC) == 0 || (flags & ClassFile.ACC_STATIC) == 0
                    || name.startsWith("ngl") || OTHER.contains(name)) {
                continue;
            }
            String form = name + method.methodType().stringValue();
            if (!forms.contains(form) && madeHere(name, names)) {
                missing.add(simple + "." + form);
            }
        }
        for (FieldModel field : real.fields()) {
            var constant = field.findAttribute(Attributes.constantValue());
            if (constant.isEmpty()) {
                continue;
            }
            String name = field.fieldName().stringValue();
            Object value = constant.get().constant().constantValue();
            Field mine;
            try {
                mine = ours.getField(name);
            } catch (NoSuchFieldException absent) {
                missing.add(simple + "." + name);
                continue;
            }
            if (!value.equals(mine.get(null))) {
                missing.add(simple + "." + name + " = " + value + ", here " + mine.get(null));
            }
        }
    }

    /** whether the call is made here, under its lwjgl 3 name or lwjgl 2's shorter one */
    private static boolean madeHere(String name, Set<String> names) {
        if (names.contains(name)) {
            return true;
        }
        String base = name.endsWith("v") ? name.substring(0, name.length() - 1) : name;
        if (names.contains(base)) {
            return true;
        }
        for (String type : new String[] {"i64", "ui", "f", "i", "d", "s", "b"}) {
            if (base.endsWith(type)
                    && names.contains(base.substring(0, base.length() - type.length()))) {
                return true;
            }
        }
        return false;
    }
}
