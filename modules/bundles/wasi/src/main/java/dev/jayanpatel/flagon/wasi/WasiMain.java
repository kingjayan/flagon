package dev.jayanpatel.flagon.wasi;

import dev.jayanpatel.flagon.platform.wasi.WasiPlatform;
import dev.jayanpatel.flagon.runtime.FlagonRuntime;
import dev.jayanpatel.flagon.runtime.ProgramRegistry;
import org.teavm.interop.Export;

public final class WasiMain {
    private WasiMain() {
    }

    public static void main(String[] arguments) {
        System.exit(FlagonRuntime.boot(WasiPlatform.create(arguments), registry()));
    }

    public static ProgramRegistry registry() {
        return new ProgramRegistry()
                .register(new HelloProgram())
                .register(new FilesProgram())
                .register(new ThreadsProgram())
                .register(new ExitProgram());
    }

    @Export(name = "add")
    public static int add(int a, int b) {
        return a + b;
    }

    @Export(name = "fibonacci")
    public static long fibonacci(int n) {
        long previous = 0;
        long current = 1;
        for (int i = 0; i < n; i++) {
            long next = previous + current;
            previous = current;
            current = next;
        }
        return previous;
    }
}
