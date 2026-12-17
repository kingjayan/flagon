package org.teavm.classlib.java.lang.invoke;

import java.io.Serializable;
import java.util.Arrays;

public final class TMethodType implements Serializable {

    private final Class<?> returned;
    private final Class<?>[] parameters;

    private TMethodType(Class<?> returned, Class<?>[] parameters) {
        this.returned = returned;
        this.parameters = parameters;
    }

    public static TMethodType methodType(Class<?> returned) {
        return new TMethodType(returned, new Class<?>[0]);
    }

    public static TMethodType methodType(Class<?> returned, Class<?> parameter) {
        return new TMethodType(returned, new Class<?>[] {parameter});
    }

    public static TMethodType methodType(Class<?> returned, Class<?> first, Class<?>... rest) {
        Class<?>[] parameters = new Class<?>[rest.length + 1];
        parameters[0] = first;
        System.arraycopy(rest, 0, parameters, 1, rest.length);
        return new TMethodType(returned, parameters);
    }

    public static TMethodType methodType(Class<?> returned, Class<?>[] parameters) {
        return new TMethodType(returned, parameters.clone());
    }

    public Class<?> returnType() {
        return returned;
    }

    public Class<?>[] parameterArray() {
        return parameters.clone();
    }

    public TMethodType changeReturnType(Class<?> type) {
        return new TMethodType(type, parameters);
    }

    public TMethodType insertParameterTypes(int at, Class<?>... inserted) {
        Class<?>[] joined = new Class<?>[parameters.length + inserted.length];
        System.arraycopy(parameters, 0, joined, 0, at);
        System.arraycopy(inserted, 0, joined, at, inserted.length);
        System.arraycopy(parameters, at, joined, at + inserted.length, parameters.length - at);
        return new TMethodType(returned, joined);
    }

    public int parameterCount() {
        return parameters.length;
    }

    public Class<?> parameterType(int at) {
        return parameters[at];
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TMethodType type && returned == type.returned
                && Arrays.equals(parameters, type.parameters);
    }

    @Override
    public int hashCode() {
        return 31 * returned.hashCode() + Arrays.hashCode(parameters);
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("(");
        for (int at = 0; at < parameters.length; at++) {
            text.append(at == 0 ? "" : ",").append(parameters[at].getSimpleName());
        }
        return text.append(')').append(returned.getSimpleName()).toString();
    }
}
