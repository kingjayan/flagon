package dev.jayanpatel.flagon.lwjgl.generator;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.Instruction;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.constantpool.DoubleEntry;
import java.lang.classfile.constantpool.FloatEntry;
import java.lang.classfile.constantpool.IntegerEntry;
import java.lang.classfile.constantpool.LongEntry;
import java.lang.classfile.constantpool.StringEntry;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

// writes org.lwjgl.vulkan from the real lwjgl-vulkan jar: structs over memory with the real
// layout, and function classes whose overloads call dev.jayanpatel.flagon.lwjgl.vulkan.Vk
public final class VulkanSources {
    private static final String PACKAGE = "org/lwjgl/vulkan/";
    private static final List<String> FUNCTIONS =
            List.of("VK10", "VK11", "VK12", "VK13", "KHRSurface", "KHRSwapchain");
    private static final Set<String> HANDLES = Set.of("VkInstance", "VkPhysicalDevice",
            "VkDevice", "VkQueue", "VkCommandBuffer");
    private static final Pattern VENDOR = Pattern.compile(".*[a-z0-9][A-Z]{2,}");
    // extension structs games chain in, beyond the core ones and their aliases
    private static final Set<String> EXTENSIONS = Set.of("VkPhysicalDeviceMultiDrawPropertiesEXT",
            "VkPhysicalDeviceMultiDrawFeaturesEXT", "VkMultiDrawInfoEXT",
            "VkMultiDrawIndexedInfoEXT", "VkPhysicalDevicePortabilitySubsetFeaturesKHR",
            "VkCalibratedTimestampInfoKHR", "VkDebugUtilsMessengerCreateInfoEXT");
    // callback classes written by hand beside the generated ones
    private static final Set<String> CALLBACKS = Set.of("VkDebugUtilsMessengerCallbackEXT");
    private static final Map<String, String> BUFFERS = Map.of(
            "java/nio/ByteBuffer", "ByteBuffer", "java/nio/ShortBuffer", "ShortBuffer",
            "java/nio/IntBuffer", "IntBuffer", "java/nio/LongBuffer", "LongBuffer",
            "java/nio/FloatBuffer", "FloatBuffer", "java/nio/DoubleBuffer", "DoubleBuffer",
            "org/lwjgl/PointerBuffer", "PointerBuffer");
    private static final Map<String, Integer> ELEMENT_BYTES = Map.of("ByteBuffer", 1,
            "ShortBuffer", 2, "IntBuffer", 4, "LongBuffer", 8, "FloatBuffer", 4,
            "DoubleBuffer", 8, "PointerBuffer", 8);
    private static final Map<String, String> OTHER_TYPES = Map.of(
            "java/lang/CharSequence", "CharSequence", "java/lang/String", "String",
            "org/lwjgl/system/MemoryStack", "MemoryStack",
            "java/util/function/Consumer", "Consumer", "java/nio/Buffer", "Buffer");

    private final ZipFile jar;
    private final Map<String, ClassModel> models = new HashMap<>();
    private final Map<String, Layout> layouts = new HashMap<>();
    private final Set<String> structs = new LinkedHashSet<>();
    private final List<String> facade = new ArrayList<>();
    // signatures each written class declares, so aliases override only those
    private final Map<String, Set<String>> declared = new HashMap<>();

    private VulkanSources(ZipFile jar) {
        this.jar = jar;
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[1]);
        try (ZipFile jar = new ZipFile(args[0])) {
            new VulkanSources(jar).write(out.resolve("org/lwjgl/vulkan"));
        }
    }

    private void write(Path out) throws IOException {
        if (Files.isDirectory(out)) {
            try (var old = Files.list(out)) {
                for (Path file : old.toList()) {
                    Files.delete(file);
                }
            }
        }
        Files.createDirectories(out);
        select();
        List<String> ordered = new ArrayList<>(structs);
        ordered.sort(Comparator.comparingInt(this::depth));
        for (String name : ordered) {
            Files.writeString(out.resolve(name + ".java"), new StructWriter(name).source());
        }
        for (String name : FUNCTIONS) {
            Files.writeString(out.resolve(name + ".java"), functions(name));
        }
        // what Vk must declare, for its author
        Files.write(out.resolve("facade.txt"), facade);
    }

    // ---- class models

    private ClassModel model(String name) {
        return models.computeIfAbsent(name, key -> {
            ZipEntry entry = jar.getEntry(PACKAGE + key + ".class");
            if (entry == null) {
                return null;
            }
            try {
                return ClassFile.of().parse(jar.getInputStream(entry).readAllBytes());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private boolean isStruct(String name) {
        ClassModel model = model(name);
        if (model == null || model.superclass().isEmpty()) {
            return false;
        }
        String parent = aliased(name);
        return parent != null ? isStruct(parent)
                : model.superclass().get().asInternalName().equals("org/lwjgl/system/Struct");
    }

    // the struct a vendor alias such as VkRenderingInfoKHR extends, if any
    private String aliased(String name) {
        ClassModel model = model(name);
        return model == null ? null : model.superclass()
                .map(type -> type.asInternalName())
                .filter(type -> type.startsWith(PACKAGE + "Vk") && !type.contains("$"))
                .map(type -> type.substring(PACKAGE.length())).orElse(null);
    }

    // core structs, the extensions above, and aliases of either
    private boolean wanted(String name) {
        String parent = aliased(name);
        return parent != null ? wanted(parent)
                : !VENDOR.matcher(name).matches() || EXTENSIONS.contains(name);
    }

    private int depth(String name) {
        String parent = aliased(name);
        return parent == null ? 0 : 1 + depth(parent);
    }

    // vulkan structs named in the chosen functions, every core struct, and what they hold
    private void select() {
        Deque<String> pending = new ArrayDeque<>();
        for (String function : FUNCTIONS) {
            for (MethodModel method : model(function).methods()) {
                for (String type : referenced(method.methodTypeSymbol())) {
                    pending.add(type);
                }
            }
        }
        jar.stream().map(ZipEntry::getName)
                .filter(entry -> entry.startsWith(PACKAGE + "Vk") && !entry.contains("$"))
                .map(entry -> entry.substring(PACKAGE.length(), entry.length() - 6))
                .filter(this::wanted)
                .forEach(pending::add);
        while (!pending.isEmpty()) {
            String name = pending.poll();
            if (structs.contains(name) || !isStruct(name)) {
                continue;
            }
            structs.add(name);
            if (aliased(name) != null) {
                pending.add(aliased(name));
            }
            for (Member member : layout(name).members) {
                if (member.struct != null) {
                    pending.add(member.struct);
                }
            }
        }
    }

    private static List<String> referenced(MethodTypeDesc type) {
        List<String> names = new ArrayList<>();
        List<ClassDesc> all = new ArrayList<>(type.parameterList());
        all.add(type.returnType());
        for (ClassDesc desc : all) {
            while (desc.isArray()) {
                desc = desc.componentType();
            }
            if (desc.isClassOrInterface() && desc.packageName().equals("org.lwjgl.vulkan")) {
                String simple = desc.displayName();
                int dollar = simple.indexOf('$');
                names.add(dollar < 0 ? simple : simple.substring(0, dollar));
            }
        }
        return names;
    }

    // ---- layout

    enum Kind { VALUE, STRING, POINTERS, INLINE, STRUCT, STRUCTS, STRUCT_POINTER,
        STRUCTS_POINTER }

    static final class Member {
        String name;
        String field;
        Kind kind;
        char primitive;
        String buffer;
        String struct;
        int length;
        String count;
        boolean capacity;
        int offset;
        int size;
        int align;
    }

    static final class Layout {
        final List<Member> members = new ArrayList<>();
        final Map<String, Member> byName = new HashMap<>();
        int size;
        int align;
    }

    private Layout layout(String name) {
        Layout known = layouts.get(name);
        if (known != null) {
            return known;
        }
        String parent = aliased(name);
        if (parent != null) {
            Layout inherited = layout(parent);
            layouts.put(name, inherited);
            return inherited;
        }
        ClassModel model = model(name);
        Layout layout = new Layout();
        layouts.put(name, layout);
        for (FieldModel field : model.fields()) {
            String id = field.fieldName().stringValue();
            if (field.flags().has(AccessFlag.STATIC) && field.fieldType().stringValue().equals("I")
                    && !id.equals("SIZEOF") && !id.equals("ALIGNOF")) {
                Member member = member(name, model, id);
                layout.members.add(member);
                layout.byName.put(member.name, member);
            }
        }
        List<int[]> raw = rawLayout(name, model);
        if (raw.size() != layout.members.size()) {
            throw new IllegalStateException(name + " lays out " + raw.size() + " members for "
                    + layout.members.size() + " fields");
        }
        boolean union = calls(model, "<clinit>", "__union");
        int offset = 0;
        int align = 1;
        for (int at = 0; at < raw.size(); at++) {
            Member member = layout.members.get(at);
            member.size = raw.get(at)[0];
            member.align = raw.get(at)[1];
            if (member.length < 0) {
                member.length = member.size / (member.kind == Kind.STRUCTS
                        ? layout(member.struct).size : ELEMENT_BYTES.get(member.buffer));
            }
            member.offset = union ? 0 : roundUp(offset, member.align);
            offset = union ? Math.max(offset, member.size) : member.offset + member.size;
            align = Math.max(align, member.align);
        }
        layout.size = roundUp(offset, align);
        layout.align = align;
        return layout;
    }

    // {size, alignment} per member, from the __member and __array calls in <clinit>
    private List<int[]> rawLayout(String name, ClassModel model) {
        Deque<Integer> stack = new ArrayDeque<>();
        List<int[]> raw = new ArrayList<>();
        for (MethodModel method : model.methods()) {
            if (!method.methodName().equalsString("<clinit>")) {
                continue;
            }
            for (Instruction instruction : instructions(method)) {
                if (instruction instanceof ConstantInstruction constant
                        && constant.constantValue() instanceof Integer value) {
                    stack.push(value);
                } else if (instruction instanceof FieldInstruction field
                        && field.opcode() == Opcode.GETSTATIC) {
                    String owner = field.owner().asInternalName();
                    String id = field.name().stringValue();
                    if (id.equals("POINTER_SIZE")) {
                        stack.push(8);
                    } else if (owner.startsWith(PACKAGE) && (id.equals("SIZEOF")
                            || id.equals("ALIGNOF"))) {
                        Layout nested = layout(owner.substring(PACKAGE.length()));
                        stack.push(id.equals("SIZEOF") ? nested.size : nested.align);
                    }
                } else if (instruction instanceof InvokeInstruction invoke) {
                    String id = invoke.name().stringValue();
                    String type = invoke.typeSymbol().descriptorString();
                    switch (id + type.substring(0, type.indexOf(')') + 1)) {
                        case "__member(I)" -> {
                            int size = stack.pop();
                            raw.add(new int[] {size, size});
                        }
                        case "__member(II)" -> {
                            int alignment = stack.pop();
                            raw.add(new int[] {stack.pop(), alignment});
                        }
                        case "__array(II)" -> {
                            int length = stack.pop();
                            int size = stack.pop();
                            raw.add(new int[] {size * length, size});
                        }
                        case "__array(III)" -> {
                            int length = stack.pop();
                            int alignment = stack.pop();
                            raw.add(new int[] {stack.pop() * length, alignment});
                        }
                        case "__struct([Lorg/lwjgl/system/Struct$Member;)",
                             "__union([Lorg/lwjgl/system/Struct$Member;)" -> {
                            return raw;
                        }
                        default -> {
                            if (id.startsWith("__")) {
                                throw new IllegalStateException(name + " lays out with " + id
                                        + type);
                            }
                        }
                    }
                }
            }
        }
        throw new IllegalStateException(name + " has no layout");
    }

    private static int roundUp(int value, int align) {
        return (value + align - 1) / align * align;
    }

    private static boolean calls(ClassModel model, String method, String target) {
        for (MethodModel candidate : model.methods()) {
            if (candidate.methodName().equalsString(method)) {
                for (Instruction instruction : instructions(candidate)) {
                    if (instruction instanceof InvokeInstruction invoke
                            && invoke.name().equalsString(target)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static List<Instruction> instructions(MethodModel method) {
        List<Instruction> list = new ArrayList<>();
        CodeModel code = method.code().orElse(null);
        if (code != null) {
            for (CodeElement element : code) {
                if (element instanceof Instruction instruction) {
                    list.add(instruction);
                }
            }
        }
        return list;
    }

    // a member from its n-getter: what it reads, and from where
    private Member member(String owner, ClassModel model, String field) {
        MethodModel getter = null;
        for (MethodModel method : model.methods()) {
            String id = method.methodName().stringValue();
            MethodTypeDesc type = method.methodTypeSymbol();
            if (method.flags().has(AccessFlag.STATIC) && id.startsWith("n")
                    && id.substring(1).toUpperCase().equals(field)
                    && !type.returnType().descriptorString().equals("V")
                    && type.parameterCount() >= 1
                    && type.parameterType(0).descriptorString().equals("J")) {
                boolean plain = type.parameterCount() == 1;
                if (getter == null || plain) {
                    getter = method;
                }
            }
        }
        if (getter == null) {
            throw new IllegalStateException(owner + "." + field + " has no getter");
        }
        Member member = new Member();
        member.name = getter.methodName().stringValue().substring(1);
        member.field = field;
        member.capacity = getter.methodTypeSymbol().parameterCount() == 2;
        new Reader(owner, member).read(getter);
        return member;
    }

    // replays an n-getter on symbolic values to find the read and its count
    private final class Reader {
        private final String owner;
        private final Member member;
        private final Deque<String> stack = new ArrayDeque<>();

        Reader(String owner, Member member) {
            this.owner = owner;
            this.member = member;
        }

        void read(MethodModel getter) {
            String returned = getter.methodTypeSymbol().returnType().descriptorString();
            for (Instruction instruction : instructions(getter)) {
                Opcode op = instruction.opcode();
                if (instruction instanceof LoadInstruction load) {
                    stack.push(load.slot() == 0 ? "@struct" : "capacity");
                } else if (instruction instanceof FieldInstruction access) {
                    String id = access.name().stringValue();
                    stack.push(access.owner().asInternalName().equals(PACKAGE + owner)
                            ? "@" + id : "!" + id);
                } else if (instruction instanceof ConstantInstruction constant) {
                    Object value = constant.constantValue();
                    stack.push(value == null ? "null" : value.toString());
                } else if (instruction instanceof InvokeInstruction invoke) {
                    invoke(invoke, returned);
                } else if (op == Opcode.LADD) {
                    String right = stack.pop();
                    String left = stack.pop();
                    stack.push(left.equals("@struct") ? "&" + right.substring(1)
                            : "(" + left + " + " + right + ")");
                } else if (op == Opcode.I2L) {
                    continue;
                } else if (op == Opcode.L2I) {
                    stack.push("(int) " + stack.pop());
                } else if (binary(op) != null) {
                    String right = stack.pop();
                    String left = stack.pop();
                    stack.push("(" + left + " " + binary(op) + " " + right + ")");
                } else if (op.kind() != Opcode.Kind.RETURN) {
                    throw new IllegalStateException(owner + "." + member.name + " reads with "
                            + op);
                }
            }
            if (member.kind == null) {
                throw new IllegalStateException(owner + "." + member.name + " has no read");
            }
        }

        private String binary(Opcode op) {
            return switch (op) {
                case IADD -> "+";
                case ISUB -> "-";
                case IMUL -> "*";
                case IDIV -> "/";
                case ISHR -> ">>";
                case IUSHR -> ">>>";
                case ISHL -> "<<";
                case IAND -> "&";
                case IOR -> "|";
                default -> null;
            };
        }

        private void invoke(InvokeInstruction invoke, String returned) {
            String target = invoke.owner().asInternalName();
            String id = invoke.name().stringValue();
            MethodTypeDesc type = invoke.typeSymbol();
            List<String> args = new ArrayList<>();
            for (int at = 0; at < type.parameterCount(); at++) {
                args.addFirst(stack.pop());
            }
            if (invoke.opcode() == Opcode.INVOKEVIRTUAL) {
                stack.pop();
            }
            String result = type.returnType().descriptorString();
            if (target.equals("sun/misc/Unsafe") || (target.equals("org/lwjgl/system/MemoryUtil")
                    && id.startsWith("memGet") && !id.equals("memGetAddress"))) {
                value(args.getLast(), result.charAt(0));
            } else if (id.equals("memGetAddress")) {
                String at = args.getFirst();
                if (result.equals(returned) && member.kind == null) {
                    value(at, 'J');
                }
                stack.push("*" + at.substring(1));
            } else if (target.equals("org/lwjgl/system/MemoryUtil")) {
                String buffer = BUFFERS.get(type.returnType().descriptorString()
                        .replaceAll("^L|;$", ""));
                if (id.startsWith("memByteBufferNT") || id.startsWith("memUTF8")) {
                    member.kind = Kind.STRING;
                    member.buffer = "ByteBuffer";
                } else if (buffer != null && args.getFirst().startsWith("&")) {
                    member.kind = Kind.INLINE;
                    member.buffer = buffer;
                    length(args.get(1));
                } else if (buffer != null) {
                    member.kind = Kind.POINTERS;
                    member.buffer = buffer;
                    member.count = args.get(1);
                } else {
                    throw new IllegalStateException(owner + "." + member.name + " calls " + id);
                }
                stack.push("result");
            } else if (target.startsWith(PACKAGE) && target.equals(PACKAGE + owner)
                    && id.startsWith("n")) {
                stack.push("#" + id.substring(1));
            } else if (target.startsWith(PACKAGE) && (id.equals("create")
                    || id.equals("createSafe"))) {
                String nested = target.substring(PACKAGE.length());
                boolean many = type.parameterCount() == 2;
                boolean pointer = args.getFirst().startsWith("*");
                member.struct = nested;
                member.kind = pointer ? (many ? Kind.STRUCTS_POINTER : Kind.STRUCT_POINTER)
                        : (many ? Kind.STRUCTS : Kind.STRUCT);
                if (many && pointer) {
                    member.count = args.get(1);
                } else if (many) {
                    length(args.get(1));
                }
                stack.push("result");
            } else if (target.equals("org/lwjgl/system/Checks")
                    || id.equals("address") || id.equals("memAddress")) {
                stack.push("ignored");
            } else {
                throw new IllegalStateException(owner + "." + member.name + " calls " + target
                        + "." + id);
            }
        }

        // a fixed array, or one whose getter shows only the first count elements
        private void length(String count) {
            if (count.matches("\\d+")) {
                member.length = Integer.parseInt(count);
            } else {
                member.length = -1;
                member.count = count;
            }
        }

        private void value(String at, char primitive) {
            if (member.kind == null && at.startsWith("&")) {
                member.kind = Kind.VALUE;
                member.primitive = primitive;
            }
            stack.push("value");
        }
    }

    // ---- types

    private String javaType(ClassDesc desc) {
        if (desc.isPrimitive()) {
            return desc.displayName();
        }
        if (desc.isArray()) {
            String component = javaType(desc.componentType());
            return component == null ? null : component + "[]";
        }
        String internal = desc.descriptorString().substring(1,
                desc.descriptorString().length() - 1);
        String buffer = BUFFERS.get(internal);
        if (buffer != null) {
            return buffer;
        }
        String other = OTHER_TYPES.get(internal);
        if (other != null) {
            return other;
        }
        if (internal.startsWith(PACKAGE)) {
            String simple = internal.substring(PACKAGE.length());
            if (CALLBACKS.contains(simple) || simple.endsWith("I")
                    && CALLBACKS.contains(simple.substring(0, simple.length() - 1))) {
                return simple;
            }
        }
        if (internal.startsWith(PACKAGE)) {
            String simple = internal.substring(PACKAGE.length());
            int dollar = simple.indexOf('$');
            String outer = dollar < 0 ? simple : simple.substring(0, dollar);
            if (structs.contains(outer) && (dollar < 0 || simple.endsWith("$Buffer"))) {
                return simple.replace('$', '.');
            }
            if (HANDLES.contains(simple)) {
                return simple;
            }
        }
        return null;
    }

    private static String imports() {
        return """
                import dev.jayanpatel.flagon.lwjgl.vulkan.Memory;
                import java.nio.Buffer;
                import java.nio.ByteBuffer;
                import java.nio.DoubleBuffer;
                import java.nio.FloatBuffer;
                import java.nio.IntBuffer;
                import java.nio.LongBuffer;
                import java.nio.ShortBuffer;
                import java.util.function.Consumer;
                import org.lwjgl.PointerBuffer;
                import org.lwjgl.system.MemoryStack;
                import org.lwjgl.system.MemoryUtil;
                import org.lwjgl.system.NativeResource;
                import org.lwjgl.system.Struct;
                import org.lwjgl.system.StructBuffer;
                """;
    }

    // ---- structs

    private final class StructWriter {
        private final String name;
        private final ClassModel model;
        private final Layout layout;
        private final String parent;
        private final StringBuilder out = new StringBuilder();
        private String target;

        StructWriter(String name) {
            this.name = name;
            this.model = model(name);
            this.layout = layout(name);
            this.parent = aliased(name);
            this.target = name;
        }

        String source() {
            if (parent != null) {
                return alias();
            }
            out.append("package org.lwjgl.vulkan;\n\n").append(imports()).append('\n');
            out.append("@SuppressWarnings({\"unused\", \"deprecation\"})\n");
            out.append("public class ").append(name).append(" extends Struct<").append(name)
                    .append("> implements NativeResource {\n");
            out.append("    public static final int SIZEOF = ").append(layout.size).append(";\n");
            out.append("    public static final int ALIGNOF = ").append(layout.align)
                    .append(";\n");
            for (Member member : layout.members) {
                out.append("    public static final int ").append(member.field).append(" = ")
                        .append(member.offset).append(";\n");
            }
            out.append("\n    public ").append(name).append("(ByteBuffer container) {\n")
                    .append("        super(Memory.container(container, SIZEOF));\n    }\n");
            out.append("\n    @Override\n    public int sizeof() {\n        return SIZEOF;\n"
                    + "    }\n");
            for (MethodModel method : model.methods()) {
                if (method.flags().has(AccessFlag.PUBLIC)
                        && !method.flags().has(AccessFlag.SYNTHETIC)
                        && !method.methodName().stringValue().startsWith("<")) {
                    if (method.flags().has(AccessFlag.STATIC)) {
                        factory(method);
                    } else {
                        instance(method, false);
                    }
                }
            }
            buffer();
            out.append("}\n");
            return out.toString();
        }

        private List<String> parameterTypes(MethodTypeDesc type) {
            List<String> types = new ArrayList<>();
            for (ClassDesc parameter : type.parameterList()) {
                types.add(javaType(parameter));
            }
            return types;
        }

        private void factory(MethodModel method) {
            String id = method.methodName().stringValue();
            MethodTypeDesc type = method.methodTypeSymbol();
            List<String> params = parameterTypes(type);
            String signature = String.join(",", params);
            boolean many = type.returnType().descriptorString().endsWith("$Buffer;");
            String result = many ? "Buffer" : name;
            // chain walkers read sType and pNext at any address; the base structs walk typed
            String typed = javaType(type.returnType());
            if (id.equals("npNext") && name.equals(typed)) {
                method("public static " + name, id, params, List.of("address"),
                        "long next = Memory.at(address, SIZEOF).getLong(PNEXT);\n"
                                + "return next == 0 ? null : new " + name
                                + "(Memory.at(next, SIZEOF));");
                return;
            }
            if (id.equals("npNext") && signature.equals("long," + name)) {
                method("public static void", id, params, List.of("address", "value"),
                        "Memory.at(address, SIZEOF).putLong(PNEXT, "
                                + "value == null ? 0 : value.address());");
                return;
            }
            switch (id + "(" + signature + ")") {
                case "nsType(long)" -> method("public static int", id, params, List.of("address"),
                        "return Memory.at(address, SIZEOF).getInt(STYPE);");
                case "nsType(long,int)" -> method("public static void", id, params,
                        List.of("address", "value"), "Memory.at(address, SIZEOF).putInt(STYPE, value);");
                case "npNext(long)" -> method("public static long", id, params, List.of("address"),
                        "return Memory.at(address, SIZEOF).getLong(PNEXT);");
                case "npNext(long,long)" -> method("public static void", id, params,
                        List.of("address", "value"), "Memory.at(address, SIZEOF).putLong(PNEXT, value);");
                default -> {
                }
            }
            String body = switch (id + "(" + signature + ")") {
                case "malloc()", "calloc()" ->
                        "return new " + name + "(MemoryUtil.memCalloc(SIZEOF));";
                case "create()" -> "return new " + name + "(Memory.allocate(SIZEOF));";
                case "create(long)" -> "return new " + name + "(Memory.at(address, SIZEOF));";
                case "createSafe(long)" ->
                        "return address == 0 ? null : new " + name
                                + "(Memory.at(address, SIZEOF));";
                case "malloc(MemoryStack)", "calloc(MemoryStack)" ->
                        "return new " + name + "(Memory.stack(stack, ALIGNOF, SIZEOF, "
                                + id.equals("calloc") + "));";
                case "malloc(int)", "calloc(int)" ->
                        "return new Buffer(MemoryUtil.memCalloc(capacity * SIZEOF));";
                case "create(int)" ->
                        "return new Buffer(Memory.allocate(capacity * SIZEOF));";
                case "create(long,int)" -> "return new Buffer(address, capacity);";
                case "createSafe(long,int)" ->
                        "return address == 0 ? null : new Buffer(address, capacity);";
                case "malloc(int,MemoryStack)", "calloc(int,MemoryStack)" ->
                        "return new Buffer(Memory.stack(stack, ALIGNOF, capacity * SIZEOF, "
                                + id.equals("calloc") + "));";
                case "mallocStack()", "callocStack()" ->
                        "return " + id.replace("Stack", "") + "(MemoryStack.stackGet());";
                case "mallocStack(MemoryStack)", "callocStack(MemoryStack)" ->
                        "return " + id.replace("Stack", "") + "(stack);";
                case "mallocStack(int)", "callocStack(int)" ->
                        "return " + id.replace("Stack", "") + "(capacity, MemoryStack.stackGet());";
                case "mallocStack(int,MemoryStack)", "callocStack(int,MemoryStack)" ->
                        "return " + id.replace("Stack", "") + "(capacity, stack);";
                default -> null;
            };
            if (body == null) {
                return;
            }
            List<String> names = new ArrayList<>();
            for (String param : params) {
                names.add(switch (param) {
                    case "long" -> "address";
                    case "int" -> "capacity";
                    default -> "stack";
                });
            }
            method("public static " + result, id, params, names, body);
        }

        // a vendor alias: the parent's layout, with setters and factories of its own type
        private String alias() {
            out.append("package org.lwjgl.vulkan;\n\n").append(imports()).append('\n');
            out.append("@SuppressWarnings({\"unused\", \"deprecation\"})\n");
            out.append("public class ").append(name).append(" extends ").append(parent)
                    .append(" {\n");
            out.append("    public ").append(name).append("(ByteBuffer container) {\n")
                    .append("        super(container);\n    }\n");
            for (MethodModel method : model.methods()) {
                if (method.flags().has(AccessFlag.PUBLIC)
                        && !method.flags().has(AccessFlag.SYNTHETIC)
                        && !method.methodName().stringValue().startsWith("<")) {
                    if (method.flags().has(AccessFlag.STATIC)) {
                        factory(method);
                    } else {
                        override(method, name, parent);
                    }
                }
            }
            target = name + ".Buffer";
            StringBuilder outer = new StringBuilder(out);
            out.setLength(0);
            ClassModel inner = model(name + "$Buffer");
            if (inner != null) {
                for (MethodModel method : inner.methods()) {
                    if (method.flags().has(AccessFlag.PUBLIC)
                            && !method.flags().has(AccessFlag.STATIC)
                            && !method.flags().has(AccessFlag.SYNTHETIC)
                            && !method.methodName().stringValue().startsWith("<")) {
                        override(method, name + ".Buffer", parent + ".Buffer");
                    }
                }
            }
            String methods = out.toString().replace("\n    ", "\n        ");
            out.setLength(0);
            out.append(outer);
            out.append("\n    public static class Buffer extends ").append(parent)
                    .append(".Buffer {\n");
            out.append("        public Buffer(ByteBuffer container) {\n")
                    .append("            super(container);\n        }\n");
            out.append("\n        public Buffer(long address, int capacity) {\n")
                    .append("            super(address, capacity);\n        }\n");
            out.append(methods).append("    }\n}\n");
            return out.toString();
        }

        // narrows a parent setter to the alias type
        private void override(MethodModel method, String self, String base) {
            String id = method.methodName().stringValue();
            MethodTypeDesc type = method.methodTypeSymbol();
            List<String> params = parameterTypes(type);
            if (!self.equals(javaType(type.returnType())) || params.contains(null)) {
                return;
            }
            List<String> inherited = new ArrayList<>();
            for (String param : params) {
                inherited.add(param.equals(name) ? parent : param);
            }
            Set<String> known = declared.getOrDefault(base, Set.of());
            if (!known.contains(id + inherited) && !known.contains(id + params)) {
                return;
            }
            List<String> names = new ArrayList<>();
            for (int at = 0; at < params.size(); at++) {
                names.add("arg" + at);
            }
            method("public " + self, id, params, names,
                    "super." + id + "(" + String.join(", ", names) + ");\nreturn this;");
        }

        private void method(String head, String id, List<String> types, List<String> names,
                            String body) {
            if (!head.contains(" static ")) {
                declared.computeIfAbsent(target, key -> new HashSet<>()).add(id + types);
            }
            out.append("\n    ").append(head).append(' ').append(id).append('(');
            for (int at = 0; at < types.size(); at++) {
                out.append(at == 0 ? "" : ", ").append(types.get(at)).append(' ')
                        .append(names.get(at));
            }
            out.append(") {\n");
            for (String line : body.split("\n")) {
                out.append("        ").append(line).append('\n');
            }
            out.append("    }\n");
        }

        // a struct method, or on the buffer its delegate to the current element
        private void instance(MethodModel method, boolean onBuffer) {
            String id = method.methodName().stringValue();
            MethodTypeDesc type = method.methodTypeSymbol();
            String returned = javaType(type.returnType());
            List<String> params = parameterTypes(type);
            if (returned == null || params.contains(null)) {
                return;
            }
            String body = onBuffer ? delegate(id, type, returned, params)
                    : body(id, type, returned, params);
            if (body == null) {
                return;
            }
            List<String> names = new ArrayList<>();
            for (int at = 0; at < params.size(); at++) {
                names.add(params.size() == 1 ? "value" : "arg" + at);
            }
            if (params.size() == 2 && params.getFirst().equals("int")) {
                names = List.of("index", "value");
            }
            if (id.equals("set") && params.size() > 1) {
                names = new ArrayList<>();
                for (int at = 0; at < params.size(); at++) {
                    names.add("arg" + at);
                }
            }
            if (params.size() == 1 && params.getFirst().equals("int") && returned != null
                    && !returned.equals(name) && !returned.equals(name + ".Buffer")) {
                Member member = layout.byName.get(id);
                names = List.of(member != null && member.capacity ? "capacity" : "index");
            }
            String typed = returned;
            List<String> fixed = new ArrayList<>(params);
            for (int at = 0; at < fixed.size(); at++) {
                if (fixed.get(at).equals("Consumer")) {
                    fixed.set(at, "Consumer<" + consumed(id, params) + ">");
                }
            }
            method("public " + typed, id, fixed, names, body);
        }

        private String consumed(String id, List<String> params) {
            Member member = layout.byName.get(id);
            String struct = member.struct;
            return member.kind == Kind.STRUCTS && params.size() == 1 ? struct + ".Buffer" : struct;
        }

        private String delegate(String id, MethodTypeDesc type, String returned,
                                List<String> params) {
            if (body(id, type, returned.equals(name + ".Buffer") ? name : returned, params)
                    == null) {
                return null;
            }
            List<String> args = new ArrayList<>();
            for (int at = 0; at < params.size(); at++) {
                args.add(params.size() == 1 ? "value" : "arg" + at);
            }
            if (params.size() == 2 && params.getFirst().equals("int")) {
                args = List.of("index", "value");
            }
            if (params.size() == 1 && params.getFirst().equals("int")
                    && !returned.equals(name + ".Buffer")) {
                Member member = layout.byName.get(id);
                args = List.of(member != null && member.capacity ? "capacity" : "index");
            }
            if (id.equals("set") && params.size() > 1) {
                args = new ArrayList<>();
                for (int at = 0; at < params.size(); at++) {
                    args.add("arg" + at);
                }
            }
            String call = "get(position())." + id + "(" + String.join(", ", args) + ")";
            return returned.equals(name + ".Buffer") ? call + ";\nreturn this;"
                    : "return " + call + ";";
        }

        private String body(String id, MethodTypeDesc type, String returned,
                            List<String> params) {
            boolean setter = returned.equals(name) && !params.isEmpty();
            Member named = layout.byName.get(id);
            if (id.equals("sizeof")) {
                return null;
            }
            if (id.equals("sType$Default")) {
                return "return sType(" + defaultType() + ");";
            }
            if (id.equals("set") && params.size() == 1 && params.getFirst().equals(name)) {
                return "Memory.copy(value, container, 0, SIZEOF);\nreturn this;";
            }
            if (id.equals("set") && (named == null || params.size() > 1)) {
                return setAll(type);
            }
            if (id.equals("pNext") && params.size() == 1 && structs.contains(params.getFirst())
                    && named != null && named.kind == Kind.VALUE) {
                return "return pNext(value.pNext(pNext()).address());";
            }
            if (named != null && params.size() == 1 && params.getFirst().endsWith("I")
                    && CALLBACKS.contains(params.getFirst().replaceAll("I$", ""))) {
                return "container.putLong(" + named.field + ", Memory.callback(value));\n"
                        + "return this;";
            }
            if (named != null && params.isEmpty() && CALLBACKS.contains(returned)) {
                return "return " + returned + ".createSafe(container.getLong(" + named.field
                        + "));";
            }
            Member member = layout.byName.get(id);
            if (member == null && id.endsWith("String")) {
                Member text = layout.byName.get(id.substring(0, id.length() - 6));
                if (text != null && params.isEmpty()) {
                    return text.kind == Kind.STRING
                            ? "return Memory.utf8(container.getLong(" + text.field + "));"
                            : "return Memory.utf8(container, " + text.field + ", "
                                    + text.length + ");";
                }
                return null;
            }
            if (member == null) {
                return null;
            }
            String at = member.field;
            return switch (member.kind) {
                case VALUE -> value(member, returned, params, setter);
                case STRING -> setter
                        ? point(member, "Memory.address(value)", "value")
                        : "return Memory.string(container.getLong(" + at + "));";
                case POINTERS -> {
                    if (setter) {
                        yield point(member, "Memory.address(value)", "value");
                    }
                    String count = member.capacity ? "capacity" : count(member.count);
                    yield "return Memory." + view(member.buffer) + "(container.getLong(" + at
                            + "), " + count + ");";
                }
                case INLINE -> inline(member, returned, params, setter);
                case STRUCT -> {
                    if (params.size() == 1 && params.getFirst().equals("Consumer")) {
                        yield "value.accept(" + id + "());\nreturn this;";
                    }
                    yield setter ? "Memory.copy(value, container, " + at + ", " + member.struct
                            + ".SIZEOF);\nreturn this;"
                            : "return new " + member.struct + "(Memory.slice(container, " + at
                                    + ", " + member.struct + ".SIZEOF));";
                }
                case STRUCTS -> structs(member, returned, params, setter);
                case STRUCT_POINTER -> setter
                        ? point(member, "Memory.address(value)", "value")
                        : "return " + member.struct + ".createSafe(container.getLong(" + at
                                + "));";
                case STRUCTS_POINTER -> setter
                        ? point(member, "Memory.address(value)", "value")
                        : "return " + member.struct + ".createSafe(container.getLong(" + at
                                + "), " + (member.capacity ? "capacity" : count(member.count))
                                + ");";
            };
        }

        private String value(Member member, String returned, List<String> params,
                             boolean setter) {
            String at = member.field;
            String accessor = switch (member.primitive) {
                case 'B' -> "";
                case 'S' -> "Short";
                case 'I' -> "Int";
                case 'F' -> "Float";
                case 'D' -> "Double";
                default -> "Long";
            };
            if (!setter) {
                if (!params.isEmpty()) {
                    return null;
                }
                String read = "container.get" + accessor + "(" + at + ")";
                return returned.equals("boolean") ? "return " + read + " != 0;"
                        : "return " + read + ";";
            }
            if (params.size() != 1) {
                return null;
            }
            String value = switch (params.getFirst()) {
                case "boolean" -> "value ? 1 : 0";
                case "byte", "short", "int", "long", "float", "double" -> "value";
                default -> HANDLES.contains(params.getFirst()) ? "Memory.address(value)" : null;
            };
            if (value == null) {
                return null;
            }
            String cast = switch (member.primitive) {
                case 'B' -> params.getFirst().equals("byte") ? "" : "(byte) ";
                case 'S' -> params.getFirst().equals("short") ? "" : "(short) ";
                default -> "";
            };
            String expression = value.startsWith("value ?") ? "(" + value + ")" : value;
            return "container.put" + accessor + "(" + at + ", " + cast + expression
                    + ");\nreturn this;";
        }

        private String inline(Member member, String returned, List<String> params,
                              boolean setter) {
            String at = member.field;
            int bytes = ELEMENT_BYTES.get(member.buffer);
            String accessor = switch (member.buffer) {
                case "ByteBuffer" -> "";
                case "ShortBuffer" -> "Short";
                case "IntBuffer" -> "Int";
                case "FloatBuffer" -> "Float";
                case "DoubleBuffer" -> "Double";
                default -> "Long";
            };
            String element = at + " + index * " + bytes;
            if (!setter && params.isEmpty()) {
                String shown = member.count == null ? Integer.toString(member.length)
                        : count(member.count);
                return "return Memory." + inlineView(member.buffer) + "(container, " + at + ", "
                        + shown + ");";
            }
            if (!setter && params.size() == 1) {
                return "return container.get" + accessor + "(" + element + ");";
            }
            if (setter && params.size() == 1 && params.getFirst().equals(member.buffer)) {
                return "Memory.copy(value, container, " + at + ", " + member.length + ");\n"
                        + "return this;";
            }
            if (setter && params.size() == 2) {
                String cast = member.buffer.equals("ByteBuffer") ? "(byte) "
                        : member.buffer.equals("ShortBuffer") ? "(short) " : "";
                return "container.put" + accessor + "(" + element + ", " + cast
                        + "value);\nreturn this;";
            }
            return null;
        }

        private String structs(Member member, String returned, List<String> params,
                               boolean setter) {
            String at = member.field;
            String size = member.struct + ".SIZEOF";
            String element = "Memory.slice(container, " + at + " + index * " + size + ", "
                    + size + ")";
            if (!setter && params.isEmpty()) {
                String shown = member.count == null ? Integer.toString(member.length)
                        : count(member.count);
                return "return new " + member.struct + ".Buffer(Memory.slice(container, " + at
                        + ", " + shown + " * " + size + "));";
            }
            if (!setter && params.size() == 1) {
                return "return new " + member.struct + "(" + element + ");";
            }
            if (params.size() == 1 && params.getFirst().equals("Consumer")) {
                return "value.accept(" + member.name + "());\nreturn this;";
            }
            if (params.size() == 2 && params.get(1).equals("Consumer")) {
                return "value.accept(" + member.name + "(index));\nreturn this;";
            }
            if (params.size() == 1) {
                return "for (int index = 0; index < Math.min(" + member.length
                        + ", value.remaining()); index++) {\n"
                        + "    Memory.copy(value.get(value.position() + index), container, " + at
                        + " + index * " + size + ", " + size + ");\n}\nreturn this;";
            }
            if (params.size() == 2) {
                return "Memory.copy(value, container, " + at + " + index * " + size + ", "
                        + size + ");\nreturn this;";
            }
            return null;
        }

        private String point(Member member, String address, String kept) {
            StringBuilder body = new StringBuilder("container.putLong(" + member.field + ", "
                    + address + ");\nkeep(" + member.field + ", " + kept + ");\n");
            String counted = countSetter(member);
            if (counted != null) {
                Member count = layout.byName.get(counted.substring(1));
                boolean always = counted.charAt(0) == '=';
                String put = "container.put" + (count.primitive == 'J' ? "Long" : "Int") + "("
                        + count.field + ", " + (count.primitive == 'J' ? "(long) " : "");
                if (always) {
                    body.append(put).append("(value == null ? 0 : value.remaining()));\n");
                } else {
                    body.append("if (value != null) {\n    ").append(put)
                            .append("value.remaining());\n}\n");
                }
            }
            return body.append("return this;").toString();
        }

        // =count when a null value zeroes it, ?count when only a value sets it
        private String countSetter(Member member) {
            for (MethodModel method : model.methods()) {
                MethodTypeDesc type = method.methodTypeSymbol();
                if (method.flags().has(AccessFlag.STATIC)
                        && method.methodName().equalsString("n" + member.name)
                        && type.returnType().descriptorString().equals("V")
                        && type.parameterCount() == 2) {
                    boolean zero = false;
                    String count = null;
                    for (Instruction instruction : instructions(method)) {
                        if (instruction.opcode() == Opcode.ICONST_0
                                || instruction.opcode() == Opcode.LCONST_0) {
                            zero = true;
                        }
                        if (instruction instanceof InvokeInstruction invoke
                                && invoke.owner().asInternalName().equals(PACKAGE + name)
                                && invoke.name().stringValue().startsWith("n")
                                && !invoke.name().equalsString("n" + member.name)) {
                            count = invoke.name().stringValue().substring(1);
                        }
                    }
                    return count == null ? null : (zero ? "=" : "?") + count;
                }
            }
            return null;
        }

        private String count(String expression) {
            StringBuilder out = new StringBuilder();
            java.util.regex.Matcher matcher = Pattern.compile("#(\\w+)").matcher(expression);
            while (matcher.find()) {
                Member count = layout.byName.get(matcher.group(1));
                String read = "container.get" + (count.primitive == 'J' ? "Long" : "Int") + "("
                        + count.field + ")";
                matcher.appendReplacement(out, count.primitive == 'J' ? "(int) " + read : read);
            }
            matcher.appendTail(out);
            return out.toString().replace("(int) (int) ", "(int) ");
        }

        private String setAll(MethodTypeDesc type) {
            int count = type.parameterCount();
            for (MethodModel method : model.methods()) {
                if (!method.methodName().equalsString("set")
                        || !method.methodTypeSymbol().equals(type)) {
                    continue;
                }
                StringBuilder body = new StringBuilder();
                int arg = 0;
                for (Instruction instruction : instructions(method)) {
                    if (instruction instanceof InvokeInstruction invoke
                            && invoke.owner().asInternalName().equals(PACKAGE + name)) {
                        body.append(invoke.name().stringValue()).append("(arg").append(arg++)
                                .append(");\n");
                    }
                }
                return arg == count ? body.append("return this;").toString() : null;
            }
            return null;
        }

        private int defaultType() {
            for (MethodModel method : model.methods()) {
                if (method.methodName().equalsString("sType$Default")) {
                    for (Instruction instruction : instructions(method)) {
                        if (instruction instanceof ConstantInstruction constant
                                && constant.constantValue() instanceof Integer value) {
                            return value;
                        }
                    }
                }
            }
            throw new IllegalStateException(name + " has no default type");
        }

        private void buffer() {
            target = name + ".Buffer";
            ClassModel inner = model(name + "$Buffer");
            out.append("\n    public static class Buffer extends StructBuffer<").append(name)
                    .append(", Buffer> implements NativeResource {\n");
            out.append("        public Buffer(ByteBuffer container) {\n")
                    .append("            super(container, SIZEOF, ").append(name)
                    .append("::new);\n        }\n");
            out.append("\n        public Buffer(long address, int capacity) {\n")
                    .append("            this(Memory.at(address, capacity * SIZEOF));\n"
                            + "        }\n");
            out.append("\n        @Override\n        protected Buffer wrap(ByteBuffer container) {\n")
                    .append("            return new Buffer(container);\n        }\n");
            if (inner != null) {
                StringBuilder outer = new StringBuilder(out);
                out.setLength(0);
                for (MethodModel method : inner.methods()) {
                    if (method.flags().has(AccessFlag.PUBLIC)
                            && !method.flags().has(AccessFlag.STATIC)
                            && !method.flags().has(AccessFlag.SYNTHETIC)
                            && !method.methodName().stringValue().startsWith("<")) {
                        instance(method, true);
                    }
                }
                String methods = out.toString().replace("\n    ", "\n        ");
                out.setLength(0);
                out.append(outer).append(methods);
            }
            out.append("    }\n");
        }
    }

    private static String view(String buffer) {
        return switch (buffer) {
            case "ByteBuffer" -> "bytes";
            case "ShortBuffer" -> "shorts";
            case "IntBuffer" -> "ints";
            case "LongBuffer" -> "longs";
            case "FloatBuffer" -> "floats";
            case "DoubleBuffer" -> "doubles";
            default -> "pointers";
        };
    }

    private static String inlineView(String buffer) {
        return "inline" + Character.toUpperCase(view(buffer).charAt(0))
                + view(buffer).substring(1);
    }

    // ---- function classes

    private String functions(String name) {
        ClassModel model = model(name);
        StringBuilder out = new StringBuilder("package org.lwjgl.vulkan;\n\n");
        out.append(imports()).append("import dev.jayanpatel.flagon.lwjgl.vulkan.Vk;\n\n");
        String parent = model.superclass().map(type -> type.asInternalName())
                .filter(type -> type.startsWith(PACKAGE))
                .map(type -> " extends " + type.substring(PACKAGE.length())).orElse("");
        out.append("@SuppressWarnings({\"unused\", \"deprecation\"})\n");
        out.append("public class ").append(name).append(parent).append(" {\n");
        for (FieldModel field : model.fields()) {
            if (field.flags().has(AccessFlag.PUBLIC) && field.flags().has(AccessFlag.STATIC)) {
                out.append("    public static final ")
                        .append(javaType(field.fieldTypeSymbol())).append(' ')
                        .append(field.fieldName().stringValue()).append(" = ")
                        .append(constant(field)).append(";\n");
            }
        }
        out.append("\n    protected ").append(name).append("() {\n")
                .append("        throw new UnsupportedOperationException();\n    }\n");
        Map<String, List<MethodModel>> overloads = new TreeMap<>();
        for (MethodModel method : model.methods()) {
            String id = method.methodName().stringValue();
            if (method.flags().has(AccessFlag.PUBLIC) && method.flags().has(AccessFlag.STATIC)
                    && !id.startsWith("n")) {
                overloads.computeIfAbsent(id, key -> new ArrayList<>()).add(method);
            }
        }
        for (Map.Entry<String, List<MethodModel>> entry : overloads.entrySet()) {
            List<String> canonical = canonical(entry.getKey(), entry.getValue());
            facade.add(javaType(entry.getValue().getFirst().methodTypeSymbol().returnType())
                    + " " + entry.getKey() + "(" + String.join(", ", canonical) + ")");
            for (MethodModel method : entry.getValue()) {
                overload(out, entry.getKey(), method, canonical);
            }
        }
        return out.append("}\n").toString();
    }

    private String constant(FieldModel field) {
        String id = field.fieldName().stringValue();
        var value = field.findAttribute(Attributes.constantValue());
        if (value.isEmpty()) {
            if (id.startsWith("VK_API_VERSION_1_")) {
                return "VK10.VK_MAKE_API_VERSION(0, 1, " + id.substring(17) + ", 0)";
            }
            if (id.equals("VK_HEADER_VERSION_COMPLETE")) {
                return "VK10.VK_MAKE_API_VERSION(0, 1, 3, VK10.VK_HEADER_VERSION)";
            }
            throw new IllegalStateException(id + " has no constant value");
        }
        var entry = value.get().constant();
        return switch (entry) {
            case IntegerEntry integer -> Integer.toString(integer.intValue());
            case LongEntry number -> number.longValue() + "L";
            case FloatEntry number -> number.floatValue() + "f";
            case DoubleEntry number -> Double.toString(number.doubleValue());
            case StringEntry text -> "\"" + text.stringValue() + "\"";
            default -> throw new IllegalStateException(id + " holds " + entry);
        };
    }

    // per position: one type, CharSequence for text, Buffer where element types differ
    private List<String> canonical(String id, List<MethodModel> methods) {
        List<Set<String>> seen = new ArrayList<>();
        for (MethodModel method : methods) {
            List<ClassDesc> params = method.methodTypeSymbol().parameterList();
            if (!seen.isEmpty() && seen.size() != params.size()) {
                throw new IllegalStateException(id + " overloads differ in arity");
            }
            for (int at = 0; at < params.size(); at++) {
                if (seen.size() <= at) {
                    seen.add(new LinkedHashSet<>());
                }
                seen.get(at).add(normalized(javaType(params.get(at))));
            }
        }
        List<String> canonical = new ArrayList<>();
        for (Set<String> types : seen) {
            if (types.size() == 1) {
                canonical.add(types.iterator().next());
            } else if (types.equals(Set.of("ByteBuffer", "CharSequence"))) {
                canonical.add("CharSequence");
            } else if (types.stream().allMatch(ELEMENT_BYTES::containsKey)) {
                canonical.add("Buffer");
            } else if (types.size() == 2 && types.contains("PointerBuffer")
                    && types.stream().anyMatch(HANDLES::contains)) {
                canonical.add("PointerBuffer");
            } else if (types.size() == 2 && types.stream().anyMatch(type -> types.contains(
                    boxed(type)))) {
                canonical.add(types.stream().filter(type -> type.endsWith("Buffer"))
                        .findFirst().orElseThrow());
            } else if (types.size() == 2 && types.stream().anyMatch(type -> types.contains(
                    type + ".Buffer"))) {
                canonical.add(types.stream().filter(type -> type.endsWith(".Buffer"))
                        .findFirst().orElseThrow());
            } else {
                throw new IllegalStateException(id + " mixes " + types);
            }
        }
        return canonical;
    }

    private static String boxed(String primitive) {
        return switch (primitive) {
            case "int" -> "IntBuffer";
            case "long" -> "LongBuffer";
            case "float" -> "FloatBuffer";
            default -> "";
        };
    }

    private static String normalized(String type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "int[]" -> "IntBuffer";
            case "long[]" -> "LongBuffer";
            case "float[]" -> "FloatBuffer";
            case "short[]" -> "ShortBuffer";
            case "double[]" -> "DoubleBuffer";
            default -> type;
        };
    }

    private void overload(StringBuilder out, String id, MethodModel method,
                          List<String> canonical) {
        MethodTypeDesc type = method.methodTypeSymbol();
        String returned = javaType(type.returnType());
        List<String> params = new ArrayList<>();
        for (ClassDesc parameter : type.parameterList()) {
            params.add(javaType(parameter));
        }
        if (returned == null || params.contains(null)) {
            throw new IllegalStateException(id + " uses a type with no source");
        }
        out.append("\n    public static ").append(returned).append(' ').append(id).append('(');
        List<String> args = new ArrayList<>();
        for (int at = 0; at < params.size(); at++) {
            String param = params.get(at);
            String arg = "arg" + at;
            out.append(at == 0 ? "" : ", ").append(param).append(' ').append(arg);
            String wanted = canonical.get(at);
            if (param.endsWith("[]")) {
                args.add(arg + " == null ? null : " + normalized(param) + ".wrap(" + arg + ")");
            } else if (wanted.equals("PointerBuffer") && HANDLES.contains(param)) {
                args.add("Memory.pointer(" + arg + ")");
            } else if (wanted.equals(boxed(param))) {
                args.add(wanted + ".wrap(new " + param + "[] {" + arg + "})");
            } else if (wanted.equals(param + ".Buffer")) {
                args.add("new " + wanted + "(Memory.at(" + arg + ".address(), " + param
                        + ".SIZEOF))");
            } else if (param.equals("ByteBuffer") && wanted.equals("CharSequence")) {
                args.add("Strings.of(" + arg + ")");
            } else {
                args.add(arg);
            }
        }
        out.append(") {\n        ").append(returned.equals("void") ? "" : "return ")
                .append("Vk.").append(id).append('(').append(String.join(", ", args))
                .append(");\n    }\n");
    }
}
