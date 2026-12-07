package org.teavm.classlib.java.io;

import java.io.IOException;
import java.io.PrintStream;
import org.teavm.runtime.fs.VirtualFileAccessor;

public final class TFileDescriptor {

    public static final TFileDescriptor in = new TFileDescriptor(0);
    public static final TFileDescriptor out = new TFileDescriptor(1);
    public static final TFileDescriptor err = new TFileDescriptor(2);

    private final int fd;

    public TFileDescriptor() {
        this(-1);
    }

    private TFileDescriptor(int fd) {
        this.fd = fd;
    }

    public boolean valid() {
        return fd >= 0;
    }

    public void sync() {
    }

    VirtualFileAccessor accessor() {
        return new Console(fd);
    }

    // stdio as a stream accessor
    private record Console(int fd) implements VirtualFileAccessor {

        private PrintStream stream() throws IOException {
            return switch (fd) {
                case 1 -> System.out;
                case 2 -> System.err;
                default -> throw new IOException("Stream not writable");
            };
        }

        @Override
        public int read(byte[] buffer, int offset, int limit) throws IOException {
            if (fd != 0) {
                throw new IOException("Stream not readable");
            }
            return System.in.read(buffer, offset, limit);
        }

        @Override
        public void write(byte[] buffer, int offset, int limit) throws IOException {
            stream().write(buffer, offset, limit);
        }

        @Override
        public int tell() throws IOException {
            throw new IOException("Illegal seek");
        }

        @Override
        public void seek(int target) throws IOException {
            throw new IOException("Illegal seek");
        }

        @Override
        public void skip(int amount) throws IOException {
            throw new IOException("Illegal seek");
        }

        @Override
        public int size() throws IOException {
            throw new IOException("Illegal seek");
        }

        @Override
        public void resize(int size) throws IOException {
            throw new IOException("Illegal seek");
        }

        @Override
        public void close() {
        }

        @Override
        public void flush() throws IOException {
            stream().flush();
        }
    }
}
