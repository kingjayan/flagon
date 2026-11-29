package javax.crypto;

import java.security.GeneralSecurityException;

public class BadPaddingException extends GeneralSecurityException {
    public BadPaddingException() {
        super();
    }

    public BadPaddingException(String message) {
        super(message);
    }
}
