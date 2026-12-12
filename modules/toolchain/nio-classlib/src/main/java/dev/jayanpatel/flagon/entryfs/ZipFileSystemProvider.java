package dev.jayanpatel.flagon.entryfs;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

// the jar scheme: zip and jar files as file systems
public final class ZipFileSystemProvider extends EntryFileSystemProvider {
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
}
