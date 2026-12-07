package java.net;

public class InetAddress {
    private final String host;

    InetAddress(String host) {
        this.host = host;
    }

    static InetAddress of(String host) {
        return new InetAddress(host);
    }

    public static InetAddress getByName(String host) throws UnknownHostException {
        if (host == null || host.isEmpty()) {
            return new InetAddress("localhost");
        }
        return new InetAddress(host);
    }

    public static InetAddress[] getAllByName(String host) throws UnknownHostException {
        return new InetAddress[] {getByName(host)};
    }

    public static InetAddress getByAddress(byte[] address) throws UnknownHostException {
        if (address != null && address.length == 4) {
            return new Inet4Address(address);
        }
        if (address != null && address.length == 16) {
            return new Inet6Address(address);
        }
        throw new UnknownHostException("an address has 4 or 16 bytes");
    }

    public static InetAddress getByAddress(String host,
                                           byte[] address) throws UnknownHostException {
        return getByAddress(address);
    }

    public static InetAddress getLocalHost() throws UnknownHostException {
        return new InetAddress("localhost");
    }

    public static InetAddress getLoopbackAddress() {
        return new InetAddress("localhost");
    }

    public String getHostName() {
        return host;
    }

    public String getCanonicalHostName() {
        return host;
    }

    public String getHostAddress() {
        return host;
    }

    public byte[] getAddress() {
        return new byte[4];
    }

    public boolean isAnyLocalAddress() {
        return "0.0.0.0".equals(host) || "::".equals(host);
    }

    public boolean isLoopbackAddress() {
        return "localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host);
    }

    public boolean isMulticastAddress() {
        byte[] address = getAddress();
        return address.length == 4 ? (address[0] & 0xf0) == 0xe0 : (address[0] & 0xff) == 0xff;
    }

    public boolean isLinkLocalAddress() {
        byte[] address = getAddress();
        return address.length == 4 ? (address[0] & 0xff) == 169 && (address[1] & 0xff) == 254
                : (address[0] & 0xff) == 0xfe && (address[1] & 0xc0) == 0x80;
    }

    public boolean isSiteLocalAddress() {
        byte[] address = getAddress();
        if (address.length == 16) {
            return (address[0] & 0xff) == 0xfe && (address[1] & 0xc0) == 0xc0;
        }
        int first = address[0] & 0xff;
        int second = address[1] & 0xff;
        return first == 10 || first == 172 && (second & 0xf0) == 16
                || first == 192 && second == 168;
    }

    public boolean isReachable(int timeout) {
        return false;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof InetAddress address && host.equals(address.host);
    }

    @Override
    public int hashCode() {
        return host.hashCode();
    }

    @Override
    public String toString() {
        return host + "/" + host;
    }
}
