package dev.jayanpatel.flagon.zipfs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AccessMode;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileStore;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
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

// the jar scheme: zip and jar files as file systems
public final class ZipFileSystemProvider extends FileSystemProvider {
    private final HashMap<Path, ZipFileSystem> open = new HashMap<>();

    @Override
    public String getScheme() {
        return "jar";
    }

    @Override
    public FileSystem newFileSystem(Path path, Map<String, ?> env) throws IOException {
        return new ZipFileSystem(this, path, "true".equals(String.valueOf(env.get("create"))));
    }

    @Override
    public FileSystem newFileSystem(URI uri, Map<String, ?> env) throws IOException {
        Path zip = zipOf(uri);
        if (open.containsKey(zip)) {
            throw new FileSystemAlreadyExistsException(uri.toString());
        }
        ZipFileSystem made = (ZipFileSystem) newFileSystem(zip, env);
        // no lock: green threads switch only at pauses, so recheck after the read
        if (open.putIfAbsent(zip, made) != null) {
            throw new FileSystemAlreadyExistsException(uri.toString());
        }
        return made;
    }

    @Override
    public FileSystem getFileSystem(URI uri) {
        ZipFileSystem found = open.get(zipOf(uri));
        if (found == null) {
            throw new FileSystemNotFoundException(uri.toString());
        }
        return found;
    }

    @Override
    public Path getPath(URI uri) {
        String spec = uri.getSchemeSpecificPart();
        int bang = spec.indexOf("!/");
        return getFileSystem(uri).getPath(bang < 0 ? "/" : spec.substring(bang + 1));
    }

    // jar:file:/a.zip!/entry names /a.zip
    private static Path zipOf(URI uri) {
        if (!"jar".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("not a jar URI: " + uri);
        }
        String spec = uri.getSchemeSpecificPart();
        int bang = spec.indexOf("!/");
        return Paths.get(URI.create(bang < 0 ? spec : spec.substring(0, bang)))
                .toAbsolutePath().normalize();
    }

    void closed(ZipFileSystem fs) {
        open.values().remove(fs);
    }

    private static ZipPath checked(Path path) {
        if (!(path instanceof ZipPath zip)) {
            throw new ProviderMismatchException();
        }
        return zip;
    }

    @Override
    public InputStream newInputStream(Path path, OpenOption... options) throws IOException {
        ZipPath zip = checked(path);
        return zip.getFileSystem().newInputStream(zip);
    }

    @Override
    public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
        ZipPath zip = checked(path);
        Set<OpenOption> chosen = Set.of(options);
        boolean createNew = chosen.contains(StandardOpenOption.CREATE_NEW);
        boolean append = chosen.contains(StandardOpenOption.APPEND);
        byte[] start = append && zip.getFileSystem().isFile(zip.key())
                ? zip.getFileSystem().read(zip) : new byte[0];
        zip.getFileSystem().write(zip, start, createNew);
        return new ByteArrayOutputStream() {
            {
                write(start, 0, start.length);
            }

            @Override
            public void close() throws IOException {
                zip.getFileSystem().write(zip, toByteArray(), false);
            }
        };
    }

    @Override
    public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                              FileAttribute<?>... attrs) throws IOException {
        ZipPath zip = checked(path);
        boolean writing = options.contains(StandardOpenOption.WRITE)
                || options.contains(StandardOpenOption.APPEND);
        if (!writing) {
            return new Channel(zip, zip.getFileSystem().read(zip), false);
        }
        boolean exists = zip.getFileSystem().isFile(zip.key());
        if (!exists && !options.contains(StandardOpenOption.CREATE)
                && !options.contains(StandardOpenOption.CREATE_NEW)) {
            throw new NoSuchFileException(path.toString());
        }
        byte[] start = exists && !options.contains(StandardOpenOption.TRUNCATE_EXISTING)
                ? zip.getFileSystem().read(zip) : new byte[0];
        zip.getFileSystem().write(zip, start, options.contains(StandardOpenOption.CREATE_NEW));
        Channel channel = new Channel(zip, start, true);
        if (options.contains(StandardOpenOption.APPEND)) {
            channel.position(start.length);
        }
        return channel;
    }

    // a file's bytes, stored back on close
    private static final class Channel implements SeekableByteChannel {
        private final ZipPath path;
        private final boolean writable;
        private byte[] bytes;
        private int size;
        private int position;
        private boolean open = true;

        Channel(ZipPath path, byte[] bytes, boolean writable) {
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
        ZipPath zip = checked(dir);
        List<Path> listed = new ArrayList<>();
        for (String child : zip.getFileSystem().children(zip.key())) {
            Path path = zip.resolve(child.substring(child.lastIndexOf('/') + 1));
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
        ZipPath zip = checked(dir);
        zip.getFileSystem().createDirectory(zip);
    }

    @Override
    public void delete(Path path) throws IOException {
        ZipPath zip = checked(path);
        zip.getFileSystem().delete(zip);
    }

    @Override
    public void copy(Path source, Path target, CopyOption... options) throws IOException {
        ZipPath from = checked(source);
        ZipPath to = checked(target);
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
        throw new UnsupportedOperationException("a zip file system has no file store");
    }

    @Override
    public void checkAccess(Path path, AccessMode... modes) throws IOException {
        ZipPath zip = checked(path);
        zip.getFileSystem().checkExists(zip);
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
        ZipPath zip = checked(path);
        zip.getFileSystem().checkExists(zip);
        String key = zip.key();
        boolean directory = zip.getFileSystem().isDirectory(key);
        long size = zip.getFileSystem().size(key);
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
        throw new UnsupportedOperationException("zip entries keep no attributes");
    }
}
