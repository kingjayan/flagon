package dev.jayanpatel.flagon.entryfs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AccessMode;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileStore;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.ProviderMismatchException;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileAttributeView;
import java.nio.file.attribute.FileTime;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

// file operations over the entries of an EntryFileSystem
abstract class EntryFileSystemProvider extends FileSystemProvider {
    private static EntryPath checked(Path path) {
        if (!(path instanceof EntryPath entry)) {
            throw new ProviderMismatchException();
        }
        return entry;
    }

    @Override
    public InputStream newInputStream(Path path, OpenOption... options) throws IOException {
        EntryPath entry = checked(path);
        return entry.getFileSystem().newInputStream(entry);
    }

    @Override
    public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
        EntryPath entry = checked(path);
        Set<OpenOption> chosen = Set.of(options);
        boolean createNew = chosen.contains(StandardOpenOption.CREATE_NEW);
        boolean append = chosen.contains(StandardOpenOption.APPEND);
        byte[] start = append && entry.getFileSystem().isFile(entry.key())
                ? entry.getFileSystem().read(entry) : new byte[0];
        entry.getFileSystem().write(entry, start, createNew);
        return new ByteArrayOutputStream() {
            {
                write(start, 0, start.length);
            }

            @Override
            public void close() throws IOException {
                entry.getFileSystem().write(entry, toByteArray(), false);
            }
        };
    }

    @Override
    public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                              FileAttribute<?>... attrs) throws IOException {
        EntryPath entry = checked(path);
        boolean writing = options.contains(StandardOpenOption.WRITE)
                || options.contains(StandardOpenOption.APPEND);
        if (!writing) {
            return new Channel(entry, entry.getFileSystem().read(entry), false);
        }
        boolean exists = entry.getFileSystem().isFile(entry.key());
        if (!exists && !options.contains(StandardOpenOption.CREATE)
                && !options.contains(StandardOpenOption.CREATE_NEW)) {
            throw new NoSuchFileException(path.toString());
        }
        byte[] start = exists && !options.contains(StandardOpenOption.TRUNCATE_EXISTING)
                ? entry.getFileSystem().read(entry) : new byte[0];
        entry.getFileSystem().write(entry, start, options.contains(StandardOpenOption.CREATE_NEW));
        Channel channel = new Channel(entry, start, true);
        if (options.contains(StandardOpenOption.APPEND)) {
            channel.position(start.length);
        }
        return channel;
    }

    // a file's bytes, stored back on close
    private static final class Channel implements SeekableByteChannel {
        private final EntryPath path;
        private final boolean writable;
        private byte[] bytes;
        private int size;
        private int position;
        private boolean open = true;

        Channel(EntryPath path, byte[] bytes, boolean writable) {
            this.path = path;
            this.bytes = bytes.clone();
            this.size = bytes.length;
            this.writable = writable;
        }

        private void checkOpen() throws ClosedChannelException {
            if (!open) {
                throw new ClosedChannelException();
            }
        }

        @Override
        public int read(ByteBuffer into) throws IOException {
            checkOpen();
            if (position >= size) {
                return -1;
            }
            int count = Math.min(into.remaining(), size - position);
            into.put(bytes, position, count);
            position += count;
            return count;
        }

        @Override
        public int write(ByteBuffer from) throws IOException {
            checkOpen();
            if (!writable) {
                throw new NonWritableChannelException();
            }
            int count = from.remaining();
            if (position + count > bytes.length) {
                bytes = Arrays.copyOf(bytes, Math.max(position + count, bytes.length * 2));
            }
            from.get(bytes, position, count);
            position += count;
            size = Math.max(size, position);
            return count;
        }

        @Override
        public long position() throws IOException {
            checkOpen();
            return position;
        }

        @Override
        public SeekableByteChannel position(long newPosition) throws IOException {
            checkOpen();
            position = (int) Math.min(newPosition, Integer.MAX_VALUE);
            return this;
        }

        @Override
        public long size() throws IOException {
            checkOpen();
            return size;
        }

        @Override
        public SeekableByteChannel truncate(long newSize) throws IOException {
            checkOpen();
            size = (int) Math.min(size, newSize);
            position = Math.min(position, size);
            return this;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() throws IOException {
            if (open && writable) {
                path.getFileSystem().write(path, Arrays.copyOf(bytes, size), false);
            }
            open = false;
        }
    }

    @Override
    public DirectoryStream<Path> newDirectoryStream(Path dir,
                                                    DirectoryStream.Filter<? super Path> filter)
            throws IOException {
        EntryPath entry = checked(dir);
        List<Path> listed = new ArrayList<>();
        for (String child : entry.getFileSystem().children(entry.key())) {
            Path path = entry.resolve(child.substring(child.lastIndexOf('/') + 1));
            if (filter.accept(path)) {
                listed.add(path);
            }
        }
        return new DirectoryStream<>() {
            @Override
            public Iterator<Path> iterator() {
                return listed.iterator();
            }

            @Override
            public void close() {
            }
        };
    }

    @Override
    public void createDirectory(Path dir, FileAttribute<?>... attrs) throws IOException {
        EntryPath entry = checked(dir);
        entry.getFileSystem().createDirectory(entry);
    }

    @Override
    public void delete(Path path) throws IOException {
        EntryPath entry = checked(path);
        entry.getFileSystem().delete(entry);
    }

    @Override
    public void copy(Path source, Path target, CopyOption... options) throws IOException {
        EntryPath from = checked(source);
        EntryPath to = checked(target);
        if (from.getFileSystem().isDirectory(from.key())) {
            to.getFileSystem().createDirectory(to);
            return;
        }
        boolean replace = List.of(options).contains(StandardCopyOption.REPLACE_EXISTING);
        if (!replace && to.getFileSystem().isFile(to.key())) {
            throw new FileAlreadyExistsException(target.toString());
        }
        to.getFileSystem().write(to, from.getFileSystem().read(from), false);
    }

    @Override
    public void move(Path source, Path target, CopyOption... options) throws IOException {
        copy(source, target, options);
        delete(source);
    }

    @Override
    public boolean isSameFile(Path path, Path path2) throws IOException {
        return checked(path).getFileSystem() == checked(path2).getFileSystem()
                && checked(path).key().equals(checked(path2).key());
    }

    @Override
    public boolean isHidden(Path path) {
        return false;
    }

    @Override
    public FileStore getFileStore(Path path) {
        throw new UnsupportedOperationException("an entry file system has no file store");
    }

    @Override
    public void checkAccess(Path path, AccessMode... modes) throws IOException {
        EntryPath entry = checked(path);
        entry.getFileSystem().checkExists(entry);
    }

    @Override
    public <V extends FileAttributeView> V getFileAttributeView(Path path, Class<V> type,
                                                                LinkOption... options) {
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type,
                                                            LinkOption... options)
            throws IOException {
        if (type != BasicFileAttributes.class) {
            throw new UnsupportedOperationException(type.getName());
        }
        EntryPath entry = checked(path);
        entry.getFileSystem().checkExists(entry);
        String key = entry.key();
        boolean directory = entry.getFileSystem().isDirectory(key);
        long size = entry.getFileSystem().size(key);
        return (A) new Attributes(key, directory, size);
    }

    private record Attributes(String key, boolean directory, long length)
            implements BasicFileAttributes {
        private static final FileTime EPOCH = FileTime.fromMillis(0);

        @Override
        public FileTime lastModifiedTime() {
            return EPOCH;
        }

        @Override
        public FileTime lastAccessTime() {
            return EPOCH;
        }

        @Override
        public FileTime creationTime() {
            return EPOCH;
        }

        @Override
        public boolean isRegularFile() {
            return !directory;
        }

        @Override
        public boolean isDirectory() {
            return directory;
        }

        @Override
        public boolean isSymbolicLink() {
            return false;
        }

        @Override
        public boolean isOther() {
            return false;
        }

        @Override
        public long size() {
            return length;
        }

        @Override
        public Object fileKey() {
            return key;
        }
    }

    @Override
    public Map<String, Object> readAttributes(Path path, String attributes, LinkOption... options)
            throws IOException {
        BasicFileAttributes read = readAttributes(path, BasicFileAttributes.class, options);
        Map<String, Object> named = new HashMap<>();
        named.put("size", read.size());
        named.put("isDirectory", read.isDirectory());
        named.put("isRegularFile", read.isRegularFile());
        named.put("isSymbolicLink", false);
        named.put("isOther", false);
        named.put("lastModifiedTime", read.lastModifiedTime());
        named.put("lastAccessTime", read.lastAccessTime());
        named.put("creationTime", read.creationTime());
        named.put("fileKey", read.fileKey());
        return named;
    }

    @Override
    public void setAttribute(Path path, String attribute, Object value, LinkOption... options) {
        throw new UnsupportedOperationException("entry entries keep no attributes");
    }
}
