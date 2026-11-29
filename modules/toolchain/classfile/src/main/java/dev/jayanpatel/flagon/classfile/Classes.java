package dev.jayanpatel.flagon.classfile;

public interface Classes {
    byte[] read(String name);

    // teavm supplies some classes with no file
    boolean has(String name);
}
