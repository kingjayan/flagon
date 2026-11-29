package org.lwjgl.system;

public interface Pointer {
    int POINTER_SIZE = 4;

    int BITS32 = 32;

    int BITS64 = 64;

    long address();
}
