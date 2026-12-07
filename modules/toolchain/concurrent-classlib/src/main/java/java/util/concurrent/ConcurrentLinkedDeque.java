package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;

// green threads switch only at pauses, so a plain deque is safe
public class ConcurrentLinkedDeque<E> extends ArrayDeque<E> {
    public ConcurrentLinkedDeque() {
    }

    public ConcurrentLinkedDeque(Collection<? extends E> initial) {
        super(initial);
    }
}
