package org.teavm.classlib.java.lang.invoke;

// invoke and invokeExact bodies come from WriteAbsentCode, one per call shape
public abstract class TMethodHandle {

    TMethodHandle() {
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

    public Object invokeWithArguments(Object... arguments) {
        throw TMethodHandles.unsupported();
    }
}
