package javax.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;

public abstract class ServerSocketFactory {

    protected ServerSocketFactory() {
    }

    public ServerSocket createServerSocket() throws IOException {
        return new ServerSocket();
    }

    public abstract ServerSocket createServerSocket(int port) throws IOException;

    public abstract ServerSocket createServerSocket(int port, int backlog) throws IOException;

    public abstract ServerSocket createServerSocket(int port, int backlog, InetAddress address)
            throws IOException;
}
