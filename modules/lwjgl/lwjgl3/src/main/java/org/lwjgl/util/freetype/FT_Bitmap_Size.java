package org.lwjgl.util.freetype;

import dev.jayanpatel.flagon.lwjgl.internal.Strikes;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class FT_Bitmap_Size extends Struct<FT_Bitmap_Size> {
    public static final int SIZEOF = 32;
    public static final int HEIGHT = 0;
    public static final int WIDTH = 2;
    public static final int SIZE = 8;
    public static final int X_PPEM = 16;
    public static final int Y_PPEM = 24;

    public FT_Bitmap_Size(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public short height() {
        return container.getShort(HEIGHT);
    }

    public short width() {
        return container.getShort(WIDTH);
    }

    public long size() {
        return container.getLong(SIZE);
    }

    public long x_ppem() {
        return container.getLong(X_PPEM);
    }

    public long y_ppem() {
        return container.getLong(Y_PPEM);
    }

    public static class Buffer extends StructBuffer<FT_Bitmap_Size, Buffer> {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, FT_Bitmap_Size::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }

        Buffer(Strikes.Size[] sizes) {
            this(pack(sizes));
        }

        private static ByteBuffer pack(Strikes.Size[] sizes) {
            ByteBuffer packed = BufferUtils.createByteBuffer(sizes.length * SIZEOF)
                    .order(ByteOrder.LITTLE_ENDIAN);
            for (int at = 0; at < sizes.length; at++) {
                int base = at * SIZEOF;
                packed.putShort(base + HEIGHT, (short) sizes[at].height);
                packed.putShort(base + WIDTH, (short) sizes[at].width);
                packed.putLong(base + SIZE, sizes[at].size);
                packed.putLong(base + X_PPEM, sizes[at].xPpem);
                packed.putLong(base + Y_PPEM, sizes[at].yPpem);
            }
            return packed;
        }
    }
}
