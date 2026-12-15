package dev.jayanpatel.flagon.platform.fs;

import dev.jayanpatel.flagon.platform.ShutdownHooks;
import org.teavm.runtime.fs.VirtualFile;
import org.teavm.runtime.fs.VirtualFileSystem;
import org.teavm.runtime.fs.VirtualFileSystemProvider;

import java.util.concurrent.Executor;

public final class StoreFileSystem implements VirtualFileSystem {
    private static final long SETTLE_MILLIS = 10_000;

    private final FileStore store;

    public StoreFileSystem(FileStore store) {
        this(store, Runnable::run);
    }

    StoreFileSystem(FileStore store, Executor writer) {
        if (store == null) {
            throw new IllegalArgumentException("store must not be null");
        }
        this.store = new MirrorFileStore(store, writer);
    }

    public static void install(FileStore store) {
        StoreFileSystem files = new StoreFileSystem(store,
                task -> new Thread(task, "flagon file writer").start());
        MirrorFileStore mirror = (MirrorFileStore) files.store;
        // so the page can close once the program has exited
        ShutdownHooks.setLast(() -> {
            if (!mirror.settle(SETTLE_MILLIS)) {
                System.err.println("flagon: some file changes were not saved before exit");
            }
        });
        VirtualFileSystemProvider.setInstance(files);
    }

    @Override
    public String getUserDir() {
        return FilePaths.ROOT;
    }

    @Override
    public VirtualFile getFile(String path) {
        return new StoreVirtualFile(store, FilePaths.normalize(path));
    }

    @Override
    public String[] getRoots() {
        return new String[] { FilePaths.ROOT };
    }

    @Override
    public boolean isWindows() {
        return false;
    }

    @Override
    public String canonicalize(String path) {
        return FilePaths.normalize(path);
    }
}
