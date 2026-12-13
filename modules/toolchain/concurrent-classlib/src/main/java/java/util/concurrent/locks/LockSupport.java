package java.util.concurrent.locks;

import java.util.HashSet;
import java.util.Set;

public final class LockSupport {
    // threads whose next park returns at once
    private static final Set<Thread> PERMITS = new HashSet<>();

    private LockSupport() {
    }

    public static void park() {
        await(0);
    }

    public static void park(Object blocker) {
        await(0);
    }

    public static void parkNanos(long nanos) {
        if (nanos > 0) {
            await(Math.max(1L, nanos / 1_000_000L));
        }
    }

    public static void parkNanos(Object blocker, long nanos) {
        parkNanos(nanos);
    }

    public static void unpark(Thread thread) {
        if (thread == null || !thread.isAlive()) {
            return;
        }
        synchronized (thread) {
            PERMITS.add(thread);
            thread.notifyAll();
        }
    }

    // 0 waits without a limit
    private static void await(long millis) {
        Thread thread = Thread.currentThread();
        synchronized (thread) {
            if (!PERMITS.contains(thread) && !thread.isInterrupted()) {
                try {
                    thread.wait(millis);
                } catch (InterruptedException stopped) {
                    thread.interrupt();
                }
            }
            PERMITS.remove(thread);
        }
    }
}
