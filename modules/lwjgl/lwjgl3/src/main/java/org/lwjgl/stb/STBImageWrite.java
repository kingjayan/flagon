package org.lwjgl.stb;

import dev.jayanpatel.flagon.platform.graphics.Png;
import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

public class STBImageWrite {

    private STBImageWrite() {
    }

    public static int nstbi_write_png_to_func(long func, long context, int w, int h, int comp,
                                              long data, int stride_in_bytes) {
        STBIWriteCallbackI callback = STBIWriteCallback.of(func);
        if (callback == null || comp < 1 || comp > 4) {
            return 0;
        }
        int stride = stride_in_bytes == 0 ? w * comp : stride_in_bytes;
        byte[] png = Png.encode(MemoryUtil.memByteBuffer(data, stride * h), w, h, comp, stride);
        ByteBuffer file = BufferUtils.createByteBuffer(png.length).put(0, png);
        callback.invoke(context, MemoryUtil.memAddress(file), png.length);
        return 1;
    }
}
