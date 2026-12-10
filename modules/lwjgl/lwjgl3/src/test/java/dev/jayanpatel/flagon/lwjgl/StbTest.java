package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBIWriteCallbackI;
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageResize;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

class StbTest {

    @Test
    void readsWhatItWrites() {
        ByteBuffer pixels = MemoryUtil.memAlloc(8).put(0, new byte[] {
            (byte) 255, 0, 0, (byte) 255, 0, (byte) 255, 0, (byte) 128,
        });
        ByteBuffer[] file = new ByteBuffer[1];
        STBIWriteCallback writer = STBIWriteCallback.create((context, data, size) -> {
            ByteBuffer written = STBIWriteCallback.getData(data, size);
            file[0] = MemoryUtil.memAlloc(size).put(0, written, 0, size);
        });

        assertEquals(1, STBImageWrite.nstbi_write_png_to_func(writer.address(), 0L, 2, 1, 4,
                MemoryUtil.memAddress(pixels), 0));

        IntBuffer width = IntBuffer.allocate(1);
        IntBuffer height = IntBuffer.allocate(1);
        IntBuffer channels = IntBuffer.allocate(1);
        ByteBuffer read = STBImage.stbi_load_from_memory(file[0], width, height, channels, 4);

        assertNotNull(read, STBImage.stbi_failure_reason());
        assertNull(STBImage.stbi_failure_reason());
        assertEquals(List.of(2, 1, 4), List.of(width.get(0), height.get(0), channels.get(0)));
        assertEquals(pixels, read);
        STBImage.nstbi_image_free(MemoryUtil.memAddress(read));
    }

    @Test
    void explainsWhatItCannotRead() {
        IntBuffer size = IntBuffer.allocate(1);

        assertNull(STBImage.stbi_load_from_memory(MemoryUtil.memAlloc(4), size, size, size, 4));
        assertEquals("not a png", STBImage.stbi_failure_reason());
    }

    @Test
    void averagesWhenShrinking() {
        ByteBuffer pixels = MemoryUtil.memAlloc(4).put(0, new byte[] {0, 100, 100, 0});
        ByteBuffer shrunk = MemoryUtil.memAlloc(1);

        STBImageResize.nstbir_resize_uint8_linear(MemoryUtil.memAddress(pixels), 2, 2, 0,
                MemoryUtil.memAddress(shrunk), 1, 1, 0, STBImageResize.STBIR_1CHANNEL);

        assertEquals(50, shrunk.get(0));
    }

    @Test
    void matchesRealStb() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : List.of(STBImage.class, STBImageResize.class, STBImageWrite.class,
                STBIWriteCallback.class, STBIWriteCallbackI.class)) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.stb", ours), ours));
            wrong.addAll(RealSurface.missingConstants(
                    RealSurface.parse("flagon.stb", ours), ours));
        }
        assertEquals(List.of(), wrong);
    }
}
