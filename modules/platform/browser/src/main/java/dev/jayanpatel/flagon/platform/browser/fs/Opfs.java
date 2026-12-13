package dev.jayanpatel.flagon.platform.browser.fs;

import dev.jayanpatel.flagon.platform.fs.FilePart;
import dev.jayanpatel.flagon.platform.fs.FileStoreException;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSObjects;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.core.JSString;
import org.teavm.jso.typedarrays.ArrayBuffer;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

final class Opfs {
    private final Map<String, Directory> directories = new HashMap<>();

    private Directory root;
    // a file changed in place makes an older snapshot unreadable, so reads and writes take turns
    private final Object contents = new Object();
    private Writer writer;
    private boolean writerFailed;

    interface Entry extends JSObject {
        @JSProperty
        boolean isExists();

        @JSProperty
        void setExists(boolean exists);

        @JSProperty
        boolean isDirectory();

        @JSProperty
        void setDirectory(boolean directory);

        @JSProperty
        int getSize();

        @JSProperty
        void setSize(int size);

        @JSProperty
        double getModified();

        @JSProperty
        void setModified(double modified);
    }

    interface Storage extends JSObject {
        JSPromise<Directory> getDirectory();
    }

    interface Creating extends JSObject {
        @JSProperty
        void setCreate(boolean wanted);
    }

    interface Keeping extends JSObject {
        @JSProperty
        void setKeepExistingData(boolean kept);
    }

    interface Directory extends JSObject {
        JSPromise<Directory> getDirectoryHandle(String name);

        JSPromise<Directory> getDirectoryHandle(String name, Creating options);

        JSPromise<Handle> getFileHandle(String name);

        JSPromise<Handle> getFileHandle(String name, Creating options);

        JSPromise<JSObject> removeEntry(String name);

        Names keys();
    }

    interface Handle extends JSObject {
        JSPromise<Contents> getFile();

        JSPromise<Writable> createWritable();

        JSPromise<Writable> createWritable(Keeping options);

        JSPromise<JSObject> move(Directory directory, String name);
    }

    interface Contents extends JSObject {
        @JSProperty
        int getSize();

        @JSProperty
        double getLastModified();

        JSPromise<ArrayBuffer> arrayBuffer();

        Contents slice(int start, int end);
    }

    interface Writable extends JSObject {
        JSPromise<JSObject> write(JSObject data);

        JSPromise<JSObject> seek(int position);

        JSPromise<JSObject> truncate(int size);

        JSPromise<JSObject> close();
    }

    interface Names extends JSObject {
        JSPromise<Step> next();
    }

    interface Step extends JSObject {
        @JSProperty
        boolean isDone();

        @JSProperty
        JSString getValue();
    }

    interface Change extends JSObject {
        @JSProperty
        void setNames(JSArray<JSString> names);

        @JSProperty
        void setOffsets(Int32Array offsets);

        @JSProperty
        void setData(JSArray<JSObject> data);

        @JSProperty
        void setLength(int length);
    }

    @JSFunctor
    interface Heard extends JSObject {
        void call(JSObject event);
    }

    interface Writer extends JSObject {
        @JSProperty
        void setOnmessage(Heard heard);

        @JSProperty
        void setOnerror(Heard heard);

        void postMessage(Change change);
    }

    private record At(Directory directory, String name) {
    }

    Opfs() {
    }

    static boolean isAvailable() {
        return hasNavigator() && hasStorage() && offersDirectory() && !hasOpaqueOrigin();
    }

    boolean opens() {
        try {
            root();
            return true;
        } catch (FileStoreException refused) {
            return false;
        }
    }

    Entry stat(String path) {
        if ("/".equals(path)) {
            return entry(true, true, 0, 0);
        }

        String[] names = parts(path);
        if (names.length == 0) {
            return missing();
        }

        Directory directory = above(names);
        if (directory == null) {
            return missing();
        }

        String name = names[names.length - 1];
        Handle handle = orNull(directory.getFileHandle(name));
        if (handle != null) {
            Contents file = orNull(handle.getFile());
            if (file != null) {
                return entry(true, false, file.getSize(), file.getLastModified());
            }
        }
        return orNull(directory.getDirectoryHandle(name)) == null ? missing()
                : entry(true, true, 0, 0);
    }

    private Directory above(String[] names) {
        Directory at = root();
        for (int name = 0; at != null && name < names.length - 1; name++) {
            String key = key(names, name + 1);
            Directory known = directories.get(key);
            if (known == null) {
                known = orNull(at.getDirectoryHandle(names[name]));
                if (known != null) {
                    directories.put(key, known);
                }
            }
            at = known;
        }
        return at;
    }

    JSArray<JSString> list(String path) {
        String[] names = parts(path);
        Directory directory = descend(names, names.length);
        JSArray<JSString> found = JSArray.create();
        Names walking = directory.keys();
        for (Step step = settled(walking.next()); !step.isDone(); step = settled(walking.next())) {
            found.push(step.getValue());
        }
        return found;
    }

    Int8Array read(String path) {
        At at = walk(path);
        synchronized (contents) {
            Handle handle = settled(at.directory().getFileHandle(at.name()));
            return new Int8Array(settled(settled(handle.getFile()).arrayBuffer()));
        }
    }

    Int8Array read(String path, int offset, int count) {
        At at = walk(path);
        synchronized (contents) {
            Contents file = settled(settled(at.directory().getFileHandle(at.name())).getFile());
            int end = Math.min(file.getSize(), offset + count);
            return new Int8Array(settled(file.slice(Math.min(offset, end), end).arrayBuffer()));
        }
    }

    void write(String path, List<FilePart> parts, int length) {
        synchronized (contents) {
            // no worker or no sync handles, or another tab holds the file
            if (writerFailed || !hasWorkers() || !writeInWorker(path, parts, length)) {
                rewrite(path, parts, length);
            }
        }
    }

    private boolean writeInWorker(String path, List<FilePart> parts, int length) {
        JSArray<JSString> names = new JSArray<>();
        for (String name : parts(path)) {
            names.push(JSString.valueOf(name));
        }
        JSArray<JSObject> data = new JSArray<>();
        int[] offsets = new int[parts.size()];
        for (int at = 0; at < offsets.length; at++) {
            offsets[at] = parts.get(at).offset();
            data.push(Int8Array.copyFromJavaArray(parts.get(at).data()));
        }
        Change change = JSObjects.create();
        change.setNames(names);
        change.setOffsets(Int32Array.copyFromJavaArray(offsets));
        change.setData(data);
        change.setLength(length);

        if (writer == null) {
            JSArray<JSString> source = new JSArray<>();
            source.push(JSString.valueOf(WRITER));
            writer = startWriter(source);
        }
        Boolean written = answered(writer, change);
        writerFailed = written == null;
        return written == Boolean.TRUE;
    }

    // null when the worker cannot run
    @Async
    private static native Boolean answered(Writer writer, Change change);

    private static void answered(Writer writer, Change change, AsyncCallback<Boolean> callback) {
        writer.setOnmessage(event -> callback.complete(saved(event)));
        writer.setOnerror(event -> callback.complete(null));
        writer.postMessage(change);
    }

    private void rewrite(String path, List<FilePart> parts, int length) {
        At at = walk(path);
        Keeping kept = JSObjects.create();
        kept.setKeepExistingData(true);
        Writable writable = settled(settled(at.directory().getFileHandle(at.name()))
                .createWritable(kept));
        for (FilePart part : parts) {
            settled(writable.seek(part.offset()));
            settled(writable.write(Int8Array.copyFromJavaArray(part.data())));
        }
        settled(writable.truncate(length));
        settled(writable.close());
    }

    // sync handles exist only in workers, and write in place instead of copying the file
    private static final String WRITER = """
            onmessage = async event => {
                const { names, offsets, data, length } = event.data;
                let access, saved = false;
                try {
                    let directory = await navigator.storage.getDirectory();
                    for (const name of names.slice(0, -1)) {
                        directory = await directory.getDirectoryHandle(name);
                    }
                    const file = await directory.getFileHandle(names.at(-1));
                    access = await file.createSyncAccessHandle();
                    data.forEach((part, at) => {
                        if (access.write(part, { at: offsets[at] }) < part.length) {
                            throw new Error('short write');
                        }
                    });
                    access.truncate(length);
                    access.flush();
                    saved = true;
                } catch {
                }
                access?.close();
                postMessage(saved);
            };
            """;

    @JSBody(params = "source", script = "return new Worker(URL.createObjectURL(new Blob(source)));")
    private static native Writer startWriter(JSArray<JSString> source);

    @JSBody(params = "event", script = "return event.data;")
    private static native boolean saved(JSObject event);

    @JSBody(script = "return typeof Worker === 'function';")
    private static native boolean hasWorkers();

    JSObject write(String path, Int8Array data) {
        At at = walk(path);
        synchronized (contents) {
            return put(settled(at.directory().getFileHandle(at.name(), creating())), data);
        }
    }

    JSObject create(String path, boolean directory) {
        At at = walk(path);
        return directory
                ? settled(at.directory().getDirectoryHandle(at.name(), creating())).cast()
                : settled(at.directory().getFileHandle(at.name(), creating())).cast();
    }

    JSObject delete(String path) {
        At at = walk(path);
        JSObject done = settled(at.directory().removeEntry(at.name()));
        forget(path);
        return done;
    }

    JSObject move(String from, String to) {
        At source = walk(from);
        At target = walk(to);
        forget(from);
        forget(to);
        Handle handle = settled(source.directory().getFileHandle(source.name()));
        if (movesItself(handle)) {
            return settled(handle.move(target.directory(), target.name()));
        }

        ArrayBuffer body = settled(settled(handle.getFile()).arrayBuffer());
        put(settled(target.directory().getFileHandle(target.name(), creating())), body);
        return settled(source.directory().removeEntry(source.name()));
    }

    private static JSObject put(Handle handle, JSObject body) {
        Writable writable = settled(handle.createWritable());
        settled(writable.write(body));
        return settled(writable.close());
    }

    private At walk(String path) {
        String[] names = parts(path);
        return names.length == 0
                ? new At(descend(names, 0), "")
                : new At(descend(names, names.length - 1), names[names.length - 1]);
    }

    private Directory descend(String[] names, int count) {
        Directory at = root();
        for (int name = 0; name < count; name++) {
            String key = key(names, name + 1);
            Directory known = directories.get(key);
            if (known == null) {
                known = settled(at.getDirectoryHandle(names[name]));
                directories.put(key, known);
            }
            at = known;
        }
        return at;
    }

    private Directory root() {
        if (root == null) {
            root = settled(storage().getDirectory());
        }
        return root;
    }

    private static String key(String[] names, int count) {
        StringBuilder key = new StringBuilder();
        for (int name = 0; name < count; name++) {
            key.append(names[name]).append('/');
        }
        return key.toString();
    }

    private void forget(String path) {
        String gone = key(parts(path), parts(path).length);
        directories.keySet().removeIf(held -> held.equals(gone) || held.startsWith(gone));
    }

    private static String[] parts(String path) {
        List<String> kept = new ArrayList<>();
        for (String name : path.split("/")) {
            if (!name.isEmpty()) {
                kept.add(name);
            }
        }
        return kept.toArray(new String[0]);
    }

    private static Entry missing() {
        return entry(false, false, 0, 0);
    }

    private static Entry entry(boolean exists, boolean directory, int size, double modified) {
        Entry made = JSObjects.create();
        made.setExists(exists);
        made.setDirectory(directory);
        made.setSize(size);
        made.setModified(modified);
        return made;
    }

    private static Creating creating() {
        Creating wanted = JSObjects.create();
        wanted.setCreate(true);
        return wanted;
    }

    @JSBody(script = "return navigator.storage;")
    private static native Storage storage();

    private static <T extends JSObject> T orNull(JSPromise<T> promise) {
        return settled(promise.catchError(refused -> null));
    }

    @Async
    private static native <T extends JSObject> T settled(JSPromise<T> promise);

    private static <T extends JSObject> void settled(JSPromise<T> promise,
            AsyncCallback<T> callback) {
        promise.then(value -> {
            callback.complete(JSObjects.isUndefined(value) ? null : value);
            return null;
        }, error -> {
            callback.error(new FileStoreException(describe(error)));
            return null;
        });
    }

    private static String describe(Object error) {
        JSObject thrown = (JSObject) error;
        return thrown != null && hasMessage(thrown) ? messageOf(thrown) : textOf(thrown);
    }

    @JSBody(script = "return typeof navigator !== 'undefined';")
    private static native boolean hasNavigator();

    @JSBody(script = "return navigator.storage != null;")
    private static native boolean hasStorage();

    @JSBody(script = "return typeof navigator.storage.getDirectory === 'function';")
    private static native boolean offersDirectory();

    @JSBody(script = "return self.origin === 'null';")
    private static native boolean hasOpaqueOrigin();

    @JSBody(params = "error", script = "return typeof error.message === 'string';")
    private static native boolean hasMessage(JSObject error);

    @JSBody(params = "error", script = "return error.message;")
    private static native String messageOf(JSObject error);

    @JSBody(params = "error", script = "return String(error);")
    private static native String textOf(JSObject error);

    @JSBody(params = "handle", script = "return typeof handle.move === 'function';")
    private static native boolean movesItself(Handle handle);
}
