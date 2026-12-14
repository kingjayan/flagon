package dev.jayanpatel.flagon.platform.fs;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StoreFileAccessorTest {
    private static final int SIZE = 300_000;

    private final MemoryFileStore backing = new MemoryFileStore();
    private final List<String> calls = new ArrayList<>();
    private final FileStore store = (FileStore) Proxy.newProxyInstance(
            FileStore.class.getClassLoader(), new Class<?>[] {FileStore.class},
            (proxy, method, args) -> {
                if (method.getName().equals("read")) {
                    calls.add("read " + args[1] + " " + args[2]);
                } else if (method.getName().equals("write") && args.length == 3) {
                    StringBuilder parts = new StringBuilder("write");
                    for (Object part : (List<?>) args[1]) {
                        parts.append(' ').append(((FilePart) part).offset()).append('+')
                                .append(((FilePart) part).data().length);
                    }
                    calls.add(parts.append(" of ").append(args[2]).toString());
                }
                return method.invoke(backing, args);
            });

    @Test
    void touchesOnlyWhatChanged() throws IOException {
        backing.write("/r.0.0.mca", new byte[SIZE]);
        StoreFileAccessor file = new StoreFileAccessor(store, "/r.0.0.mca", true, false);
        file.seek(131_072 + 10);
        file.write(new byte[] {1, 2, 3}, 0, 3);
        file.seek(4);
        file.write(new byte[] {4}, 0, 1);
        file.flush();
        file.close();

        assertEquals(List.of("read 131072 65536", "read 0 65536", "write 4+1 131082+3 of 300000"),
                calls);
    }

    @Test
    void readsAheadInOrder() throws IOException {
        backing.write("/data", new byte[SIZE]);
        StoreFileAccessor file = new StoreFileAccessor(store, "/data", false, false);
        byte[] into = new byte[8192];
        int total = 0;
        for (int read = file.read(into, 0, into.length); read > 0;
                read = file.read(into, 0, into.length)) {
            total += read;
        }
        assertEquals(SIZE, total);
        assertEquals(List.of("read 0 131072", "read 131072 168928"), calls);
    }

    @Test
    void matchesAnArrayUnderRandomUse() throws IOException {
        Random random = new Random(7);
        byte[] model = new byte[SIZE];
        random.nextBytes(model);
        backing.write("/world", model);
        StoreFileAccessor file = new StoreFileAccessor(store, "/world", true, false);
        for (int step = 0; step < 2_000; step++) {
            int at = random.nextInt(SIZE * 2);
            byte[] data = new byte[random.nextInt(step % 10 == 0 ? 150_000 : 5_000)];
            switch (random.nextInt(8)) {
                case 0 -> {
                    file.resize(at);
                    model = Arrays.copyOf(model, at);
                }
                case 1 -> file.flush();
                case 2, 3, 4 -> {
                    random.nextBytes(data);
                    file.seek(at);
                    file.write(data, 0, data.length);
                    if (data.length > 0) {
                        model = Arrays.copyOf(model, Math.max(model.length, at + data.length));
                        System.arraycopy(data, 0, model, at, data.length);
                    }
                }
                default -> {
                    file.seek(at);
                    int read = Math.max(0, file.read(data, 0, data.length));
                    assertArrayEquals(Arrays.copyOfRange(model, Math.min(at, model.length),
                            Math.min(at, model.length) + read), Arrays.copyOf(data, read));
                }
            }
            assertEquals(model.length, file.size());
        }
        file.close();
        assertArrayEquals(model, backing.read("/world"));
    }
}
