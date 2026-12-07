package java.io;

import java.util.Enumeration;
import java.util.List;
import java.util.Vector;

public class SequenceInputStream extends InputStream {
    private final Enumeration<? extends InputStream> streams;
    private InputStream current;

    public SequenceInputStream(Enumeration<? extends InputStream> streams) {
        this.streams = streams;
        next();
    }

    public SequenceInputStream(InputStream first, InputStream second) {
        this(new Vector<>(List.of(first, second)).elements());
    }

    private void next() {
        current = streams.hasMoreElements() ? streams.nextElement() : null;
        if (current == null && streams.hasMoreElements()) {
            throw new NullPointerException();
        }
    }

    private void advance() throws IOException {
        if (current != null) {
            current.close();
        }
        next();
    }

    @Override
    public int available() throws IOException {
        return current == null ? 0 : current.available();
    }

    @Override
    public int read() throws IOException {
        while (current != null) {
            int b = current.read();
            if (b != -1) {
                return b;
            }
            advance();
        }
        return -1;
    }

    @Override
    public int read(byte[] into, int offset, int length) throws IOException {
        if (length == 0) {
            return 0;
        }
        while (current != null) {
            int read = current.read(into, offset, length);
            if (read > 0) {
                return read;
            }
            advance();
        }
        return -1;
    }

    @Override
    public void close() throws IOException {
        while (current != null) {
            advance();
        }
    }
}
