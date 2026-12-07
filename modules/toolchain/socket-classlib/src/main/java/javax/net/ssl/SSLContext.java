package javax.net.ssl;

import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.Provider;
import java.security.SecureRandom;

// nothing makes one: every getInstance refuses
public class SSLContext {

    private SSLContext() {
    }

    public static SSLContext getDefault() throws NoSuchAlgorithmException {
        throw Tls.missing("Default");
    }

    public static SSLContext getInstance(String protocol) throws NoSuchAlgorithmException {
        throw Tls.missing(protocol);
    }

    public static SSLContext getInstance(String protocol, String provider)
            throws NoSuchAlgorithmException, NoSuchProviderException {
        throw Tls.missing(protocol);
    }

    public static SSLContext getInstance(String protocol, Provider provider)
            throws NoSuchAlgorithmException {
        throw Tls.missing(protocol);
    }

    public final String getProtocol() {
        throw Tls.refuse();
    }

    public final Provider getProvider() {
        throw Tls.refuse();
    }

    public final void init(KeyManager[] keys, TrustManager[] trust, SecureRandom random)
            throws KeyManagementException {
        throw Tls.refuse();
    }

    public final SSLSocketFactory getSocketFactory() {
        throw Tls.refuse();
    }

    public final SSLServerSocketFactory getServerSocketFactory() {
        throw Tls.refuse();
    }

    public final SSLEngine createSSLEngine() {
        throw Tls.refuse();
    }

    public final SSLEngine createSSLEngine(String peerHost, int peerPort) {
        throw Tls.refuse();
    }

    public final SSLSessionContext getServerSessionContext() {
        throw Tls.refuse();
    }

    public final SSLSessionContext getClientSessionContext() {
        throw Tls.refuse();
    }

    public final SSLParameters getDefaultSSLParameters() {
        throw Tls.refuse();
    }

    public final SSLParameters getSupportedSSLParameters() {
        throw Tls.refuse();
    }
}
