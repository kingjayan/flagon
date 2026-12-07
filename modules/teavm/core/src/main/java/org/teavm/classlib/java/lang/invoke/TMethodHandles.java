package org.teavm.classlib.java.lang.invoke;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.ByteOrder;

// no handles in a page; callers fall back to plain code
public class TMethodHandles {

    private TMethodHandles() {
    }

    static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("a page has no method handles");
    }

    public static Lookup lookup() {
        throw unsupported();
    }

    public static Lookup publicLookup() {
        throw unsupported();
    }

    public static TVarHandle byteArrayViewVarHandle(Class<?> type, ByteOrder order) {
        throw unsupported();
    }

    public static TMethodHandle constant(Class<?> type, Object value) {
        throw unsupported();
    }

    public static TMethodHandle collectArguments(TMethodHandle target, int at, TMethodHandle filter) {
        throw unsupported();
    }

    public static TMethodHandle explicitCastArguments(TMethodHandle target, TMethodType type) {
        throw unsupported();
    }

    public static TMethodHandle filterArguments(TMethodHandle target, int at, TMethodHandle... filters) {
        throw unsupported();
    }

    public static TMethodHandle filterReturnValue(TMethodHandle target, TMethodHandle filter) {
        throw unsupported();
    }

    public static TMethodHandle foldArguments(TMethodHandle target, TMethodHandle combiner) {
        throw unsupported();
    }

    public static TMethodHandle guardWithTest(TMethodHandle test, TMethodHandle target,
            TMethodHandle fallback) {
        throw unsupported();
    }

    public static TMethodHandle insertArguments(TMethodHandle target, int at, Object... values) {
        throw unsupported();
    }

    public static TMethodHandle permuteArguments(TMethodHandle target, TMethodType type, int... order) {
        throw unsupported();
    }

    public static final class Lookup {

        private Lookup() {
        }

        public Class<?> lookupClass() {
            throw unsupported();
        }

        public TMethodHandle findConstructor(Class<?> owner, TMethodType type) {
            throw unsupported();
        }

        public TMethodHandle findStatic(Class<?> owner, String name, TMethodType type) {
            throw unsupported();
        }

        public TMethodHandle findVirtual(Class<?> owner, String name, TMethodType type) {
            throw unsupported();
        }

        public TMethodHandle findStaticGetter(Class<?> owner, String name, Class<?> type) {
            throw unsupported();
        }

        public TVarHandle findVarHandle(Class<?> owner, String name, Class<?> type) {
            throw unsupported();
        }

        public TMethodHandle unreflect(Method method) {
            throw unsupported();
        }

        public TMethodHandle unreflectConstructor(Constructor<?> constructor) {
            throw unsupported();
        }
    }
}
