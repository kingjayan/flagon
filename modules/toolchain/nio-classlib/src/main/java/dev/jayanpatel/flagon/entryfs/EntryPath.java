package dev.jayanpatel.flagon.entryfs;

import java.io.IOException;
import java.net.URI;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.ProviderMismatchException;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.List;

final class EntryPath implements Path {
    private final EntryFileSystem fs;
    private final String path;

    EntryPath(EntryFileSystem fs, String path) {
        this.fs = fs;
        this.path = clean(path);
    }

    // no doubled or trailing slashes, except the root
    private static String clean(String path) {
        StringBuilder cleaned = new StringBuilder(path.length());
        for (int at = 0; at < path.length(); at++) {
            char next = path.charAt(at);
            if (next != '/' || cleaned.isEmpty() || cleaned.charAt(cleaned.length() - 1) != '/') {
                cleaned.append(next);
            }
        }
        if (cleaned.length() > 1 && cleaned.charAt(cleaned.length() - 1) == '/') {
            cleaned.setLength(cleaned.length() - 1);
        }
        return cleaned.toString();
    }

    private ArrayList<String> names() {
        ArrayList<String> names = new ArrayList<>();
        for (String name : path.split("/")) {
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return names;
    }

    private EntryPath of(List<String> names, boolean absolute) {
        return new EntryPath(fs, (absolute ? "/" : "") + String.join("/", names));
    }

    private static EntryPath checked(Path other) {
        if (!(other instanceof EntryPath zip)) {
            throw new ProviderMismatchException();
        }
        return zip;
    }

    @Override
    public EntryFileSystem getFileSystem() {
        return fs;
    }

    @Override
    public boolean isAbsolute() {
        return path.startsWith("/");
    }

    @Override
    public Path getRoot() {
        return isAbsolute() ? new EntryPath(fs, "/") : null;
    }

    @Override
    public Path getFileName() {
        ArrayList<String> names = names();
        return names.isEmpty() ? (path.isEmpty() ? this : null)
                : new EntryPath(fs, names.get(names.size() - 1));
    }

    @Override
    public Path getParent() {
        ArrayList<String> names = names();
        if (names.isEmpty() || names.size() == 1 && !isAbsolute()) {
            return null;
        }
        return of(names.subList(0, names.size() - 1), isAbsolute());
    }

    @Override
    public int getNameCount() {
        return path.isEmpty() ? 1 : names().size();
    }

    @Override
    public Path getName(int index) {
        return subpath(index, index + 1);
    }

    @Override
    public Path subpath(int beginIndex, int endIndex) {
        List<String> names = path.isEmpty() ? List.of("") : names();
        if (beginIndex < 0 || endIndex > names.size() || beginIndex >= endIndex) {
            throw new IllegalArgumentException();
        }
        return of(names.subList(beginIndex, endIndex), false);
    }

    @Override
    public boolean startsWith(Path other) {
        EntryPath prefix = checked(other);
        ArrayList<String> names = names();
        ArrayList<String> start = prefix.names();
        return prefix.isAbsolute() == isAbsolute() && start.size() <= names.size()
                && names.subList(0, start.size()).equals(start);
    }

    @Override
    public boolean endsWith(Path other) {
        EntryPath suffix = checked(other);
        if (suffix.isAbsolute()) {
            return equals(suffix);
        }
        ArrayList<String> names = names();
        ArrayList<String> end = suffix.names();
        return end.size() <= names.size()
                && names.subList(names.size() - end.size(), names.size()).equals(end);
    }

    @Override
    public Path normalize() {
        ArrayList<String> kept = new ArrayList<>();
        for (String name : names()) {
            if (name.equals(".")) {
                continue;
            }
            if (name.equals("..") && !kept.isEmpty() && !kept.get(kept.size() - 1).equals("..")) {
                kept.remove(kept.size() - 1);
            } else if (!name.equals("..") || !isAbsolute()) {
                kept.add(name);
            }
        }
        return of(kept, isAbsolute());
    }

    @Override
    public Path resolve(Path other) {
        EntryPath child = checked(other);
        if (child.isAbsolute() || path.isEmpty()) {
            return child;
        }
        return child.path.isEmpty() ? this : new EntryPath(fs, path + "/" + child.path);
    }

    @Override
    public Path relativize(Path other) {
        EntryPath target = checked(other);
        if (target.isAbsolute() != isAbsolute()) {
            throw new IllegalArgumentException("one path is absolute and the other is not");
        }
        ArrayList<String> from = names();
        ArrayList<String> to = target.names();
        int shared = 0;
        int common = Math.min(from.size(), to.size());
        while (shared < common && from.get(shared).equals(to.get(shared))) {
            shared++;
        }
        ArrayList<String> steps = new ArrayList<>();
        for (int up = shared; up < from.size(); up++) {
            steps.add("..");
        }
        steps.addAll(to.subList(shared, to.size()));
        return of(steps, false);
    }

    @Override
    public URI toUri() {
        return fs.uriOf(toAbsolutePath().toString());
    }

    @Override
    public Path toAbsolutePath() {
        return isAbsolute() ? this : new EntryPath(fs, "/" + path);
    }

    @Override
    public Path toRealPath(LinkOption... options) throws IOException {
        EntryPath real = (EntryPath) toAbsolutePath().normalize();
        fs.checkExists(real);
        return real;
    }

    @Override
    public WatchKey register(WatchService watcher, WatchEvent.Kind<?>[] events,
                             WatchEvent.Modifier... modifiers) {
        throw new UnsupportedOperationException("a zip file system cannot be watched");
    }

    @Override
    public int compareTo(Path other) {
        return path.compareTo(checked(other).path);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EntryPath zip && zip.fs == fs && zip.path.equals(path);
    }

    @Override
    public int hashCode() {
        return path.hashCode();
    }

    @Override
    public String toString() {
        return path;
    }

    // the key of the entry this path names
    String key() {
        return ((EntryPath) toAbsolutePath().normalize()).path;
    }
}
