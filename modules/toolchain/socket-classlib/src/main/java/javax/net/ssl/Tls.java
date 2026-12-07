package javax.net.ssl;

import java.security.NoSuchAlgorithmException;

final class Tls {

    static final String REFUSAL = "a page has no tls of its own: the browser holds every secure"
            + " connection. see flagon-nu.vercel.app/docs";

    private Tls() {
    }

    static NoSuchAlgorithmException missing(String algorithm) {
        return new NoSuchAlgorithmException(algorithm + " not available: " + REFUSAL);
    }

    static UnsupportedOperationException refuse() {
        return new UnsupportedOperationException(REFUSAL);
    }
}
