package org.teavm.classlib.java.nio.file;

public final class TStandardWatchEventKinds {
    public static final TWatchEvent.Kind<Object> OVERFLOW = new StandardKind<>("OVERFLOW", Object.class);
    public static final TWatchEvent.Kind<TPath> ENTRY_CREATE = new StandardKind<>("ENTRY_CREATE", TPath.class);
    public static final TWatchEvent.Kind<TPath> ENTRY_DELETE = new StandardKind<>("ENTRY_DELETE", TPath.class);
    public static final TWatchEvent.Kind<TPath> ENTRY_MODIFY = new StandardKind<>("ENTRY_MODIFY", TPath.class);

    private TStandardWatchEventKinds() {
    }

    private record StandardKind<T>(String name, Class<T> type) implements TWatchEvent.Kind<T> {
        @Override
        public String toString() {
            return name;
        }
    }
}
