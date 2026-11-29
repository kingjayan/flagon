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

    private final ByteBuffer data;
    private final int glyf;
    private final int loca;
    private final int hmtx;
    private final int kern;
    private final int vmtx;
    private final int vMetricCount;
    private final long hmtxSize;
    private final long vmtxSize;
    private final boolean longLoca;
    private final Cff cff;
    private final int directory;
    private final long glyfLength;
    private final long numLocations;
    private final int[] hdmx;
    public final Strikes strikes;
    public final boolean scalable;
    public final boolean notdefOnly;
    public final boolean glyphNames;
    private final int maxpGlyphs;
    private final int post;
    private int[] postIndices;
    private String[] postNames;
    public final boolean tricky;
    public final int maxTwilightPoints;
    public final int maxStorage;
    public final int maxFunctionDefs;
    public final int maxInstructionDefs;
    public final int maxStackElements;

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

        int glyphs = maxp < 0 ? 0 : u16(maxp + 4);
        maxpGlyphs = glyphs;
        boolean profile = maxp >= 0 && data.getInt(maxp) >= 0x10000;
        maxTwilightPoints = profile ? Math.min(u16(maxp + 16), 0xFFFF - 4) : 0;
        maxStorage = profile ? u16(maxp + 18) : 0;
        maxFunctionDefs = profile ? Math.max(u16(maxp + 20), 64) : 0;
        maxInstructionDefs = profile ? u16(maxp + 22) : 0;
        maxStackElements = profile ? u16(maxp + 24) : 0;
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
        hMetricCount = hhea < 0 ? 0 : u16(hhea + 34);
        hmtxSize = hmtx < 0 ? 0 : Integer.toUnsignedLong(tableLength(base, "hmtx"));
        int vhea = appleSbit ? -1 : table(base, "vhea");
        int vertical = table(base, "vmtx");
        vmtx = vhea >= 0 && vertical >= 0 ? vertical : -1;
        vMetricCount = vmtx >= 0 ? u16(vhea + 34) : 0;
        vmtxSize = vmtx < 0 ? 0 : Integer.toUnsignedLong(tableLength(base, "vmtx"));
        advanceHeightMax = vmtx >= 0 ? u16(vhea + 10) : height;

        post = tableLength(base, "post") >= 32 ? table(base, "post") : -1;
        underlineThickness = post < 0 ? 0 : data.getShort(post + 10);
        underlinePosition = post < 0 ? 0 : data.getShort(post + 8);
        fixedPitch = post >= 0 && data.getInt(post + 12) != 0;

        directory = base;
        strikes = Strikes.find(data, wanted -> {
            int at = table(directory, wanted);
            return at < 0 ? null : new int[] {at, tableLength(directory, wanted)};
        }, unitsPerEm, new int[] {hheaAscender, hheaDescender, hheaGap,
            advanceWidthMax}, hasOs2 ? data.getShort(os2 + 2) : 0, hasOs2 || appleSbit);
        // sfnt_load_face's has_outline
        scalable = (glyf >= 0 || cff != null) && table(base, "CBLC") < 0
                && table(base, "CBDT") < 0 && !(tag == TRUE && hhea < 0);
        glyfLength = glyf < 0 ? 0 : Integer.toUnsignedLong(tableLength(base, "glyf"));
        boolean sbix = strikes != null && strikes.isSbix();
        long locations = 0;
        if (cff == null && (scalable || sbix)) {
            if (loca < 0) {
                if (glyfLength == 0) {
                    throw new UnsupportedOperationException("no glyf and no loca table");
                }
                throw new MissingTable("loca");
            }
            int shift = longLoca ? 2 : 1;
            long length = Math.min(Integer.toUnsignedLong(tableLength(base, "loca")),
                    0x10000L << shift);
            locations = length >> shift;
            if (locations < glyphs + 1L) {
                long wanted = (glyphs + 1L) << shift;
                if (wanted <= gapAfter(base, loca)) {
                    locations = glyphs + 1L;
                } else {
                    glyphs = locations > 0 ? (int) locations - 1 : 0;
                }
            }
        }
        numLocations = locations;
        glyphCount = glyphs;
        hdmx = hdmx(table(base, "hdmx"), tableLength(base, "hdmx"));
        notdefOnly = cff == null && strikes != null && locations > 0 && notdefOnly();

        int name = table(base, "name");
        family = name < 0 ? null : name(name, 1);
        style = name < 0 ? null : name(name, 2);
        charmaps = charmaps(table(base, "cmap"));
        tricky = cff == null && Tricky.check(family, data, directoryEntries(base));
        glyphNames = post >= 0 && data.getInt(post) != 0x00030000 || cff != null && cff.hasNames();
    }

    // bytes from a table to the next table or the end of the file
    private long gapAfter(int base, int at) {
        long distance = Long.MAX_VALUE;
        int tables = u16(base + 4);
        for (int table = 0; table < tables; table++) {
            long offset = Integer.toUnsignedLong(data.getInt(base + 12 + 16 * table + 8));
            long difference = offset - at;
            if (difference > 0 && difference < distance) {
                distance = difference;
            }
        }
        return distance == Long.MAX_VALUE ? data.limit() - at : distance;
    }

    private int[][] directoryEntries(int base) {
        int tables = u16(base + 4);
        int[][] out = new int[tables][];
        for (int table = 0; table < tables; table++) {
            int record = base + 12 + 16 * table;
            out[table] = new int[] {data.getInt(record), data.getInt(record + 8),
                data.getInt(record + 12)};
        }
        return out;
    }

    // tt_check_single_notdef: a strike font whose only outline is .notdef
    private boolean notdefOnly() {
        int count = 0;
        int only = 0;
        for (int glyph = 0; glyph < numLocations; glyph++) {
            if (location(glyph)[1] > 0) {
                count++;
                if (count > 1) {
                    return false;
                }
                only = glyph;
            }
        }
        if (count != 1) {
            return false;
        }
        if (only == 0) {
            return true;
        }
        // freetype reads the name into eight bytes
        String name = post >= 0 && data.getInt(post) != 0x00030000 ? glyphName(only) : null;
        return name != null && name.startsWith(".notdef");
    }

    // FT_Get_Glyph_Name: the name, or null when the glyph is out of range
    public String glyphName(int glyph) {
        if (cff != null && !cff.isCff2()) {
            String name = cff.glyphName(glyph);
            return name == null ? "" : name;
        }
        if (glyph < 0 || glyph >= maxpGlyphs) {
            return null;
        }
        int format = post < 0 ? 0 : data.getInt(post);
        if (format == 0x00020000 || format == 0x00025000) {
            if (postIndices == null) {
                loadPostNames(format);
            }
            if (glyph < postIndices.length) {
                int index = postIndices[glyph];
                return index < 258 ? GlyphNames.MACINTOSH[index] : postNames[index - 258];
            }
        } else if (format == 0x00010000 && maxpGlyphs == 258) {
            return GlyphNames.MACINTOSH[glyph];
        }
        return GlyphNames.MACINTOSH[0];
    }

    // FT_Get_Name_Index
    public int nameIndex(String name) {
        if (cff != null && !cff.isCff2()) {
            return cff.nameIndex(name);
        }
        for (int glyph = 0; glyph < glyphCount; glyph++) {
            if (name.equals(glyphName(glyph))) {
                return glyph;
            }
        }
        return 0;
    }

    // load_post_names; a broken table leaves every glyph .notdef
    private void loadPostNames(int format) {
        postIndices = new int[0];
        postNames = new String[0];
        long length = Integer.toUnsignedLong(tableLength(directory, "post"));
        if (length < 34) {
            return;
        }
        int count = u16(post + 32);
        if (count > maxpGlyphs || count == 0) {
            return;
        }
        long left = length - 34;
        int at = post + 34;
        if (format == 0x00020000) {
            if (count * 2L > left) {
                return;
            }
            int[] indices = new int[count];
            int highest = 0;
            for (int glyph = 0; glyph < count; glyph++) {
                indices[glyph] = u16(at + 2 * glyph);
                highest = Math.max(highest, indices[glyph]);
            }
            int names = highest > 257 ? highest - 257 : 0;
            String[] strings = new String[names];
            int cursor = at + 2 * count;
            int end = (int) (at + left);
            int name = 0;
            for (; cursor < end && name < names; name++) {
                int size = data.get(cursor) & 0xFF;
                int from = cursor + 1;
                int to = Math.min(from + size, end);
                StringBuilder text = new StringBuilder();
                for (int index = from; index < to && data.get(index) != 0; index++) {
                    text.append((char) (data.get(index) & 0xFF));
                }
                strings[name] = text.toString();
                cursor = from + size;
            }
            for (; name < names; name++) {
                strings[name] = "";
            }
            postIndices = indices;
            postNames = strings;
        } else {
            if (count > left || count > 258 + 128) {
                return;
            }
            int[] indices = new int[count];
            for (int glyph = 0; glyph < count; glyph++) {
                int index = glyph + data.get(at + glyph);
                indices[glyph] = index < 0 || index > 257 ? 0 : index;
            }
            postIndices = indices;
        }
    }

    // hdmx record offsets sorted by ppem, as tt_face_load_hdmx keeps them
    private int[] hdmx(int at, int size) {
        if (at < 0 || size < 8) {
            return new int[0];
        }
        int records = u16(at + 2);
        long recordSize = Integer.toUnsignedLong(data.getInt(at + 4));
        if (recordSize >= 0xFFFF0000L) {
            recordSize &= 0xFFFF;
        }
        if (records > 255 || records == 0 || recordSize != ((glyphCount + 2 + 3) & ~3)) {
            return new int[0];
        }
        int[] out = new int[records];
        int kept = 0;
        long cursor = at + 8L;
        for (; kept < records; kept++) {
            if (cursor + recordSize > at + (long) size) {
                break;
            }
            out[kept] = (int) cursor;
            cursor += recordSize;
        }
        Integer[] sorted = new Integer[kept];
        for (int index = 0; index < kept; index++) {
            sorted[index] = out[index];
        }
        Arrays.sort(sorted, (a, b) -> Integer.compare(data.get(a) & 0xFF, data.get(b) & 0xFF));
        int[] result = new int[kept];
        for (int index = 0; index < kept; index++) {
            result[index] = sorted[index];
        }
        return result;
    }

    // tt_face_get_device_metrics: the hdmx record offset for a ppem, or -1
    public int deviceWidths(int ppem) {
        int min = 0;
        int max = hdmx.length;
        while (min < max) {
            int mid = (min + max) >>> 1;
            int size = data.get(hdmx[mid]) & 0xFF;
            if (size > ppem) {
                max = mid;
            } else if (size < ppem) {
                min = mid + 1;
            } else {
                return hdmx[mid] + 2;
            }
        }
        return -1;
    }

    // tt_face_get_location: glyf offset and size, both zero when out of range
    public long[] location(int glyph) {
        long first = 0;
        long second = 0;
        if (glyph >= 0 && glyph < numLocations) {
            int step = longLoca ? 4 : 2;
            long end = loca + numLocations * step;
            long at = loca + (long) glyph * step;
            first = longLoca ? Integer.toUnsignedLong(data.getInt((int) at)) : 2L * u16((int) at);
            second = first;
            if (at + 2L * step <= end) {
                second = longLoca ? Integer.toUnsignedLong(data.getInt((int) at + 4))
                        : 2L * u16((int) at + 2);
            }
        }
        if (first > glyfLength) {
            return new long[] {0, 0};
        }
        if (second > glyfLength) {
            if (glyph == numLocations - 2) {
                second = glyfLength;
            } else {
                return new long[] {0, 0};
            }
        }
        return new long[] {first, second >= first ? second - first : glyfLength - first};
    }

    public int glyfStart() {
        return glyf;
    }

    public ByteBuffer data() {
        return data;
    }

    // a table's bytes, empty when absent
    public byte[] table(String tag) {
        int at = table(directory, tag);
        if (at < 0) {
            return new byte[0];
        }
        int size = tableLength(directory, tag);
        if (size < 0 || at + (long) size > data.limit()) {
            return new byte[0];
        }
        return bytes(at, size);
    }

    private byte[] bytes(int at, int size) {
        byte[] out = new byte[size];
        for (int index = 0; index < size; index++) {
            out[index] = data.get(at + index);
        }
        return out;
    }

    public int tableSize(String tag) {
        return table(directory, tag) < 0 ? 0 : tableLength(directory, tag);
    }

    public short[] cvt() {
        byte[] bytes = table("cvt ");
        short[] out = new short[bytes.length / 2];
        for (int index = 0; index < out.length; index++) {
            out[index] = (short) ((bytes[2 * index] & 0xFF) << 8 | bytes[2 * index + 1] & 0xFF);
        }
        return out;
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
        long[] at = location(glyph);
        return at[1] < 10 || glyf < 0 ? -1 : glyf + (int) at[0];
    }

    public int verticalAdvance(int glyph) {
        return metrics(true, glyph)[1];
    }

    public int topBearing(int glyph) {
        return metrics(true, glyph)[0];
    }

    public int verticalMetricCount() {
        return vMetricCount;
    }

    // tt_face_get_metrics: bearing and advance, zero past the table
    public int[] metrics(boolean vertical, int glyph) {
        int at = vertical ? vmtx : hmtx;
        int count = vertical ? vMetricCount : hMetricCount;
        if (at < 0 || count == 0) {
            return new int[2];
        }
        long end = at + (vertical ? vmtxSize : hmtxSize);
        if (glyph < count) {
            long record = at + 4L * glyph;
            if (record + 4 > end) {
                return new int[2];
            }
            return new int[] {data.getShort((int) record + 2), u16((int) record)};
        }
        long record = at + 4L * (count - 1);
        if (record + 2 > end) {
            return new int[2];
        }
        int advance = u16((int) record);
        record += 4 + 2L * (glyph - count);
        return new int[] {record + 2 > end ? 0 : data.getShort((int) record), advance};
    }

    public boolean hasKerning() {
        return kern >= 0;
    }

    public boolean hasHorizontalMetrics() {
        return hmtx >= 0;
    }

    public int advance(int glyph) {
        return metrics(false, glyph)[1];
    }

    public int leftBearing(int glyph) {
        return metrics(false, glyph)[0];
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
            if (glyph < 0 || glyph >= glyphCount) {
                throw new IllegalArgumentException("glyph " + glyph);
            }
            GlyfLoader loader = new GlyfLoader(this);
            loader.reset(true, false, false, 0x10000, 0x10000, null, false);
            int error = loader.load(glyph, 0, false);
            if (error != 0) {
                throw new IllegalStateException("glyf error " + error);
            }
            for (int point = 0, contour = 0; point < loader.points; point++) {
                outline.add(loader.x[point], loader.y[point], loader.tags[point]);
                if (contour < loader.contourCount && loader.contours[contour] == point) {
                    outline.close(point);
                    contour++;
                }
            }
            outline.overlap = loader.overlap;
        } else if (glyph < 0 || glyph >= Math.min(glyphCount, cff.glyphCount)) {
            throw new IllegalArgumentException("glyph " + glyph);
        } else {
            cff.outline(glyph, outline);
        }
        return outline;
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
