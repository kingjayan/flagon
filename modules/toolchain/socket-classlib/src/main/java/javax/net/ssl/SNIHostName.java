package javax.net.ssl;

import java.net.IDN;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class SNIHostName extends SNIServerName {

    private final String hostname;

    public SNIHostName(String hostname) {
        this(IDN.toASCII(hostname, IDN.USE_STD3_ASCII_RULES).getBytes(StandardCharsets.US_ASCII));
    }

    public SNIHostName(byte[] encoded) {
        super(0, encoded);
        hostname = new String(encoded, StandardCharsets.US_ASCII);
        if (hostname.isEmpty() || hostname.endsWith(".")) {
            throw new IllegalArgumentException(
                    "Server name value of host_name cannot have the trailing dot");
        }
    }

    public String getAsciiName() {
        return hostname;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SNIHostName that && hostname.equalsIgnoreCase(that.hostname);
    }

    @Override
    public int hashCode() {
        return hostname.toUpperCase(Locale.ENGLISH).hashCode();
    }

    @Override
    public String toString() {
        return "type=host_name (0), value=" + hostname;
    }
}
