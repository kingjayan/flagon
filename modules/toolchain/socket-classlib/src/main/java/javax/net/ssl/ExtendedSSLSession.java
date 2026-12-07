package javax.net.ssl;

import java.util.List;

public abstract class ExtendedSSLSession implements SSLSession {

    public ExtendedSSLSession() {
    }

    public List<SNIServerName> getRequestedServerNames() {
        throw new UnsupportedOperationException();
    }
}
