package dev.jayanpatel.flagon.lwjgl.system;

import org.lwjgl.system.FunctionProviderLocal;
import org.lwjgl.system.SharedLibrary;

// a library the page provides in java: no file, no native entry points
public record PageLibrary(String name) implements SharedLibrary, FunctionProviderLocal {

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getPath() {
        return null;
    }

    @Override
    public long getFunctionAddress(CharSequence functionName) {
        return 0L;
    }

    @Override
    public long getFunctionAddress(long handle, CharSequence functionName) {
        return 0L;
    }
}
