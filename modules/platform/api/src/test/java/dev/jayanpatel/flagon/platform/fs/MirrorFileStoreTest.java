package dev.jayanpatel.flagon.platform.fs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MirrorFileStoreTest {
    private final MemoryFileStore backing = new MemoryFileStore();
    private final List<String> calls = new ArrayList<>();
    private final List<Runnable> writer = new ArrayList<>();
    private MirrorFileStore mirror;

    @BeforeEach
    void setUp() {
        FileStore counted = (FileStore) Proxy.newProxyInstance(FileStore.class.getClassLoader(),
                new Class<?>[] { FileStore.class }, (proxy, method, args) -> {
                    calls.add(method.getName());
                    return method.invoke(backing, args);
                });
        mirror = new MirrorFileStore(counted, writer::add);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private void drain() {
        List<Runnable> pending = new ArrayList<>(writer);
        writer.clear();
        pending.forEach(Runnable::run);
    }

    @Test
    void settlesQueuedWrites() {
        mirror.write("/options.txt", bytes("fov:70"));
        assertFalse(mirror.settle(0));
        drain();
        assertTrue(mirror.settle(0));
        assertArrayEquals(bytes("fov:70"), backing.read("/options.txt"));
    }

    @Test
    void asksStoreOnce() {
        backing.createDirectory("/saves");
        backing.write("/saves/level.dat", bytes("level"));
        for (int round = 0; round < 3; round++) {
            assertTrue(mirror.isFile("/saves/level.dat"));
            assertFalse(mirror.exists("/saves/session.lock"));
            assertEquals(5, mirror.size("/saves/level.dat"));
        }
        assertEquals(List.of("list", "isDirectory", "list", "isDirectory", "size"), calls);
    }

    @Test
    void readsSmallFilesOnce() {
        backing.write("/session.lock", bytes("lock"));
        backing.write("/r.0.0.mca", new byte[64 * 1024 + 1]);
        for (int round = 0; round < 3; round++) {
            assertArrayEquals(bytes("lock"), mirror.read("/session.lock"));
            mirror.read("/r.0.0.mca");
        }
        assertEquals(4, calls.stream().filter("read"::equals).count());
    }

    @Test
    void changesWithoutWaiting() {
        backing.write("/level.dat", bytes("old"));
        mirror.write("/level.dat_new", bytes("new"));
        assertTrue(mirror.move("/level.dat", "/level.dat_old"));
        assertTrue(mirror.move("/level.dat_new", "/level.dat"));
        assertArrayEquals(bytes("new"), mirror.read("/level.dat"));
        assertArrayEquals(bytes("old"), mirror.read("/level.dat_old"));
        assertFalse(mirror.exists("/level.dat_new"));
        assertArrayEquals(bytes("old"), backing.read("/level.dat"));
        assertEquals(1, writer.size());

        drain();
        assertArrayEquals(bytes("new"), backing.read("/level.dat"));
        assertArrayEquals(bytes("old"), backing.read("/level.dat_old"));
        assertFalse(backing.exists("/level.dat_new"));
    }

    @Test
    void keepsLatestWrite() {
        mirror.write("/notes.txt", bytes("one"));
        mirror.write("/notes.txt", bytes("two"));
        drain();
        assertEquals(1, calls.stream().filter("write"::equals).count());
        assertArrayEquals(bytes("two"), backing.read("/notes.txt"));
    }

    @Test
    void replaysInOrder() {
        assertTrue(mirror.createDirectory("/region"));
        mirror.write("/region/r.0.0.mca", bytes("a"));
        assertTrue(mirror.delete("/region/r.0.0.mca"));
        mirror.write("/region/r.0.0.mca", bytes("b"));
        assertFalse(mirror.delete("/region"));
        drain();
        assertArrayEquals(bytes("b"), backing.read("/region/r.0.0.mca"));
        assertArrayEquals(bytes("b"), mirror.read("/region/r.0.0.mca"));
    }

    @Test
    void readsUnderPendingParts() {
        backing.write("/r.0.0.mca", new byte[200_000]);
        mirror.write("/r.0.0.mca", List.of(new FilePart(70_000, bytes("chunk"))), 200_010);
        mirror.write("/r.0.0.mca", List.of(new FilePart(70_000, bytes("c2"))), 200_010);

        assertArrayEquals(bytes("c2unk"), mirror.read("/r.0.0.mca", 70_000, 5));
        assertEquals(200_010, mirror.read("/r.0.0.mca").length);
        drain();
        assertArrayEquals(bytes("c2unk"), backing.read("/r.0.0.mca", 70_000, 5));
        assertEquals(200_010, backing.size("/r.0.0.mca"));
    }

    @Test
    void movesWithoutCopying() {
        backing.write("/r.0.0.mca", new byte[200_000]);
        assertTrue(mirror.move("/r.0.0.mca", "/r.0.1.mca"));
        assertEquals(200_000, mirror.read("/r.0.1.mca").length);
        assertTrue(mirror.move("/r.0.1.mca", "/r.1.1.mca"));
        drain();
        assertFalse(calls.contains("write"));
        assertEquals(2, calls.stream().filter("move"::equals).count());
        assertEquals(200_000, backing.size("/r.1.1.mca"));
        assertFalse(backing.exists("/r.0.0.mca"));
    }

    @Test
    void keepsFailedSaves() {
        List<String> failing = new ArrayList<>(List.of("/level.dat", "/level.dat"));
        FileStore flaky = (FileStore) Proxy.newProxyInstance(FileStore.class.getClassLoader(),
                new Class<?>[] { FileStore.class }, (proxy, method, args) -> {
                    if (method.getName().equals("write") && failing.remove(args[0])) {
                        throw new FileStoreException("quota");
                    }
                    return method.invoke(backing, args);
                });
        mirror = new MirrorFileStore(flaky, writer::add, 0);
        mirror.write("/level.dat", bytes("one"));
        mirror.write("/options.txt", bytes("on"));
        drain();
        assertArrayEquals(bytes("one"), backing.read("/level.dat"));
        assertArrayEquals(bytes("on"), backing.read("/options.txt"));

        failing.addAll(List.of("/level.dat", "/level.dat", "/level.dat"));
        mirror.write("/level.dat", bytes("two"));
        drain();
        assertArrayEquals(bytes("one"), backing.read("/level.dat"));
        assertArrayEquals(bytes("two"), mirror.read("/level.dat"));
        mirror.write("/level.dat", bytes("three"));
        drain();
        assertArrayEquals(bytes("three"), backing.read("/level.dat"));
    }

    @Test
    void limitsKeptBytes() {
        for (int file = 0; file < 200; file++) {
            backing.write("/f" + file, new byte[64 * 1024]);
        }
        for (int file = 0; file < 200; file++) {
            mirror.read("/f" + file);
        }
        calls.clear();
        mirror.read("/f199");
        mirror.read("/f0");
        assertEquals(List.of("read"), calls.stream().filter("read"::equals).toList());
    }
}
