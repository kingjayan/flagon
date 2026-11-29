package dev.jayanpatel.flagon.lwjgl.internal;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// sfnt fonts with glyf, cff or cff2 outlines
// throws unsupported for other formats, illegal argument for a missing face
public final class TrueType {
    public static final byte CONIC = 0;
    public static final byte ON = 1;
    public static final byte CUBIC = 2;

    private static final int TTCF = 0x74746366;
    private static final int OTTO = 0x4F54544F;
    private static final int TRUE = 0x74727565;
    private static final int VERSION_1 = 0x00010000;

    private static final int ON_CURVE = 0x01;
    private static final int X_SHORT = 0x02;
    private static final int Y_SHORT = 0x04;
    private static final int REPEAT = 0x08;
    private static final int X_SAME = 0x10;
    private static final int Y_SAME = 0x20;
    private static final int OVERLAP_SIMPLE = 0x40;

    private static final int ARGS_ARE_WORDS = 0x0001;
    private static final int ARGS_ARE_XY = 0x0002;
    private static final int HAS_SCALE = 0x0008;
    private static final int MORE_COMPONENTS = 0x0020;
    private static final int HAS_XY_SCALE = 0x0040;
    private static final int HAS_TWO_BY_TWO = 0x0080;
    private static final int OVERLAP_COMPOUND = 0x0400;

    private static final int MAX_DEPTH = 8;

    private final ByteBuffer data;
    private final int glyf;
    private final int loca;
    private final int hmtx;
    private final int kern;
    private final int vmtx;
    private final int vMetricCount;
    private final boolean longLoca;
    private final Cff cff;
    public final Strikes strikes;
    public final boolean scalable;

    public final int faceCount;
    public final int glyphCount;
    public final int unitsPerEm;
    public final int headFlags;
    public final int macStyle;
    public final int xMin;
    public final int yMin;
    public final int xMax;
    public final int yMax;
    public final int ascender;
    public final int descender;
    public final int lineGap;
    public final int height;
    public final int hheaAscender;
    public final int hheaDescender;
    public final int advanceWidthMax;
    public final int advanceHeightMax;
    public final boolean hasOs2;
    public final int typoAscender;
    public final int typoDescender;
    public final int fsSelection;
    public final int hMetricCount;
    public final int underlinePosition;
    public final int underlineThickness;
    public final boolean fixedPitch;
    public final String family;
    public final String style;
    public final List<Charmap> charmaps;

    private TrueType(byte[] bytes, int faceIndex) {
        if (bytes.length < 12) {
            throw new UnsupportedOperationException("not a font");
        }
        data = ByteBuffer.wrap(bytes);
        int base = 0;
        int count = 1;
        if (data.getInt(0) == TTCF) {
            count = data.getInt(8);
            if (faceIndex >= count) {
                throw new IllegalArgumentException("face " + faceIndex + " of " + count);
            }
            base = data.getInt(12 + 4 * Math.max(faceIndex, 0));
        } else if (faceIndex > 0) {
            throw new IllegalArgumentException("face " + faceIndex + " of 1");
        }
        faceCount = count;
        int tag = data.getInt(base);
        if (tag != VERSION_1 && tag != TRUE && tag != OTTO) {
            throw new UnsupportedOperationException("not an sfnt font");
        }

        int head = table(base, "head");
        int hhea = table(base, "hhea");
        int maxp = table(base, "maxp");
        loca = table(base, "loca");
        glyf = table(base, "glyf");
        int compact = table(base, "CFF ");
        int compact2 = table(base, "CFF2");
        // apple sbit fonts carry bhed and no metrics headers
        int bhed = glyf < 0 && compact < 0 && compact2 < 0 ? table(base, "bhed") : -1;
        boolean appleSbit = bhed >= 0;
        if (appleSbit && table(base, "sbix") < 0) {
            head = bhed;
        }
        if (head < 0) {
            throw new UnsupportedOperationException("no head table");
        }
        if (!appleSbit && (hhea >= 0 || tag != TRUE)) {
            require(hhea, "hhea");
        }
        if (tag == OTTO) {
            require(Math.max(compact, compact2), "CFF ");
            cff = new Cff(data, Math.max(compact, compact2), compact < 0);
        } else {
            cff = null;
        }
        hmtx = hhea >= 0 && !appleSbit ? table(base, "hmtx") : -1;
        if (hhea >= 0 && !appleSbit) {
            require(hmtx, "hmtx");
        } else {
            hhea = -1;
        }
        int kerning = table(base, "kern");
        kern = kerning >= 0 && u16(kerning) == 0 ? kerning : -1;

        headFlags = u16(head + 16);
        unitsPerEm = u16(head + 18);
        xMin = data.getShort(head + 36);
        yMin = data.getShort(head + 38);
        xMax = data.getShort(head + 40);
        yMax = data.getShort(head + 42);
        macStyle = u16(head + 44);
        longLoca = data.getShort(head + 50) != 0;
        if (unitsPerEm < 16 || unitsPerEm > 16384) {
            throw new IllegalStateException("units per em " + unitsPerEm);
        }

        glyphCount = maxp < 0 ? 0 : u16(maxp + 4);
        int os2 = appleSbit ? -1 : table(base, "OS/2");
        hasOs2 = os2 >= 0 && u16(os2) != 0xFFFF;
        typoAscender = hasOs2 ? data.getShort(os2 + 68) : 0;
        typoDescender = hasOs2 ? data.getShort(os2 + 70) : 0;
        fsSelection = hasOs2 ? u16(os2 + 62) : 0;
        int rise = hhea < 0 ? 0 : data.getShort(hhea + 4);
        int fall = hhea < 0 ? 0 : data.getShort(hhea + 6);
        hheaAscender = rise;
        hheaDescender = fall;
        int gap = hhea < 0 ? 0 : data.getShort(hhea + 8);
        final int hheaGap = gap;
        boolean typo = hasOs2 && (fsSelection & 128) != 0;
        if (typo || rise == 0 && fall == 0 && hasOs2) {
            if (typo || typoAscender != 0 || typoDescender != 0) {
                rise = typoAscender;
                fall = typoDescender;
                gap = data.getShort(os2 + 72);
            } else {
                rise = u16(os2 + 74);
                fall = -u16(os2 + 76);
                gap = 0;
            }
        }
        ascender = rise;
        descender = fall;
        lineGap = gap;
        height = (short) (rise - fall + gap);
        advanceWidthMax = hhea < 0 ? 0 : u16(hhea + 10);
        hMetricCount = hhea < 0 ? 0 : Math.max(1, u16(hhea + 34));
        int vhea = appleSbit ? -1 : table(base, "vhea");
        int vertical = table(base, "vmtx");
        vMetricCount = vhea >= 0 && vertical >= 0 ? u16(vhea + 34) : 0;
        vmtx = vMetricCount > 0 ? vertical : -1;
        advanceHeightMax = vmtx >= 0 ? u16(vhea + 10) : height;

        int post = table(base, "post");
        underlineThickness = post < 0 ? 0 : data.getShort(post + 10);
        underlinePosition = post < 0 ? 0 : data.getShort(post + 8);
        fixedPitch = post >= 0 && data.getInt(post + 12) != 0;

        final int directory = base;
        strikes = Strikes.find(data, wanted -> {
            int at = table(directory, wanted);
            return at < 0 ? null : new int[] {at, tableLength(directory, wanted)};
        }, unitsPerEm, new int[] {hheaAscender, hheaDescender, hheaGap,
            advanceWidthMax}, hasOs2 ? data.getShort(os2 + 2) : 0, hasOs2 || appleSbit);
        scalable = cff != null || loca >= 0 && glyf >= 0;
        if (cff == null && loca < 0 && strikes == null) {
            require(loca, "loca");
        }

        int name = table(base, "name");
        family = name < 0 ? null : name(name, 1);
        style = name < 0 ? null : name(name, 2);
        charmaps = charmaps(table(base, "cmap"));
    }

    private static void require(int table, String tag) {
        if (table < 0) {
            throw new MissingTable(tag);
        }
    }

    public static TrueType parse(byte[] bytes, int faceIndex) {
        return new TrueType(bytes, faceIndex);
    }

    public boolean isCff() {
        return cff != null;
    }

    public boolean isCidKeyed() {
        return cff != null && cff.cidKeyed;
    }

    public boolean hasVertical() {
        return vmtx >= 0;
    }

    // the glyf header box, or zero for an empty glyph
    public int glyphXMin(int glyph) {
        int at = glyphAt(glyph);
        return at < 0 ? 0 : data.getShort(at + 2);
    }

    public int glyphYMin(int glyph) {
        int at = glyphAt(glyph);
        return at < 0 ? 0 : data.getShort(at + 4);
    }

    public int glyphContours(int glyph) {
        int at = glyphAt(glyph);
        return at < 0 ? 0 : data.getShort(at);
    }

    public int glyphYMax(int glyph) {
        int at = glyphAt(glyph);
        return at < 0 ? 0 : data.getShort(at + 8);
    }

    private int glyphAt(int glyph) {
        if (cff != null || loca < 0 || glyph < 0 || glyph >= glyphCount) {
            return -1;
        }
        int start = longLoca ? data.getInt(loca + 4 * glyph) : 2 * u16(loca + 2 * glyph);
        int end = longLoca ? data.getInt(loca + 4 * glyph + 4) : 2 * u16(loca + 2 * glyph + 2);
        return end <= start || glyf < 0 ? -1 : glyf + start;
    }

    public int verticalAdvance(int glyph) {
        return u16(vmtx + 4 * Math.min(glyph, vMetricCount - 1));
    }

    public int topBearing(int glyph) {
        if (glyph < vMetricCount) {
            return data.getShort(vmtx + 4 * glyph + 2);
        }
        return data.getShort(vmtx + 4 * vMetricCount + 2 * (glyph - vMetricCount));
    }

    public boolean hasKerning() {
        return kern >= 0;
    }

    public boolean hasHorizontalMetrics() {
        return hmtx >= 0;
    }

    public int advance(int glyph) {
        if (hmtx < 0) {
            return 0;
        }
        int metric = Math.min(glyph, hMetricCount - 1);
        return u16(hmtx + 4 * metric);
    }

    public int leftBearing(int glyph) {
        if (hmtx < 0) {
            return 0;
        }
        if (glyph < hMetricCount) {
            return data.getShort(hmtx + 4 * glyph + 2);
        }
        return data.getShort(hmtx + 4 * hMetricCount + 2 * (glyph - hMetricCount));
    }

    // horizontal format 0 pairs, summed across subtables
    public int kerning(int left, int right) {
        if (kern < 0) {
            return 0;
        }
        int tables = u16(kern + 2);
        int at = kern + 4;
        int sum = 0;
        int pair = (left << 16) | right;
        for (int table = 0; table < tables; table++) {
            int length = u16(at + 2);
            int coverage = u16(at + 4);
            if ((coverage & 0xFF07) == 0x0001) {
                int pairs = u16(at + 6);
                int low = 0;
                int high = pairs - 1;
                while (low <= high) {
                    int middle = (low + high) >>> 1;
                    int entry = at + 14 + 6 * middle;
                    int key = data.getInt(entry);
                    if (Integer.compareUnsigned(key, pair) < 0) {
                        low = middle + 1;
                    } else if (Integer.compareUnsigned(key, pair) > 0) {
                        high = middle - 1;
                    } else {
                        sum += data.getShort(entry + 4);
                        break;
                    }
                }
            }
            at += length;
        }
        return sum;
    }

    public Outline outline(int glyph) {
        Outline outline = new Outline();
        if (cff == null) {
            append(outline, glyph, 0);
        } else if (glyph < 0 || glyph >= Math.min(glyphCount, cff.glyphCount)) {
            throw new IllegalArgumentException("glyph " + glyph);
        } else {
            cff.outline(glyph, outline);
        }
        return outline;
    }

    private void append(Outline outline, int glyph, int depth) {
        if (glyph < 0 || glyph >= glyphCount) {
            throw new IllegalArgumentException("glyph " + glyph);
        }
        int at = glyphAt(glyph);
        if (at < 0) {
            return;
        }
        int contours = data.getShort(at);
        if (contours >= 0) {
            simple(outline, at, contours);
        } else if (depth < MAX_DEPTH) {
            composite(outline, at + 10, depth);
        }
    }

    private void simple(Outline outline, int at, int contours) {
        int[] ends = new int[contours];
        for (int contour = 0; contour < contours; contour++) {
            ends[contour] = u16(at + 10 + 2 * contour);
        }
        int points = contours == 0 ? 0 : ends[contours - 1] + 1;
        int cursor = at + 10 + 2 * contours;
        cursor += 2 + u16(cursor);

        int[] flags = new int[points];
        for (int point = 0; point < points; ) {
            int flag = data.get(cursor++) & 0xFF;
            flags[point++] = flag;
            if ((flag & REPEAT) != 0) {
                int repeats = data.get(cursor++) & 0xFF;
                for (int copy = 0; copy < repeats && point < points; copy++) {
                    flags[point++] = flag;
                }
            }
        }
        int[] xs = new int[points];
        int[] ys = new int[points];
        cursor = coordinates(flags, xs, cursor, X_SHORT, X_SAME);
        coordinates(flags, ys, cursor, Y_SHORT, Y_SAME);

        int first = outline.size;
        if (first == 0 && points > 0 && (flags[0] & OVERLAP_SIMPLE) != 0) {
            outline.overlap = true;
        }
        for (int point = 0; point < points; point++) {
            outline.add(xs[point], ys[point], (flags[point] & ON_CURVE) != 0 ? ON : CONIC);
        }
        for (int end : ends) {
            outline.close(first + end);
        }
    }

    private int coordinates(int[] flags, int[] values, int cursor, int shortBit, int sameBit) {
        int value = 0;
        for (int point = 0; point < flags.length; point++) {
            int flag = flags[point];
            if ((flag & shortBit) != 0) {
                int delta = data.get(cursor++) & 0xFF;
                value += (flag & sameBit) != 0 ? delta : -delta;
            } else if ((flag & sameBit) == 0) {
                value += data.getShort(cursor);
                cursor += 2;
            }
            values[point] = value;
        }
        return cursor;
    }

    private void composite(Outline outline, int at, int depth) {
        int flags;
        boolean leading = true;
        do {
            flags = u16(at);
            if (leading && depth == 0 && (flags & OVERLAP_COMPOUND) != 0) {
                outline.overlap = true;
            }
            leading = false;
            int glyph = u16(at + 2);
            at += 4;
            int first;
            int second;
            if ((flags & ARGS_ARE_WORDS) != 0) {
                first = (flags & ARGS_ARE_XY) != 0 ? data.getShort(at) : u16(at);
                second = (flags & ARGS_ARE_XY) != 0 ? data.getShort(at + 2) : u16(at + 2);
                at += 4;
            } else {
                first = (flags & ARGS_ARE_XY) != 0 ? data.get(at) : data.get(at) & 0xFF;
                second = (flags & ARGS_ARE_XY) != 0 ? data.get(at + 1) : data.get(at + 1) & 0xFF;
                at += 2;
            }
            float xx = 1;
            float xy = 0;
            float yx = 0;
            float yy = 1;
            if ((flags & HAS_SCALE) != 0) {
                xx = f2dot14(at);
                yy = xx;
                at += 2;
            } else if ((flags & HAS_XY_SCALE) != 0) {
                xx = f2dot14(at);
                yy = f2dot14(at + 2);
                at += 4;
            } else if ((flags & HAS_TWO_BY_TWO) != 0) {
                xx = f2dot14(at);
                yx = f2dot14(at + 2);
                xy = f2dot14(at + 4);
                yy = f2dot14(at + 6);
                at += 8;
            }

            Outline part = new Outline();
            append(part, glyph, depth + 1);
            float dx;
            float dy;
            if ((flags & ARGS_ARE_XY) != 0) {
                dx = first;
                dy = second;
            } else {
                if (first >= outline.size || second >= part.size) {
                    throw new IllegalArgumentException("anchor point out of range");
                }
                float anchorX = part.x[second] * xx + part.y[second] * xy;
                float anchorY = part.x[second] * yx + part.y[second] * yy;
                dx = outline.x[first] - anchorX;
                dy = outline.y[first] - anchorY;
            }
            int offset = outline.size;
            for (int point = 0; point < part.size; point++) {
                float x = part.x[point];
                float y = part.y[point];
                outline.add(x * xx + y * xy + dx, x * yx + y * yy + dy, part.tags[point]);
            }
            for (int contour = 0; contour < part.contours; contour++) {
                outline.close(offset + part.ends[contour]);
            }
        } while ((flags & MORE_COMPONENTS) != 0);
    }

    private float f2dot14(int at) {
        return data.getShort(at) / 16384f;
    }

    private int tableLength(int base, String tag) {
        int wanted = tag.charAt(0) << 24 | tag.charAt(1) << 16 | tag.charAt(2) << 8 | tag.charAt(3);
        int tables = u16(base + 4);
        for (int table = 0; table < tables; table++) {
            int record = base + 12 + 16 * table;
            if (data.getInt(record) == wanted) {
                return data.getInt(record + 12);
            }
        }
        return 0;
    }

    private int table(int base, String tag) {
        int wanted = tag.charAt(0) << 24 | tag.charAt(1) << 16 | tag.charAt(2) << 8 | tag.charAt(3);
        int tables = u16(base + 4);
        for (int table = 0; table < tables; table++) {
            int record = base + 12 + 16 * table;
            if (data.getInt(record) == wanted) {
                return data.getInt(record + 8);
            }
        }
        return -1;
    }

    // windows unicode first, then mac roman
    private String name(int table, int id) {
        int count = u16(table + 2);
        int strings = table + u16(table + 4);
        String mac = null;
        for (int record = 0; record < count; record++) {
            int at = table + 6 + 12 * record;
            int platform = u16(at);
            int encoding = u16(at + 2);
            if (u16(at + 6) != id) {
                continue;
            }
            int length = u16(at + 8);
            int offset = strings + u16(at + 10);
            byte[] bytes = new byte[length];
            for (int index = 0; index < length; index++) {
                bytes[index] = data.get(offset + index);
            }
            if (platform == 3 || platform == 0) {
                return new String(bytes, StandardCharsets.UTF_16BE);
            }
            if (platform == 1 && encoding == 0 && mac == null) {
                mac = new String(bytes, StandardCharsets.ISO_8859_1);
            }
        }
        return mac;
    }

    private List<Charmap> charmaps(int cmap) {
        List<Charmap> found = new ArrayList<>();
        if (cmap < 0) {
            return found;
        }
        int count = u16(cmap + 2);
        for (int record = 0; record < count; record++) {
            int at = cmap + 4 + 8 * record;
            int table = cmap + data.getInt(at + 4);
            Charmap charmap = charmap(u16(at), u16(at + 2), table);
            if (charmap != null) {
                found.add(charmap);
            }
        }
        return found;
    }

    private Charmap charmap(int platform, int encoding, int at) {
        int format = u16(at);
        Ranges ranges = new Ranges();
        switch (format) {
            case 0 -> {
                for (int code = 0; code < 256; code++) {
                    ranges.add(code, code, (data.get(at + 6 + code) & 0xFF) - code);
                }
            }
            case 4 -> {
                int segments = u16(at + 6) / 2;
                int ends = at + 14;
                int starts = ends + 2 * segments + 2;
                int deltas = starts + 2 * segments;
                int offsets = deltas + 2 * segments;
                for (int segment = 0; segment < segments; segment++) {
                    int end = u16(ends + 2 * segment);
                    int start = u16(starts + 2 * segment);
                    int delta = data.getShort(deltas + 2 * segment);
                    int offset = u16(offsets + 2 * segment);
                    if (start > end || start == 0xFFFF) {
                        continue;
                    }
                    if (offset == 0) {
                        ranges.addWrapped(start, end, delta);
                        continue;
                    }
                    for (int code = start; code <= end; code++) {
                        int glyph = u16(offsets + 2 * segment + offset + 2 * (code - start));
                        if (glyph != 0) {
                            glyph = (glyph + delta) & 0xFFFF;
                        }
                        ranges.add(code, code, glyph - code);
                    }
                }
            }
            case 6 -> {
                int first = u16(at + 6);
                int entries = u16(at + 8);
                for (int entry = 0; entry < entries; entry++) {
                    int code = first + entry;
                    ranges.add(code, code, u16(at + 10 + 2 * entry) - code);
                }
            }
            case 12 -> {
                int groups = data.getInt(at + 12);
                for (int group = 0; group < groups; group++) {
                    int entry = at + 16 + 12 * group;
                    long first = data.getInt(entry) & 0xFFFFFFFFL;
                    ranges.add(first, data.getInt(entry + 4) & 0xFFFFFFFFL,
                            (data.getInt(entry + 8) & 0xFFFFFFFFL) - first);
                }
            }
            default -> {
                return null;
            }
        }
        return new Charmap(platform, encoding, format, Charmap.FROM_PLATFORM, ranges.sorted(),
                glyphCount);
    }

    private int u16(int at) {
        return data.getShort(at) & 0xFFFF;
    }

    public static final class MissingTable extends IllegalStateException {
        public final String tag;

        MissingTable(String tag) {
            super("no " + tag + " table");
            this.tag = tag;
        }
    }

    public static final class Outline {
        public float[] x = new float[16];
        public float[] y = new float[16];
        public byte[] tags = new byte[16];
        public int[] ends = new int[4];
        public int size;
        public int contours;
        public boolean overlap;

        void add(float px, float py, byte tag) {
            if (size == x.length) {
                x = Arrays.copyOf(x, size * 2);
                y = Arrays.copyOf(y, size * 2);
                tags = Arrays.copyOf(tags, size * 2);
            }
            x[size] = px;
            y[size] = py;
            tags[size] = tag;
            size++;
        }

        void close(int end) {
            if (contours == ends.length) {
                ends = Arrays.copyOf(ends, contours * 2);
            }
            ends[contours++] = end;
        }
    }

    public static final class Charmap {
        public static final int FROM_PLATFORM = 0;
        public static final int UNICODE = 1;
        public static final int NONE = 2;
        public static final int ADOBE_STANDARD = 3;

        public final int platform;
        public final int encoding;
        public final int format;
        public final int kind;
        private final long[] ranges;
        private final int glyphCount;

        private Charmap(int platform, int encoding, int format, int kind, long[] ranges,
                        int glyphCount) {
            this.platform = platform;
            this.encoding = encoding;
            this.format = format;
            this.kind = kind;
            this.ranges = ranges;
            this.glyphCount = glyphCount;
        }

        // a map built from code and glyph pairs, for fonts without cmap tables
        public static Charmap of(int platform, int encoding, int kind, long[] codes,
                                 int[] glyphs, int glyphCount) {
            Ranges ranges = new Ranges();
            for (int at = 0; at < codes.length; at++) {
                ranges.add(codes[at], codes[at], glyphs[at] - codes[at]);
            }
            return new Charmap(platform, encoding, -1, kind, ranges.sorted(), glyphCount);
        }

        public int glyph(long code) {
            int low = 0;
            int high = ranges.length / Ranges.WIDTH - 1;
            while (low <= high) {
                int middle = (low + high) >>> 1;
                if (code < ranges[Ranges.WIDTH * middle]) {
                    high = middle - 1;
                } else if (code > ranges[Ranges.WIDTH * middle + 1]) {
                    low = middle + 1;
                } else {
                    return glyphAt(middle, code);
                }
            }
            return 0;
        }

        // the first code after this one with a glyph, or -1
        public long next(long after) {
            for (int range = 0; range < ranges.length / Ranges.WIDTH; range++) {
                long end = ranges[Ranges.WIDTH * range + 1];
                if (end <= after) {
                    continue;
                }
                for (long code = Math.max(after + 1, ranges[Ranges.WIDTH * range]); code <= end;
                     code++) {
                    if (glyphAt(range, code) != 0) {
                        return code;
                    }
                }
            }
            return -1;
        }

        private int glyphAt(int range, long code) {
            long glyph = code + ranges[Ranges.WIDTH * range + 2];
            if (ranges[Ranges.WIDTH * range + 3] != 0) {
                glyph &= 0xFFFF;
            }
            return glyph < 0 || glyph >= glyphCount ? 0 : (int) glyph;
        }
    }

    // start, end, delta, and whether the delta wraps at 65536 as format 4 does
    private static final class Ranges {
        static final int WIDTH = 4;

        private long[] values = new long[WIDTH * 16];
        private int size;

        void add(long start, long end, long delta) {
            put(start, end, delta, 0);
        }

        void addWrapped(long start, long end, long delta) {
            put(start, end, delta, 1);
        }

        private void put(long start, long end, long delta, long wraps) {
            if (size + WIDTH > values.length) {
                values = Arrays.copyOf(values, values.length * 2);
            }
            values[size++] = start & 0xFFFFFFFFL;
            values[size++] = end & 0xFFFFFFFFL;
            values[size++] = delta;
            values[size++] = wraps;
        }

        long[] sorted() {
            int count = size / WIDTH;
            Integer[] order = new Integer[count];
            for (int range = 0; range < count; range++) {
                order[range] = range;
            }
            Arrays.sort(order, (a, b) -> Long.compare(values[WIDTH * a], values[WIDTH * b]));
            long[] sorted = new long[size];
            for (int range = 0; range < count; range++) {
                System.arraycopy(values, WIDTH * order[range], sorted, WIDTH * range, WIDTH);
            }
            return sorted;
        }
    }
}
