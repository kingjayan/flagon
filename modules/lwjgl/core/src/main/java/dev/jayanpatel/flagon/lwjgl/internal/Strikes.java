package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.Png;
import java.nio.ByteBuffer;

// embedded bitmap strikes from cblc, eblc or bloc with their data tables, or from sbix
public final class Strikes {
    public static final int MONO = 1;
    public static final int GRAY = 2;
    public static final int GRAY2 = 3;
    public static final int GRAY4 = 4;
    public static final int BGRA = 7;

    private static final int SBIX_TAG_DUPE = 0x64757065;
    private static final int SBIX_TAG_FLIP = 0x666C6970;
    private static final int SBIX_TAG_PNG = 0x706E6720;
    private static final int SBIX_TAG_JPG = 0x6A706720;
    private static final int SBIX_TAG_TIFF = 0x74696666;
    private static final int SBIX_TAG_RGBL = 0x7267626C;
    private static final int MAX_RECURSION = 100;

    public enum Failure {
        MISSING, INVALID_COMPOSITE, INVALID_TABLE, INVALID_FORMAT, INVALID_ARGUMENT,
        UNIMPLEMENTED, UNKNOWN_FORMAT
    }

    public static final class BitmapError extends RuntimeException {
        public final Failure failure;

        BitmapError(Failure failure) {
            super(failure.name().toLowerCase());
            this.failure = failure;
        }
    }

    // one FT_Bitmap_Size and its FT_Size_Metrics, ppem and sizes in 26.6
    public static final class Size {
        public int height;
        public int width;
        public long size;
        public long xPpem;
        public long yPpem;
        public long ascender;
        public long descender;
        public long lineHeight;
        public long maxAdvance;
        public long xScale;
        public long yScale;
        int strike;
    }

    // a glyph image with its metrics in whole pixels
    public static final class Glyph {
        public int width;
        public int rows;
        public int pitch;
        public int pixelMode;
        public int grays;
        public byte[] pixels;
        public int horiBearingX;
        public int horiBearingY;
        public int horiAdvance;
        public int vertBearingX;
        public int vertBearingY;
        public int vertAdvance;
        boolean metricsLoaded;
        boolean allocated;
    }

    private final ByteBuffer data;
    private final boolean sbix;
    private final int table;
    private final int tableSize;
    private final int images;
    private final int imagesSize;
    private final int unitsPerEm;
    public final Size[] sizes;
    public final boolean overlay;
    public boolean color;

    private Strikes(ByteBuffer data, boolean sbix, int table, int tableSize, int images,
                    int imagesSize, int unitsPerEm, int count, boolean overlay) {
        this.data = data;
        this.sbix = sbix;
        this.table = table;
        this.tableSize = tableSize;
        this.images = images;
        this.imagesSize = imagesSize;
        this.unitsPerEm = unitsPerEm;
        this.overlay = overlay;
        sizes = new Size[count];
    }

    public boolean isSbix() {
        return sbix;
    }

    // null without embedded bitmaps; hhea holds ascender, descender, line gap, max advance
    static Strikes find(ByteBuffer data, TableFinder tables, int unitsPerEm, int[] hhea,
                        int averageWidth, boolean hasOs2) {
        int[] found = tables.find("CBLC");
        boolean color = found != null;
        if (found == null) {
            found = tables.find("EBLC");
        }
        if (found == null) {
            found = tables.find("bloc");
        }
        boolean sbix = false;
        if (found == null) {
            found = tables.find("sbix");
            sbix = found != null;
            color = sbix;
        }
        if (found == null || found[1] < 8) {
            return null;
        }
        int at = found[0];
        int count;
        boolean overlay = false;
        int images;
        int imagesSize;
        if (sbix) {
            int version = data.getShort(at) & 0xFFFF;
            int flags = data.getShort(at + 2) & 0xFFFF;
            long strikes = data.getInt(at + 4) & 0xFFFFFFFFL;
            if (version < 1 || !(flags == 1 || flags == 3) || strikes >= 0x10000) {
                return null;
            }
            overlay = flags == 3;
            count = (int) Math.min(strikes, (found[1] - 8) / 4);
            images = at;
            imagesSize = found[1];
        } else {
            long version = data.getInt(at) & 0xFFFFFFFFL;
            long strikes = data.getInt(at + 4) & 0xFFFFFFFFL;
            if ((version & 0xFFFF0000L) != 0x00020000L && (version & 0xFFFF) != 0x0200
                    && (version & 0xFFFF0000L) != 0x00030000L && (version & 0xFFFF) != 0x0300
                    || strikes >= 0x10000) {
                return null;
            }
            count = (int) Math.min(strikes, (found[1] - 8) / 48);
            int[] bits = tables.find("CBDT");
            if (bits == null) {
                bits = tables.find("EBDT");
            }
            if (bits == null) {
                bits = tables.find("bdat");
            }
            if (bits == null) {
                return null;
            }
            images = bits[0];
            imagesSize = bits[1];
        }
        Strikes strikes = new Strikes(data, sbix, at, sbix ? 8 + 4 * count : found[1], images,
                imagesSize, unitsPerEm, count, overlay);
        int em = unitsPerEm == 0 || !hasOs2 ? 1 : unitsPerEm;
        int average = unitsPerEm == 0 || !hasOs2 ? 1 : averageWidth;
        int kept = 0;
        for (int strike = 0; strike < count; strike++) {
            Size size = strikes.metrics(strike, hhea);
            if (size == null) {
                continue;
            }
            size.height = (short) (size.lineHeight >> 6);
            size.width = (short) ((average * (size.xPpem >> 6) + em / 2) / em);
            size.size = size.yPpem;
            if (size.xPpem != 0 && size.yPpem != 0) {
                size.strike = strike;
                strikes.sizes[kept++] = size;
            }
        }
        if (kept == 0) {
            return null;
        }
        if (kept < count) {
            Size[] all = strikes.sizes;
            Strikes trimmed = new Strikes(data, sbix, at, strikes.tableSize, images, imagesSize,
                    unitsPerEm, kept, overlay);
            System.arraycopy(all, 0, trimmed.sizes, 0, kept);
            trimmed.color = color;
            return trimmed;
        }
        strikes.color = color;
        return strikes;
    }

    interface TableFinder {
        int[] find(String tag);
    }

    private Size metrics(int strike, int[] hhea) {
        Size size = new Size();
        if (!sbix) {
            int at = table + 8 + strike * 48;
            int xPpem = u8(at + 44);
            int yPpem = u8(at + 45);
            long ascender = data.get(at + 16) * 64L;
            long descender = data.get(at + 17) * 64L;
            int beforeBaseline = data.get(at + 24);
            int afterBaseline = data.get(at + 25);
            if (descender > 0) {
                if (afterBaseline < 0) {
                    descender = -descender;
                }
            } else if (descender == 0 && ascender == 0) {
                if (beforeBaseline != 0 || afterBaseline != 0) {
                    ascender = beforeBaseline * 64L;
                    descender = afterBaseline * 64L;
                } else {
                    ascender = yPpem * 64L;
                    descender = 0;
                }
            }
            long height = ascender - descender;
            if (height == 0) {
                height = yPpem * 64L;
                descender = ascender - height;
            }
            size.xPpem = xPpem * 64L;
            size.yPpem = yPpem * 64L;
            size.ascender = ascender;
            size.descender = descender;
            size.lineHeight = height;
            size.maxAdvance = (data.get(at + 22) + u8(at + 18) + data.get(at + 23)) * 64L;
            size.xScale = Fixed.divFix(xPpem * 64L, unitsPerEm);
            size.yScale = Fixed.divFix(yPpem * 64L, unitsPerEm);
            return size;
        }
        long offset = data.getInt(table + 8 + 4 * strike) & 0xFFFFFFFFL;
        if (offset + 4 > imagesSize) {
            return null;
        }
        int ppem = data.getShort(images + (int) offset) & 0xFFFF;
        long scale = Fixed.divFix(ppem * 64L, unitsPerEm);
        size.xPpem = ppem * 64L;
        size.yPpem = ppem * 64L;
        size.ascender = Fixed.mulFix(hhea[0], scale);
        size.descender = Fixed.mulFix(hhea[1], scale);
        size.lineHeight = Fixed.mulFix(hhea[0] - hhea[1] + hhea[2], scale);
        size.maxAdvance = Fixed.mulFix(hhea[3], scale);
        size.xScale = scale;
        size.yScale = scale;
        return size;
    }

    // FT_Match_Size on whole pixel ppems, or -1
    public int match(long width, long height) {
        long w = (width + 32) & -64;
        long h = (height + 32) & -64;
        for (int index = 0; index < sizes.length; index++) {
            if (h == ((sizes[index].yPpem + 32) & -64) && w == ((sizes[index].xPpem + 32) & -64)) {
                return index;
            }
        }
        return -1;
    }

    // advances in font units feed sbix metrics; ppem is the current size's
    public Glyph load(int index, int glyph, boolean metricsOnly, int glyphCount, int advance,
                      int verticalAdvance, int ppem) {
        Size size = sizes[index];
        Glyph out = new Glyph();
        if (sbix) {
            sbixImage(size.strike, glyph, metricsOnly, glyphCount, out);
            out.horiAdvance = advance * ppem / unitsPerEm;
            out.vertAdvance = verticalAdvance * ppem / unitsPerEm;
            return out;
        }
        int record = table + 8 + 48 * size.strike;
        if (8 + 48 * size.strike + 3 * 4 + 34 + 1 > tableSize) {
            throw new BitmapError(Failure.INVALID_FORMAT);
        }
        long array = data.getInt(record) & 0xFFFFFFFFL;
        long ranges = data.getInt(record + 8) & 0xFFFFFFFFL;
        int depth = u8(record + 46);
        if (array > tableSize || ranges > (tableSize - array) / 8) {
            throw new BitmapError(Failure.INVALID_FORMAT);
        }
        Decoder decoder = new Decoder(out, depth, (int) array, (int) ranges);
        decoder.image(glyph, 0, 0, 0, metricsOnly);
        return out;
    }

    private final class Decoder {
        private final Glyph out;
        private final int depth;
        private final int array;
        private final int ranges;
        private int mapWidth;
        private int mapRows;

        Decoder(Glyph out, int depth, int array, int ranges) {
            this.out = out;
            this.depth = depth;
            this.array = array;
            this.ranges = ranges;
        }

        void image(int glyph, int x, int y, int recursion, boolean metricsOnly) {
            if (recursion > MAX_RECURSION) {
                throw new BitmapError(Failure.INVALID_TABLE);
            }
            int limit = table + tableSize;
            int p = table + array;
            int start = -1;
            int offset = 0;
            for (int range = 0; range < ranges; range++, p += 8) {
                int first = u16(p);
                int last = u16(p + 2);
                if (glyph >= first && glyph <= last) {
                    start = first;
                    offset = data.getInt(p + 4);
                    break;
                }
            }
            if (start < 0) {
                missing(recursion);
            }
            if (offset < 0 || offset > limit - (table + array)) {
                throw new BitmapError(Failure.INVALID_TABLE);
            }
            p = table + array + offset;
            if (p + 8 > limit) {
                missing(recursion);
            }
            int indexFormat = u16(p);
            int imageFormat = u16(p + 2);
            long imageOffset = data.getInt(p + 4) & 0xFFFFFFFFL;
            p += 8;
            long imageStart;
            long imageEnd;
            switch (indexFormat) {
                case 1 -> {
                    p += 4 * (glyph - start);
                    if (p + 8 > limit) {
                        missing(recursion);
                    }
                    imageStart = data.getInt(p) & 0xFFFFFFFFL;
                    imageEnd = data.getInt(p + 4) & 0xFFFFFFFFL;
                    if (imageStart == imageEnd) {
                        missing(recursion);
                    }
                }
                case 2 -> {
                    if (p + 12 > limit) {
                        missing(recursion);
                    }
                    long imageSize = data.getInt(p) & 0xFFFFFFFFL;
                    p = metrics(p + 4, limit, true);
                    if (p < 0) {
                        missing(recursion);
                    }
                    imageStart = imageSize * (glyph - start);
                    imageEnd = imageStart + imageSize;
                }
                case 3 -> {
                    p += 2 * (glyph - start);
                    if (p + 4 > limit) {
                        missing(recursion);
                    }
                    imageStart = u16(p);
                    imageEnd = u16(p + 2);
                    if (imageStart == imageEnd) {
                        missing(recursion);
                    }
                }
                case 4 -> {
                    if (p + 4 > limit) {
                        missing(recursion);
                    }
                    long count = data.getInt(p) & 0xFFFFFFFFL;
                    p += 4;
                    if (count > ((limit - p) >> 2) - 1) {
                        missing(recursion);
                    }
                    imageStart = -1;
                    imageEnd = -1;
                    for (int entry = 0; entry < count; entry++, p += 4) {
                        if (u16(p) == glyph) {
                            imageStart = u16(p + 2);
                            imageEnd = u16(p + 6);
                            break;
                        }
                    }
                    if (imageStart < 0) {
                        missing(recursion);
                    }
                }
                case 5, 19 -> {
                    if (p + 16 > limit) {
                        missing(recursion);
                    }
                    long imageSize = data.getInt(p) & 0xFFFFFFFFL;
                    p = metrics(p + 4, limit, true);
                    if (p < 0) {
                        missing(recursion);
                    }
                    long count = data.getInt(p) & 0xFFFFFFFFL;
                    p += 4;
                    if (count > (limit - p) >> 1) {
                        missing(recursion);
                    }
                    int found = -1;
                    for (int entry = 0; entry < count; entry++) {
                        if (u16(p + 2 * entry) == glyph) {
                            found = entry;
                            break;
                        }
                    }
                    if (found < 0) {
                        missing(recursion);
                    }
                    imageStart = imageSize * found;
                    imageEnd = imageStart + imageSize;
                }
                default -> {
                    missing(recursion);
                    return;
                }
            }
            if (imageStart > imageEnd) {
                missing(recursion);
            }
            bitmap(imageFormat, imageOffset + imageStart, imageEnd - imageStart, x, y, recursion,
                    metricsOnly);
        }

        private void missing(int recursion) {
            throw new BitmapError(recursion > 0 ? Failure.INVALID_COMPOSITE : Failure.MISSING);
        }

        // reads small or big metrics into the glyph; -1 when short
        private int metrics(int p, int limit, boolean big) {
            if (p + 5 > limit) {
                return -1;
            }
            out.rows = u8(p);
            out.width = u8(p + 1);
            out.horiBearingX = data.get(p + 2);
            out.horiBearingY = data.get(p + 3);
            out.horiAdvance = u8(p + 4);
            p += 5;
            if (big) {
                if (p + 3 > limit) {
                    return -1;
                }
                out.vertBearingX = data.get(p);
                out.vertBearingY = data.get(p + 1);
                out.vertAdvance = u8(p + 2);
                p += 3;
            } else {
                out.vertBearingX = 0;
                out.vertBearingY = 0;
                out.vertAdvance = 0;
            }
            out.metricsLoaded = true;
            return p;
        }

        private void bitmap(int format, long start, long size, int x, int y, int recursion,
                            boolean metricsOnly) {
            if (size == 0 || start + size > imagesSize) {
                throw new BitmapError(Failure.INVALID_ARGUMENT);
            }
            int p = images + (int) start;
            int limit = p + (int) size;
            if (format == 1 || format == 2 || format == 8 || format == 17) {
                p = metrics(p, limit, false);
            } else if (format == 6 || format == 7 || format == 9 || format == 18) {
                p = metrics(p, limit, true);
            }
            if (p < 0) {
                throw new BitmapError(Failure.INVALID_ARGUMENT);
            }
            switch (format) {
                case 1, 2, 5, 6, 7, 8, 9, 17, 18, 19 -> {
                }
                default -> throw new BitmapError(Failure.INVALID_TABLE);
            }
            if (format == 8) {
                if (p + 1 > limit) {
                    throw new BitmapError(Failure.INVALID_ARGUMENT);
                }
                p++;
            }
            if (!out.allocated) {
                allocate(metricsOnly);
            }
            if (metricsOnly) {
                return;
            }
            switch (format) {
                case 1, 6 -> copy(p, limit, x, y, true);
                case 2, 7 -> {
                    int bitSize = (out.width * out.rows + 7) >> 3;
                    int byteSize = out.rows * ((out.width + 7) >> 3);
                    copy(p, limit, x, y, bitSize < byteSize && byteSize == limit - p);
                }
                case 5 -> copy(p, limit, x, y, false);
                case 8, 9 -> compound(p, limit, x, y, recursion);
                default -> png(p, limit, x, y);
            }
        }

        private void allocate(boolean metricsOnly) {
            if (!out.metricsLoaded) {
                throw new BitmapError(Failure.INVALID_ARGUMENT);
            }
            switch (depth) {
                case 1 -> {
                    out.pixelMode = MONO;
                    out.pitch = (out.width + 7) >> 3;
                    out.grays = 2;
                }
                case 2 -> {
                    out.pixelMode = GRAY2;
                    out.pitch = (out.width + 3) >> 2;
                    out.grays = 4;
                }
                case 4 -> {
                    out.pixelMode = GRAY4;
                    out.pitch = (out.width + 1) >> 1;
                    out.grays = 16;
                }
                case 8 -> {
                    out.pixelMode = GRAY;
                    out.pitch = out.width;
                    out.grays = 256;
                }
                case 32 -> {
                    out.pixelMode = BGRA;
                    out.pitch = out.width * 4;
                    out.grays = 256;
                }
                default -> throw new BitmapError(Failure.INVALID_FORMAT);
            }
            mapWidth = out.width;
            mapRows = out.rows;
            int bytes = out.rows * out.pitch;
            if (bytes == 0 || metricsOnly) {
                return;
            }
            out.pixels = new byte[bytes];
            out.allocated = true;
        }

        // ors rows of depth-bit pixels at a bit offset of x, as freetype does
        private void copy(int p, int limit, int x, int y, boolean byteAligned) {
            if (out.pixels == null) {
                return;
            }
            int lineBits = out.width * depth;
            if (x < 0 || x + out.width > mapWidth || y < 0 || y + out.rows > mapRows) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            int rowBytes = (lineBits + 7) >> 3;
            int needed = byteAligned ? rowBytes * out.rows : (lineBits * out.rows + 7) >> 3;
            if (p + needed > limit) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            long sourceBit = 0;
            for (int row = 0; row < out.rows; row++) {
                if (byteAligned) {
                    sourceBit = (long) row * rowBytes * 8;
                }
                int line = (y + row) * out.pitch;
                for (int bit = 0; bit < lineBits; bit++, sourceBit++) {
                    int value = data.get(p + (int) (sourceBit >> 3)) >> (7 - (sourceBit & 7)) & 1;
                    if (value != 0) {
                        int target = x + bit;
                        out.pixels[line + (target >> 3)] |= (byte) (0x80 >> (target & 7));
                    }
                }
            }
        }

        private void compound(int p, int limit, int x, int y, int recursion) {
            int[] saved = {out.horiBearingX, out.horiBearingY, out.horiAdvance, out.vertBearingX,
                out.vertBearingY, out.vertAdvance};
            if (p + 2 > limit) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            int count = u16(p);
            p += 2;
            if (p + 4 * count > limit) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            for (int component = 0; component < count; component++, p += 4) {
                image(u16(p), x + data.get(p + 2), y + data.get(p + 3), recursion + 1, false);
            }
            out.horiBearingX = saved[0];
            out.horiBearingY = saved[1];
            out.horiAdvance = saved[2];
            out.vertBearingX = saved[3];
            out.vertBearingY = saved[4];
            out.vertAdvance = saved[5];
            out.width = mapWidth;
            out.rows = mapRows;
        }

        // a png the size of the glyph metrics, decoded into the bgra bitmap
        private void png(int p, int limit, int x, int y) {
            if (limit - p < 4) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            long length = data.getInt(p) & 0xFFFFFFFFL;
            p += 4;
            if (limit - p < length) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            if (x < 0 || y < 0 || x + out.width > mapWidth || y + out.rows > mapRows
                    || out.pixelMode != BGRA) {
                throw new BitmapError(Failure.INVALID_ARGUMENT);
            }
            if (out.pixels == null) {
                return;
            }
            byte[] bytes = new byte[(int) length];
            data.get(p, bytes);
            try {
                Png image = Png.read(bytes, 0, bytes.length);
                if (image.width == out.width && image.height == out.rows) {
                    toBgra(image, out.pixels, out.pitch, x, y);
                }
            } catch (IllegalStateException broken) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
        }
    }

    // premultiplied bgra, as freetype's png shim stores it
    private static void toBgra(Png image, byte[] target, int pitch, int x, int y) {
        image.decode((row, rgba, offset) -> {
            int to = (y + row) * pitch + x * 4;
            for (int from = offset; from < offset + image.width * 4; from += 4, to += 4) {
                int red = rgba[from] & 0xFF;
                int green = rgba[from + 1] & 0xFF;
                int blue = rgba[from + 2] & 0xFF;
                int opacity = image.alpha ? rgba[from + 3] & 0xFF : 0xFF;
                if (opacity != 0xFF) {
                    red = multiplyAlpha(opacity, red);
                    green = multiplyAlpha(opacity, green);
                    blue = multiplyAlpha(opacity, blue);
                }
                target[to] = (byte) blue;
                target[to + 1] = (byte) green;
                target[to + 2] = (byte) red;
                target[to + 3] = (byte) opacity;
            }
        });
    }

    private static int multiplyAlpha(int alpha, int color) {
        int temp = alpha * color + 0x80;
        return (temp + (temp >> 8)) >> 8;
    }

    private static void mirror(Glyph image) {
        for (int row = 0; row < image.rows; row++) {
            for (int left = 0, right = image.width - 1; left < right; left++, right--) {
                for (int channel = 0; channel < 4; channel++) {
                    int a = row * image.pitch + left * 4 + channel;
                    int b = row * image.pitch + right * 4 + channel;
                    byte swap = image.pixels[a];
                    image.pixels[a] = image.pixels[b];
                    image.pixels[b] = swap;
                }
            }
        }
    }

    private void sbixImage(int strike, int glyph, boolean metricsOnly, int glyphCount,
                           Glyph out) {
        long strikeOffset = data.getInt(table + 8 + 4 * strike) & 0xFFFFFFFFL;
        boolean flipped = false;
        for (int depth = 0; ; depth++) {
            if (glyph > glyphCount) {
                throw new BitmapError(Failure.INVALID_ARGUMENT);
            }
            if (strikeOffset >= imagesSize || imagesSize - strikeOffset < 4 + glyph * 4L + 8) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            int offsets = images + (int) strikeOffset + 4 + glyph * 4;
            long start = data.getInt(offsets) & 0xFFFFFFFFL;
            long end = data.getInt(offsets + 4) & 0xFFFFFFFFL;
            if (start == end) {
                throw new BitmapError(Failure.MISSING);
            }
            if (start > end || end - start < 8 || imagesSize - strikeOffset < end) {
                throw new BitmapError(Failure.INVALID_FORMAT);
            }
            int p = images + (int) (strikeOffset + start);
            int originX = data.getShort(p);
            int originY = data.getShort(p + 2);
            int type = data.getInt(p + 4);
            int length = (int) (end - start - 8);
            switch (type) {
                case SBIX_TAG_DUPE, SBIX_TAG_FLIP -> {
                    flipped ^= type == SBIX_TAG_FLIP;
                    if (depth >= 4) {
                        throw new BitmapError(Failure.INVALID_FORMAT);
                    }
                    glyph = data.getShort(p + 8) & 0xFFFF;
                    continue;
                }
                case SBIX_TAG_PNG -> {
                    byte[] bytes = new byte[length];
                    data.get(p + 8, bytes);
                    int[] size;
                    try {
                        size = Png.size(bytes, 0, length);
                    } catch (IllegalStateException broken) {
                        throw new BitmapError(Failure.INVALID_FORMAT);
                    }
                    out.width = size[0];
                    out.rows = size[1];
                    out.pixelMode = BGRA;
                    out.pitch = out.width * 4;
                    out.grays = 256;
                    if (!metricsOnly) {
                        out.pixels = new byte[out.rows * out.pitch];
                        try {
                            toBgra(Png.read(bytes, 0, length), out.pixels, out.pitch, 0, 0);
                        } catch (IllegalStateException broken) {
                            throw new BitmapError(Failure.INVALID_FORMAT);
                        }
                        if (flipped) {
                            mirror(out);
                        }
                    }
                }
                case SBIX_TAG_JPG, SBIX_TAG_TIFF, SBIX_TAG_RGBL ->
                        throw new BitmapError(Failure.UNKNOWN_FORMAT);
                default -> throw new BitmapError(Failure.UNIMPLEMENTED);
            }
            out.horiBearingX = originX;
            out.vertBearingX = originX;
            out.horiBearingY = originY + out.rows;
            out.vertBearingY = originY;
            return;
        }
    }

    // FT_Bitmap_Convert of premultiplied bgra to 8-bit gray by luminance
    public static byte[] gray(Glyph glyph) {
        byte[] out = new byte[glyph.width * glyph.rows];
        if (glyph.pixels == null) {
            return out;
        }
        for (int row = 0; row < glyph.rows; row++) {
            for (int column = 0; column < glyph.width; column++) {
                int at = row * glyph.pitch + column * 4;
                int alpha = glyph.pixels[at + 3] & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                long blue = glyph.pixels[at] & 0xFF;
                long green = glyph.pixels[at + 1] & 0xFF;
                long red = glyph.pixels[at + 2] & 0xFF;
                long luminance = (4731L * blue * blue + 46868L * green * green
                        + 13937L * red * red) >> 16;
                out[row * glyph.width + column] = (byte) (alpha - luminance / alpha);
            }
        }
        return out;
    }

    private int u8(int at) {
        return data.get(at) & 0xFF;
    }

    private int u16(int at) {
        return data.getShort(at) & 0xFFFF;
    }
}
