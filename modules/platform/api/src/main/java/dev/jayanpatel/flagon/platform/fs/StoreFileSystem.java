package dev.jayanpatel.flagon.platform.fs;

import dev.jayanpatel.flagon.platform.Resources;
import dev.jayanpatel.flagon.platform.ShutdownHooks;
import org.teavm.runtime.fs.VirtualFile;
import org.teavm.runtime.fs.VirtualFileSystem;
import org.teavm.runtime.fs.VirtualFileSystemProvider;

import java.util.concurrent.Executor;

public final class StoreFileSystem implements VirtualFileSystem {
    private static final long SETTLE_MILLIS = 10_000;
    private static final String DEFAULTS = "/defaults";

    private final FileStore store;

    public StoreFileSystem(FileStore store) {
        this(store, Runnable::run);
    }

    StoreFileSystem(FileStore store, Executor writer) {
        if (store == null) {
            throw new IllegalArgumentException("store must not be null");
        }
        this.store = new MirrorFileStore(store, writer);
        seed(DEFAULTS);
    }

    // a shipped defaults/<path> becomes a writable <path> once
    private void seed(String folder) {
        for (String name : Resources.listShipped(folder)) {
            String shipped = FilePaths.join(folder, name);
            String target = shipped.substring(DEFAULTS.length());
            if (Resources.isShippedFolder(shipped)) {
                if (store.isDirectory(target) || store.createDirectory(target)) {
                    seed(shipped);
                }
            } else if (!store.exists(target)) {
                byte[] data = Resources.read(shipped);
                if (data != null) {
                    store.write(target, data);
                }
            }
        }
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
