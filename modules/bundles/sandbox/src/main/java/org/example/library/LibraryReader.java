package org.example.library;

import org.example.absent.MissingReader;

public final class LibraryReader extends MissingReader {
    @Override
    public int read(char[] into, int offset, int length) {
        return -1;
    }

    @Override
    public void close() {
    }
}
