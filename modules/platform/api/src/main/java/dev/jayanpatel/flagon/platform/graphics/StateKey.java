package dev.jayanpatel.flagon.platform.graphics;

import java.util.Arrays;

// a cache key of plain numbers; one scratch key does every lookup, and keep() copies it to store
public final class StateKey {
    private int[] words;
    private int size;
    private int hash;

    public StateKey() {
        words = new int[64];
    }

    private StateKey(StateKey from) {
        words = Arrays.copyOf(from.words, from.size);
        size = from.size;
        hash = from.hash;
    }

    public StateKey reset() {
        size = 0;
        hash = 0;
        return this;
    }

    public StateKey add(int word) {
        if (size == words.length) {
            words = Arrays.copyOf(words, size * 2);
        }
        words[size++] = word;
        hash = hash * 31 + word;
        return this;
    }

    public StateKey add(long value) {
        return add((int) value).add((int) (value >>> 32));
    }

    public StateKey add(float value) {
        return add(Float.floatToIntBits(value));
    }

    public StateKey add(boolean value) {
        return add(value ? 1 : 0);
    }

    public StateKey add(int[] values) {
        for (int value : values) {
            add(value);
        }
        return this;
    }

    public StateKey keep() {
        return new StateKey(this);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof StateKey key) || key.hash != hash || key.size != size) {
            return false;
        }
        for (int at = 0; at < size; at++) {
            if (key.words[at] != words[at]) {
                return false;
            }
        }
        return true;
    }
}
