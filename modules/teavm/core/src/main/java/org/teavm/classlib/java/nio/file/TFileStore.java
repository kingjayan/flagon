package org.teavm.classlib.java.nio.file;

import java.io.IOException;

public abstract class TFileStore {

    // origin storage has a quota, not a disk; report room for a world
    static final TFileStore PAGE = new TFileStore() {
        private static final long SPACE = 1L << 40;

        @Override
        public String name() {
            return "page";
        }

        @Override
        public String type() {
            return "opfs";
        }

        @Override
        public boolean isReadOnly() {
            return false;
        }

        @Override
        public long getTotalSpace() {
            return SPACE;
        }

        @Override
        public long getUsableSpace() {
            return SPACE;
        }

        @Override
        public long getUnallocatedSpace() {
            return SPACE;
        }
    };

    protected TFileStore() {
    }

    public abstract String name();

    public abstract String type();

    public abstract boolean isReadOnly();

    public abstract long getTotalSpace() throws IOException;

    public abstract long getUsableSpace() throws IOException;

    public abstract long getUnallocatedSpace() throws IOException;
}
