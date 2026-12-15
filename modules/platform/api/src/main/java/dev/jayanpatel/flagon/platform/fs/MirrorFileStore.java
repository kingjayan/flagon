package dev.jayanpatel.flagon.platform.fs;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

final class MirrorFileStore implements FileStore {
    private static final byte[] NO_DATA = new byte[0];
    // small files stay in memory: games reread lock and level files often
    private static final int KEPT_BYTES = 64 * 1024;
    private static final int KEPT_TOTAL = 8 * 1024 * 1024;
    private static final int ATTEMPTS = 3;

    private static final class Node {
        // null until asked
        Boolean directory;
        Map<String, Node> children;
        int size = -1;
        long modified = -1;
        byte[] kept;
        // written here but not yet to the store
        byte[] unwritten;
        // where the store holds it until a queued move lands
        String stored;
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
            node.unwritten = data;
            return node;
        }
    }

    private enum Kind { WRITE, PATCH, MKDIR, DELETE, MOVE }

    private static final class Change {
        final Kind kind;
        final String path;
        String target;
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
    private final long retryMillis;
    private final Node root = new Node();
    private final Deque<Change> changes = new ArrayDeque<>();
    // the newest queued change for each path
    private final Map<String, Change> latest = new HashMap<>();
    // least recently used first
    private final Map<Node, byte[]> kept = new LinkedHashMap<>();
    private int keptBytes;
    private volatile boolean writing;

    MirrorFileStore(FileStore backing, Executor writer) {
        this(backing, writer, 200);
    }

    MirrorFileStore(FileStore backing, Executor writer, long retryMillis) {
        this.backing = backing;
        this.writer = writer;
        this.retryMillis = retryMillis;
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
        if (node.unwritten != null) {
            return node.unwritten.length;
        }
        if (node.size < 0) {
            node.size = backing.size(stored(node, at));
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
            node.modified = backing.lastModified(stored(node, at));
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
        byte[] data = node.unwritten;
        if (data == null) {
            data = kept(node);
        }
        if (data == null && !node.patches.isEmpty()) {
            return window(node, at, 0, node.size);
        }
        if (data == null) {
            data = backing.read(stored(node, at));
            node.size = data.length;
            keep(node, data);
        }
        return data.clone();
    }

    @Override
    public byte[] read(String path, int offset, int count) {
        String at = FilePaths.normalize(path);
        int size = size(at);
        Node node = find(at);
        if (node == null || size <= KEPT_BYTES || node.unwritten != null) {
            return FilePart.range(read(at), offset, count);
        }
        return window(node, at, offset, Math.max(0, Math.min(count, size - offset)));
    }

    // part of a stored file under the patches that have yet to reach it
    private byte[] window(Node node, String at, int offset, int count) {
        List<Change> before = List.copyOf(node.patches);
        byte[] window = Arrays.copyOf(backing.read(stored(node, at), offset, count), count);
        byte[] replaced = node.unwritten;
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
        Node node = find(at);
        if (size(at) <= KEPT_BYTES || node.unwritten != null) {
            write(at, FilePart.applied(parts, length, read(at)));
            return;
        }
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
        Node old = siblings.get(FilePaths.name(at));
        if (old != null && isDirectory(old, at)) {
            throw new FileStoreException("cannot write over a directory: " + at);
        }
        if (old != null) {
            drop(old);
        }
        Node node = Node.file(data);
        siblings.put(FilePaths.name(at), node);
        queueWrite(at, node);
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
        drop(node);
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
        Map<String, Node> siblings = siblings(target);
        if (siblings == null || siblings.containsKey(FilePaths.name(target))) {
            return false;
        }
        Node node = siblings(source).remove(FilePaths.name(source));
        node.stored = stored(node, source);
        siblings.put(FilePaths.name(target), node);
        Change move = new Change(Kind.MOVE, source, null);
        move.target = target;
        move.node = node;
        queue(move);
        return true;
    }

    private static String stored(Node node, String at) {
        return node.stored != null ? node.stored : at;
    }

    private byte[] kept(Node node) {
        byte[] data = kept.remove(node);
        if (data != null) {
            kept.put(node, data);
        }
        return data;
    }

    private void keep(Node node, byte[] data) {
        if (data.length > KEPT_BYTES) {
            return;
        }
        forget(node);
        kept.put(node, data);
        keptBytes += data.length;
        var oldest = kept.entrySet().iterator();
        while (keptBytes > KEPT_TOTAL) {
            keptBytes -= oldest.next().getValue().length;
            oldest.remove();
        }
    }

    // replaced or deleted, so a late save must not keep it
    private void drop(Node node) {
        node.unwritten = null;
        forget(node);
    }

    private void forget(Node node) {
        byte[] data = kept.remove(node);
        if (data != null) {
            keptBytes -= data.length;
        }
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

    private void queueWrite(String at, Node node) {
        Change last = latest.get(at);
        if (last != null && last.kind == Kind.WRITE) {
            last.data = node.unwritten;
            last.node = node;
            // may wait after failures
            drainLater();
            return;
        }
        Change write = new Change(Kind.WRITE, at, node.unwritten);
        write.node = node;
        queue(write);
    }

    private void queue(Change change) {
        changes.add(change);
        index(change);
        drainLater();
    }

    // waits for queued changes to reach the store; false if some did not
    boolean settle(long millis) {
        long end = System.currentTimeMillis() + millis;
        while (writing) {
            if (System.currentTimeMillis() >= end || !pause(5)) {
                return false;
            }
        }
        return changes.isEmpty();
    }

    private void drainLater() {
        if (!writing) {
            writing = true;
            writer.execute(this::drain);
        }
    }

    private void index(Change change) {
        latest.put(change.path, change);
        if (change.target != null) {
            latest.put(change.target, change);
        }
    }

    private void drain() {
        try {
            Change change;
            int failures = 0;
            while ((change = changes.poll()) != null) {
                // taken out, so later writes queue anew rather than change this one
                latest.remove(change.path, change);
                if (change.target != null) {
                    latest.remove(change.target, change);
                }
                try {
                    apply(change);
                    failures = 0;
                } catch (RuntimeException e) {
                    changes.addFirst(change);
                    latest.putIfAbsent(change.path, change);
                    if (change.target != null) {
                        latest.putIfAbsent(change.target, change);
                    }
                    failures++;
                    System.err.println("flagon: could not save " + change.path + ", keeping it ("
                            + failures + "/" + ATTEMPTS + "): " + e.getMessage());
                    if (failures == ATTEMPTS || !pause(retryMillis << failures)) {
                        // the next change retries
                        return;
                    }
                    continue;
                }
                switch (change.kind) {
                    case WRITE -> {
                        if (change.node.unwritten == change.data) {
                            change.node.unwritten = null;
                            keep(change.node, change.data);
                        }
                    }
                    case PATCH -> change.node.patches.remove(change);
                    case MOVE -> {
                        if (change.path.equals(change.node.stored)) {
                            change.node.stored = change.target;
                        }
                    }
                    default -> { }
                }
            }
        } finally {
            writing = false;
        }
    }

    private static boolean pause(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void apply(Change change) {
        switch (change.kind) {
            case WRITE -> backing.write(change.path, change.data);
            case PATCH -> backing.write(change.path, change.parts, change.length);
            case MKDIR -> backing.createDirectory(change.path);
            case DELETE -> backing.delete(change.path);
            case MOVE -> {
                if (!backing.move(change.path, change.target)) {
                    throw new FileStoreException("could not move to " + change.target);
                }
            }
        }
    }
}
