package javax.crypto;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class CipherOutputStream extends FilterOutputStream {

    private final Cipher cipher;
    private boolean closed;

    public CipherOutputStream(OutputStream out, Cipher cipher) {
        super(out);
        this.cipher = cipher;
    }

    @Override
    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    @Override
    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }

    @Override
    public void write(byte[] b, int at, int count) throws IOException {
        byte[] next = cipher.update(b, at, count);
        if (next != null) {
            out.write(next);
        }
    }

    @Override
    public void flush() throws IOException {
        out.flush();
    }

    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        try {
            byte[] last = cipher.doFinal();
            if (last != null) {
                out.write(last);
            }
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            throw new IOException(e);
        }
        out.flush();
        out.close();
    }
}
