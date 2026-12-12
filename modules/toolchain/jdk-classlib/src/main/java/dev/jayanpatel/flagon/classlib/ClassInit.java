package dev.jayanpatel.flagon.classlib;

public final class ClassInit {

    private ClassInit() {
    }

    // what a failed static initializer throws on the jvm
    public static Error failed(Throwable thrown) {
        return thrown instanceof Error error ? error : new ExceptionInInitializerError(thrown);
    }
}
