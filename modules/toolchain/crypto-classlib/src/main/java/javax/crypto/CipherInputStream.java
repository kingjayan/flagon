package javax.crypto;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class CipherInputStream extends FilterInputStream {

    private final Cipher cipher;
    private final byte[] input = new byte[512];
    private byte[] output = new byte[0];
    private int at;
    private boolean done;

    public CipherInputStream(InputStream in, Cipher cipher) {
        super(in);
        this.cipher = cipher;
    }

    @Override
    public int read() throws IOException {
        if (!fill()) {
            return -1;
        }
        return output[at++] & 0xFF;
    }

    @Override
    public int read(byte[] into, int to, int count) throws IOException {
        if (count == 0) {
            return 0;
        }
        if (!fill()) {
            return -1;
        }
        int n = Math.min(count, output.length - at);
        System.arraycopy(output, at, into, to, n);
        at += n;
        return n;
    }

    @Override
    public long skip(long count) throws IOException {
        long skipped = 0;
        while (skipped < count && fill()) {
            int n = (int) Math.min(count - skipped, output.length - at);
            at += n;
            skipped += n;
        }
        return skipped;
    }

    @Override
    public int available() {
        return output.length - at;
    }

    @Override
    public boolean markSupported() {
        return false;
    }

    @Override
    public void close() throws IOException {
        in.close();
        done = true;
        output = new byte[0];
        at = 0;
    }

    private boolean fill() throws IOException {
        while (at == output.length) {
            if (done) {
                return false;
            }
            int n = in.read(input);
            byte[] next;
            if (n < 0) {
                done = true;
                try {
                    next = cipher.doFinal();
                } catch (IllegalBlockSizeException | BadPaddingException e) {
                    throw new IOException(e);
                }
            } else {
                next = cipher.update(input, 0, n);
            }
            output = next == null ? new byte[0] : next;
            at = 0;
        }
        return true;
    }
}
