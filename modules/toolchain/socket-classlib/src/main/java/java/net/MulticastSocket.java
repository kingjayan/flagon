package java.net;

import java.io.IOException;

public class MulticastSocket extends DatagramSocket {

    public MulticastSocket() throws SocketException {
        super();
    }

    public MulticastSocket(int port) throws SocketException {
        super(port);
    }

    public MulticastSocket(SocketAddress address) throws SocketException {
        super(address);
    }

    public void joinGroup(InetAddress group) throws IOException {
        throw refuseWith();
    }

    public void leaveGroup(InetAddress group) throws IOException {
        throw refuseWith();
    }

    public void setTimeToLive(int hops) throws IOException {
    }

    public int getTimeToLive() throws IOException {
        return 1;
    }

    public boolean getLoopbackMode() throws SocketException {
        return false;
    }

    public void setInterface(InetAddress address) throws SocketException {
        throw refuseWith();
    }

    public InetAddress getInterface() throws SocketException {
        throw refuseWith();
    }

    public void setNetworkInterface(NetworkInterface network) throws SocketException {
        throw refuseWith();
    }

    public NetworkInterface getNetworkInterface() throws SocketException {
        throw refuseWith();
    }

    public void setLoopbackMode(boolean off) throws SocketException {
    }
}
