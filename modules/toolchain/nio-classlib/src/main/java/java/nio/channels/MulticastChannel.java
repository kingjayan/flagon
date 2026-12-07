package java.nio.channels;

import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;

public interface MulticastChannel extends NetworkChannel {

    MembershipKey join(InetAddress group, NetworkInterface network) throws IOException;

    MembershipKey join(InetAddress group, NetworkInterface network, InetAddress source)
            throws IOException;
}
