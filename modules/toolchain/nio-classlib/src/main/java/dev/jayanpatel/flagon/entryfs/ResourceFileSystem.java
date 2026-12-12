package dev.jayanpatel.flagon.entryfs;

import dev.jayanpatel.flagon.platform.ResourceUrls;
import dev.jayanpatel.flagon.platform.Resources;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.ReadOnlyFileSystemException;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ResourceFileSystem extends EntryFileSystem {
    private final ResourceFileSystemProvider provider;
    private final Map<String, List<String>> directories = new HashMap<>();

    ResourceFileSystem(ResourceFileSystemProvider provider) {
        this.provider = provider;
        directories.put("/", new ArrayList<>());
        for (String name : Resources.names()) {
            add("/" + name);
        }
    }

    private void add(String key) {
        String child = key;
        while (!child.equals("/")) {
            String parent = child.substring(0, Math.max(1, child.lastIndexOf('/')));
            List<String> held = directories.get(parent);
            if (held != null) {
                held.add(child);
                return;
            }
            held = new ArrayList<>();
            held.add(child);
            directories.put(parent, held);
            child = parent;
        }
    }

    @Override
    URI uriOf(String path) {
        try {
            return new URI(ResourceUrls.SCHEME, null, path, null);
        } catch (URISyntaxException invalid) {
            throw new IllegalArgumentException(invalid);
        }
    }

    @Override
    void checkOpen() {
    }

    @Override
    boolean isDirectory(String key) {
        return directories.containsKey(key);
    }

    @Override
    boolean isFile(String key) {
        return Resources.has(key);
    }

    @Override
    List<String> children(String key) throws NotDirectoryException {
        List<String> held = directories.get(key);
        if (held == null) {
            throw new NotDirectoryException(key);
        }
        return held;
    }

    @Override
    long size(String key) {
        return Math.max(0, Resources.sizeOf(key));
    }

    @Override
    byte[] read(EntryPath path) throws IOException {
        try (InputStream in = newInputStream(path)) {
            return in.readAllBytes();
        }
    }

    @Override
    InputStream newInputStream(EntryPath path) throws IOException {
        InputStream opened = Resources.open(path.key());
        if (opened == null) {
            throw isDirectory(path.key()) ? new IOException(path + " is a directory")
                    : new NoSuchFileException(path.toString());
        }
        return opened;
    }

    @Override
    void write(EntryPath path, byte[] bytes, boolean createNew) {
        throw new ReadOnlyFileSystemException();
    }

    @Override
    void createDirectory(EntryPath path) {
        throw new ReadOnlyFileSystemException();
    }

    @Override
    void delete(EntryPath path) {
        throw new ReadOnlyFileSystemException();
    }

    @Override
    public FileSystemProvider provider() {
        return provider;
    }

    @Override
    public void close() {
        throw new UnsupportedOperationException("the resource pack stays open");
    }

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }
}
