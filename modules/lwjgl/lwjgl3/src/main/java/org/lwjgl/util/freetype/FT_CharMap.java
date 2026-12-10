package org.lwjgl.util.freetype;

import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.lwjgl.system.Handles;

public class FT_CharMap {
    final Face face;
    final int index;

    FT_CharMap(Face face, int index) {
        this.face = face;
        this.index = index;
    }

    public static FT_CharMap create(long address) {
        FT_CharMap map = Handles.get(address, FT_CharMap.class);
        if (map == null) {
            throw new IllegalArgumentException("no charmap at " + Long.toHexString(address));
        }
        return map;
    }

    public static FT_CharMap createSafe(long address) {
        return address == NULL ? null : create(address);
    }

    public long address() {
        return face.charmaps[index];
    }

    public FT_Face face() {
        return face.view;
    }

    public int encoding() {
        return Face.encodingOf(face.maps.get(index));
    }

    public short platform_id() {
        return (short) face.maps.get(index).platform;
    }

    public short encoding_id() {
        return (short) face.maps.get(index).encoding;
    }
}
