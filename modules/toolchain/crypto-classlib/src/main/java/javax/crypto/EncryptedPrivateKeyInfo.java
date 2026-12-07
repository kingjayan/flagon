package javax.crypto;

import java.io.IOException;
import java.security.AlgorithmParameters;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;

// a page reads no encrypted key files; every constructor refuses
public class EncryptedPrivateKeyInfo {

    public EncryptedPrivateKeyInfo(byte[] encoded) throws IOException {
        throw new IOException("a page reads no encrypted private keys");
    }

    public String getAlgName() {
        throw new IllegalStateException();
    }

    public AlgorithmParameters getAlgParameters() {
        throw new IllegalStateException();
    }

    public PKCS8EncodedKeySpec getKeySpec(Cipher cipher) throws InvalidKeySpecException {
        throw new InvalidKeySpecException("a page reads no encrypted private keys");
    }

    public PKCS8EncodedKeySpec getKeySpec(Key key)
            throws NoSuchAlgorithmException, InvalidKeyException {
        throw new InvalidKeyException("a page reads no encrypted private keys");
    }
}
