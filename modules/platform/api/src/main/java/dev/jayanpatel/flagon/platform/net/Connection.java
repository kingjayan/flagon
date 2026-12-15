package dev.jayanpatel.flagon.platform.net;

public interface Connection {
    String host();

    int port();

    boolean isOpen();

    int available();

    int read(byte[] into, int offset, int length);

    void write(byte[] data, int offset, int length);

    // sends buffered writes now
    default void flush() {
    }

    void close();
}
