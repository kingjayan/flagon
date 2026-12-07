package org.lwjgl.system;

public interface FunctionProviderLocal extends FunctionProvider {

    long getFunctionAddress(long handle, CharSequence functionName);
}
