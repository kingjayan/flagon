package java.lang;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public interface ProcessHandle extends Comparable<ProcessHandle> {
    long pid();

    Optional<ProcessHandle> parent();

    Stream<ProcessHandle> children();

    Stream<ProcessHandle> descendants();

    boolean isAlive();

    boolean supportsNormalTermination();

    boolean destroy();

    boolean destroyForcibly();

    CompletableFuture<ProcessHandle> onExit();

    // the page, as one process
    static ProcessHandle current() {
        return Page.ONE;
    }

    static Optional<ProcessHandle> of(long pid) {
        return pid == Page.ONE.pid() ? Optional.of(Page.ONE) : Optional.empty();
    }

    static Stream<ProcessHandle> allProcesses() {
        return Stream.of(Page.ONE);
    }

    final class Page implements ProcessHandle {
        static final Page ONE = new Page();

        private Page() {
        }

        @Override
        public long pid() {
            return 1;
        }

        @Override
        public Optional<ProcessHandle> parent() {
            return Optional.empty();
        }

        @Override
        public Stream<ProcessHandle> children() {
            return Stream.empty();
        }

        @Override
        public Stream<ProcessHandle> descendants() {
            return Stream.empty();
        }

        @Override
        public boolean isAlive() {
            return true;
        }

        @Override
        public boolean supportsNormalTermination() {
            return false;
        }

        @Override
        public boolean destroy() {
            throw new IllegalStateException("destroy of current process not allowed");
        }

        @Override
        public boolean destroyForcibly() {
            throw new IllegalStateException("destroy of current process not allowed");
        }

        @Override
        public CompletableFuture<ProcessHandle> onExit() {
            throw new IllegalStateException("onExit for current process not allowed");
        }

        @Override
        public int compareTo(ProcessHandle other) {
            return Long.compare(pid(), other.pid());
        }
    }
}
