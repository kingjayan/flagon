package dev.jayanpatel.flagon.zipfs;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.ClosedFileSystemException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileStore;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.WatchService;
import java.nio.file.attribute.UserPrincipalLookupService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class ZipFileSystem extends FileSystem {
    private final ZipFileSystemProvider provider;
    private final Path zip;
    private final TreeMap<String, byte[]> files = new TreeMap<>();
    private final TreeSet<String> directories = new TreeSet<>();
    private boolean open = true;
    private boolean changed;

    ZipFileSystem(ZipFileSystemProvider provider, Path zip, boolean create) throws IOException {
        this.provider = provider;
        this.zip = zip;
        directories.add("/");
        if (Files.exists(zip)) {
            read();
        } else if (create) {
            changed = true;
        } else {
            throw new NoSuchFileException(zip.toString());
        }
    }

    private void read() throws IOException {
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                String key = new ZipPath(this, "/" + entry.getName()).key();
                if (entry.isDirectory()) {
                    directories.add(key);
                } else {
                    files.put(key, in.readAllBytes());
                }
                addParents(key);
            }
        }
    }

    private void addParents(String key) {
        for (int slash = key.lastIndexOf('/'); slash > 0; slash = key.lastIndexOf('/', slash - 1)) {
            directories.add(key.substring(0, slash));
        }
    }

    Path zip() {
        return zip;
    }

    private void checkOpen() {
        if (!open) {
            throw new ClosedFileSystemException();
        }
    }

    boolean isDirectory(String key) {
        return directories.contains(key);
    }

    boolean isFile(String key) {
        return files.containsKey(key);
    }

    void checkExists(ZipPath path) throws NoSuchFileException {
        checkOpen();
        String key = path.key();
        if (!isFile(key) && !isDirectory(key)) {
            throw new NoSuchFileException(path.toString());
        }
    }

    byte[] read(ZipPath path) throws IOException {
        checkOpen();
        byte[] bytes = files.get(path.key());
        if (bytes == null) {
            throw isDirectory(path.key()) ? new IOException(path + " is a directory")
                    : new NoSuchFileException(path.toString());
        }
        return bytes;
    }

    void write(ZipPath path, byte[] bytes, boolean createNew) throws IOException {
        checkOpen();
        String key = path.key();
        if (isDirectory(key)) {
            throw new FileAlreadyExistsException(path.toString(), null, "a directory");
        }
        if (createNew && isFile(key)) {
            throw new FileAlreadyExistsException(path.toString());
        }
        checkParent(path, key);
        files.put(key, bytes);
        changed = true;
    }

    void createDirectory(ZipPath path) throws IOException {
        checkOpen();
        String key = path.key();
        if (isFile(key) || isDirectory(key)) {
            throw new FileAlreadyExistsException(path.toString());
        }
        checkParent(path, key);
        directories.add(key);
        changed = true;
    }

    private void checkParent(ZipPath path, String key) throws NoSuchFileException {
        String parent = key.substring(0, Math.max(1, key.lastIndexOf('/')));
        if (!isDirectory(parent)) {
            throw new NoSuchFileException(path.toString(), null, "no parent directory");
        }
    }

    void delete(ZipPath path) throws IOException {
        checkOpen();
        String key = path.key();
        if (files.remove(key) != null) {
            changed = true;
            return;
        }
        if (!isDirectory(key) || key.equals("/")) {
            throw new NoSuchFileException(path.toString());
        }
        if (!children(key).isEmpty()) {
            throw new DirectoryNotEmptyException(path.toString());
        }
        directories.remove(key);
        changed = true;
    }

    List<String> children(String key) throws NotDirectoryException {
        if (!isDirectory(key)) {
            throw new NotDirectoryException(key);
        }
        String prefix = key.equals("/") ? "/" : key + "/";
        List<String> children = new ArrayList<>();
        for (Set<String> names : List.of(directories, (Set<String>) files.keySet())) {
            for (String name : names) {
                if (name.length() > prefix.length() && name.startsWith(prefix)
                        && name.indexOf('/', prefix.length()) < 0) {
                    children.add(name);
                }
            }
        }
        return children;
    }

    long size(String key) {
        byte[] bytes = files.get(key);
        return bytes == null ? 0 : bytes.length;
    }

    @Override
    public ZipFileSystemProvider provider() {
        return provider;
    }

    @Override
    public void close() throws IOException {
        if (!open) {
            return;
        }
        open = false;
        provider.closed(this);
        if (changed) {
            try (OutputStream out = Files.newOutputStream(zip);
                 ZipOutputStream entries = new ZipOutputStream(out)) {
                for (String directory : directories) {
                    if (!directory.equals("/")) {
                        entries.putNextEntry(new ZipEntry(directory.substring(1) + "/"));
                        entries.closeEntry();
                    }
                }
                for (Map.Entry<String, byte[]> file : files.entrySet()) {
                    entries.putNextEntry(new ZipEntry(file.getKey().substring(1)));
                    entries.write(file.getValue());
                    entries.closeEntry();
                }
            }
        }
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public boolean isReadOnly() {
        return false;
    }

    @Override
    public String getSeparator() {
        return "/";
    }

    @Override
    public Iterable<Path> getRootDirectories() {
        return List.of(new ZipPath(this, "/"));
    }

    @Override
    public Iterable<FileStore> getFileStores() {
        return List.of();
    }

    @Override
    public Set<String> supportedFileAttributeViews() {
        return Set.of("basic");
    }

    @Override
    public Path getPath(String first, String... more) {
        StringBuilder joined = new StringBuilder(first);
        for (String name : more) {
            if (!name.isEmpty()) {
                joined.append('/').append(name);
            }
        }
        return new ZipPath(this, joined.toString());
    }

    @Override
    public PathMatcher getPathMatcher(String syntaxAndPattern) {
        int colon = syntaxAndPattern.indexOf(':');
        if (colon <= 0) {
            throw new IllegalArgumentException(syntaxAndPattern);
        }
        String syntax = syntaxAndPattern.substring(0, colon);
        String pattern = syntaxAndPattern.substring(colon + 1);
        Pattern compiled = switch (syntax) {
            case "regex" -> Pattern.compile(pattern);
            case "glob" -> Pattern.compile(glob(pattern));
            default -> throw new UnsupportedOperationException(syntax);
        };
        return path -> compiled.matcher(path.toString()).matches();
    }

    // * stops at a slash and ** does not
    private static String glob(String glob) {
        StringBuilder regex = new StringBuilder();
        for (int at = 0; at < glob.length(); at++) {
            char next = glob.charAt(at);
            if (next == '*' && at + 1 < glob.length() && glob.charAt(at + 1) == '*') {
                regex.append(".*");
                at++;
            } else if (next == '*') {
                regex.append("[^/]*");
            } else if (next == '?') {
                regex.append("[^/]");
            } else {
                regex.append(Pattern.quote(String.valueOf(next)));
            }
        }
        return regex.toString();
    }

    @Override
    public UserPrincipalLookupService getUserPrincipalLookupService() {
        throw new UnsupportedOperationException("a zip file system has no users");
    }

    @Override
    public WatchService newWatchService() {
        throw new UnsupportedOperationException("a zip file system cannot be watched");
    }

    InputStream newInputStream(ZipPath path) throws IOException {
        return new ByteArrayInputStream(read(path));
    }
}
