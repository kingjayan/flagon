package javax.net.ssl;

import java.net.HttpURLConnection;
import java.net.URL;
import java.security.cert.Certificate;
import java.util.Objects;

public abstract class HttpsURLConnection extends HttpURLConnection {

    private static HostnameVerifier defaultVerifier = (host, session) -> false;
    private static SSLSocketFactory defaultFactory =
            (SSLSocketFactory) SSLSocketFactory.getDefault();

    protected HostnameVerifier hostnameVerifier = defaultVerifier;
    private SSLSocketFactory factory = defaultFactory;

    protected HttpsURLConnection(URL url) {
        super(url);
    }

    public static void setDefaultHostnameVerifier(HostnameVerifier verifier) {
        defaultVerifier = Objects.requireNonNull(verifier);
    }

    public static HostnameVerifier getDefaultHostnameVerifier() {
        return defaultVerifier;
    }

    public static void setDefaultSSLSocketFactory(SSLSocketFactory factory) {
        defaultFactory = Objects.requireNonNull(factory);
    }

    public static SSLSocketFactory getDefaultSSLSocketFactory() {
        return defaultFactory;
    }

    public void setHostnameVerifier(HostnameVerifier verifier) {
        hostnameVerifier = Objects.requireNonNull(verifier);
    }

    public HostnameVerifier getHostnameVerifier() {
        return hostnameVerifier;
    }

    public void setSSLSocketFactory(SSLSocketFactory factory) {
        this.factory = Objects.requireNonNull(factory);
    }

    public SSLSocketFactory getSSLSocketFactory() {
        return factory;
    }

    public abstract String getCipherSuite();

    public abstract Certificate[] getLocalCertificates();

    public abstract Certificate[] getServerCertificates() throws SSLPeerUnverifiedException;
}
