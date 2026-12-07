package org.teavm.classlib.java.nio;

// a page maps no files, so nothing makes one
public abstract class TMappedByteBuffer extends TByteBuffer {

    TMappedByteBuffer() {
    }

    public final boolean isLoaded() {
        return true;
    }

    public final TMappedByteBuffer load() {
        return this;
    }

    public final TMappedByteBuffer force() {
        return this;
    }
}
