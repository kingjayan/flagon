package dev.jayanpatel.flagon.platform.fs;

import org.teavm.runtime.fs.VirtualFileAccessor;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// keeps the blocks a program touched and writes back only the ranges it changed
final class StoreFileAccessor implements VirtualFileAccessor {
    // a closed tab loses at most this much
    private static final long QUEUE_MILLIS = 5_000;
    private static final int BLOCK = 64 * 1024;
    private static final int MOST_AHEAD = 32;

    private static final class Block {
        byte[] data;
        int dirtyFrom;
        int dirtyTo;

        Block(int size) {
            data = new byte[size];
        }

        void reserve(int size) {
            if (size > data.length) {
                data = Arrays.copyOf(data, Math.min(BLOCK, Math.max(size, data.length * 2)));
            }
        }

        void dirty(int from, int to) {
            boolean clean = dirtyFrom == dirtyTo;
            dirtyFrom = clean ? from : Math.min(dirtyFrom, from);
            dirtyTo = clean ? to : Math.max(dirtyTo, to);
        }
    }

    private final FileStore store;
    private final String path;
    private final boolean writable;

    private Block[] blocks = new Block[1];
    private int length;
    private int position;
    private boolean closed;
    private long queued = System.currentTimeMillis();

    // the file's size in the store, and how much of it is still current
    private int stored;
    private int current;

    // more blocks at a time while reads go forward
    private int ahead = 1;
    private int next;

    StoreFileAccessor(FileStore store, String path, boolean writable, boolean append) {
        this.store = store;
        this.path = path;
        this.writable = writable;
        length = store.size(path);
        stored = length;
        current = length;
        position = append ? length : 0;
        if (length > 0 && length <= BLOCK) {
            held(0);
            load(0, 0);
        }
    }

    @Override
    public int read(byte[] into, int offset, int count) throws IOException {
        ensureOpen();
        if (position >= length) {
            return -1;
        }
        int end = position + Math.min(count, length - position);
        int from = position;
        for (int at = from; at < end; ) {
            int index = at / BLOCK;
            int stop = Math.min(end, (index + 1) * BLOCK);
            byte[] data = block(index, stop - index * BLOCK, (end - 1) / BLOCK).data;
            System.arraycopy(data, at - index * BLOCK, into, offset + at - from, stop - at);
            at = stop;
        }
        position = end;
        return end - from;
    }

    @Override
    public void write(byte[] from, int offset, int count) throws IOException {
        ensureWritable();
        if (count == 0) {
            return;
        }
        int end = position + count;
        clear(length, position);
        for (int at = position; at < end; ) {
            int index = at / BLOCK;
            int start = index * BLOCK;
            int stop = Math.min(end, start + BLOCK);
            if (at == start && stop >= Math.min(current, start + BLOCK) && held(index) == null) {
                blocks[index] = new Block(stop - start);
            }
            Block block = block(index, stop - start, index);
            System.arraycopy(from, offset + at - position, block.data, at - start, stop - at);
            block.dirty(at - start, stop - start);
            at = stop;
        }
        position = end;
        length = Math.max(length, end);
        queueNow();
    }

    // zeros over a range the store may still hold old bytes in
    private void clear(int from, int to) throws IOException {
        int end = Math.min(to, stored);
        for (int at = from; at < end; ) {
            int start = at / BLOCK * BLOCK;
            int stop = Math.min(end, start + BLOCK);
            block(at / BLOCK, stop - start, at / BLOCK).dirty(at - start, stop - start);
            at = stop;
        }
    }

    private Block held(int index) {
        if (index >= blocks.length) {
            blocks = Arrays.copyOf(blocks, Math.max(index + 1, blocks.length * 2));
        }
        return blocks[index];
    }

    private Block block(int index, int size, int last) throws IOException {
        if (held(index) == null) {
            try {
                load(index, last);
            } catch (FileStoreException e) {
                throw new IOException(e.getMessage(), e);
            }
        }
        blocks[index].reserve(size);
        return blocks[index];
    }

    private void load(int first, int last) {
        ahead = first == next ? Math.min(MOST_AHEAD, ahead * 2) : 1;
        int end = Math.max(last + 1, first + ahead);
        end = Math.max(first + 1, Math.min(end, (current + BLOCK - 1) / BLOCK));
        held(end - 1);
        for (int index = first + 1; index < end; index++) {
            if (blocks[index] != null) {
                end = index;
            }
        }
        next = end;
        int from = first * BLOCK;
        int count = Math.min(current, end * BLOCK) - from;
        byte[] read = count > 0 ? store.read(path, from, count) : new byte[0];
        for (int index = first; index < end; index++) {
            int at = (index - first) * BLOCK;
            int size = Math.max(0, Math.min(BLOCK, read.length - at));
            if (blocks[index] == null) {
                blocks[index] = new Block(size);
                System.arraycopy(read, Math.min(at, read.length), blocks[index].data, 0, size);
            }
        }
    }

    @Override
    public int tell() {
        return position;
    }

    @Override
    public void seek(int to) throws IOException {
        ensureOpen();
        if (to < 0) {
            throw new IOException("cannot seek to " + to);
        }
        position = to;
    }

    @Override
    public void skip(int by) throws IOException {
        seek(position + by);
    }

    @Override
    public int size() {
        return length;
    }

    @Override
    public void resize(int to) throws IOException {
        ensureWritable();
        if (to < length) {
            cut(to);
        } else {
            clear(length, to);
        }
        length = to;
        position = Math.min(position, length);
        queueNow();
    }

    private void cut(int to) {
        current = Math.min(current, to);
        for (int index = to / BLOCK; index < blocks.length; index++) {
            Block block = blocks[index];
            int kept = to - index * BLOCK;
            if (block == null) {
                continue;
            }
            if (kept <= 0) {
                blocks[index] = null;
                continue;
            }
            if (kept < block.data.length) {
                Arrays.fill(block.data, kept, block.data.length, (byte) 0);
            }
            block.dirtyTo = Math.min(block.dirtyTo, kept);
            block.dirtyFrom = Math.min(block.dirtyFrom, block.dirtyTo);
        }
    }

    @Override
    public void flush() {
        List<FilePart> parts = new ArrayList<>();
        for (int index = 0; index < blocks.length; index++) {
            if (blocks[index] != null && blocks[index].dirtyFrom < blocks[index].dirtyTo) {
                int last = index;
                while (blocks[last].dirtyTo == BLOCK && last + 1 < blocks.length
                        && blocks[last + 1] != null && blocks[last + 1].dirtyFrom == 0
                        && blocks[last + 1].dirtyTo > 0) {
                    last++;
                }
                parts.add(changed(index, last));
                index = last;
            }
        }
        if (parts.isEmpty() && length == stored) {
            return;
        }
        stored = length;
        current = length;
        queued = System.currentTimeMillis();
        if (length == 0 || parts.size() == 1 && parts.getFirst().data().length == length) {
            // a whole file replaces the old one in one step
            store.write(path, length == 0 ? new byte[0] : parts.getFirst().data());
        } else if (store.isFile(path)) {
            store.write(path, parts, length);
        }
    }

    // the changed bytes from one block to another, which are clean after this
    private FilePart changed(int first, int last) {
        int from = first * BLOCK + blocks[first].dirtyFrom;
        byte[] data = new byte[last * BLOCK + blocks[last].dirtyTo - from];
        for (int index = first; index <= last; index++) {
            Block block = blocks[index];
            System.arraycopy(block.data, block.dirtyFrom, data,
                    index * BLOCK + block.dirtyFrom - from, block.dirtyTo - block.dirtyFrom);
            block.dirtyFrom = 0;
            block.dirtyTo = 0;
        }
        return new FilePart(from, data);
    }

    private void queueNow() {
        if (System.currentTimeMillis() - queued >= QUEUE_MILLIS) {
            flush();
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        // late writes from other threads fail instead of landing after flush
        closed = true;
        flush();
        blocks = null;
    }

    private void ensureOpen() throws IOException {
        if (closed) {
            throw new IOException("file is closed: " + path);
        }
    }

    private void ensureWritable() throws IOException {
        ensureOpen();
        if (!writable) {
            throw new IOException("file is not open for writing: " + path);
        }
    }
}
