package java.security;

import java.io.IOException;
import java.io.InputStream;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.Enumeration;

public class KeyStore {

    private final KeyStoreSpi spi;
    private final Provider provider;
    private final String type;
    private boolean loaded;

    protected KeyStore(KeyStoreSpi spi, Provider provider, String type) {
        this.spi = spi;
        this.provider = provider;
        this.type = type;
    }

    public static KeyStore getInstance(String type) throws KeyStoreException {
        throw new KeyStoreException(type + " not found: a page has no keystores");
    }

    public static String getDefaultType() {
        return "pkcs12";
    }

    public final Provider getProvider() {
        return provider;
    }

    public final String getType() {
        return type;
    }

    public final void load(InputStream stream, char[] password)
            throws IOException, NoSuchAlgorithmException, CertificateException {
        spi.engineLoad(stream, password);
        loaded = true;
    }

    public final Enumeration<String> aliases() throws KeyStoreException {
        return loaded().engineAliases();
    }

    public final Key getKey(String alias, char[] password)
            throws KeyStoreException, NoSuchAlgorithmException, UnrecoverableKeyException {
        return loaded().engineGetKey(alias, password);
    }

    public final Certificate getCertificate(String alias) throws KeyStoreException {
        return loaded().engineGetCertificate(alias);
    }

    public final Certificate[] getCertificateChain(String alias) throws KeyStoreException {
        return loaded().engineGetCertificateChain(alias);
    }

    public final void setKeyEntry(String alias, Key key, char[] password, Certificate[] chain)
            throws KeyStoreException {
        loaded().engineSetKeyEntry(alias, key, password, chain);
    }

    public final void setCertificateEntry(String alias,
                                          Certificate certificate) throws KeyStoreException {
        loaded().engineSetCertificateEntry(alias, certificate);
    }

    public final Entry getEntry(String alias, ProtectionParameter protection)
            throws NoSuchAlgorithmException, UnrecoverableEntryException, KeyStoreException {
        return loaded().engineGetEntry(alias, protection);
    }

    public final boolean entryInstanceOf(String alias,
                                         Class<? extends Entry> type) throws KeyStoreException {
        return loaded().engineEntryInstanceOf(alias, type);
    }

    private KeyStoreSpi loaded() throws KeyStoreException {
        if (!loaded) {
            throw new KeyStoreException("Uninitialized keystore");
        }
        return spi;
    }

    public interface Entry {
    }

    public interface ProtectionParameter {
    }

    public static class PasswordProtection implements ProtectionParameter {

        private final char[] password;

        public PasswordProtection(char[] password) {
            this.password = password == null ? null : password.clone();
        }

        public synchronized char[] getPassword() {
            return password;
        }
    }

    public static final class PrivateKeyEntry implements Entry {

        private final PrivateKey key;
        private final Certificate[] chain;

        public PrivateKeyEntry(PrivateKey key, Certificate[] chain) {
            this.key = key;
            this.chain = chain.clone();
        }

        public PrivateKey getPrivateKey() {
            return key;
        }

        public Certificate[] getCertificateChain() {
            return chain.clone();
        }

        public Certificate getCertificate() {
            return chain[0];
        }
    }

    public static final class TrustedCertificateEntry implements Entry {

        private final Certificate certificate;

        public TrustedCertificateEntry(Certificate certificate) {
            this.certificate = certificate;
        }

        public Certificate getTrustedCertificate() {
            return certificate;
        }
    }
}
