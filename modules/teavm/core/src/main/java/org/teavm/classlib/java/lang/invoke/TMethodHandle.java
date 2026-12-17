package org.teavm.classlib.java.lang.invoke;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;

// a handle calls through java.lang.reflect. invoke and invokeExact bodies come from WriteAbsentCode,
// one per call shape, and box their arguments into invokeWithArguments
public abstract class TMethodHandle {

    TMethodHandle() {
    }

    static TMethodHandle of(TMethodType type, Method method) {
        method.setAccessible(true);
        return new Reflected(type, method, null);
    }

    static TMethodHandle of(TMethodType type, Constructor<?> constructor) {
        constructor.setAccessible(true);
        return new Reflected(type, null, constructor);
    }

    public TMethodType type() {
        throw TMethodHandles.unsupported();
    }

    public TMethodHandle asType(TMethodType type) {
        throw TMethodHandles.unsupported();
    }

    public TMethodHandle bindTo(Object value) {
        throw TMethodHandles.unsupported();
    }

    public Object invokeWithArguments(Object... arguments) throws Throwable {
        throw TMethodHandles.unsupported();
    }

    private static final class Reflected extends TMethodHandle {
        private final TMethodType type;
        private final Method method;
        private final Constructor<?> constructor;

        Reflected(TMethodType type, Method method, Constructor<?> constructor) {
            this.type = type;
            this.method = method;
            this.constructor = constructor;
        }

        @Override
        public TMethodType type() {
            return type;
        }

        @Override
        public Object invokeWithArguments(Object... arguments) throws Throwable {
            try {
                if (constructor != null) {
                    return constructor.newInstance(arguments);
                }
                if (Modifier.isStatic(method.getModifiers())) {
                    return method.invoke(null, arguments);
                }
                return method.invoke(arguments[0], Arrays.copyOfRange(arguments, 1, arguments.length));
            } catch (InvocationTargetException thrown) {
                throw thrown.getCause();
            }
        }

        @Override
        public String toString() {
            return "MethodHandle" + type;
        }
    }
}
