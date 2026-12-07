package java.nio.channels;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketAddress;
import java.net.SocketOption;

public abstract class ServerSocketChannel extends SelectableChannel implements NetworkChannel {

    public static ServerSocketChannel open() throws IOException {
        throw Refusal.refuse();
    }

    @Override
    public final int validOps() {
        return SelectionKey.OP_ACCEPT;
    }

    @Override
    public final ServerSocketChannel bind(SocketAddress local) throws IOException {
        return bind(local, 0);
    }

    public abstract ServerSocketChannel bind(SocketAddress local, int backlog) throws IOException;

    @Override
    public abstract <T> ServerSocketChannel setOption(SocketOption<T> name, T value)
            throws IOException;

    public abstract ServerSocket socket();

    public abstract SocketChannel accept() throws IOException;
}
