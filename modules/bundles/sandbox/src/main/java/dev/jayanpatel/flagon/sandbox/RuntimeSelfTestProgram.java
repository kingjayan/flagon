package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.Clock;
import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.platform.UnsupportedCapabilityException;
import dev.jayanpatel.flagon.runtime.Program;
import org.lwjgl.BufferUtils;
import org.lwjgl.MemoryUtil;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class RuntimeSelfTestProgram implements Program {
    private final List<String> failures = new ArrayList<>();
    private int checks;

    @Override
    public String id() {
        return "selftest";
    }

    @Override
    public String description() {
        return "verifies core java semantics in the browser";
    }

    @Override
    public void run(String[] arguments) {
        ConsoleSink console = Platforms.get().console();
        failures.clear();
        checks = 0;

        integerArithmetic();
        floatingPoint();
        strings();
        arrays();
        collections();
        exceptions();
        polymorphism();
        lambdasAndClosures();
        clockBehaviour();
        nioBuffers();
        reflection();
        optedInReflection();
        classFileReflection();
        classDefinition();
        entryPointArguments(arguments);

        console.info("selftest: " + (checks - failures.size()) + "/" + checks + " checks passed");
        if (!failures.isEmpty()) {
            for (String failure : failures) {
                console.error("selftest failure: " + failure, null);
            }
            throw new AssertionError(failures.size() + " of " + checks
                    + " self-test checks failed");
        }
    }

    private void integerArithmetic() {
        check("int add", 7, 3 + 4);
        check("int div truncation", -2, -7 / 3);
        check("int mod sign", -1, -7 % 3);
        check("int overflow wraps", Integer.MIN_VALUE, Integer.MAX_VALUE + 1);
        check("long math", 9_007_199_254_740_993L, (1L << 53) + 1L);
        check("long overflow wraps", Long.MIN_VALUE, Long.MAX_VALUE + 1L);
        check("unsigned shift", 1, -1 >>> 31);
        check("signed shift", -1, -1 >> 31);
        check("byte narrowing", (byte) -1, (byte) 255);
        check("char arithmetic", 'C', (char) ('A' + 2));
        check("integer parse", 1234, Integer.parseInt("1234"));
        check("long division", 3L, 10L / 3L);
    }

    private void floatingPoint() {
        check("double add", 0.30000000000000004d, 0.1d + 0.2d);
        check("float precision", 1.0f / 3.0f, (float) (1.0d / 3.0d));
        float tenth = Float.parseFloat("0.1");
        check("float sums round", true, tenth + tenth * 2 == 0.3f);
        check("double to int truncates", 3, (int) 3.99d);
        check("nan is not equal to itself", true, Double.NaN != Double.NaN);
        check("nan detected", true, Double.isNaN(0.0d / 0.0d));
        check("positive infinity", true, Double.isInfinite(1.0d / 0.0d));
        check("negative zero", true,
                Double.doubleToLongBits(-0.0d) != Double.doubleToLongBits(0.0d));
        check("sqrt", 4.0d, Math.sqrt(16.0d));
        check("floor of negative", -4.0d, Math.floor(-3.5d));
        check("round half up", 4L, Math.round(3.5d));
    }

    private void strings() {
        check("concat", "abc", "a" + "b" + "c");
        check("dynamic concat", "n=42", "n=" + 42);
        check("equals not identity", true, "hello".equals(new StringBuilder("hello").toString()));
        check("hashCode is jdk-compatible", 99162322, "hello".hashCode());
        check("substring", "ell", "hello".substring(1, 4));
        check("split length", 3, "a,b,c".split(",").length);
        check("uppercase", "HELLO", "hello".toUpperCase(java.util.Locale.ROOT));
        check("indexOf missing", -1, "hello".indexOf('z'));
        check("string builder reverse", "olleh", new StringBuilder("hello").reverse().toString());
        check("format", "3.14", String.format(java.util.Locale.ROOT, "%.2f", 3.14159d));
        check("unicode length", 2, "√ø".length());
        check("compareTo ordering", true, "apple".compareTo("banana") < 0);
    }

    private void arrays() {
        int[] numbers = {5, 3, 1, 4, 2};
        java.util.Arrays.sort(numbers);
        check("sorted", "[1, 2, 3, 4, 5]", java.util.Arrays.toString(numbers));
        check("binary search", 2, java.util.Arrays.binarySearch(numbers, 3));

        int[][] grid = new int[3][4];
        grid[2][3] = 9;
        check("2d default", 0, grid[0][0]);
        check("2d assignment", 9, grid[2][3]);
        check("2d row length", 4, grid[1].length);

        String[] copy = java.util.Arrays.copyOf(new String[]{"a", "b"}, 3);
        check("copyOf pads with null", null, copy[2]);

        try {
            int ignored = numbers[beyond(numbers)];
            check("out of bounds throws", true, ignored == 0);
        } catch (ArrayIndexOutOfBoundsException expected) {
            check("out of bounds throws", true, true);
        }

        try {
            int ignored = numbers[9];
            check("constant out of bounds throws", true, ignored == 0);
        } catch (ArrayIndexOutOfBoundsException expected) {
            check("constant out of bounds throws", true, true);
        }
    }

    // keeps the index unfoldable
    private int beyond(int[] array) {
        return array.length + checks + 4;
    }

    private void collections() {
        Map<String, Integer> counts = new HashMap<>();
        for (String word : "the quick brown the fox the".split(" ")) {
            counts.merge(word, 1, Integer::sum);
        }
        check("map merge", 3, counts.get("the"));
        check("map size", 4, counts.size());
        check("sorted map order", "[brown, fox, quick, the]",
                new TreeMap<>(counts).keySet().toString());

        List<Integer> list = new ArrayList<>(List.of(3, 1, 2));
        java.util.Collections.sort(list);
        check("list sort", "[1, 2, 3]", list.toString());
        check("list contains", true, list.contains(2));
        check("stream sum", 6, list.stream().mapToInt(Integer::intValue).sum());
        check("stream filter", "[2]", list.stream()
                .filter(n -> n % 2 == 0)
                .collect(java.util.stream.Collectors.toList())
                .toString());
        List<Integer> walked = new ArrayList<>();
        java.util.Spliterators.iterator(list.stream().map(n -> n).spliterator())
                .forEachRemaining(walked::add);
        check("stream spliterator ends", "[1, 2, 3]", walked.toString());
        check("sized stream sorts to a list", "[1, 2, 3]", java.util.stream.StreamSupport
                .stream(List.of(3, 1, 2).spliterator(), false).sorted().toList().toString());
        java.util.Iterator<Integer> source = list.iterator();
        check("unsized stream to array", 3, java.util.stream.StreamSupport.stream(
                new java.util.Spliterators.AbstractSpliterator<Integer>(1, 0) {
                    @Override
                    public boolean tryAdvance(java.util.function.Consumer<? super Integer> action) {
                        if (!source.hasNext()) {
                            return false;
                        }
                        action.accept(source.next());
                        return true;
                    }
                }, false).toArray().length);
        check("iterator walks all", 3, countByIterator(list));
        java.util.ArrayDeque<Integer> deque = new java.util.ArrayDeque<>(List.of(1, 2, 3, 4, 5));
        StringBuilder visited = new StringBuilder();
        for (java.util.Iterator<Integer> it = deque.iterator(); it.hasNext();) {
            int n = it.next();
            visited.append(n);
            if (n == 4) {
                it.remove();
            }
        }
        check("deque iterator removes", "12345 [1, 2, 3, 5]", visited + " " + deque);
        check("hash set dedupes", 2, new java.util.HashSet<>(List.of("a", "b", "a")).size());
        check("threads start at normal priority", Thread.NORM_PRIORITY,
                new Thread(() -> { }).getPriority());
    }

    private static int countByIterator(List<Integer> list) {
        int seen = 0;
        for (Integer ignored : list) {
            seen++;
        }
        return seen;
    }

    private void exceptions() {
        try {
            throw new IllegalStateException("thrown");
        } catch (IllegalStateException expected) {
            check("catch by type", "thrown", expected.getMessage());
        }

        try {
            try {
                throw new java.io.IOException("root");
            } catch (java.io.IOException cause) {
                throw new RuntimeException("wrapper", cause);
            }
        } catch (RuntimeException wrapper) {
            check("cause chaining", "root", wrapper.getCause().getMessage());
        }

        RuntimeException plain = new RuntimeException("plain");
        check("a new exception suppresses nothing", 0, plain.getSuppressed().length);
        plain.addSuppressed(new IllegalStateException("later"));
        check("an exception keeps what it suppressed", "later",
                plain.getSuppressed()[0].getMessage());
        try (AutoCloseable failing = () -> {
            throw new IllegalStateException("closing");
        }) {
            throw new IllegalArgumentException("body");
        } catch (Exception thrown) {
            check("try-with-resources keeps the body's exception", "body", thrown.getMessage());
            check("and suppresses the close's", "closing",
                    thrown.getSuppressed().length == 1 ? thrown.getSuppressed()[0].getMessage()
                            : thrown.getSuppressed().length + " suppressed");
        }

        StringBuilder order = new StringBuilder();
        try {
            order.append("t");
            throw new RuntimeException("x");
        } catch (RuntimeException ignored) {
            order.append("c");
        } finally {
            order.append("f");
        }
        check("finally runs last", "tcf", order.toString());

        try {
            Object text = "not a number";
            Integer broken = (Integer) text;
            check("class cast throws", true, broken == null);
        } catch (ClassCastException expected) {
            check("class cast throws", true, true);
        }

        try {
            String nothing = null;
            check("npe is catchable", true, nothing.isEmpty());
        } catch (NullPointerException expected) {
            check("npe is catchable", true, true);
        }

        try {
            check("npe crosses a call boundary", true, lengthOf(null) < 0);
        } catch (NullPointerException expected) {
            check("npe crosses a call boundary", true, true);
        }
    }

    private static int lengthOf(String text) {
        return text.length();
    }

    private void entryPointArguments(String[] arguments) {
        Object raw = arguments;
        boolean typed;
        try {
            String[] cast = (String[]) raw;
            typed = cast.length == arguments.length;
        } catch (ClassCastException failure) {
            typed = false;
        }
        check("main receives a real String[]", true, typed);

        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < arguments.length; i++) {
            if (i > 0) {
                joined.append(',');
            }
            joined.append(arguments[i].trim());
        }
        Platforms.get().console().info("arguments: [" + joined + "]");
    }

    private void reflection() {
        check("class name", "dev.jayanpatel.flagon.sandbox.RuntimeSelfTestProgram$Square",
                Square.class.getName());
        check("simple name", "Square", Square.class.getSimpleName());
        check("name off an instance", Square.class.getName(),
                new Square(1.0d).getClass().getName());
        check("isInstance", true, Square.class.isInstance(new Square(1.0d)));
        check("isInstance of another type", false, Square.class.isInstance("text"));
        check("isAssignableFrom", true, Shape.class.isAssignableFrom(Square.class));
        check("superclass", Base.class.getName(), Derived.class.getSuperclass().getName());
        check("interfaces are counted", 1, Square.class.getInterfaces().length);
        check("isInterface", true, Shape.class.isInterface());
        check("isArray", true, new int[0].getClass().isArray());
        check("cast keeps the object", 4.0d, Square.class.cast(new Square(2.0d)).area());
        check("array by reflection", 3, java.lang.reflect.Array.getLength(
                java.lang.reflect.Array.newInstance(String.class, 3)));

        try {
            check("forName finds a reachable class", "java.lang.String",
                    Class.forName("java.lang.String").getName());
        } catch (ClassNotFoundException missing) {
            check("forName finds a reachable class", "java.lang.String", "threw " + missing);
        }

        check("declared fields are stripped", 0, Square.class.getDeclaredFields().length);
        check("declared methods are stripped", 0, Square.class.getDeclaredMethods().length);
        check("constructors are stripped", 0, Square.class.getConstructors().length);

        try {
            Base made = Base.class.getDeclaredConstructor().newInstance();
            check("constructing by reflection is refused", true, made == null);
        } catch (ReflectiveOperationException expected) {
            check("constructing by reflection is refused", true, true);
        }

        try {
            Object proxied = java.lang.reflect.Proxy.newProxyInstance(
                    Shape.class.getClassLoader(), new Class<?>[] {Shape.class}, (p, m, a) -> 5.0d);
            check("proxying an interface nobody named is refused", true, proxied == null);
        } catch (SecurityException | IllegalArgumentException expected) {
            check("proxying an interface nobody named is refused", true, true);
        }

        Platforms.get().console().info("reflection: " + Square.class.getSimpleName() + " reports "
                + Square.class.getDeclaredMethods().length + " methods and "
                + Square.class.getDeclaredFields().length + " fields");
    }

    private void classDefinition() {
        try {
            Class.forName("dev.jayanpatel.flagon.sandbox.NeverCompiled");
            check("a class the compile never saw is not found", true, false);
        } catch (ClassNotFoundException | RuntimeException expected) {
            check("a class the compile never saw is not found", true, true);
        }

        boolean canDefine;
        try {
            ClassLoader.class.getDeclaredMethod("defineClass", String.class, byte[].class,
                    int.class, int.class);
            canDefine = true;
        } catch (ReflectiveOperationException | RuntimeException absent) {
            canDefine = false;
        }
        check("no class loader defines a class from bytes", false, canDefine);

        Platforms.get().console().info("selftest: bytecode arriving at runtime is "
                + (canDefine ? "possible" : "impossible") + " here");
    }

    private void optedInReflection() {
        Class<?> firstCreate = null;
        for (java.lang.reflect.Method method : ReflectedByFactoryChild.class.getMethods()) {
            if (firstCreate == null && method.getName().equals("create")) {
                firstCreate = method.getDeclaringClass();
            }
        }
        check("getMethods lists declared methods first", ReflectedByFactoryChild.class,
                firstCreate);
        try {
            check("getField finds inherited fields", ReflectedByFactory.class,
                    ReflectedByFactoryChild.class.getField("KIND").getDeclaringClass());
        } catch (NoSuchFieldException failed) {
            check("getField finds inherited fields", "no failure", "threw " + failed);
        }
        check("annotated fields survive", 2, Reflected.class.getDeclaredFields().length);
        check("annotated constructors survive", 2,
                Reflected.class.getDeclaredConstructors().length);

        try {
            Object made = Reflected.class.getDeclaredConstructor(String.class, int.class)
                    .newInstance("made", 3);
            check("constructing by reflection", "made", ((Reflected) made).label());
            check("invoking by reflection", 6,
                    Reflected.class.getDeclaredMethod("twice").invoke(made));

            java.lang.reflect.Field label = Reflected.class.getDeclaredField("label");
            label.setAccessible(true);
            check("reading a private field", "made", label.get(made));
            label.set(made, "renamed");
            check("writing a private field", "renamed", ((Reflected) made).label());
        } catch (ReflectiveOperationException failed) {
            check("an opted-in class reflects", "no failure", "threw " + failed);
        }

        check("a superclass initializes first", "parent child", InitOrder.Child.ORDER);

        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            MethodHandle twice = lookup.findVirtual(Reflected.class, "twice",
                    MethodType.methodType(int.class));
            check("invokeExact on a virtual handle", 8,
                    (int) twice.invokeExact(new Reflected("four", 4)));
            MethodHandle scaled = lookup.findStatic(ReflectedTypes.Holder.class, "scaled",
                    MethodType.methodType(long.class, int.class));
            check("invoke on a static handle", 21L, (long) scaled.invoke(7));
            MethodHandle made = lookup.findConstructor(Reflected.class,
                    MethodType.methodType(void.class, String.class, int.class));
            check("a constructor handle", "handled",
                    ((Reflected) made.invoke("handled", 1)).label());
        } catch (Throwable failed) {
            check("method handles call reflected members", "no failure", "threw " + failed);
        }

        try {
            Class<?> named = Class.forName("dev.jayanpatel.flagon.sandbox.ReflectedByPattern");
            Object made = named.getDeclaredConstructor().newInstance();
            check("a class named by the build is found",
                    "dev.jayanpatel.flagon.sandbox.ReflectedByPattern", named.getName());
            check("invoking on it", "named by pattern",
                    named.getDeclaredMethod("greet").invoke(made));
            check("an annotated plain field keeps its annotation", "plain",
                    named.getField("greeting").getAnnotation(org.example.library.Named.class)
                            .value());
            check("a generic field keeps its type", "java.util.List<java.lang.String>",
                    named.getField("names").getGenericType().getTypeName());
        } catch (ReflectiveOperationException failed) {
            check("a class named by the build reflects", "no failure", "threw " + failed);
        }

        try {
            Proxied stood = (Proxied) java.lang.reflect.Proxy.newProxyInstance(
                    Proxied.class.getClassLoader(), new Class<?>[] {Proxied.class},
                    (proxy, method, arguments) -> method.getName() + " " + arguments[0]);
            check("proxying an interface the build named", "greet world", stood.greet("world"));
            Platforms.get().console().info("reflection: Proxied stands in, saying "
                    + stood.greet("world"));
        } catch (RuntimeException failed) {
            check("proxying an interface the build named", "greet world", "threw " + failed);
        }

        try {
            Class<?> listed = Class.forName("dev.jayanpatel.flagon.sandbox.ConstructedByName");
            Object made = listed.getDeclaredConstructor(String.class).newInstance("listed");
            check("a class listed for the compiler is constructed", "listed",
                    ((ConstructedByName) made).label());
            check("constructors are all it keeps", 0, listed.getDeclaredMethods().length);
            Platforms.get().console().info("reflection: ConstructedByName reports "
                    + listed.getDeclaredConstructors().length + " constructors and "
                    + listed.getDeclaredMethods().length + " methods");
        } catch (ReflectiveOperationException failed) {
            check("a class listed for the compiler is constructed", "listed", "threw " + failed);
        }

        try {
            check("a converted type keeps valueOf(String)", 42,
                    Integer.class.getDeclaredMethod("valueOf", String.class).invoke(null, "42"));
            check("a converted type keeps its (String) constructor", 7,
                    Integer.class.getConstructor(String.class).newInstance("7"));
            check("a converted type keeps nothing else", false,
                    declares(Integer.class, "divideUnsigned"));
        } catch (ReflectiveOperationException failed) {
            check("a converted type reflects", "no failure", "threw " + failed);
        }

        Platforms.get().console().info("reflection: " + Reflected.class.getSimpleName()
                + " reports "
                + Reflected.class.getDeclaredMethods().length + " methods and "
                + Reflected.class.getDeclaredFields().length + " fields");
    }

    private void classFileReflection() {
        java.lang.reflect.RecordComponent[] components =
                ReflectedTypes.Point.class.getRecordComponents();
        check("a record is a record", true, ReflectedTypes.Point.class.isRecord());
        check("a record lists its components", "int x, java.lang.String label",
                components[0] + ", " + components[1]);
        try {
            check("a component reads through its accessor", "here",
                    components[1].getAccessor().invoke(new ReflectedTypes.Point(1, "here")));
        } catch (ReflectiveOperationException failed) {
            check("a component reads through its accessor", "here", "threw " + failed);
        }
        check("a plain class is no record", false, ReflectedTypes.Holder.class.isRecord());

        check("a sealed interface is sealed", true, ReflectedTypes.Kind.class.isSealed());
        Class<?>[] permitted = ReflectedTypes.Kind.class.getPermittedSubclasses();
        check("it names what it permits", "Big Small",
                permitted[0].getSimpleName() + " " + permitted[1].getSimpleName());

        check("a generic superclass keeps its argument", "java.util.ArrayList<T>",
                ReflectedTypes.Box.class.getGenericSuperclass().getTypeName());
        check("a generic interface keeps its arguments",
                "java.util.function.Supplier<java.util.Map<java.lang.String, T[]>>",
                ReflectedTypes.Box.class.getGenericInterfaces()[0].getTypeName());
        java.lang.reflect.TypeVariable<?> variable =
                ReflectedTypes.Box.class.getTypeParameters()[0];
        check("a type variable keeps its bound", "java.lang.Comparable<T>",
                variable.getBounds()[0].getTypeName());

        try {
            java.lang.reflect.Method weight =
                    ReflectedTypes.Tagged.class.getDeclaredMethod("weight");
            check("an annotation member keeps its default", 7, weight.getDefaultValue());
            check("an array default", "[a, b c]", java.util.Arrays.toString((String[])
                    ReflectedTypes.Tagged.class.getDeclaredMethod("names").getDefaultValue()));
            check("a class default", String.class,
                    ReflectedTypes.Tagged.class.getDeclaredMethod("kind").getDefaultValue());
            check("an enum default", java.util.concurrent.TimeUnit.SECONDS,
                    ReflectedTypes.Tagged.class.getDeclaredMethod("unit").getDefaultValue());

            java.lang.reflect.Method place = ReflectedTypes.Holder.class.getDeclaredMethod(
                    "place", String.class, int.class);
            java.lang.reflect.Parameter[] parameters = place.getParameters();
            check("parameters keep their names", "where times",
                    parameters[0].getName() + " " + parameters[1].getName());
            check("a parameter knows its type", int.class, parameters[1].getType());
            check("an interface method with a body is a default", true,
                    ReflectedTypes.Named.class.getDeclaredMethod("name").isDefault());

            ReflectedTypes.Holder holder = new ReflectedTypes.Holder();
            java.lang.reflect.Field count = ReflectedTypes.Holder.class.getDeclaredField("count");
            check("an int field reads as a long", 5L, count.getLong(holder));
            count.setInt(holder, 9);
            check("an int field takes an int", 9, holder.count);
            check("a char field widens to an int", (int) 'x',
                    ReflectedTypes.Holder.class.getDeclaredField("letter").getInt(holder));
            ReflectedTypes.Holder.class.getDeclaredField("scale").setFloat(holder, 1.5f);
            check("a double field takes a float", 1.5, holder.scale);
        } catch (ReflectiveOperationException failed) {
            check("members reflect", "no failure", "threw " + failed);
        }

        int[] numbers = {4, 5};
        java.lang.reflect.Array.setInt(numbers, 1, 8);
        check("an int array takes an int", 8, numbers[1]);
        check("an int array reads as a double", 4.0, java.lang.reflect.Array.getDouble(numbers, 0));
        try {
            java.lang.reflect.Array.getInt(new Object[] {1}, 0);
            check("an object array refuses getInt", "IllegalArgumentException", "returned");
        } catch (IllegalArgumentException expected) {
            check("an object array refuses getInt", true, true);
        }

        Class<?> inside = ReflectedTypes.local().getClass();
        check("a local class knows its method", "local",
                inside.getEnclosingMethod() == null ? null : inside.getEnclosingMethod().getName());
        check("a class gives its package", "dev.jayanpatel.flagon.sandbox",
                ReflectedTypes.class.getPackageName());
        check("an array type", int[].class, int.class.arrayType());
        check("a descriptor", "[Ljava/lang/String;", String[].class.descriptorString());

        Platforms.get().console().info("reflection: Point has "
                + components.length + " components and Box extends "
                + ReflectedTypes.Box.class.getGenericSuperclass().getTypeName());
    }

    private interface Shape {
        double area();

        default String label() {
            return "shape@" + Math.round(area());
        }
    }

    private record Square(double side) implements Shape {
        @Override
        public double area() {
            return side * side;
        }
    }

    private static class Base {
        String who() {
            return "base";
        }
    }

    private static final class Derived extends Base {
        @Override
        String who() {
            return "derived/" + super.who();
        }
    }

    private void polymorphism() {
        Shape shape = new Square(3.0d);
        check("interface dispatch", 9.0d, shape.area());
        check("default method", "shape@9", shape.label());
        check("record equality", true, new Square(3.0d).equals(new Square(3.0d)));
        check("virtual dispatch", "derived/base", new Derived().who());
        check("instanceof", true, shape instanceof Square);
        check("upcast dispatch", "derived/base", ((Base) new Derived()).who());
    }

    private void lambdasAndClosures() {
        AtomicInteger counter = new AtomicInteger();
        Runnable increment = counter::incrementAndGet;
        increment.run();
        increment.run();
        check("method reference closure", 2, counter.get());

        int captured = 10;
        java.util.function.IntUnaryOperator addCaptured = n -> n + captured;
        check("captured local", 15, addCaptured.applyAsInt(5));

        java.util.function.Function<Integer, java.util.function.Function<Integer,
                Integer>> curried =
                a -> b -> a * b;
        check("nested lambda", 12, curried.apply(3).apply(4));
    }

    private void clockBehaviour() {
        Clock clock = Platforms.get().clock();
        check("wall clock is post-2020", true, clock.currentTimeMillis() > 1_577_836_800_000L);

        long previous = clock.nanoTime();
        boolean monotonic = true;
        for (int i = 0; i < 2000; i++) {
            long now = clock.nanoTime();
            if (now < previous) {
                monotonic = false;
                break;
            }
            previous = now;
        }
        check("nanoTime never decreases", true, monotonic);
    }

    private void nioBuffers() {
        ByteBuffer bytes = BufferUtils.createByteBuffer(16);
        check("byte buffer capacity", 16, bytes.capacity());
        check("buffers are native order", ByteOrder.nativeOrder(), bytes.order());

        FloatBuffer floats = BufferUtils.createFloatBuffer(4);
        floats.put(0, 1.5f).put(1, -2.25f);
        check("float buffer round trip", 1.5f, floats.get(0));
        check("float buffer holds negatives", -2.25f, floats.get(1));

        IntBuffer view = bytes.asIntBuffer();
        view.put(0, 0x0A0B0C0D);
        check("typed views alias the same bytes", 0x0A0B0C0D, bytes.asIntBuffer().get(0));

        IntBuffer zeroed = BufferUtils.createIntBuffer(2);
        zeroed.put(0, 5).put(1, 5);
        zeroed.position(1);
        BufferUtils.zeroBuffer(zeroed);
        check("zeroBuffer skips consumed elements", 5, zeroed.get(0));
        check("zeroBuffer clears the rest", 0, zeroed.get(1));

        check("ascii round trip", "flagon",
                MemoryUtil.decodeASCII(MemoryUtil.encodeASCII("flagon")));
        check("utf8 round trip", "héllo ☃",
                MemoryUtil.decodeUTF8(MemoryUtil.encodeUTF8("héllo ☃")));
        check("utf8 encodes bytes not chars", 3, MemoryUtil.encodeUTF8("☃").remaining());
        check("utf16 round trip", "héllo ☃",
                MemoryUtil.decodeUTF16(MemoryUtil.encodeUTF16("héllo ☃")));

        boolean refused = false;
        try {
            MemoryUtil.getAddress(bytes);
        } catch (UnsupportedCapabilityException expected) {
            refused = true;
        }
        check("buffer addresses are refused", true, refused);
    }

    private static boolean declares(Class<?> type, String name) {
        for (java.lang.reflect.Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private void check(String name, Object expected, Object actual) {
        checks++;
        boolean equal = expected == null ? actual == null : expected.equals(actual);
        if (!equal) {
            failures.add(name + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
