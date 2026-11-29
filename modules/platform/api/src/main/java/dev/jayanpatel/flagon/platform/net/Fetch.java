package dev.jayanpatel.flagon.platform.net;

import java.util.List;
import java.util.Map;

public interface Fetch {
    String name();

    boolean isAvailable();

    Response send(Request request);

    record Request(String method, String url, List<Map.Entry<String, String>> headers,
                   byte[] body, long timeoutMillis, boolean followRedirects) {
    }

    record Response(int status, String url, Map<String, List<String>> headers, byte[] body) {
    }

    final class TimedOut extends NetworkException {
        public TimedOut(String message) {
            super(message);
        }
    }

    static Fetch unavailable(String reason) {
        return new Fetch() {
            @Override
            public String name() {
                return "no fetch";
            }

            @Override
            public boolean isAvailable() {
                return false;
            }

            @Override
            public Response send(Request request) {
                throw new NetworkException(reason);
            }
        };
    }
}
