package dev.jayanpatel.flagon.platform.graphics;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;
import java.util.function.IntUnaryOperator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PngTest {
    private static final int WIDTH = 13;
    private static final int HEIGHT = 9;

    @Test
    void readsRgba() throws IOException {
        BufferedImage image = noise(BufferedImage.TYPE_INT_ARGB);
        for (boolean interlaced : new boolean[] {false, true}) {
            Png png = decode(image, interlaced);
            assertTrue(png.alpha);
            assertArrayEquals(argbOf(image), png.rgba());
        }
    }

    @Test
    void readsRgb() throws IOException {
        BufferedImage image = noise(BufferedImage.TYPE_INT_RGB);
        for (boolean interlaced : new boolean[] {false, true}) {
            Png png = decode(image, interlaced);
            assertFalse(png.alpha);
            assertArrayEquals(argbOf(image), png.rgba());
        }
    }

    @Test
    void readsGray() throws IOException {
        assertGray(BufferedImage.TYPE_BYTE_GRAY, 255, sample -> sample);
        // strip_16 keeps the high byte
        assertGray(BufferedImage.TYPE_USHORT_GRAY, 65535, sample -> sample >> 8);
        assertGray(BufferedImage.TYPE_BYTE_BINARY, 1, sample -> sample * 255);
    }

    @Test
    void readsPalette() throws IOException {
        byte[] red = {0, (byte) 200, 10, 90};
        byte[] green = {0, 30, (byte) 250, 90};
        byte[] blue = {0, 60, 70, (byte) 255};
        byte[] alpha = {0, (byte) 128, (byte) 255, (byte) 255};
        IndexColorModel colors = new IndexColorModel(2, 4, red, green, blue, alpha);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_BYTE_BINARY,
                colors);
        Random random = new Random(3);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                image.getRaster().setSample(x, y, 0, random.nextInt(4));
            }
        }
        for (boolean interlaced : new boolean[] {false, true}) {
            Png png = decode(image, interlaced);
            assertTrue(png.alpha);
            assertArrayEquals(argbOf(image), png.rgba());
        }
    }

    @Test
    void streamsRowsInOrder() throws IOException {
        Png png = decode(noise(BufferedImage.TYPE_INT_ARGB), true);
        int[] next = {0};
        png.decode((y, rgba, offset) -> assertEquals(next[0]++, y));
        assertEquals(HEIGHT, next[0]);
    }

    @Test
    void roundTrips() {
        for (int channels = 1; channels <= 4; channels++) {
            int stride = WIDTH * channels + 3;
            byte[] pixels = new byte[stride * HEIGHT];
            new Random(channels).nextBytes(pixels);
            byte[] file = Png.encode(ByteBuffer.wrap(pixels), WIDTH, HEIGHT, channels, stride);
            byte[] rgba = Png.read(file, 0, file.length).rgba();
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    int from = y * stride + x * channels;
                    int to = (y * WIDTH + x) * 4;
                    for (int channel = 0; channel < 3; channel++) {
                        assertEquals(pixels[from + (channels < 3 ? 0 : channel)],
                                rgba[to + channel]);
                    }
                    byte opacity = channels % 2 == 0 ? pixels[from + channels - 1] : (byte) 255;
                    assertEquals(opacity, rgba[to + 3]);
                }
            }
        }
    }

    @Test
    void refusesTruncated() throws IOException {
        byte[] file = write(noise(BufferedImage.TYPE_INT_RGB), false);
        byte[] cut = Arrays.copyOf(file, file.length / 2);
        assertThrows(IllegalStateException.class, () -> Png.read(cut, 0, cut.length).rgba());
        assertThrows(IllegalStateException.class, () -> Png.read(new byte[16], 0, 16));
    }

    private static void assertGray(int kind, int top, IntUnaryOperator level)
            throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, kind);
        WritableRaster raster = image.getRaster();
        Random random = new Random(kind);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                raster.setSample(x, y, 0, random.nextInt(top + 1));
            }
        }
        for (boolean interlaced : new boolean[] {false, true}) {
            byte[] rgba = decode(image, interlaced).rgba();
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    int expected = level.applyAsInt(raster.getSample(x, y, 0));
                    int at = (y * WIDTH + x) * 4;
                    assertEquals(expected, rgba[at] & 0xFF);
                    assertEquals((byte) 255, rgba[at + 3]);
                }
            }
        }
    }

    private static BufferedImage noise(int kind) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, kind);
        Random random = new Random(kind);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                image.setRGB(x, y, random.nextInt());
            }
        }
        return image;
    }

    private static byte[] argbOf(BufferedImage image) {
        byte[] rgba = new byte[WIDTH * HEIGHT * 4];
        for (int y = 0, at = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int argb = image.getRGB(x, y);
                rgba[at++] = (byte) (argb >> 16);
                rgba[at++] = (byte) (argb >> 8);
                rgba[at++] = (byte) argb;
                rgba[at++] = (byte) (argb >>> 24);
            }
        }
        return rgba;
    }

    private static Png decode(BufferedImage image, boolean interlaced) throws IOException {
        byte[] file = write(image, interlaced);
        assertEquals(interlaced ? 1 : 0, file[28]);
        assertArrayEquals(new int[] {WIDTH, HEIGHT}, Png.size(file, 0, file.length));
        Png png = Png.read(file, 0, file.length);
        assertEquals(WIDTH, png.width);
        assertEquals(HEIGHT, png.height);
        return png;
    }

    private static byte[] write(BufferedImage image, boolean interlaced) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("png").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setProgressiveMode(interlaced ? ImageWriteParam.MODE_DEFAULT
                : ImageWriteParam.MODE_DISABLED);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        byte[] file = out.toByteArray();
        // the jdk reader agrees on what was written
        assertEquals(WIDTH, ImageIO.read(new ByteArrayInputStream(file)).getWidth());
        return file;
    }
}
