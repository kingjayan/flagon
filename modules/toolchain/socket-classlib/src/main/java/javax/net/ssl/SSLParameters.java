package javax.net.ssl;

import java.security.AlgorithmConstraints;
import java.util.Collection;
import java.util.List;

public class SSLParameters {

    private String[] cipherSuites;
    private String[] protocols;
    private boolean wantClientAuth;
    private boolean needClientAuth;
    private AlgorithmConstraints algorithmConstraints;
    private String endpointIdentificationAlgorithm;
    private List<SNIServerName> serverNames;
    private Collection<SNIMatcher> sniMatchers;
    private boolean useCipherSuitesOrder;

    public SSLParameters() {
    }

    public SSLParameters(String[] cipherSuites) {
        this(cipherSuites, null);
    }

    public SSLParameters(String[] cipherSuites, String[] protocols) {
        this.cipherSuites = cipherSuites == null ? null : cipherSuites.clone();
        this.protocols = protocols == null ? null : protocols.clone();
    }

    public String[] getCipherSuites() {
        return cipherSuites == null ? null : cipherSuites.clone();
    }

    public void setCipherSuites(String[] cipherSuites) {
        this.cipherSuites = cipherSuites == null ? null : cipherSuites.clone();
    }

    public String[] getProtocols() {
        return protocols == null ? null : protocols.clone();
    }

    public void setProtocols(String[] protocols) {
        this.protocols = protocols == null ? null : protocols.clone();
    }

    public boolean getWantClientAuth() {
        return wantClientAuth;
    }

    public void setWantClientAuth(boolean wantClientAuth) {
        this.wantClientAuth = wantClientAuth;
        needClientAuth = false;
    }

    public boolean getNeedClientAuth() {
        return needClientAuth;
    }

    public void setNeedClientAuth(boolean needClientAuth) {
        this.needClientAuth = needClientAuth;
        wantClientAuth = false;
    }

    public AlgorithmConstraints getAlgorithmConstraints() {
        return algorithmConstraints;
    }

    public void setAlgorithmConstraints(AlgorithmConstraints constraints) {
        algorithmConstraints = constraints;
    }

    public String getEndpointIdentificationAlgorithm() {
        return endpointIdentificationAlgorithm;
    }

    public void setEndpointIdentificationAlgorithm(String algorithm) {
        endpointIdentificationAlgorithm = algorithm;
    }

    public final List<SNIServerName> getServerNames() {
        return serverNames == null ? null : List.copyOf(serverNames);
    }

    public final void setServerNames(List<SNIServerName> serverNames) {
        this.serverNames = serverNames == null ? null : List.copyOf(serverNames);
    }

    public final Collection<SNIMatcher> getSNIMatchers() {
        return sniMatchers == null ? null : List.copyOf(sniMatchers);
    }

    public final void setSNIMatchers(Collection<SNIMatcher> matchers) {
        sniMatchers = matchers == null ? null : List.copyOf(matchers);
    }

    public final boolean getUseCipherSuitesOrder() {
        return useCipherSuitesOrder;
    }

    public final void setUseCipherSuitesOrder(boolean honorOrder) {
        useCipherSuitesOrder = honorOrder;
    }
}
