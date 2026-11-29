package javax.crypto;

import java.security.GeneralSecurityException;

public class IllegalBlockSizeException extends GeneralSecurityException {
    public IllegalBlockSizeException() {
        super();
    }

    public IllegalBlockSizeException(String message) {
        super(message);
    }
}
