package java.lang;

import java.util.NoSuchElementException;

// green threads pause only at blocking calls, so one binding at a time is safe
public final class ScopedValue<T> {
    private static final Object UNBOUND = new Object();

    private Object value = UNBOUND;

    private ScopedValue() {
    }

    public static <T> ScopedValue<T> newInstance() {
        return new ScopedValue<>();
    }

    public static <T> Carrier where(ScopedValue<T> key, T value) {
        return new Carrier(key, value, null);
    }

    @SuppressWarnings("unchecked")
    public T get() {
        if (value == UNBOUND) {
            throw new NoSuchElementException("ScopedValue not bound");
        }
        return (T) value;
    }

    public boolean isBound() {
        return value != UNBOUND;
    }

    @SuppressWarnings("unchecked")
    public T orElse(T other) {
        return value == UNBOUND ? other : (T) value;
    }

    public static final class Carrier {
        private final ScopedValue<?> key;
        private final Object value;
        private final Carrier outer;

        Carrier(ScopedValue<?> key, Object value, Carrier outer) {
            this.key = key;
            this.value = value;
            this.outer = outer;
        }

        public <T> Carrier where(ScopedValue<T> other, T bound) {
            return new Carrier(other, bound, this);
        }

        public void run(Runnable operation) {
            Object old = key.value;
            key.value = value;
            try {
                if (outer != null) {
                    outer.run(operation);
                } else {
                    operation.run();
                }
            } finally {
                key.value = old;
            }
        }
    }
}
