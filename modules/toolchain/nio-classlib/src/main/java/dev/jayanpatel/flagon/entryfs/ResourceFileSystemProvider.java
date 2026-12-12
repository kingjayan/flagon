package dev.jayanpatel.flagon.entryfs;

import dev.jayanpatel.flagon.platform.ResourceUrls;

import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.Path;
import java.util.Map;

// the flagon scheme: the resource pack, as getResource names it
public final class ResourceFileSystemProvider extends EntryFileSystemProvider {
    private ResourceFileSystem pack;

    @Override
    public String getScheme() {
        return ResourceUrls.SCHEME;
    }

    @Override
    public FileSystem newFileSystem(URI uri, Map<String, ?> env) {
        throw new FileSystemAlreadyExistsException(uri.toString());
    }

    @Override
    public FileSystem getFileSystem(URI uri) {
        if (!ResourceUrls.SCHEME.equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("not a flagon URI: " + uri);
        }
        if (pack == null) {
            pack = new ResourceFileSystem(this);
        }
        return pack;
    }

    @Override
    public Path getPath(URI uri) {
        return getFileSystem(uri).getPath(uri.getPath());
    }
}
