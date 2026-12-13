package dev.jayanpatel.flagon.platform.fs;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

final class MirrorFileStore implements FileStore {
    private static final byte[] NO_DATA = new byte[0];
    // small files stay in memory: games reread lock and level files often
    private static final int KEPT_BYTES = 64 * 1024;

    private static final class Node {
        // null until asked
        Boolean directory;
        Map<String, Node> children;
        int size = -1;
        long modified = -1;
        byte[] kept;
        final List<Change> patches = new ArrayList<>();

        static Node directory() {
            Node node = new Node();
            node.directory = true;
            node.children = new LinkedHashMap<>();
            return node;
        }

        static Node file(byte[] data) {
            Node node = new Node();
            node.directory = false;
            node.size = data.length;
            node.modified = System.currentTimeMillis();
            node.kept = data.length <= KEPT_BYTES ? data : null;
            return node;
        }
    }

    private enum Kind { WRITE, PATCH, MKDIR, DELETE }

    private static final class Change {
        final Kind kind;
        final String path;
        byte[] data;
        List<FilePart> parts;
        int length;
        Node node;

        Change(Kind kind, String path, byte[] data) {
            this.kind = kind;
            this.path = path;
            this.data = data;
        }
    }

    private final FileStore backing;
    private final Executor writer;
    private final Node root = new Node();
    private final Map<String, byte[]> unwritten = new HashMap<>();
    private final Deque<Change> changes = new ArrayDeque<>();
    private boolean writing;

    MirrorFileStore(FileStore backing, Executor writer) {
        this.backing = backing;
        this.writer = writer;
        root.directory = true;
    }

    @Override
    public String name() {
        return backing.name();
    }

    @Override
    public boolean exists(String path) {
        return find(FilePaths.normalize(path)) != null;
    }

    @Override
    public boolean isDirectory(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        return node != null && isDirectory(node, at);
    }

    @Override
    public boolean isFile(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        return node != null && !isDirectory(node, at);
    }

    @Override
    public String[] list(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        if (node == null || !isDirectory(node, at)) {
            return new String[0];
        }
        return children(node, at).keySet().toArray(new String[0]);
    }

    @Override
    public int size(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        if (node == null || isDirectory(node, at)) {
            return 0;
        }
        byte[] data = unwritten.get(at);
        if (data != null) {
            return data.length;
        }
        if (node.size < 0) {
            node.size = backing.size(at);
        }
        return node.size;
    }

    @Override
    public long lastModified(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        if (node == null) {
            return 0L;
        }
        if (node.modified < 0) {
            node.modified = backing.lastModified(at);
        }
        return node.modified;
    }

    @Override
    public byte[] read(String path) {
        String at = FilePaths.normalize(path);
        Node node = find(at);
        if (node == null || isDirectory(node, at)) {
            throw new FileStoreException("no such file: " + at);
        }
        byte[] data = unwritten.get(at);
        if (data == null) {
            data = node.kept;
        }
        if (data == null && !node.patches.isEmpty()) {
            return window(node, at, 0, node.size);
        }
        if (data == null) {
            data = backing.read(at);
            node.size = data.length;
            if (data.length <= KEPT_BYTES) {
                node.kept = data;
            }
        }
        return data.clone();
    }

    @Override
    public byte[] read(String path, int offset, int count) {
        String at = FilePaths.normalize(path);
        int size = size(at);
        Node node = find(at);
        if (node == null || size <= KEPT_BYTES || unwritten.containsKey(at)) {
            return FilePart.range(read(at), offset, count);
        }
        return window(node, at, offset, Math.max(0, Math.min(count, size - offset)));
    }

    // part of a stored file under the patches that have yet to reach it
    private byte[] window(Node node, String at, int offset, int count) {
        List<Change> before = List.copyOf(node.patches);
        byte[] window = Arrays.copyOf(backing.read(at, offset, count), count);
        byte[] replaced = unwritten.get(at);
        if (replaced != null) {
            return FilePart.range(replaced, offset, count);
        }
        for (Change patch : before) {
            FilePart.apply(patch.parts, patch.length, window, offset);
        }
        for (Change patch : node.patches) {
            if (!before.contains(patch)) {
                FilePart.apply(patch.parts, patch.length, window, offset);
            }
        }
        return window;
    }

    @Override
    public void write(String path, List<FilePart> parts, int length) {
        String at = FilePaths.normalize(path);
        if (size(at) <= KEPT_BYTES || unwritten.containsKey(at)) {
            write(at, FilePart.applied(parts, length, read(at)));
            return;
        }
        Node node = find(at);
        node.size = length;
        node.modified = System.currentTimeMillis();
        Change patch = new Change(Kind.PATCH, at, null);
        patch.parts = parts;
        patch.length = length;
        patch.node = node;
        node.patches.add(patch);
        queue(patch);
    }

    // data must not change after this
    @Override
    public void write(String path, byte[] data) {
        String at = FilePaths.normalize(path);
        Map<String, Node> siblings = siblings(at);
        if (siblings == null) {
            throw new FileStoreException("no such directory: " + FilePaths.parent(at));
        }
        Node node = siblings.get(FilePaths.name(at));
        if (node != null && isDirectory(node, at)) {
            throw new FileStoreException("cannot write over a directory: " + at);
        }
        siblings.put(FilePaths.name(at), Node.file(data));
        unwritten.put(at, data);
        queueWrite(at, data);
    }

    @Override
    public boolean createFile(String path) {
        String at = FilePaths.normalize(path);
        Map<String, Node> siblings = siblings(at);
        if (siblings == null) {
            throw new FileStoreException("no such directory: " + FilePaths.parent(at));
        }
        if (siblings.containsKey(FilePaths.name(at))) {
            return false;
        }
        write(at, NO_DATA);
        return true;
    }

    @Override
    public boolean createDirectory(String path) {
        String at = FilePaths.normalize(path);
        Map<String, Node> siblings = siblings(at);
        if (siblings == null || siblings.containsKey(FilePaths.name(at))) {
            return false;
        }
        siblings.put(FilePaths.name(at), Node.directory());
        queue(new Change(Kind.MKDIR, at, null));
        return true;
    }

    @Override
    public boolean delete(String path) {
        String at = FilePaths.normalize(path);
        if (FilePaths.isRoot(at)) {
            return false;
        }
        Map<String, Node> siblings = siblings(at);
        Node node = siblings == null ? null : siblings.get(FilePaths.name(at));
        if (node == null || isDirectory(node, at) && !children(node, at).isEmpty()) {
            return false;
        }
        siblings.remove(FilePaths.name(at));
        unwritten.remove(at);
        queue(new Change(Kind.DELETE, at, null));
        return true;
    }

    @Override
    public boolean move(String from, String to) {
        String source = FilePaths.normalize(from);
        String target = FilePaths.normalize(to);
        if (!isFile(source)) {
            return false;
        }
        byte[] data = read(source);
        Map<String, Node> siblings = siblings(target);
        if (siblings == null || siblings.containsKey(FilePaths.name(target))
                || !isFile(source)) {
            return false;
        }
        write(target, data);
        return delete(source);
    }

    private Node find(String at) {
        if (FilePaths.isRoot(at)) {
            return root;
        }
        Map<String, Node> siblings = siblings(at);
        return siblings == null ? null : siblings.get(FilePaths.name(at));
    }

    // the parent's children, or null when the parent is no directory
    private Map<String, Node> siblings(String at) {
        String parentPath = FilePaths.parent(at);
        Node parent = find(parentPath);
        if (parent == null || !isDirectory(parent, parentPath)) {
            return null;
        }
        return children(parent, parentPath);
    }

    private boolean isDirectory(Node node, String at) {
        if (node.directory == null) {
            boolean directory = backing.isDirectory(at);
            if (node.directory == null) {
                node.directory = directory;
            }
        }
        return node.directory;
    }

    private Map<String, Node> children(Node directory, String at) {
        if (directory.children == null) {
            String[] names = backing.list(at);
            if (directory.children == null) {
                Map<String, Node> children = new LinkedHashMap<>();
                for (String name : names) {
                    children.put(name, new Node());
                }
                directory.children = children;
            }
        }
        return directory.children;
    }

    private void queueWrite(String at, byte[] data) {
        Iterator<Change> latest = changes.descendingIterator();
        while (latest.hasNext()) {
            Change change = latest.next();
            if (change.path.equals(at)) {
                if (change.kind == Kind.WRITE) {
                    change.data = data;
                    return;
                }
                break;
            }
        }
        queue(new Change(Kind.WRITE, at, data));
    }

    private void queue(Change change) {
        changes.add(change);
        if (!writing) {
            writing = true;
            writer.execute(this::drain);
        }
    }

    private void drain() {
        try {
            Change change;
            while ((change = changes.poll()) != null) {
                try {
                    apply(change);
                } catch (RuntimeException e) {
                    System.err.println("flagon: could not write " + change.path + ": "
                            + e.getMessage());
                }
                if (change.kind == Kind.WRITE) {
                    unwritten.remove(change.path, change.data);
                } else if (change.kind == Kind.PATCH) {
                    change.node.patches.remove(change);
                }
            }
        } finally {
            writing = false;
        }
    }

    private void apply(Change change) {
        switch (change.kind) {
            case WRITE -> backing.write(change.path, change.data);
            case PATCH -> backing.write(change.path, change.parts, change.length);
            case MKDIR -> backing.createDirectory(change.path);
            case DELETE -> backing.delete(change.path);
        }
    }
}
