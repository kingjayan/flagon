package java.lang;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

// no stack to walk in a page; the build names the caller where a library asks
public final class StackWalker {
    private static final StackWalker WALKER = new StackWalker();

    private StackWalker() {
    }

    public static StackWalker getInstance() {
        return WALKER;
    }

    public static StackWalker getInstance(Option option) {
        return WALKER;
    }

    public static StackWalker getInstance(Set<Option> options) {
        return WALKER;
    }

    public static StackWalker getInstance(Set<Option> options, int estimateDepth) {
        return WALKER;
    }

    public <T> T walk(Function<? super Stream<StackFrame>, ? extends T> function) {
        return function.apply(Stream.empty());
    }

    public void forEach(Consumer<? super StackFrame> action) {
    }

    public Class<?> getCallerClass() {
        throw new UnsupportedOperationException("no caller class in a page");
    }

    public enum Option {
        RETAIN_CLASS_REFERENCE, SHOW_REFLECT_FRAMES, SHOW_HIDDEN_FRAMES
    }

    public interface StackFrame {
        String getClassName();

        String getMethodName();

        Class<?> getDeclaringClass();

        int getByteCodeIndex();

        String getFileName();

        int getLineNumber();

        boolean isNativeMethod();

        StackTraceElement toStackTraceElement();
    }
}
