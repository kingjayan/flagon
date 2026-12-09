package org.example.absent;

import java.io.InputStream;

public final class MissingStream extends InputStream {
    @Override
    public int read() {
        return -1;
    }
}
