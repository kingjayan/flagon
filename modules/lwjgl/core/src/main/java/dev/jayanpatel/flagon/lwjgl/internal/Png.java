package dev.jayanpatel.flagon.lwjgl.internal;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

// png to 8-bit rgba, expanded as libpng's gray, palette, trns and strip_16 transforms do;
// and 8-bit gray, gray alpha, rgb or rgba back to png
public final class Png {
    private static final long SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int[][] PASSES = {
        {0, 0, 8, 8}, {4, 0, 8, 8}, {0, 4, 4, 8}, {2, 0, 4, 4}, {0, 2, 2, 4}, {1, 0, 2, 2},
        {0, 1, 1, 2},
    };

    public final int width;
    public final int height;
    public final byte[] rgba;
    public final boolean alpha;

    private Png(int width, int height, byte[] rgba, boolean alpha) {
        this.width = width;
        this.height = height;
        this.rgba = rgba;
        this.alpha = alpha;
    }

    // the header alone, for metrics
    public static int[] size(byte[] data, int at, int length) {
        ByteBuffer in = ByteBuffer.wrap(data, at, length).slice();
        if (length < 24 || in.getLong(0) != SIGNATURE || in.getInt(12) != 0x49484452) {
            throw new IllegalStateException("not a png");
        }
        return new int[] {in.getInt(16), in.getInt(20)};
    }

    public static Png decode(byte[] data, int at, int length) {
        ByteBuffer in = ByteBuffer.wrap(data, at, length).slice();
        if (length < 8 || in.getLong(0) != SIGNATURE) {
            throw new IllegalStateException("not a png");
        }
        int cursor = 8;
        int width = 0;
        int height = 0;
        int depth = 0;
        int type = 0;
        int interlace = 0;
        byte[] palette = new byte[0];
        byte[] transparency = null;
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        while (cursor + 8 <= length) {
            int size = in.getInt(cursor);
            int tag = in.getInt(cursor + 4);
            int body = cursor + 8;
            if (size < 0 || body + size > length) {
                throw new IllegalStateException("png chunk overruns");
            }
            switch (tag) {
                case 0x49484452 -> {
                    width = in.getInt(body);
                    height = in.getInt(body + 4);
                    depth = in.get(body + 8) & 0xFF;
                    type = in.get(body + 9) & 0xFF;
                    interlace = in.get(body + 12) & 0xFF;
                }
                case 0x504C5445 -> palette = bytes(in, body, size);
                case 0x74524E53 -> transparency = bytes(in, body, size);
                case 0x49444154 -> compressed.write(data, at + body, size);
                default -> {
                }
            }
            cursor = body + size + 4;
            if (tag == 0x49454E44) {
                break;
            }
        }
        if (width <= 0 || height <= 0 || width > 0x7FFF || height > 0x7FFF) {
            throw new IllegalStateException("png size");
        }
        int channels = switch (type) {
            case 0, 3 -> 1;
            case 2 -> 3;
            case 4 -> 2;
            case 6 -> 4;
            default -> throw new IllegalStateException("png color type " + type);
        };
        byte[] raw = inflate(compressed.toByteArray());
        byte[] rgba = new byte[width * height * 4];
        int bits = channels * depth;
        int bytesPerPixel = Math.max(1, bits / 8);
        int read = 0;
        for (int pass = 0; pass < (interlace == 1 ? 7 : 1); pass++) {
            int[] grid = interlace == 1 ? PASSES[pass] : new int[] {0, 0, 1, 1};
            int columns = (width - grid[0] + grid[2] - 1) / grid[2];
            int rows = (height - grid[1] + grid[3] - 1) / grid[3];
            if (columns <= 0 || rows <= 0) {
                continue;
            }
            int stride = (columns * bits + 7) / 8;
            byte[] previous = new byte[stride];
            byte[] line = new byte[stride];
            for (int row = 0; row < rows; row++) {
                if (read + 1 + stride > raw.length) {
                    throw new IllegalStateException("png data ends early");
                }
                int filter = raw[read++] & 0xFF;
                System.arraycopy(raw, read, line, 0, stride);
                read += stride;
                unfilter(filter, line, previous, bytesPerPixel);
                int y = grid[1] + row * grid[3];
                for (int column = 0; column < columns; column++) {
                    int x = grid[0] + column * grid[2];
                    pixel(line, column, type, depth, palette, transparency,
                            rgba, (y * width + x) * 4);
                }
                byte[] swap = previous;
                previous = line;
                line = swap;
            }
        }
        boolean alpha = type == 4 || type == 6 || transparency != null;
        return new Png(width, height, rgba, alpha);
    }

    private static byte[] bytes(ByteBuffer in, int at, int size) {
        byte[] out = new byte[size];
        for (int index = 0; index < size; index++) {
            out[index] = in.get(at + index);
        }
        return out;
    }

    private static byte[] inflate(byte[] compressed) {
        Inflater inflater = new Inflater();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try {
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                out.write(buffer, 0, count);
            }
        } catch (DataFormatException broken) {
            throw new IllegalStateException("png data", broken);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    private static void unfilter(int filter, byte[] line, byte[] previous, int step) {
        for (int at = 0; at < line.length; at++) {
            int left = at >= step ? line[at - step] & 0xFF : 0;
            int up = previous[at] & 0xFF;
            int corner = at >= step ? previous[at - step] & 0xFF : 0;
            int value = line[at] & 0xFF;
            value += switch (filter) {
                case 0 -> 0;
                case 1 -> left;
                case 2 -> up;
                case 3 -> (left + up) >> 1;
                case 4 -> paeth(left, up, corner);
                default -> throw new IllegalStateException("png filter " + filter);
            };
            line[at] = (byte) value;
        }
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
    }

    private static void pixel(byte[] line, int column, int type, int depth, byte[] palette,
                              byte[] transparency, byte[] out, int at) {
        int channels = switch (type) {
            case 2 -> 3;
            case 4 -> 2;
            case 6 -> 4;
            default -> 1;
        };
        int[] samples = new int[channels];
        int[] wide = new int[channels];
        for (int channel = 0; channel < channels; channel++) {
            int index = column * channels + channel;
            if (depth == 16) {
                wide[channel] = (line[2 * index] & 0xFF) << 8 | line[2 * index + 1] & 0xFF;
                samples[channel] = wide[channel] >> 8;
            } else if (depth == 8) {
                samples[channel] = line[index] & 0xFF;
                wide[channel] = samples[channel];
            } else {
                int bit = index * depth;
                int value = (line[bit >> 3] >> (8 - depth - (bit & 7))) & ((1 << depth) - 1);
                wide[channel] = value;
                samples[channel] = type == 3 ? value : value * 255 / ((1 << depth) - 1);
            }
        }
        int red;
        int green;
        int blue;
        int opacity = 255;
        switch (type) {
            case 3 -> {
                int entry = samples[0];
                red = entry * 3 + 2 < palette.length ? palette[entry * 3] & 0xFF : 0;
                green = entry * 3 + 2 < palette.length ? palette[entry * 3 + 1] & 0xFF : 0;
                blue = entry * 3 + 2 < palette.length ? palette[entry * 3 + 2] & 0xFF : 0;
                if (transparency != null && entry < transparency.length) {
                    opacity = transparency[entry] & 0xFF;
                }
            }
            case 0, 4 -> {
                red = samples[0];
                green = red;
                blue = red;
                if (type == 4) {
                    opacity = samples[1];
                } else if (transparency != null && transparency.length >= 2
                        && wide[0] == ((transparency[0] & 0xFF) << 8 | transparency[1] & 0xFF)) {
                    opacity = 0;
                }
            }
            default -> {
                red = samples[0];
                green = samples[1];
                blue = samples[2];
                if (type == 6) {
                    opacity = samples[3];
                } else if (transparency != null && transparency.length >= 6
                        && wide[0] == ((transparency[0] & 0xFF) << 8 | transparency[1] & 0xFF)
                        && wide[1] == ((transparency[2] & 0xFF) << 8 | transparency[3] & 0xFF)
                        && wide[2] == ((transparency[4] & 0xFF) << 8 | transparency[5] & 0xFF)) {
                    opacity = 0;
                }
            }
        }
        out[at] = (byte) red;
        out[at + 1] = (byte) green;
        out[at + 2] = (byte) blue;
        out[at + 3] = (byte) opacity;
    }

    // premultiplied bgra, as freetype's png shim stores it
    public void toBgra(byte[] target, int pitch, int x, int y) {
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                int from = (row * width + column) * 4;
                int to = (y + row) * pitch + (x + column) * 4;
                int red = rgba[from] & 0xFF;
                int green = rgba[from + 1] & 0xFF;
                int blue = rgba[from + 2] & 0xFF;
                int opacity = alpha ? rgba[from + 3] & 0xFF : 0xFF;
                if (alpha && opacity == 0) {
                    red = 0;
                    green = 0;
                    blue = 0;
                } else if (alpha && opacity != 0xFF) {
                    red = multiplyAlpha(opacity, red);
                    green = multiplyAlpha(opacity, green);
                    blue = multiplyAlpha(opacity, blue);
                }
                target[to] = (byte) blue;
                target[to + 1] = (byte) green;
                target[to + 2] = (byte) red;
                target[to + 3] = (byte) opacity;
            }
        }
    }

    private static int multiplyAlpha(int alpha, int color) {
        int temp = alpha * color + 0x80;
        return (temp + (temp >> 8)) >> 8;
    }

    // stb_image_write's channel counts, unfiltered rows
    public static byte[] encode(ByteBuffer pixels, int width, int height, int channels,
                                int stride) {
        int row = width * channels;
        byte[] raw = new byte[height * (row + 1)];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < row; x++) {
                raw[y * (row + 1) + 1 + x] = pixels.get(pixels.position() + y * stride + x);
            }
        }
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream compressed = new ByteArrayOutputStream(raw.length / 2 + 64);
        byte[] chunk = new byte[16384];
        while (!deflater.finished()) {
            compressed.write(chunk, 0, deflater.deflate(chunk));
        }
        deflater.end();
        ByteBuffer header = ByteBuffer.allocate(13).putInt(width).putInt(height).put((byte) 8)
                .put((byte) new int[] {0, 0, 4, 2, 6}[channels]);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(ByteBuffer.allocate(8).putLong(SIGNATURE).array(), 0, 8);
        chunk(out, 0x49484452, header.array());
        chunk(out, 0x49444154, compressed.toByteArray());
        chunk(out, 0x49454E44, new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, int tag, byte[] body) {
        byte[] named = ByteBuffer.allocate(4 + body.length).putInt(tag).put(body).array();
        CRC32 crc = new CRC32();
        crc.update(named);
        out.write(ByteBuffer.allocate(4).putInt(body.length).array(), 0, 4);
        out.write(named, 0, named.length);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array(), 0, 4);
    }
}
