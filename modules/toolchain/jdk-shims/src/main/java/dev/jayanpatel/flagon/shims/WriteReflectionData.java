package dev.jayanpatel.flagon.shims;

import org.teavm.extension.spi.GlobMatch;
import org.teavm.model.AccessLevel;
import org.teavm.model.BasicBlock;
import org.teavm.model.ClassHierarchy;
import org.teavm.model.ClassReader;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.ElementModifier;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReader;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.model.emit.ValueEmitter;
import org.teavm.model.instructions.ExitInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class WriteReflectionData implements TeaVMPlugin, ClassHolderTransformer {
    public static final String METHOD = "$flagon$reflection";

    private static final String REFLECTABLE = "dev.jayanpatel.flagon.reflect.Reflectable";
    private static final String PATTERNS = "flagon.reflect.classes";
    private static final String SERIALIZED = "flagon.reflect.serializable";
    private static final String[] NOT_OURS = {"java.", "javax.", "jdk.", "sun.", "org.teavm.",
        "dev.jayanpatel.flagon.platform.", "dev.jayanpatel.flagon.runtime."};
    private static final MethodDescriptor DESCRIPTOR = new MethodDescriptor(METHOD,
            ValueType.parse(Object[].class));
    public static final String UNCONSTRUCTED = "dev.jayanpatel.flagon.serial.Unconstructed";
    private static final String SERIALIZABLE = "java.io.Serializable";
    private static final String EXTERNALIZABLE = "java.io.Externalizable";
    // these read the subclass's generic superclass
    private static final String[] TYPE_CAPTURES = {"com.google.common.reflect.TypeCapture",
        "com.google.gson.reflect.TypeToken", "com.fasterxml.jackson.core.type.TypeReference"};

    private static final String REFLECTED = "META-INF/flagon/reflected.txt";

    private final List<String> patterns = new ArrayList<>();
    private final Set<String> reflected = new HashSet<>();
    private final List<String> serialized = new ArrayList<>();
    private ClassLoader loader;

    @Override
    public void install(TeaVMHost host) {
        loader = BuildClasspath.of(host);
        globs(host.getProperties().getProperty(PATTERNS, ""), patterns);
        for (String line : KeepNamedClasses.listed(loader, REFLECTED)) {
            int member = line.indexOf('#');
            reflected.add(member < 0 ? line : line.substring(0, member));
        }
        // unset serializes every class
        globs(host.getProperties().getProperty(SERIALIZED, "**"), serialized);
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        String name = type.getName();
        if (notOurs(name) || type.getMethod(DESCRIPTOR) != null) {
            return;
        }
        boolean full = reflectable(type);
        ClassHierarchy hierarchy = context.getHierarchy();
        boolean serial = !type.hasModifier(ElementModifier.INTERFACE)
                && matches(serialized, name)
                && hierarchy.isSuperType(SERIALIZABLE, name, false);
        boolean generic = !full && capturesType(hierarchy, name);
        if (!full && !generic && !serial) {
            return;
        }
        byte[] bytes = read(name);
        if (bytes == null) {
            return;
        }
        ClassFacts facts = ClassFacts.read(bytes);
        Set<String> classes = new LinkedHashSet<>();
        String data = ReflectionLines.write(facts, full, generic, serial, classes);
        if (!data.isEmpty()) {
            type.addMethod(method(data, classes, context));
        }
        if (serial && !facts.record && !type.hasModifier(ElementModifier.ABSTRACT)
                && !type.hasModifier(ElementModifier.ENUM)
                && !hierarchy.isSuperType(EXTERNALIZABLE, name, false)) {
            MethodHolder constructor = serialConstructor(type, hierarchy);
            if (constructor != null) {
                type.addMethod(constructor);
            }
        }
    }

    private static MethodHolder serialConstructor(ClassHolder type, ClassHierarchy hierarchy) {
        String parent = type.getParent();
        while (parent != null && !parent.startsWith("java.")
                && hierarchy.isSuperType(SERIALIZABLE, parent, false)) {
            ClassReader above = hierarchy.getClassSource().get(parent);
            parent = above == null ? null : above.getParent();
        }
        if (parent == null) {
            return null;
        }
        ClassReader made = hierarchy.getClassSource().get(parent);
        MethodReader plain = made == null ? null
                : made.getMethod(new MethodDescriptor("<init>", ValueType.VOID));
        if (plain == null) {
            return null;
        }
        MethodHolder constructor = new MethodHolder("<init>", ValueType.object(UNCONSTRUCTED),
                ValueType.VOID);
        constructor.setLevel(AccessLevel.PUBLIC);
        constructor.getModifiers().add(ElementModifier.SYNTHETIC);
        Program program = new Program();
        Variable self = program.createVariable();
        program.createVariable();
        BasicBlock block = program.createBasicBlock();
        InvokeInstruction call = new InvokeInstruction();
        call.setType(InvocationType.SPECIAL);
        call.setInstance(self);
        call.setMethod(new MethodReference(parent, "<init>", ValueType.VOID));
        block.add(call);
        block.add(new ExitInstruction());
        constructor.setProgram(program);
        return constructor;
    }

    private boolean reflectable(ClassHolder type) {
        return type.getAnnotations().get(REFLECTABLE) != null || matches(patterns, type.getName())
                || reflected.contains(type.getName());
    }

    private static boolean capturesType(ClassHierarchy hierarchy, String name) {
        for (String capture : TYPE_CAPTURES) {
            if (hierarchy.isSuperType(capture, name, false)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(List<String> globs, String name) {
        for (String glob : globs) {
            if (GlobMatch.match(glob, name)) {
                return true;
            }
        }
        return false;
    }

    private static void globs(String listed, List<String> into) {
        for (String glob : listed.split("[,\\s]+")) {
            if (!glob.isEmpty()) {
                into.add(glob);
            }
        }
    }

    private static MethodHolder method(String data, Set<String> classes,
                                       ClassHolderTransformerContext context) {
        MethodHolder method = new MethodHolder(DESCRIPTOR);
        method.setLevel(AccessLevel.PUBLIC);
        method.getModifiers().add(ElementModifier.STATIC);
        method.getModifiers().add(ElementModifier.SYNTHETIC);
        ProgramEmitter emitter = ProgramEmitter.create(method, context.getHierarchy());
        ValueEmitter array = emitter.constructArray(Object.class, classes.size() + 1);
        array.setElement(0, emitter.constant(data));
        int at = 1;
        for (String internal : classes) {
            array.setElement(at++, emitter.constant(ValueType.object(internal.replace('/', '.'))));
        }
        array.returnValue();
        return method;
    }

    private byte[] read(String name) {
        try (InputStream in = loader.getResourceAsStream(name.replace('.', '/') + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    private static boolean notOurs(String name) {
        for (String prefix : NOT_OURS) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
