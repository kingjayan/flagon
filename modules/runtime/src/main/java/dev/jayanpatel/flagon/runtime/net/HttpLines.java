package dev.jayanpatel.flagon.runtime.net;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

final class HttpLines {
    static final int MAX_LINE = 8192;

    private HttpLines() {
    }

    static String readLine(InputStream source) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int read = source.read();
        while (read >= 0 && read != '\n') {
            if (read != '\r') {
                if (line.size() >= MAX_LINE) {
                    throw new IOException("the server sent a line longer than " + MAX_LINE
                            + " bytes");
                }
                line.write(read);
            }
            read = source.read();
        }
        if (read < 0 && line.size() == 0) {
            throw new EOFException("the response ended where a line was due");
        }
        return line.toString("ISO-8859-1");
    }
}
