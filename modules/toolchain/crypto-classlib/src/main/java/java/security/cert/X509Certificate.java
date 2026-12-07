package java.security.cert;

import java.math.BigInteger;
import java.security.PublicKey;
import java.util.Date;
import javax.security.auth.x500.X500Principal;

public abstract class X509Certificate extends Certificate {

    protected X509Certificate() {
        super("X.509");
    }

    public abstract void checkValidity() throws CertificateException;

    public abstract void checkValidity(Date when) throws CertificateException;

    public abstract int getVersion();

    public abstract BigInteger getSerialNumber();

    public abstract Date getNotBefore();

    public abstract Date getNotAfter();

    public abstract byte[] getSignature();

    public abstract String getSigAlgName();

    public X500Principal getIssuerX500Principal() {
        throw new UnsupportedOperationException("a page parses no certificates");
    }

    public X500Principal getSubjectX500Principal() {
        throw new UnsupportedOperationException("a page parses no certificates");
    }

    @Override
    public abstract PublicKey getPublicKey();
}
