package java.nio.channels;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;

public final class Channels {

    private Channels() {
    }

    public static InputStream newInputStream(ReadableByteChannel channel) {
        return new InputStream() {
            @Override
            public int read() throws IOException {
                byte[] one = new byte[1];
                return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
            }

            @Override
            public int read(byte[] into, int at, int count) throws IOException {
                if (count == 0) {
                    return 0;
                }
                int n;
                do {
                    n = channel.read(ByteBuffer.wrap(into, at, count));
                } while (n == 0);
                return n;
            }

            @Override
            public void close() throws IOException {
                channel.close();
            }
        };
    }

    public static OutputStream newOutputStream(WritableByteChannel channel) {
        return new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                write(new byte[] {(byte) b}, 0, 1);
            }

            @Override
            public void write(byte[] from, int at, int count) throws IOException {
                ByteBuffer buffer = ByteBuffer.wrap(from, at, count);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
            }

            @Override
            public void close() throws IOException {
                channel.close();
            }
        };
    }

    public static ReadableByteChannel newChannel(InputStream in) {
        return new ReadableByteChannel() {
            private boolean open = true;

            @Override
            public int read(ByteBuffer into) throws IOException {
                if (!open) {
                    throw new ClosedChannelException();
                }
                byte[] chunk = new byte[Math.min(into.remaining(), 8192)];
                int n = in.read(chunk);
                if (n > 0) {
                    into.put(chunk, 0, n);
                }
                return n;
            }

            @Override
            public boolean isOpen() {
                return open;
            }

            @Override
            public void close() throws IOException {
                open = false;
                in.close();
            }
        };
    }

    public static WritableByteChannel newChannel(OutputStream out) {
        return new WritableByteChannel() {
            private boolean open = true;

            @Override
            public int write(ByteBuffer from) throws IOException {
                if (!open) {
                    throw new ClosedChannelException();
                }
                int n = from.remaining();
                byte[] chunk = new byte[n];
                from.get(chunk);
                out.write(chunk);
                return n;
            }

            @Override
            public boolean isOpen() {
                return open;
            }

            @Override
            public void close() throws IOException {
                open = false;
                out.close();
            }
        };
    }

    public static Reader newReader(ReadableByteChannel channel, Charset charset) {
        return new InputStreamReader(newInputStream(channel), charset);
    }

    public static Writer newWriter(WritableByteChannel channel, Charset charset) {
        return new OutputStreamWriter(newOutputStream(channel), charset);
    }
}
