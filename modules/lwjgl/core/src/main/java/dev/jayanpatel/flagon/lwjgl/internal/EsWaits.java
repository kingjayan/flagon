package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.EsContext;
import java.util.HashMap;
import java.util.Map;

public final class EsWaits {
    private static final int TIMEOUT_EXPIRED = 0x911B;
    private static final int QUERY_RESULT = 0x8866;
    private static final int QUERY_RESULT_AVAILABLE = 0x8867;
    private static final long QUERY_PATIENCE_MS = 5_000;
    // webgl has no timestamp queries; a counter keeps the cpu time it ran
    private static final Map<Integer, Long> STAMPS = new HashMap<>();

    private EsWaits() {
    }

    public static int clientWaitSync(EsContext context, int sync, int flags, long timeout) {
        long start = System.nanoTime();
        while (true) {
            int status = context.clientWaitSync(sync, flags, 0);
            if (status != TIMEOUT_EXPIRED || Long.compareUnsigned(
                    System.nanoTime() - start, timeout) >= 0) {
                return status;
            }
            context.flush();
            pause();
        }
    }

    public static void stamp(int query) {
        STAMPS.put(query, System.nanoTime());
    }

    public static void forget(int query) {
        STAMPS.remove(query);
    }

    public static long queryResult(EsContext context, int query, int name) {
        Long stamp = STAMPS.get(query);
        if (stamp != null) {
            return name == QUERY_RESULT_AVAILABLE ? 1 : stamp;
        }
        if (name == QUERY_RESULT) {
            long deadline = System.currentTimeMillis() + QUERY_PATIENCE_MS;
            while (context.getQueryParameter(query, QUERY_RESULT_AVAILABLE) == 0
                    && System.currentTimeMillis() < deadline) {
                pause();
            }
        }
        return context.getQueryParameter(query, name);
    }

    private static void pause() {
        try {
            Thread.sleep(1);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }
}
