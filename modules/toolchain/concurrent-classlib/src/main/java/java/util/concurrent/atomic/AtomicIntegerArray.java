package java.util.concurrent.atomic;

import java.io.Serializable;
import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

// green threads switch only at pauses, so plain reads and writes are atomic
public class AtomicIntegerArray implements Serializable {
    private final int[] slots;

    public AtomicIntegerArray(int length) {
        slots = new int[length];
    }

    public AtomicIntegerArray(int[] initial) {
        slots = initial.clone();
    }

    public final int length() {
        return slots.length;
    }

    public final int get(int index) {
        return slots[index];
    }

    public final void set(int index, int value) {
        slots[index] = value;
    }

    public final void lazySet(int index, int value) {
        slots[index] = value;
    }

    public final int getPlain(int index) {
        return slots[index];
    }

    public final void setPlain(int index, int value) {
        slots[index] = value;
    }

    public final int getAcquire(int index) {
        return slots[index];
    }

    public final void setRelease(int index, int value) {
        slots[index] = value;
    }

    public final int getAndSet(int index, int value) {
        int old = slots[index];
        slots[index] = value;
        return old;
    }

    public final boolean compareAndSet(int index, int expected, int value) {
        if (slots[index] != expected) {
            return false;
        }
        slots[index] = value;
        return true;
    }

    public final boolean weakCompareAndSet(int index, int expected, int value) {
        return compareAndSet(index, expected, value);
    }

    public final boolean weakCompareAndSetPlain(int index, int expected, int value) {
        return compareAndSet(index, expected, value);
    }

    public final int compareAndExchange(int index, int expected, int value) {
        int old = slots[index];
        if (old == expected) {
            slots[index] = value;
        }
        return old;
    }

    public final int getAndIncrement(int index) {
        return slots[index]++;
    }

    public final int getAndDecrement(int index) {
        return slots[index]--;
    }

    public final int getAndAdd(int index, int delta) {
        int old = slots[index];
        slots[index] += delta;
        return old;
    }

    public final int incrementAndGet(int index) {
        return ++slots[index];
    }

    public final int decrementAndGet(int index) {
        return --slots[index];
    }

    public final int addAndGet(int index, int delta) {
        return slots[index] += delta;
    }

    public final int getAndUpdate(int index, IntUnaryOperator update) {
        int old = slots[index];
        slots[index] = update.applyAsInt(old);
        return old;
    }

    public final int updateAndGet(int index, IntUnaryOperator update) {
        return slots[index] = update.applyAsInt(slots[index]);
    }

    public final int getAndAccumulate(int index, int x, IntBinaryOperator accumulate) {
        int old = slots[index];
        slots[index] = accumulate.applyAsInt(old, x);
        return old;
    }

    public final int accumulateAndGet(int index, int x, IntBinaryOperator accumulate) {
        return slots[index] = accumulate.applyAsInt(slots[index], x);
    }

    @Override
    public String toString() {
        return java.util.Arrays.toString(slots);
    }
}
