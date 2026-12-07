package javax.net.ssl;

import java.util.Arrays;

public abstract class SNIServerName {

    private final int type;
    private final byte[] encoded;

    protected SNIServerName(int type, byte[] encoded) {
        this.type = type;
        this.encoded = encoded.clone();
    }

    public final int getType() {
        return type;
    }

    public final byte[] getEncoded() {
        return encoded.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other != null && other.getClass() == getClass()
                && type == ((SNIServerName) other).type
                && Arrays.equals(encoded, ((SNIServerName) other).encoded);
    }

    @Override
    public int hashCode() {
        return 31 * type + Arrays.hashCode(encoded);
    }
}
