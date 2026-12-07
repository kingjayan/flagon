package java.security;

import java.io.IOException;
import java.io.InputStream;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.Enumeration;

public abstract class KeyStoreSpi {

    public KeyStoreSpi() {
    }

    public abstract Key engineGetKey(String alias, char[] password)
            throws NoSuchAlgorithmException, UnrecoverableKeyException;

    public abstract Certificate[] engineGetCertificateChain(String alias);

    public abstract Certificate engineGetCertificate(String alias);

    public abstract void engineSetKeyEntry(String alias, Key key, char[] password,
            Certificate[] chain) throws KeyStoreException;

    public abstract void engineSetCertificateEntry(String alias, Certificate certificate)
            throws KeyStoreException;

    public abstract Enumeration<String> engineAliases();

    public abstract boolean engineIsKeyEntry(String alias);

    public abstract boolean engineIsCertificateEntry(String alias);

    public abstract void engineLoad(InputStream stream, char[] password)
            throws IOException, NoSuchAlgorithmException, CertificateException;

    public KeyStore.Entry engineGetEntry(String alias, KeyStore.ProtectionParameter protection)
            throws KeyStoreException, NoSuchAlgorithmException, UnrecoverableEntryException {
        if (engineIsCertificateEntry(alias)) {
            return new KeyStore.TrustedCertificateEntry(engineGetCertificate(alias));
        }
        if (!engineIsKeyEntry(alias)) {
            return null;
        }
        char[] password =
                protection instanceof KeyStore.PasswordProtection p ? p.getPassword() : null;
        try {
            if (engineGetKey(alias, password) instanceof PrivateKey key) {
                return new KeyStore.PrivateKeyEntry(key, engineGetCertificateChain(alias));
            }
        } catch (UnrecoverableKeyException e) {
            throw new UnrecoverableEntryException(e.getMessage());
        }
        throw new UnsupportedOperationException("only private key entries");
    }

    public boolean engineEntryInstanceOf(String alias, Class<? extends KeyStore.Entry> type) {
        if (type == KeyStore.TrustedCertificateEntry.class) {
            return engineIsCertificateEntry(alias);
        }
        return type == KeyStore.PrivateKeyEntry.class && engineIsKeyEntry(alias)
                && engineGetCertificateChain(alias) != null;
    }
}
