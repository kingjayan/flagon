package dev.jayanpatel.flagon.platform.graphics;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

// png to 8-bit rgba rows, expanded as libpng's gray, palette, trns and strip_16 transforms do;
// and 8-bit gray, gray alpha, rgb or rgba back to png
public final class Png {
    private static final long SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int IHDR = 0x49484452;
    private static final int PLTE = 0x504C5445;
    private static final int TRNS = 0x74524E53;
    private static final int IDAT = 0x49444154;
    private static final int IEND = 0x49454E44;
    private static final int MAX_SIZE = 0x7FFF;
    private static final int[][] PASSES = {
        {0, 0, 8, 8}, {4, 0, 8, 8}, {0, 4, 4, 8}, {2, 0, 4, 4}, {0, 2, 2, 4}, {1, 0, 2, 2},
        {0, 1, 1, 2},
    };
    private static final int[][] WHOLE = {{0, 0, 1, 1}};

    public interface Rows {
        // width * 4 bytes of rgba from offset
        void row(int y, byte[] rgba, int offset);
    }

    public final int width;
    public final int height;
    public final boolean alpha;
    private final byte[] data;
    private final int depth;
    private final int type;
    private final int channels;
    private final boolean interlaced;
    // rgba for each palette index
    private final byte[] palette;
    // the trns color for gray and rgb, as 16-bit samples; -1 when there is none
    private final int[] key;
    // offset and length of each idat chunk in data
    private final int[] chunks;
    private final int chunkCount;

    private Png(byte[] data, int width, int height, int depth, int type, boolean interlaced,
                int[] plte, int[] trns, int[] chunks, int chunkCount) {
        this.data = data;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.type = type;
        this.interlaced = interlaced;
        this.chunks = chunks;
        this.chunkCount = chunkCount;
        channels = switch (type) {
            case 2 -> 3;
            case 4 -> 2;
            case 6 -> 4;
            default -> 1;
        };
        alpha = type == 4 || type == 6 || trns != null;
        palette = type == 3 ? palette(data, plte, trns) : null;
        key = new int[] {-1, -1, -1};
        int keyed = type == 0 ? 1 : type == 2 ? 3 : 0;
        if (trns != null && trns[1] >= keyed * 2) {
            for (int channel = 0; channel < keyed; channel++) {
                int at = trns[0] + channel * 2;
                key[channel] = (data[at] & 0xFF) << 8 | data[at + 1] & 0xFF;
            }
        }
    }

    // the header alone, for metrics
    public static int[] size(byte[] data, int at, int length) {
        if (length < 24 || longAt(data, at) != SIGNATURE || intAt(data, at + 12) != IHDR) {
            throw new IllegalStateException("not a png");
        }
        return new int[] {intAt(data, at + 16), intAt(data, at + 20)};
    }

    // reads the chunks; the pixels unpack in decode
    public static Png read(byte[] data, int at, int length) {
        if (length < 8 || longAt(data, at) != SIGNATURE) {
            throw new IllegalStateException("not a png");
        }
        int end = at + length;
        int cursor = at + 8;
        int width = 0;
        int height = 0;
        int depth = 0;
        int type = 0;
        int interlace = 0;
        int[] plte = null;
        int[] trns = null;
        int[] chunks = new int[8];
        int chunkCount = 0;
        while (cursor + 8 <= end) {
            int size = intAt(data, cursor);
            int tag = intAt(data, cursor + 4);
            int body = cursor + 8;
            if (size < 0 || body + size > end) {
                throw new IllegalStateException("png chunk overruns");
            }
            switch (tag) {
                case IHDR -> {
                    if (size < 13) {
                        throw new IllegalStateException("png header");
                    }
                    width = intAt(data, body);
                    height = intAt(data, body + 4);
                    depth = data[body + 8] & 0xFF;
                    type = data[body + 9] & 0xFF;
                    interlace = data[body + 12] & 0xFF;
                }
                case PLTE -> plte = new int[] {body, size};
                case TRNS -> trns = new int[] {body, size};
                case IDAT -> {
                    if (chunkCount * 2 == chunks.length) {
                        chunks = Arrays.copyOf(chunks, chunks.length * 2);
                    }
                    chunks[chunkCount * 2] = body;
                    chunks[chunkCount * 2 + 1] = size;
                    chunkCount++;
                }
                default -> {
                }
            }
            cursor = body + size + 4;
            if (tag == IEND) {
                break;
            }
        }
        if (width <= 0 || height <= 0 || width > MAX_SIZE || height > MAX_SIZE) {
            throw new IllegalStateException("png size");
        }
        if (!fits(depth, type)) {
            throw new IllegalStateException("png color type " + type + " at depth " + depth);
        }
        return new Png(data, width, height, depth, type, interlace == 1, plte, trns, chunks,
                chunkCount);
    }

    // whole-image rgba
    public byte[] rgba() {
        byte[] out = new byte[width * height * 4];
        int row = width * 4;
        decode((y, rgba, offset) -> System.arraycopy(rgba, offset, out, y * row, row));
        return out;
    }

    // rgba rows top to bottom
    public void decode(Rows rows) {
        int bits = channels * depth;
        int step = Math.max(1, bits / 8);
        int[][] passes = interlaced ? PASSES : WHOLE;
        int size = 0;
        for (int[] grid : passes) {
            int columns = span(width, grid[0], grid[2]);
            int lines = span(height, grid[1], grid[3]);
            if (columns > 0 && lines > 0) {
                size += lines * (1 + (columns * bits + 7) / 8);
            }
        }
        byte[] raw = inflate(size);
        if (!interlaced) {
            int stride = (width * bits + 7) / 8;
            byte[] line = new byte[width * 4];
            for (int y = 0, at = 1; y < height; y++, at += stride + 1) {
                unfilter(raw[at - 1] & 0xFF, raw, at, y == 0 ? -1 : at - stride - 1, stride,
                        step);
                if (depth == 8 && type == 6) {
                    rows.row(y, raw, at);
                } else {
                    for (int x = 0; x < width; x++) {
                        pixel(raw, at, x, line, x * 4);
                    }
                    rows.row(y, line, 0);
                }
            }
            return;
        }
        byte[] image = new byte[width * height * 4];
        int at = 1;
        for (int[] grid : passes) {
            int columns = span(width, grid[0], grid[2]);
            int lines = span(height, grid[1], grid[3]);
            if (columns <= 0 || lines <= 0) {
                continue;
            }
            int stride = (columns * bits + 7) / 8;
            for (int row = 0; row < lines; row++, at += stride + 1) {
                unfilter(raw[at - 1] & 0xFF, raw, at, row == 0 ? -1 : at - stride - 1, stride,
                        step);
                int y = grid[1] + row * grid[3];
                for (int column = 0; column < columns; column++) {
                    int x = grid[0] + column * grid[2];
                    pixel(raw, at, column, image, (y * width + x) * 4);
                }
            }
        }
        for (int y = 0; y < height; y++) {
            rows.row(y, image, y * width * 4);
        }
    }

    private static int span(int length, int start, int step) {
        return (length - start + step - 1) / step;
    }

    private byte[] inflate(int size) {
        byte[] raw = new byte[size];
        int filled = 0;
        Inflater inflater = new Inflater();
        try {
            for (int chunk = 0; chunk < chunkCount && filled < size && !inflater.finished();
                 chunk++) {
                inflater.setInput(data, chunks[chunk * 2], chunks[chunk * 2 + 1]);
                while (filled < size && !inflater.finished() && !inflater.needsInput()) {
                    int count = inflater.inflate(raw, filled, size - filled);
                    if (count == 0) {
                        if (inflater.needsDictionary()) {
                            throw new IllegalStateException("png data");
                        }
                        break;
                    }
                    filled += count;
                }
            }
        } catch (DataFormatException broken) {
            throw new IllegalStateException("png data", broken);
        } finally {
            inflater.end();
        }
        if (filled < size) {
            throw new IllegalStateException("png data ends early");
        }
        return raw;
    }

    // in place; above is the previous row's offset, or -1 for the first row of a pass
    private static void unfilter(int filter, byte[] raw, int at, int above, int stride,
                                 int step) {
        switch (filter) {
            case 0 -> {
            }
            case 1 -> {
                for (int i = step; i < stride; i++) {
                    raw[at + i] += raw[at + i - step];
                }
            }
            case 2 -> {
                if (above >= 0) {
                    for (int i = 0; i < stride; i++) {
                        raw[at + i] += raw[above + i];
                    }
                }
            }
            case 3 -> {
                for (int i = 0; i < stride; i++) {
                    int left = i >= step ? raw[at + i - step] & 0xFF : 0;
                    int up = above >= 0 ? raw[above + i] & 0xFF : 0;
                    raw[at + i] += (byte) ((left + up) >> 1);
                }
            }
            case 4 -> {
                for (int i = 0; i < stride; i++) {
                    int left = i >= step ? raw[at + i - step] & 0xFF : 0;
                    int up = above >= 0 ? raw[above + i] & 0xFF : 0;
                    int corner = above >= 0 && i >= step ? raw[above + i - step] & 0xFF : 0;
                    raw[at + i] += (byte) paeth(left, up, corner);
                }
            }
            default -> throw new IllegalStateException("png filter " + filter);
        }
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
    }

    private void pixel(byte[] line, int at, int column, byte[] out, int to) {
        if (type == 3) {
            System.arraycopy(palette, sample(line, at, column) * 4, out, to, 4);
            return;
        }
        int first = column * channels;
        int red = sample(line, at, first);
        if (type == 0 || type == 4) {
            byte gray = level(red);
            out[to] = gray;
            out[to + 1] = gray;
            out[to + 2] = gray;
            out[to + 3] = type == 4 ? level(sample(line, at, first + 1))
                    : red == key[0] ? 0 : (byte) 0xFF;
            return;
        }
        int green = sample(line, at, first + 1);
        int blue = sample(line, at, first + 2);
        out[to] = level(red);
        out[to + 1] = level(green);
        out[to + 2] = level(blue);
        out[to + 3] = type == 6 ? level(sample(line, at, first + 3))
                : red == key[0] && green == key[1] && blue == key[2] ? 0 : (byte) 0xFF;
    }

    // the stored sample, 16 bits wide at depth 16
    private int sample(byte[] line, int at, int index) {
        if (depth == 8) {
            return line[at + index] & 0xFF;
        }
        if (depth == 16) {
            return (line[at + index * 2] & 0xFF) << 8 | line[at + index * 2 + 1] & 0xFF;
        }
        int bit = index * depth;
        return (line[at + (bit >> 3)] >> (8 - depth - (bit & 7))) & ((1 << depth) - 1);
    }

    private byte level(int sample) {
        return (byte) (depth == 16 ? sample >> 8
                : depth < 8 ? sample * 255 / ((1 << depth) - 1) : sample);
    }

    private static byte[] palette(byte[] data, int[] plte, int[] trns) {
        byte[] table = new byte[256 * 4];
        int entries = plte == null ? 0 : plte[1] / 3;
        for (int entry = 0; entry < 256; entry++) {
            if (entry < entries) {
                System.arraycopy(data, plte[0] + entry * 3, table, entry * 4, 3);
            }
            table[entry * 4 + 3] = trns != null && entry < trns[1]
                    ? data[trns[0] + entry] : (byte) 0xFF;
        }
        return table;
    }

    private static boolean fits(int depth, int type) {
        return switch (type) {
            case 0 -> depth == 1 || depth == 2 || depth == 4 || depth == 8 || depth == 16;
            case 3 -> depth == 1 || depth == 2 || depth == 4 || depth == 8;
            case 2, 4, 6 -> depth == 8 || depth == 16;
            default -> false;
        };
    }

    // 8-bit gray, gray alpha, rgb or rgba rows, stride bytes apart, unfiltered
    public static byte[] encode(ByteBuffer pixels, int width, int height, int channels,
                                int stride) {
        int row = width * channels;
        byte[] raw = new byte[height * (row + 1)];
        ByteBuffer source = pixels.duplicate();
        for (int y = 0; y < height; y++) {
            source.position(pixels.position() + y * stride);
            source.get(raw, y * (row + 1) + 1, row);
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
        byte[] header = new byte[13];
        putInt(header, 0, width);
        putInt(header, 4, height);
        header[8] = 8;
        header[9] = (byte) new int[] {0, 0, 4, 2, 6}[channels];
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] signature = new byte[8];
        putInt(signature, 0, (int) (SIGNATURE >>> 32));
        putInt(signature, 4, (int) SIGNATURE);
        out.write(signature, 0, 8);
        chunk(out, IHDR, header);
        chunk(out, IDAT, compressed.toByteArray());
        chunk(out, IEND, new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, int tag, byte[] body) {
        byte[] word = new byte[4];
        putInt(word, 0, body.length);
        out.write(word, 0, 4);
        putInt(word, 0, tag);
        out.write(word, 0, 4);
        out.write(body, 0, body.length);
        CRC32 crc = new CRC32();
        crc.update(word, 0, 4);
        crc.update(body, 0, body.length);
        putInt(word, 0, (int) crc.getValue());
        out.write(word, 0, 4);
    }

    private static int intAt(byte[] bytes, int at) {
        return (bytes[at] & 0xFF) << 24 | (bytes[at + 1] & 0xFF) << 16
                | (bytes[at + 2] & 0xFF) << 8 | bytes[at + 3] & 0xFF;
    }

    private static long longAt(byte[] bytes, int at) {
        return (long) intAt(bytes, at) << 32 | intAt(bytes, at + 4) & 0xFFFFFFFFL;
    }

    private static void putInt(byte[] bytes, int at, int value) {
        bytes[at] = (byte) (value >>> 24);
        bytes[at + 1] = (byte) (value >>> 16);
        bytes[at + 2] = (byte) (value >>> 8);
        bytes[at + 3] = (byte) value;
    }
}
