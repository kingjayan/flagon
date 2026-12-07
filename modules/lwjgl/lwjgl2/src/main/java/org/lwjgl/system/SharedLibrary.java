package org.lwjgl.system;

public interface SharedLibrary extends FunctionProvider {

    String getName();

    String getPath();
}
