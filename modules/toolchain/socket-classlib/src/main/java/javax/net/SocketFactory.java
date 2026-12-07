package javax.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;

public abstract class SocketFactory {

    private static final SocketFactory PAGE = new SocketFactory() {
        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return new Socket(host, port);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress local, int localPort)
                throws IOException {
            return new Socket(host, port, local, localPort);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return new Socket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress host, int port, InetAddress local, int localPort)
                throws IOException {
            return new Socket(host, port, local, localPort);
        }
    };

    protected SocketFactory() {
    }

    public static SocketFactory getDefault() {
        return PAGE;
    }

    public Socket createSocket() throws IOException {
        return new Socket();
    }

    public abstract Socket createSocket(String host, int port) throws IOException;

    public abstract Socket createSocket(String host, int port, InetAddress local, int localPort)
            throws IOException;

    public abstract Socket createSocket(InetAddress host, int port) throws IOException;

    public abstract Socket createSocket(InetAddress host, int port, InetAddress local,
            int localPort) throws IOException;
}
