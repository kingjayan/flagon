package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

public class FT_Bitmap {
    private final Face face;

    FT_Bitmap(Face face) {
        this.face = face;
    }

    public int rows() {
        return face.rows;
    }

    public int width() {
        return face.width;
    }

    public int pitch() {
        return face.pitch;
    }

    // null for an empty glyph, as freetype leaves the buffer unset
    public ByteBuffer buffer(int capacity) {
        if (face.pixels == null) {
            return null;
        }
        return MemoryUtil.memByteBuffer(MemoryUtil.memAddress(face.pixels), capacity);
    }

    public short num_grays() {
        return face.grays;
    }

    public byte pixel_mode() {
        return (byte) face.pixelMode;
    }

    public byte palette_mode() {
        return 0;
    }

    public long palette() {
        return 0;
    }
}
