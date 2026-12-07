package java.nio.channels;

import java.net.InetAddress;
import java.net.NetworkInterface;

public abstract class MembershipKey {

    protected MembershipKey() {
    }

    public abstract boolean isValid();

    public abstract void drop();

    public abstract MulticastChannel channel();

    public abstract InetAddress group();

    public abstract NetworkInterface networkInterface();

    public abstract InetAddress sourceAddress();
}
