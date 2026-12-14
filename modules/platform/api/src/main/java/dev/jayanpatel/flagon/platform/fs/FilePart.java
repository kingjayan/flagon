package dev.jayanpatel.flagon.platform.fs;

import java.util.Arrays;
import java.util.List;

// bytes at an offset of a file; the data must not change once handed over
public record FilePart(int offset, byte[] data) {
    // writes the parts over a window of the file, which then ends at length
    static void apply(List<FilePart> parts, int length, byte[] window, int start) {
        for (FilePart part : parts) {
            int from = Math.max(part.offset, start);
            int to = Math.min(part.offset + part.data.length, start + window.length);
            if (from < to) {
                System.arraycopy(part.data, from - part.offset, window, from - start, to - from);
            }
        }
        int kept = Math.max(0, length - start);
        if (kept < window.length) {
            Arrays.fill(window, kept, window.length, (byte) 0);
        }
    }

    static byte[] applied(List<FilePart> parts, int length, byte[] whole) {
        byte[] data = Arrays.copyOf(whole, length);
        apply(parts, length, data, 0);
        return data;
    }

    static byte[] range(byte[] whole, int offset, int count) {
        int from = Math.min(offset, whole.length);
        return Arrays.copyOfRange(whole, from, from + Math.min(count, whole.length - from));
    }
}
