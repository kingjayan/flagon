package dev.jayanpatel.flagon.lwjgl.glsl;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// a growable run of spir-v words
final class Words {
    private int[] words = new int[64];
    private int size;

    void add(int word) {
        if (size == words.length) {
            words = Arrays.copyOf(words, size * 2);
        }
        words[size++] = word;
    }

    void op(int opcode, int... operands) {
        add((operands.length + 1) << 16 | opcode);
        for (int operand : operands) {
            add(operand);
        }
    }

    // an instruction with a literal string after the leading operands
    void op(int opcode, String text, int[] before, int... after) {
        int[] string = string(text);
        add((1 + before.length + string.length + after.length) << 16 | opcode);
        for (int word : before) {
            add(word);
        }
        for (int word : string) {
            add(word);
        }
        for (int word : after) {
            add(word);
        }
    }

    void addAll(Words other) {
        for (int i = 0; i < other.size; i++) {
            add(other.words[i]);
        }
    }

    int size() {
        return size;
    }

    int get(int index) {
        return words[index];
    }

    int[] toArray() {
        return Arrays.copyOf(words, size);
    }

    static int[] string(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int[] out = new int[bytes.length / 4 + 1];
        for (int i = 0; i < bytes.length; i++) {
            out[i / 4] |= (bytes[i] & 0xFF) << (i % 4 * 8);
        }
        return out;
    }
}
