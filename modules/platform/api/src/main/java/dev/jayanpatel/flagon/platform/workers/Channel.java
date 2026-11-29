package dev.jayanpatel.flagon.platform.workers;

public interface Channel extends AutoCloseable {
    void send(Message message);

    default void send(String text) {
        send(new Message(text, null));
    }

    default void send(byte[] data) {
        send(new Message(null, data));
    }

    Message receive();

    Message poll();

    boolean isOpen();

    @Override
    void close();
}
