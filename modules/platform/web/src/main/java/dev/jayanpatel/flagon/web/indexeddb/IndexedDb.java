package dev.jayanpatel.flagon.web.indexeddb;

import dev.jayanpatel.flagon.web.WebException;

import org.teavm.jso.JSBody;
import org.teavm.jso.indexeddb.IDBDatabase;
import org.teavm.jso.indexeddb.IDBFactory;
import org.teavm.jso.indexeddb.IDBOpenDBRequest;
import org.teavm.jso.indexeddb.IDBTransaction;

public final class IndexedDb implements AutoCloseable {
    @FunctionalInterface
    public interface Upgrade {
        void upgrade(Schema schema, int from, int to);
    }

    private final IDBDatabase database;

    private IndexedDb(IDBDatabase database) {
        this.database = database;
        // let a newer tab upgrade instead of blocking
        database.setOnVersionChange(database::close);
    }

    public static boolean isSupported() {
        return hasIndexedDb();
    }

    public static IndexedDb open(String name, int version, String... stores) {
        return open(name, version, (schema, from, to) -> {
            for (String store : stores) {
                if (!schema.has(store)) {
                    schema.create(store);
                }
            }
        });
    }

    public static IndexedDb open(String name, int version, Upgrade upgrade) {
        IDBOpenDBRequest request = factory().open(name, version);
        RuntimeException[] failed = new RuntimeException[1];
        request.setOnUpgradeNeeded(event -> {
            IDBTransaction changing = request.getTransaction();
            try {
                upgrade.upgrade(new Schema(request.getResult(), changing),
                        event.getOldVersion(), event.getNewVersion());
            } catch (RuntimeException thrown) {
                failed[0] = thrown;
                changing.abort();
            }
        });
        try {
            return new IndexedDb((IDBDatabase) Requests.result(request));
        } catch (RuntimeException refused) {
            throw failed[0] != null ? failed[0] : refused;
        }
    }

    public static void delete(String name) {
        Requests.result(factory().deleteDatabase(name));
    }

    public String name() {
        return database.getName();
    }

    public int version() {
        return database.getVersion();
    }

    public String[] stores() {
        return Schema.names(database);
    }

    public Store store(String name) {
        if (!Schema.holds(database, name)) {
            throw new WebException("NotFoundError", this.name() + " has no store " + name);
        }
        return new Store(database, name);
    }

    @Override
    public void close() {
        database.close();
    }

    private static IDBFactory factory() {
        if (!hasIndexedDb()) {
            throw new UnsupportedOperationException("this browser has no indexeddb");
        }
        return indexedDb();
    }

    @JSBody(script = "return indexedDB;")
    private static native IDBFactory indexedDb();

    @JSBody(script = "return typeof indexedDB !== 'undefined';")
    private static native boolean hasIndexedDb();
}
