package org.lwjgl.stb;

import dev.jayanpatel.flagon.platform.graphics.Png;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.system.MemoryUtil;

// png only, the one format games feed it; other files fail with a reason
public class STBImage {
    public static final int STBI_default = 0;
    public static final int STBI_grey = 1;
    public static final int STBI_grey_alpha = 2;
    public static final int STBI_rgb = 3;
    public static final int STBI_rgb_alpha = 4;

    private static String failure;

    private STBImage() {
    }

    public static ByteBuffer stbi_load_from_memory(ByteBuffer buffer, IntBuffer x, IntBuffer y,
                                                   IntBuffer channels_in_file,
                                                   int desired_channels) {
        byte[] file = new byte[buffer.remaining()];
        buffer.get(buffer.position(), file);
        Png png;
        try {
            png = Png.read(file, 0, file.length);
        } catch (IllegalStateException unreadable) {
            failure = unreadable.getMessage();
            return null;
        }
        int found = png.alpha ? STBI_rgb_alpha : STBI_rgb;
        int channels = desired_channels == STBI_default ? found : desired_channels;
        int row = png.width * channels;
        long address = MemoryUtil.nmemAlloc((long) row * png.height);
        ByteBuffer pixels = MemoryUtil.memByteBuffer(address, row * png.height);
        byte[] converted = channels == STBI_rgb_alpha ? null : new byte[row];
        try {
            png.decode((line, rgba, offset) -> {
                if (converted == null) {
                    pixels.put(rgba, offset, row);
                } else {
                    convert(rgba, offset, converted, png.width, channels);
                    pixels.put(converted, 0, row);
                }
            });
        } catch (IllegalStateException unreadable) {
            MemoryUtil.nmemFree(address);
            failure = unreadable.getMessage();
            return null;
        }
        x.put(x.position(), png.width);
        y.put(y.position(), png.height);
        channels_in_file.put(channels_in_file.position(), found);
        failure = null;
        pixels.rewind();
        return pixels;
    }

    public static void stbi_image_free(ByteBuffer retval_from_stbi_load) {
        nstbi_image_free(MemoryUtil.memAddress(retval_from_stbi_load));
    }

    public static void nstbi_image_free(long retval_from_stbi_load) {
        MemoryUtil.nmemFree(retval_from_stbi_load);
    }

    public static String stbi_failure_reason() {
        return failure;
    }

    // stb's luminance weights
    private static void convert(byte[] rgba, int from, byte[] to, int width, int channels) {
        for (int pixel = 0, at = 0; pixel < width; pixel++, from += 4) {
            int red = rgba[from] & 0xFF;
            int green = rgba[from + 1] & 0xFF;
            int blue = rgba[from + 2] & 0xFF;
            if (channels <= STBI_grey_alpha) {
                to[at++] = (byte) ((red * 77 + green * 150 + blue * 29) >> 8);
            } else {
                to[at++] = (byte) red;
                to[at++] = (byte) green;
                to[at++] = (byte) blue;
            }
            if (channels % 2 == 0) {
                to[at++] = rgba[from + 3];
            }
        }
    }
}
