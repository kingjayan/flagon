package java.nio.channels;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;

final class RandomAccessChannel extends FileChannel {
    private static final int CHUNK = 8192;

    private final RandomAccessFile file;
    private final boolean readable;
    private final boolean writable;
    private final boolean append;
    private boolean open = true;

    private RandomAccessChannel(RandomAccessFile file, boolean readable, boolean writable,
            boolean append) {
        this.file = file;
        this.readable = readable;
        this.writable = writable;
        this.append = append;
    }

    static FileChannel open(Path path, Set<? extends OpenOption> options) throws IOException {
        boolean append = options.contains(StandardOpenOption.APPEND);
        boolean writable = append || options.contains(StandardOpenOption.WRITE);
        boolean readable = !writable || options.contains(StandardOpenOption.READ);
        File target = path.toFile();
        if (target.exists()) {
            if (writable && options.contains(StandardOpenOption.CREATE_NEW)) {
                throw new FileAlreadyExistsException(path.toString());
            }
        } else if (!writable || (!options.contains(StandardOpenOption.CREATE)
                && !options.contains(StandardOpenOption.CREATE_NEW))) {
            throw new NoSuchFileException(path.toString());
        }
        RandomAccessFile file = new RandomAccessFile(target, writable ? "rw" : "r");
        if (writable && !append && options.contains(StandardOpenOption.TRUNCATE_EXISTING)) {
            file.setLength(0);
        }
        return new RandomAccessChannel(file, readable, writable, append);
    }

    @Override
    public int read(ByteBuffer into) throws IOException {
        checkReadable();
        int wanted = into.remaining();
        if (wanted == 0) {
            return 0;
        }
        int count;
        if (into.hasArray()) {
            count = file.read(into.array(), into.arrayOffset() + into.position(), wanted);
            if (count > 0) {
                into.position(into.position() + count);
            }
        } else {
            byte[] bytes = new byte[Math.min(wanted, CHUNK)];
            count = file.read(bytes, 0, bytes.length);
            if (count > 0) {
                into.put(bytes, 0, count);
            }
        }
        return count;
    }

    @Override
    public int write(ByteBuffer from) throws IOException {
        checkWritable();
        if (append) {
            file.seek(file.length());
        }
        int count = from.remaining();
        if (from.hasArray()) {
            file.write(from.array(), from.arrayOffset() + from.position(), count);
            from.position(from.position() + count);
        } else {
            byte[] bytes = new byte[Math.min(count, CHUNK)];
            for (int left = count; left > 0; left -= bytes.length) {
                int step = Math.min(left, bytes.length);
                from.get(bytes, 0, step);
                file.write(bytes, 0, step);
            }
        }
        return count;
    }

    @Override
    public long read(ByteBuffer[] buffers, int offset, int length) throws IOException {
        long total = 0;
        for (int at = offset; at < offset + length; at++) {
            int count = read(buffers[at]);
            if (count < 0) {
                return total == 0 ? -1 : total;
            }
            total += count;
            if (buffers[at].hasRemaining()) {
                break;
            }
        }
        return total;
    }

    @Override
    public long write(ByteBuffer[] buffers, int offset, int length) throws IOException {
        long total = 0;
        for (int at = offset; at < offset + length; at++) {
            total += write(buffers[at]);
        }
        return total;
    }

    @Override
    public int read(ByteBuffer into, long at) throws IOException {
        checkOpen();
        long kept = file.getFilePointer();
        try {
            file.seek(at);
            return read(into);
        } finally {
            file.seek(kept);
        }
    }

    @Override
    public int write(ByteBuffer from, long at) throws IOException {
        checkWritable();
        long kept = file.getFilePointer();
        try {
            file.seek(at);
            int count = from.remaining();
            if (from.hasArray()) {
                file.write(from.array(), from.arrayOffset() + from.position(), count);
                from.position(from.position() + count);
            } else {
                byte[] bytes = new byte[count];
                from.get(bytes);
                file.write(bytes);
            }
            return count;
        } finally {
            file.seek(kept);
        }
    }

    @Override
    public long position() throws IOException {
        checkOpen();
        return file.getFilePointer();
    }

    @Override
    public FileChannel position(long to) throws IOException {
        checkOpen();
        if (to < 0) {
            throw new IllegalArgumentException();
        }
        file.seek(to);
        return this;
    }

    @Override
    public long size() throws IOException {
        checkOpen();
        return file.length();
    }

    @Override
    public FileChannel truncate(long size) throws IOException {
        checkWritable();
        if (size < 0) {
            throw new IllegalArgumentException();
        }
        long position = file.getFilePointer();
        if (size < file.length()) {
            file.setLength(size);
        }
        file.seek(Math.min(position, size));
        return this;
    }

    @Override
    public void force(boolean metadata) throws IOException {
        checkOpen();
    }

    @Override
    public long transferTo(long from, long count, WritableByteChannel to) throws IOException {
        checkReadable();
        ByteBuffer chunk = ByteBuffer.allocate(CHUNK);
        long done = 0;
        while (done < count) {
            chunk.clear();
            chunk.limit((int) Math.min(CHUNK, count - done));
            int read = read(chunk, from + done);
            if (read <= 0) {
                break;
            }
            chunk.flip();
            while (chunk.hasRemaining()) {
                to.write(chunk);
            }
            done += read;
        }
        return done;
    }

    @Override
    public long transferFrom(ReadableByteChannel from, long to, long count) throws IOException {
        checkWritable();
        if (to > file.length()) {
            return 0;
        }
        ByteBuffer chunk = ByteBuffer.allocate(CHUNK);
        long done = 0;
        while (done < count) {
            chunk.clear();
            chunk.limit((int) Math.min(CHUNK, count - done));
            int read = from.read(chunk);
            if (read <= 0) {
                break;
            }
            chunk.flip();
            write(chunk, to + done);
            done += read;
        }
        return done;
    }

    @Override
    public MappedByteBuffer map(MapMode mode, long from, long size) throws IOException {
        throw new UnsupportedOperationException(
                "a page cannot map a file: read it into a buffer instead. see"
                        + " flagon-nu.vercel.app/docs");
    }

    @Override
    public FileLock lock(long from, long size, boolean shared) throws IOException {
        checkOpen();
        return new Lock(this, from, size, shared);
    }

    @Override
    public FileLock tryLock(long from, long size, boolean shared) throws IOException {
        return lock(from, size, shared);
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() throws IOException {
        if (open) {
            open = false;
            file.close();
        }
    }

    private void checkOpen() throws ClosedChannelException {
        if (!open) {
            throw new ClosedChannelException();
        }
    }

    private void checkReadable() throws ClosedChannelException {
        checkOpen();
        if (!readable) {
            throw new NonReadableChannelException();
        }
    }

    private void checkWritable() throws ClosedChannelException {
        checkOpen();
        if (!writable) {
            throw new NonWritableChannelException();
        }
    }

    // one page owns its files, so every lock is granted
    private static final class Lock extends FileLock {
        private boolean released;

        Lock(FileChannel channel, long position, long size, boolean shared) {
            super(channel, position, size, shared);
        }

        @Override
        public boolean isValid() {
            return !released && channel().isOpen();
        }

        @Override
        public void release() {
            released = true;
        }
    }
}
