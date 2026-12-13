package dev.jayanpatel.flagon.entryfs;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.ClosedFileSystemException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class ZipFileSystem extends EntryFileSystem {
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
                String key = new EntryPath(this, "/" + entry.getName()).key();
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

    @Override
    URI uriOf(String path) {
        return URI.create("jar:" + zip.toUri() + "!" + path);
    }

    @Override
    void checkOpen() {
        if (!open) {
            throw new ClosedFileSystemException();
        }
    }

    @Override
    boolean isDirectory(String key) {
        return directories.contains(key);
    }

    @Override
    boolean isFile(String key) {
        return files.containsKey(key);
    }

    @Override
    byte[] read(EntryPath path) throws IOException {
        checkOpen();
        byte[] bytes = files.get(path.key());
        if (bytes == null) {
            throw isDirectory(path.key()) ? new IOException(path + " is a directory")
                    : new NoSuchFileException(path.toString());
        }
        return bytes;
    }

    @Override
    void write(EntryPath path, byte[] bytes, boolean createNew) throws IOException {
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

    @Override
    void createDirectory(EntryPath path) throws IOException {
        checkOpen();
        String key = path.key();
        if (isFile(key) || isDirectory(key)) {
            throw new FileAlreadyExistsException(path.toString());
        }
        checkParent(path, key);
        directories.add(key);
        changed = true;
    }

    private void checkParent(EntryPath path, String key) throws NoSuchFileException {
        String parent = key.substring(0, Math.max(1, key.lastIndexOf('/')));
        if (!isDirectory(parent)) {
            throw new NoSuchFileException(path.toString(), null, "no parent directory");
        }
    }

    @Override
    void delete(EntryPath path) throws IOException {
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

    @Override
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

    @Override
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
}
