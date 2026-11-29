package dev.jayanpatel.flagon.platform.fs;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;

final class WriteBehind {
    private final FileStore store;
    private final Executor writer;
    private final Map<String, byte[]> unwritten = new LinkedHashMap<>();
    private boolean writing;

    WriteBehind(FileStore store, Executor writer) {
        this.store = store;
        this.writer = writer;
    }

    // contents must not change after this
    void put(String path, byte[] contents) {
        unwritten.put(path, contents);
        if (!writing) {
            writing = true;
            writer.execute(this::drain);
        }
    }

    byte[] get(String path) {
        return unwritten.get(path);
    }

    void settle() {
        while (writing) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void drain() {
        try {
            while (!unwritten.isEmpty()) {
                Iterator<Map.Entry<String, byte[]>> first = unwritten.entrySet().iterator();
                Map.Entry<String, byte[]> next = first.next();
                String path = next.getKey();
                byte[] contents = next.getValue();
                try {
                    store.write(path, contents);
                } catch (RuntimeException e) {
                    System.err.println("flagon: could not write " + path + ": " + e.getMessage());
                }
                unwritten.remove(path, contents);
            }
        } finally {
            writing = false;
        }
    }
}
