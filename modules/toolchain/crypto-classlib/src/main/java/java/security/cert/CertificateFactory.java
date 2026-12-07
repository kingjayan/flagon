package java.security.cert;

import java.io.InputStream;

public class CertificateFactory {

    protected CertificateFactory() {
    }

    public static final CertificateFactory getInstance(String type) throws CertificateException {
        throw new CertificateException(type + " not found: a page parses no certificates");
    }

    public Certificate generateCertificate(InputStream stream) throws CertificateException {
        throw new CertificateException("a page parses no certificates");
    }
}
