package org.lwjgl.util.freetype;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.StructBuffer;

public class FT_Vector {
    private long x;
    private long y;

    protected FT_Vector() {
    }

    public static FT_Vector malloc() {
        return new FT_Vector();
    }

    public static FT_Vector calloc() {
        return new FT_Vector();
    }

    public static FT_Vector create() {
        return new FT_Vector();
    }

    public static FT_Vector malloc(MemoryStack stack) {
        return new FT_Vector();
    }

    public static FT_Vector calloc(MemoryStack stack) {
        return new FT_Vector();
    }

    public static Buffer malloc(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer calloc(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer create(int capacity) {
        return new Buffer(capacity);
    }

    public static Buffer malloc(int capacity, MemoryStack stack) {
        return new Buffer(capacity);
    }

    public static Buffer calloc(int capacity, MemoryStack stack) {
        return new Buffer(capacity);
    }

    public void free() {
    }

    public long x() {
        return x;
    }

    public long y() {
        return y;
    }

    public FT_Vector x(long value) {
        x = value;
        return this;
    }

    public FT_Vector y(long value) {
        y = value;
        return this;
    }

    public FT_Vector set(long x, long y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public FT_Vector set(FT_Vector src) {
        return set(src.x, src.y);
    }

    public static class Buffer extends StructBuffer<FT_Vector, Buffer> {
        Buffer(int capacity) {
            super(capacity, at -> new FT_Vector());
        }
    }
}
