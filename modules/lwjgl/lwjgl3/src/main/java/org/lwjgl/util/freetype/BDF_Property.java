package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;

public class BDF_Property {
    private int type;
    private String atom;
    private ByteBuffer atomBytes;
    private int integer;

    protected BDF_Property() {
    }

    public static BDF_Property malloc() {
        return new BDF_Property();
    }

    public static BDF_Property calloc() {
        return new BDF_Property();
    }

    public static BDF_Property create() {
        return new BDF_Property();
    }

    public static BDF_Property malloc(MemoryStack stack) {
        return new BDF_Property();
    }

    public static BDF_Property calloc(MemoryStack stack) {
        return new BDF_Property();
    }

    public void free() {
    }

    public int type() {
        return type;
    }

    public ByteBuffer u_atom() {
        return atomBytes;
    }

    public String u_atomString() {
        return atom;
    }

    public int u_integer() {
        return integer;
    }

    public int u_cardinal() {
        return integer;
    }

    void set(int kind, String text, long value) {
        type = kind;
        atom = text;
        atomBytes = text == null ? null : BufferUtils.createByteBuffer(text.length() + 1)
                .put(0, text.getBytes(StandardCharsets.ISO_8859_1));
        integer = (int) value;
    }
}
