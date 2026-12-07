package javax.net.ssl;

import java.security.InvalidAlgorithmParameterException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.UnrecoverableKeyException;

public class KeyManagerFactory {

    private final KeyManagerFactorySpi spi;
    private final Provider provider;
    private final String algorithm;

    protected KeyManagerFactory(KeyManagerFactorySpi spi, Provider provider, String algorithm) {
        this.spi = spi;
        this.provider = provider;
        this.algorithm = algorithm;
    }

    public static final String getDefaultAlgorithm() {
        return "SunX509";
    }

    public static final KeyManagerFactory getInstance(String algorithm)
            throws NoSuchAlgorithmException {
        throw Tls.missing(algorithm);
    }

    public static final KeyManagerFactory getInstance(String algorithm, Provider provider)
            throws NoSuchAlgorithmException {
        throw Tls.missing(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final Provider getProvider() {
        return provider;
    }

    public final void init(KeyStore store, char[] password)
            throws KeyStoreException, NoSuchAlgorithmException, UnrecoverableKeyException {
        spi.engineInit(store, password);
    }

    public final void init(ManagerFactoryParameters parameters)
            throws InvalidAlgorithmParameterException {
        spi.engineInit(parameters);
    }

    public final KeyManager[] getKeyManagers() {
        return spi.engineGetKeyManagers();
    }
}
