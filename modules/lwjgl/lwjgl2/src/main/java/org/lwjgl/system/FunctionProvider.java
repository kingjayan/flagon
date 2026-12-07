package org.lwjgl.system;

@FunctionalInterface
public interface FunctionProvider {

    long getFunctionAddress(CharSequence functionName);
}
