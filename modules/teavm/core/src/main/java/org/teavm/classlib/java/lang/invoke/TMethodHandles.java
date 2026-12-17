package org.teavm.classlib.java.lang.invoke;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteOrder;

// direct handles over java.lang.reflect; no combinators or var handles
public class TMethodHandles {

    private TMethodHandles() {
    }

    static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("a page has only direct method handles");
    }

    public static Lookup lookup() {
        return new Lookup();
    }

    public static Lookup publicLookup() {
        return new Lookup();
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

        public TMethodHandle findConstructor(Class<?> owner, TMethodType type) throws NoSuchMethodException {
            if (type.returnType() != void.class) {
                throw new NoSuchMethodException(owner.getName() + ".<init>" + type);
            }
            return TMethodHandle.of(type.changeReturnType(owner),
                    owner.getDeclaredConstructor(type.parameterArray()));
        }

        public TMethodHandle findStatic(Class<?> owner, String name, TMethodType type)
                throws NoSuchMethodException {
            Method method = find(owner, name, type);
            if (!Modifier.isStatic(method.getModifiers())) {
                throw new NoSuchMethodException(owner.getName() + "." + name + type + " is not static");
            }
            return TMethodHandle.of(type, method);
        }

        public TMethodHandle findVirtual(Class<?> owner, String name, TMethodType type)
                throws NoSuchMethodException {
            Method method = find(owner, name, type);
            if (Modifier.isStatic(method.getModifiers())) {
                throw new NoSuchMethodException(owner.getName() + "." + name + type + " is static");
            }
            return TMethodHandle.of(type.insertParameterTypes(0, owner), method);
        }

        public TMethodHandle findStaticGetter(Class<?> owner, String name, Class<?> type) {
            throw unsupported();
        }

        public TVarHandle findVarHandle(Class<?> owner, String name, Class<?> type) {
            throw unsupported();
        }

        public TMethodHandle unreflect(Method method) {
            TMethodType type = TMethodType.methodType(method.getReturnType(), method.getParameterTypes());
            return TMethodHandle.of(Modifier.isStatic(method.getModifiers())
                    ? type : type.insertParameterTypes(0, method.getDeclaringClass()), method);
        }

        public TMethodHandle unreflectConstructor(Constructor<?> constructor) {
            return TMethodHandle.of(TMethodType.methodType(constructor.getDeclaringClass(),
                    constructor.getParameterTypes()), constructor);
        }

        // members need reflection metadata, as for getDeclaredMethod
        private static Method find(Class<?> owner, String name, TMethodType type) throws NoSuchMethodException {
            for (Class<?> at = owner; at != null; at = at.getSuperclass()) {
                try {
                    Method method = at.getDeclaredMethod(name, type.parameterArray());
                    if (method.getReturnType() == type.returnType()) {
                        return method;
                    }
                } catch (NoSuchMethodException absent) {
                    // look in the superclass
                }
            }
            Method method = owner.getMethod(name, type.parameterArray());
            if (method.getReturnType() != type.returnType()) {
                throw new NoSuchMethodException(owner.getName() + "." + name + type);
            }
            return method;
        }
    }
}
