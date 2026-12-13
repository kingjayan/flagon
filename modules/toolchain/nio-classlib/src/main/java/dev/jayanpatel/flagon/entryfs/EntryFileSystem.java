package dev.jayanpatel.flagon.entryfs;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.FileStore;
import java.nio.file.FileSystem;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.WatchService;
import java.nio.file.attribute.UserPrincipalLookupService;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

// a file system whose whole tree is known up front; a key is an absolute path
abstract class EntryFileSystem extends FileSystem {
    abstract URI uriOf(String path);

    abstract void checkOpen();

    abstract boolean isDirectory(String key);

    abstract boolean isFile(String key);

    abstract List<String> children(String key) throws NotDirectoryException;

    abstract long size(String key);

    abstract byte[] read(EntryPath path) throws IOException;

    abstract void write(EntryPath path, byte[] bytes, boolean createNew) throws IOException;

    abstract void createDirectory(EntryPath path) throws IOException;

    abstract void delete(EntryPath path) throws IOException;

    void checkExists(EntryPath path) throws NoSuchFileException {
        checkOpen();
        String key = path.key();
        if (!isFile(key) && !isDirectory(key)) {
            throw new NoSuchFileException(path.toString());
        }
    }

    InputStream newInputStream(EntryPath path) throws IOException {
        return new ByteArrayInputStream(read(path));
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
        return List.of(new EntryPath(this, "/"));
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
        return new EntryPath(this, joined.toString());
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
        throw new UnsupportedOperationException("an entry file system has no users");
    }

    @Override
    public WatchService newWatchService() {
        throw new UnsupportedOperationException("an entry file system cannot be watched");
    }
}
