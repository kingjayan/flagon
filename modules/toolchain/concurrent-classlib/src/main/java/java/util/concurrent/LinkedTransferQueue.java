package java.util.concurrent;

import java.util.Collection;

public class LinkedTransferQueue<E> extends LinkedBlockingQueue<E> implements TransferQueue<E> {
    public LinkedTransferQueue() {
    }

    public LinkedTransferQueue(Collection<? extends E> initial) {
        super(initial);
    }

    // waiting consumers are not tracked
    @Override
    public boolean tryTransfer(E item) {
        return false;
    }

    @Override
    public void transfer(E item) throws InterruptedException {
        put(item);
        while (contains(item)) {
            Thread.sleep(1);
        }
    }

    @Override
    public boolean tryTransfer(E item, long timeout, TimeUnit unit) throws InterruptedException {
        put(item);
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (contains(item)) {
            if (System.nanoTime() >= end) {
                remove(item);
                return false;
            }
            Thread.sleep(1);
        }
        return true;
    }

    @Override
    public boolean hasWaitingConsumer() {
        return false;
    }

    @Override
    public int getWaitingConsumerCount() {
        return 0;
    }
}
