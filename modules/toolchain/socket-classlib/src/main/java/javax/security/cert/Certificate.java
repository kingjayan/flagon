package javax.security.cert;

import java.security.PublicKey;

@Deprecated
public abstract class Certificate {

    public Certificate() {
    }

    public abstract byte[] getEncoded() throws CertificateEncodingException;

    public abstract void verify(PublicKey key) throws CertificateException;

    public abstract void verify(PublicKey key, String provider) throws CertificateException;

    @Override
    public abstract String toString();

    public abstract PublicKey getPublicKey();
}
