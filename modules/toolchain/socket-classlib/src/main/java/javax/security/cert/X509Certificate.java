package javax.security.cert;

import java.math.BigInteger;
import java.security.Principal;
import java.util.Date;

@Deprecated
public abstract class X509Certificate extends Certificate {

    public X509Certificate() {
    }

    public static final X509Certificate getInstance(byte[] encoded) throws CertificateException {
        throw new CertificateException("a page parses no certificates");
    }

    public abstract void checkValidity() throws CertificateException;

    public abstract void checkValidity(Date when) throws CertificateException;

    public abstract int getVersion();

    public abstract BigInteger getSerialNumber();

    public abstract Principal getIssuerDN();

    public abstract Principal getSubjectDN();

    public abstract Date getNotBefore();

    public abstract Date getNotAfter();

    public abstract String getSigAlgName();

    public abstract String getSigAlgOID();

    public abstract byte[] getSigAlgParams();
}
