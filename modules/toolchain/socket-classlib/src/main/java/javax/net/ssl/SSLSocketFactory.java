package javax.net.ssl;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import javax.net.SocketFactory;

public abstract class SSLSocketFactory extends SocketFactory {

    private static final SSLSocketFactory PAGE = new SSLSocketFactory() {
        @Override
        public String[] getDefaultCipherSuites() {
            return new String[0];
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return new String[0];
        }

        @Override
        public Socket createSocket(Socket socket, String host, int port, boolean autoClose)
                throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress local, int localPort)
                throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }

        @Override
        public Socket createSocket(InetAddress host, int port, InetAddress local, int localPort)
                throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }

        @Override
        public Socket createSocket() throws IOException {
            throw new SSLException(Tls.REFUSAL);
        }
    };

    public SSLSocketFactory() {
    }

    public static SocketFactory getDefault() {
        return PAGE;
    }

    public abstract String[] getDefaultCipherSuites();

    public abstract String[] getSupportedCipherSuites();

    public abstract Socket createSocket(Socket socket, String host, int port, boolean autoClose)
            throws IOException;
}
