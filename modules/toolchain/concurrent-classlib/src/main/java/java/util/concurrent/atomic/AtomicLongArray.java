package java.util.concurrent.atomic;

import java.io.Serializable;
import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

// green threads switch only at pauses, so plain reads and writes are atomic
public class AtomicLongArray implements Serializable {
    private final long[] slots;

    public AtomicLongArray(int length) {
        slots = new long[length];
    }

    public AtomicLongArray(long[] initial) {
        slots = initial.clone();
    }

    public final int length() {
        return slots.length;
    }

    public final long get(int index) {
        return slots[index];
    }

    public final void set(int index, long value) {
        slots[index] = value;
    }

    public final void lazySet(int index, long value) {
        slots[index] = value;
    }

    public final long getPlain(int index) {
        return slots[index];
    }

    public final void setPlain(int index, long value) {
        slots[index] = value;
    }

    public final long getAcquire(int index) {
        return slots[index];
    }

    public final void setRelease(int index, long value) {
        slots[index] = value;
    }

    public final long getAndSet(int index, long value) {
        long old = slots[index];
        slots[index] = value;
        return old;
    }

    public final boolean compareAndSet(int index, long expected, long value) {
        if (slots[index] != expected) {
            return false;
        }
        slots[index] = value;
        return true;
    }

    public final boolean weakCompareAndSet(int index, long expected, long value) {
        return compareAndSet(index, expected, value);
    }

    public final boolean weakCompareAndSetPlain(int index, long expected, long value) {
        return compareAndSet(index, expected, value);
    }

    public final long compareAndExchange(int index, long expected, long value) {
        long old = slots[index];
        if (old == expected) {
            slots[index] = value;
        }
        return old;
    }

    public final long getAndIncrement(int index) {
        return slots[index]++;
    }

    public final long getAndDecrement(int index) {
        return slots[index]--;
    }

    public final long getAndAdd(int index, long delta) {
        long old = slots[index];
        slots[index] += delta;
        return old;
    }

    public final long incrementAndGet(int index) {
        return ++slots[index];
    }

    public final long decrementAndGet(int index) {
        return --slots[index];
    }

    public final long addAndGet(int index, long delta) {
        return slots[index] += delta;
    }

    public final long getAndUpdate(int index, LongUnaryOperator update) {
        long old = slots[index];
        slots[index] = update.applyAsLong(old);
        return old;
    }

    public final long updateAndGet(int index, LongUnaryOperator update) {
        return slots[index] = update.applyAsLong(slots[index]);
    }

    public final long getAndAccumulate(int index, long x, LongBinaryOperator accumulate) {
        long old = slots[index];
        slots[index] = accumulate.applyAsLong(old, x);
        return old;
    }

    public final long accumulateAndGet(int index, long x, LongBinaryOperator accumulate) {
        return slots[index] = accumulate.applyAsLong(slots[index], x);
    }

    @Override
    public String toString() {
        return java.util.Arrays.toString(slots);
    }
}
