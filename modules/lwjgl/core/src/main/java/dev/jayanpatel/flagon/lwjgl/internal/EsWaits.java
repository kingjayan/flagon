package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.EsContext;

/** gl calls that block, over webgl, which answers queries and fences only between turns. */
public final class EsWaits {

    private static final int TIMEOUT_EXPIRED = 0x911B;
    private static final int QUERY_RESULT = 0x8866;
    private static final int QUERY_RESULT_AVAILABLE = 0x8867;
    private static final long QUERY_PATIENCE_MS = 5_000;

    private EsWaits() {
    }

    /** polls the fence, giving the page its turn between checks, until it signals or times out */
    public static int clientWaitSync(EsContext context, int sync, int flags, long timeout) {
        long deadline = System.nanoTime() + Math.max(0, timeout);
        while (true) {
            int status = context.clientWaitSync(sync, flags, 0);
            if (status != TIMEOUT_EXPIRED || System.nanoTime() >= deadline) {
                return status;
            }
            context.flush();
            pause();
        }
    }

    /** a query's result waits for the page to answer it, as gl blocks until it is available */
    public static long queryResult(EsContext context, int query, int name) {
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
