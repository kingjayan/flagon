package javax.net.ssl;

import java.nio.ByteBuffer;

public abstract class SSLEngine {

    private final String peerHost;
    private final int peerPort;

    protected SSLEngine() {
        this(null, -1);
    }

    protected SSLEngine(String peerHost, int peerPort) {
        this.peerHost = peerHost;
        this.peerPort = peerPort;
    }

    public String getPeerHost() {
        return peerHost;
    }

    public int getPeerPort() {
        return peerPort;
    }

    public SSLEngineResult wrap(ByteBuffer from, ByteBuffer into) throws SSLException {
        return wrap(new ByteBuffer[] {from}, 0, 1, into);
    }

    public SSLEngineResult wrap(ByteBuffer[] from, ByteBuffer into) throws SSLException {
        return wrap(from, 0, from.length, into);
    }

    public abstract SSLEngineResult wrap(ByteBuffer[] from, int offset, int length, ByteBuffer into)
            throws SSLException;

    public SSLEngineResult unwrap(ByteBuffer from, ByteBuffer into) throws SSLException {
        return unwrap(from, new ByteBuffer[] {into}, 0, 1);
    }

    public SSLEngineResult unwrap(ByteBuffer from, ByteBuffer[] into) throws SSLException {
        return unwrap(from, into, 0, into.length);
    }

    public abstract SSLEngineResult unwrap(ByteBuffer from, ByteBuffer[] into, int offset,
            int length) throws SSLException;

    public abstract Runnable getDelegatedTask();

    public abstract void closeInbound() throws SSLException;

    public abstract boolean isInboundDone();

    public abstract void closeOutbound();

    public abstract boolean isOutboundDone();

    public abstract String[] getSupportedCipherSuites();

    public abstract String[] getEnabledCipherSuites();

    public abstract void setEnabledCipherSuites(String[] suites);

    public abstract String[] getSupportedProtocols();

    public abstract String[] getEnabledProtocols();

    public abstract void setEnabledProtocols(String[] protocols);

    public abstract SSLSession getSession();

    public SSLSession getHandshakeSession() {
        throw new UnsupportedOperationException();
    }

    public abstract void beginHandshake() throws SSLException;

    public abstract SSLEngineResult.HandshakeStatus getHandshakeStatus();

    public abstract void setUseClientMode(boolean mode);

    public abstract boolean getUseClientMode();

    public abstract void setNeedClientAuth(boolean need);

    public abstract boolean getNeedClientAuth();

    public abstract void setWantClientAuth(boolean want);

    public abstract boolean getWantClientAuth();

    public abstract void setEnableSessionCreation(boolean flag);

    public abstract boolean getEnableSessionCreation();

    public SSLParameters getSSLParameters() {
        SSLParameters parameters =
                new SSLParameters(getEnabledCipherSuites(), getEnabledProtocols());
        if (getNeedClientAuth()) {
            parameters.setNeedClientAuth(true);
        } else if (getWantClientAuth()) {
            parameters.setWantClientAuth(true);
        }
        return parameters;
    }

    public void setSSLParameters(SSLParameters parameters) {
        if (parameters.getCipherSuites() != null) {
            setEnabledCipherSuites(parameters.getCipherSuites());
        }
        if (parameters.getProtocols() != null) {
            setEnabledProtocols(parameters.getProtocols());
        }
        if (parameters.getNeedClientAuth()) {
            setNeedClientAuth(true);
        } else if (parameters.getWantClientAuth()) {
            setWantClientAuth(true);
        } else {
            setWantClientAuth(false);
        }
    }
}
