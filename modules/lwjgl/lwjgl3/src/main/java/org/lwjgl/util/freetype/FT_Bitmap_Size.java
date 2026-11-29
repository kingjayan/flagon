package org.lwjgl.util.freetype;

import dev.jayanpatel.flagon.lwjgl.internal.Strikes;
import org.lwjgl.system.StructBuffer;

public class FT_Bitmap_Size {
    private final Strikes.Size size;

    FT_Bitmap_Size(Strikes.Size size) {
        this.size = size;
    }

    public short height() {
        return (short) size.height;
    }

    public short width() {
        return (short) size.width;
    }

    public long size() {
        return size.size;
    }

    public long x_ppem() {
        return size.xPpem;
    }

    public long y_ppem() {
        return size.yPpem;
    }

    public static class Buffer extends StructBuffer<FT_Bitmap_Size, Buffer> {
        Buffer(Strikes.Size[] sizes) {
            super(sizes.length, at -> new FT_Bitmap_Size(sizes[at]));
        }
    }
}
