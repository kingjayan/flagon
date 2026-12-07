package javax.net.ssl;

import java.security.InvalidAlgorithmParameterException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;

public class TrustManagerFactory {

    private final TrustManagerFactorySpi spi;
    private final Provider provider;
    private final String algorithm;

    protected TrustManagerFactory(TrustManagerFactorySpi spi, Provider provider, String algorithm) {
        this.spi = spi;
        this.provider = provider;
        this.algorithm = algorithm;
    }

    public static final String getDefaultAlgorithm() {
        return "PKIX";
    }

    public static final TrustManagerFactory getInstance(String algorithm)
            throws NoSuchAlgorithmException {
        throw Tls.missing(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final Provider getProvider() {
        return provider;
    }

    public final void init(KeyStore store) throws KeyStoreException {
        spi.engineInit(store);
    }

    public final void init(ManagerFactoryParameters parameters)
            throws InvalidAlgorithmParameterException {
        spi.engineInit(parameters);
    }

    public final TrustManager[] getTrustManagers() {
        return spi.engineGetTrustManagers();
    }
}
