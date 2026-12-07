package dev.jayanpatel.flagon.lwjgl.internal;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

// bdf and pcf bitmap fonts, gzipped or not, with the face freetype's drivers build
public final class BitmapFont {
    public static final int ATOM = 1;
    public static final int INTEGER = 2;
    public static final int CARDINAL = 3;
    public static final int ITALIC = 1;
    public static final int BOLD = 2;

    // bdf property formats freetype knows; others are atoms
    private static final Map<String, Integer> KNOWN = new HashMap<>();

    static {
        for (String name : List.of("ADD_STYLE_NAME", "CHARSET_ENCODING", "CHARSET_REGISTRY",
                "COPYRIGHT", "FACE_NAME", "FAMILY_NAME", "FONT", "FONTNAME_REGISTRY", "FOUNDRY",
                "FULL_NAME", "NOTICE", "SETWIDTH_NAME", "SLANT", "SPACING", "WEIGHT_NAME",
                "_MULE_BASELINE_OFFSET", "_MULE_RELATIVE_COMPOSE", "CHARSET_COLLECTIONS",
                "FONT_TYPE", "RASTERIZER_NAME", "RASTERIZER_VERSION")) {
            KNOWN.put(name, ATOM);
        }
        for (String name : List.of("AVERAGE_WIDTH", "AVG_CAPITAL_WIDTH", "AVG_LOWERCASE_WIDTH",
                "CAP_HEIGHT", "DESTINATION", "END_SPACE", "FIGURE_WIDTH", "FONT_ASCENT",
                "FONT_DESCENT", "ITALIC_ANGLE", "MAX_SPACE", "MIN_SPACE", "NORM_SPACE",
                "PIXEL_SIZE", "POINT_SIZE", "QUAD_WIDTH", "RAW_ASCENT", "RAW_DESCENT",
                "RELATIVE_SETWIDTH", "RELATIVE_WEIGHT", "SMALL_CAP_SIZE", "STRIKEOUT_ASCENT",
                "STRIKEOUT_DESCENT", "SUBSCRIPT_SIZE", "SUBSCRIPT_X", "SUBSCRIPT_Y",
                "SUPERSCRIPT_SIZE", "SUPERSCRIPT_X", "SUPERSCRIPT_Y", "UNDERLINE_POSITION",
                "UNDERLINE_THICKNESS", "X_HEIGHT", "_MULE_DEFAULT_ASCENT",
                "_MULE_DEFAULT_DESCENT", "AXIS_LIMITS", "AXIS_NAMES", "AXIS_TYPES")) {
            KNOWN.put(name, INTEGER);
        }
        for (String name : List.of("DEFAULT_CHAR", "RESOLUTION", "RESOLUTION_X",
                "RESOLUTION_Y", "WEIGHT")) {
            KNOWN.put(name, CARDINAL);
        }
    }

    public static final class Property {
        public final int type;
        public final String atom;
        public final long value;

        Property(int type, String atom, long value) {
            this.type = type;
            this.atom = atom;
            this.value = value;
        }
    }

    public String family;
    public String style;
    public int styleFlags;
    public boolean fixedWidth;
    public int glyphCount;
    public final Strikes.Size size = new Strikes.Size();
    public int verticalAdvance;
    public TrueType.Charmap charmap;
    public String charsetRegistry;
    public String charsetEncoding;
    public final Map<String, Property> properties = new HashMap<>();
    public int pixelMode = Strikes.MONO;
    public int grays;
    public int[] left = new int[0];
    public int[] top = new int[0];
    public int[] width = new int[0];
    public int[] rows = new int[0];
    public int[] pitch = new int[0];
    public int[] advance = new int[0];
    public byte[][] bitmaps = new byte[0][];

    // freetype's driver name
    public final String format;

    private BitmapFont(String format) {
        this.format = format;
    }

    // unsupported for any other format
    public static BitmapFont parse(byte[] bytes) {
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0x1F && (bytes[1] & 0xFF) == 0x8B) {
            bytes = gunzip(bytes);
        }
        if (bytes.length >= 4 && bytes[0] == 1 && bytes[1] == 'f' && bytes[2] == 'c'
                && bytes[3] == 'p') {
            return new Pcf(bytes).font;
        }
        if (bytes.length >= 9 && new String(bytes, 0, 9, StandardCharsets.ISO_8859_1)
                .equals("STARTFONT")) {
            return new Bdf(bytes).font;
        }
        throw new UnsupportedOperationException("not a bitmap font");
    }

    private static byte[] gunzip(byte[] bytes) {
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int count; (count = in.read(buffer)) > 0; ) {
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        } catch (IOException broken) {
            throw new UnsupportedOperationException("bad gzip stream", broken);
        }
    }

    public Strikes.Glyph glyph(int index) {
        Strikes.Glyph glyph = new Strikes.Glyph();
        glyph.width = width[index];
        glyph.rows = rows[index];
        glyph.pitch = pitch[index];
        glyph.pixelMode = pixelMode;
        glyph.grays = grays;
        glyph.pixels = bitmaps[index];
        glyph.horiBearingX = left[index];
        glyph.horiBearingY = top[index];
        glyph.horiAdvance = advance[index];
        return glyph;
    }

    private Property property(String name) {
        return properties.get(name);
    }

    private String atom(String name) {
        Property property = property(name);
        return property != null && property.type == ATOM ? property.atom : null;
    }

    // the bitmap size from the properties, as both drivers derive it
    private void sizeFrom(int height, long pointSize, long resolutionX, long resolutionY) {
        size.height = (short) Math.max(-0x7FFF, Math.min(0x7FFF, height));
        Property average = property("AVERAGE_WIDTH");
        if (average != null) {
            size.width = average.value > 0x7FFFL * 10 - 5 || average.value < -(0x7FFFL * 10 - 5)
                    ? 0x7FFF : Math.abs((short) ((average.value + 5) / 10));
        } else {
            size.width = (size.height * 2 + 1) / 3;
        }
        Property points = property("POINT_SIZE");
        if (points != null) {
            size.size = points.value > 0x504C2L || points.value < -0x504C2L ? 0x7FFF
                    : Fixed.mulDiv(Math.abs(points.value), 64 * 7200, 72270L);
        } else if (pointSize != 0) {
            size.size = pointSize > 0x7FFF ? 0x7FFF : pointSize << 6;
        } else {
            size.size = size.width * 64L;
        }
        Property pixels = property("PIXEL_SIZE");
        if (pixels != null) {
            size.yPpem = pixels.value > 0x7FFF || pixels.value < -0x7FFF ? 0x7FFFL << 6
                    : (long) Math.abs((short) pixels.value) << 6;
        }
        int horizontal = resolution("RESOLUTION_X", resolutionX);
        int vertical = resolution("RESOLUTION_Y", resolutionY);
        if (size.yPpem == 0) {
            size.yPpem = size.size;
            if (vertical != 0) {
                size.yPpem = Fixed.mulDiv(size.yPpem, vertical, 72);
            }
        }
        size.xPpem = horizontal != 0 && vertical != 0
                ? Fixed.mulDiv(size.yPpem, horizontal, vertical) : size.yPpem;
        size.xScale = Fixed.ONE;
        size.yScale = Fixed.ONE;
        size.lineHeight = (long) size.height << 6;
    }

    private int resolution(String name, long fallback) {
        Property property = property(name);
        long value = property != null ? property.value : fallback;
        if (value == 0) {
            return 0;
        }
        return value > 0x7FFF || value < -0x7FFF ? 0x7FFF : Math.abs((short) value);
    }

    // bdf_interpret_style and pcf_interpret_style
    private void interpretStyle() {
        String[] parts = new String[4];
        String slant = atom("SLANT");
        if (slant != null && !slant.isEmpty() && "OoIi".indexOf(slant.charAt(0)) >= 0) {
            styleFlags |= ITALIC;
            parts[2] = slant.charAt(0) == 'O' || slant.charAt(0) == 'o' ? "Oblique" : "Italic";
        }
        String weight = atom("WEIGHT_NAME");
        if (weight != null && !weight.isEmpty() && (weight.charAt(0) == 'B'
                || weight.charAt(0) == 'b')) {
            styleFlags |= BOLD;
            parts[1] = "Bold";
        }
        String setWidth = atom("SETWIDTH_NAME");
        if (setWidth != null && !setWidth.isEmpty() && setWidth.charAt(0) != 'N'
                && setWidth.charAt(0) != 'n') {
            parts[3] = setWidth.replace(' ', '-');
        }
        String added = atom("ADD_STYLE_NAME");
        if (added != null && !added.isEmpty() && added.charAt(0) != 'N'
                && added.charAt(0) != 'n') {
            parts[0] = added.replace(' ', '-');
        }
        StringBuilder name = new StringBuilder();
        for (String part : parts) {
            if (part != null) {
                if (name.length() > 0) {
                    name.append(' ');
                }
                name.append(part);
            }
        }
        style = name.length() == 0 ? "Regular" : name.toString();
    }

    // one charmap; unicode for iso10646, iso8859-1 and iso646.1991-irv
    private void charmapFrom(long[] codes, int[] glyphs, boolean adobeFallback) {
        charsetRegistry = atom("CHARSET_REGISTRY");
        charsetEncoding = atom("CHARSET_ENCODING");
        int platform;
        int encoding;
        int kind;
        if (charsetRegistry != null && charsetEncoding != null) {
            String registry = charsetRegistry;
            boolean unicode = false;
            if (registry.length() >= 3 && registry.substring(0, 3).equalsIgnoreCase("iso")) {
                String rest = registry.substring(3);
                unicode = rest.equals("10646") || rest.equals("8859") && charsetEncoding.equals("1")
                        || rest.equals("646.1991") && charsetEncoding.equals("IRV");
            }
            platform = unicode ? 3 : 0;
            encoding = unicode ? 1 : 0;
            kind = unicode ? TrueType.Charmap.UNICODE : TrueType.Charmap.NONE;
        } else if (adobeFallback) {
            platform = 7;
            encoding = 0;
            kind = TrueType.Charmap.ADOBE_STANDARD;
        } else {
            return;
        }
        charmap = TrueType.Charmap.of(platform, encoding, kind, codes, glyphs, glyphCount);
    }

    private static final class Bdf {
        final BitmapFont font = new BitmapFont("BDF");
        private final String[] lines;
        private int line;

        Bdf(byte[] bytes) {
            lines = new String(bytes, StandardCharsets.ISO_8859_1).split("\r\n|\r|\n");
            int bpp = 1;
            long pointSize = 0;
            long resolutionX = 0;
            long resolutionY = 0;
            int[] box = new int[4];
            int count = 0;
            List<int[]> metrics = new ArrayList<>();
            List<byte[]> images = new ArrayList<>();
            List<Long> encodings = new ArrayList<>();
            int maxAscent = Integer.MIN_VALUE;
            int maxDescent = Integer.MIN_VALUE;
            int maxRight = Integer.MIN_VALUE;
            int minLeft = Integer.MAX_VALUE;
            boolean any = false;
            for (; line < lines.length; line++) {
                String[] fields = lines[line].trim().split(" +");
                switch (fields[0]) {
                    case "SIZE" -> {
                        pointSize = Long.parseLong(fields[1]);
                        resolutionX = Long.parseLong(fields[2]);
                        resolutionY = Long.parseLong(fields[3]);
                        if (fields.length == 5) {
                            int wanted = Integer.parseInt(fields[4]);
                            bpp = wanted > 4 ? 8 : wanted > 2 ? 4 : wanted > 1 ? 2 : 1;
                        }
                    }
                    case "FONTBOUNDINGBOX" -> {
                        for (int at = 0; at < 4; at++) {
                            box[at] = Integer.parseInt(fields[at + 1]);
                        }
                    }
                    case "STARTPROPERTIES" -> properties();
                    case "CHARS" -> count = Integer.parseInt(fields[1]);
                    case "STARTCHAR" -> {
                        long encoding = -1;
                        int advance = -1;
                        int[] bbx = null;
                        byte[] image = new byte[0];
                        for (line++; line < lines.length; line++) {
                            String[] parts = lines[line].trim().split(" +");
                            if (parts[0].equals("ENCODING")) {
                                encoding = Long.parseLong(parts[1]);
                                if (encoding == -1 && parts.length > 2) {
                                    encoding = Long.parseLong(parts[2]);
                                }
                                if (encoding < -1 || encoding >= 0x110000L) {
                                    encoding = -1;
                                }
                            } else if (parts[0].equals("DWIDTH")) {
                                advance = Integer.parseInt(parts[1]);
                            } else if (parts[0].equals("BBX")) {
                                bbx = new int[] {Integer.parseInt(parts[1]),
                                    Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                                    Integer.parseInt(parts[4])};
                            } else if (parts[0].equals("BITMAP")) {
                                image = bitmap(bbx, bpp);
                            } else if (parts[0].equals("ENDCHAR")) {
                                break;
                            }
                        }
                        if (bbx == null) {
                            throw new IllegalStateException("bdf glyph without bbx");
                        }
                        int glyphAscent = bbx[1] + bbx[3];
                        maxAscent = Math.max(maxAscent, glyphAscent);
                        maxDescent = Math.max(maxDescent, -bbx[3]);
                        maxRight = Math.max(maxRight, bbx[0] + bbx[2]);
                        minLeft = Math.min(minLeft, bbx[2]);
                        any = true;
                        if (encoding >= 0) {
                            encodings.add(encoding);
                            metrics.add(new int[] {bbx[0], bbx[1], bbx[2], glyphAscent,
                                advance < 0 ? bbx[0] : advance, (bbx[0] * bpp + 7) / 8});
                            images.add(image);
                        }
                    }
                    default -> {
                    }
                }
            }
            Property ascentProperty = font.property("FONT_ASCENT");
            Property descentProperty = font.property("FONT_DESCENT");
            Property defaultProperty = font.property("DEFAULT_CHAR");
            int ascent = ascentProperty != null ? (int) ascentProperty.value : box[1] + box[3];
            int descent = descentProperty != null ? (int) descentProperty.value : -box[3];
            long defaultChar = defaultProperty != null ? defaultProperty.value : -1;
            int boxWidth = box[0];
            int boxHeight = box[1];
            if (any) {
                boxWidth = maxRight - minLeft;
                boxHeight = maxAscent + maxDescent;
            }

            Integer[] order = new Integer[encodings.size()];
            for (int at = 0; at < order.length; at++) {
                order[at] = at;
            }
            Arrays.sort(order, (a, b) -> Long.compare(encodings.get(a), encodings.get(b)));
            int slots = Math.max(count, order.length);
            if (count == 0) {
                slots = Math.max(64, order.length);
            }
            font.glyphCount = slots + 1;
            int defaultGlyph = 0;
            long[] codes = new long[order.length];
            int[] glyphs = new int[order.length];
            font.allocate(slots + 1);
            for (int at = 0; at < order.length; at++) {
                int source = order[at];
                long code = encodings.get(source);
                if (code == defaultChar) {
                    defaultGlyph = at;
                }
                codes[at] = code;
                glyphs[at] = at + 1;
                font.store(at + 1, metrics.get(source), images.get(source));
            }
            if (order.length > 0) {
                font.store(0, metrics.get(order[defaultGlyph]), images.get(order[defaultGlyph]));
            }
            font.pixelMode = switch (bpp) {
                case 2 -> Strikes.GRAY2;
                case 4 -> Strikes.GRAY4;
                case 8 -> Strikes.GRAY;
                default -> Strikes.MONO;
            };
            font.grays = bpp == 8 ? 256 : 0;
            String spacing = font.atom("SPACING");
            font.fixedWidth = spacing != null && !spacing.isEmpty()
                    && "MmCc".indexOf(spacing.charAt(0)) >= 0;
            font.family = font.atom("FAMILY_NAME");
            font.interpretStyle();
            int clampedAscent = Math.max(-0x7FFF, Math.min(0x7FFF, ascent));
            int clampedDescent = Math.max(-0x7FFF, Math.min(0x7FFF, descent));
            font.sizeFrom(clampedAscent + clampedDescent, pointSize, resolutionX, resolutionY);
            font.size.ascender = clampedAscent * 64L;
            font.size.descender = -clampedDescent * 64L;
            font.size.maxAdvance = boxWidth * 64L;
            font.verticalAdvance = boxHeight;
            font.charmapFrom(codes, glyphs, true);
        }

        private void properties() {
            for (line++; line < lines.length; line++) {
                String text = lines[line].trim();
                if (text.startsWith("ENDPROPERTIES")) {
                    return;
                }
                int space = text.indexOf(' ');
                String name = space < 0 ? text : text.substring(0, space);
                String value = space < 0 ? "" : text.substring(space + 1).trim();
                int type = KNOWN.getOrDefault(name, ATOM);
                if (type == ATOM) {
                    if (value.startsWith("\"")) {
                        value = value.substring(1, value.endsWith("\"") && value.length() > 1
                                ? value.length() - 1 : value.length()).replace("\"\"", "\"");
                    }
                    font.properties.put(name, new Property(ATOM, value, 0));
                } else {
                    long number = number(value);
                    font.properties.put(name, new Property(type, null, number));
                }
            }
        }

        private static long number(String text) {
            int end = 0;
            while (end < text.length() && (Character.isDigit(text.charAt(end))
                    || end == 0 && (text.charAt(0) == '-' || text.charAt(0) == '+'))) {
                end++;
            }
            try {
                return end == 0 ? 0 : Long.parseLong(text.substring(0, end));
            } catch (NumberFormatException broken) {
                return 0;
            }
        }

        private byte[] bitmap(int[] bbx, int bpp) {
            if (bbx == null) {
                throw new IllegalStateException("bdf bitmap before bbx");
            }
            int bytesPerRow = (bbx[0] * bpp + 7) / 8;
            byte[] image = new byte[bytesPerRow * bbx[1]];
            for (int row = 0; row < bbx[1] && line + 1 < lines.length; row++) {
                String hex = lines[line + 1].trim();
                if (hex.startsWith("ENDCHAR")) {
                    break;
                }
                line++;
                for (int at = 0; at < bytesPerRow && 2 * at + 1 < hex.length(); at++) {
                    int high = Character.digit(hex.charAt(2 * at), 16);
                    int low = Character.digit(hex.charAt(2 * at + 1), 16);
                    image[row * bytesPerRow + at] = (byte) (Math.max(high, 0) << 4
                            | Math.max(low, 0));
                }
            }
            return image;
        }
    }

    private void allocate(int count) {
        left = new int[count];
        top = new int[count];
        width = new int[count];
        rows = new int[count];
        pitch = new int[count];
        advance = new int[count];
        bitmaps = new byte[count][];
        Arrays.fill(bitmaps, new byte[0]);
    }

    // metrics are width, height, x offset, ascent, advance, pitch
    private void store(int glyph, int[] metrics, byte[] image) {
        width[glyph] = metrics[0];
        rows[glyph] = metrics[1];
        left[glyph] = metrics[2];
        top[glyph] = metrics[3];
        advance[glyph] = metrics[4];
        pitch[glyph] = metrics[5];
        bitmaps[glyph] = image;
    }

    private static final class Pcf {
        private static final int PROPERTIES = 1;
        private static final int ACCELERATORS = 2;
        private static final int METRICS = 4;
        private static final int BITMAPS = 8;
        private static final int BDF_ENCODINGS = 32;
        private static final int BDF_ACCELERATORS = 256;
        private static final int COMPRESSED_METRICS = 0x100;

        final BitmapFont font = new BitmapFont("PCF");
        private final ByteBuffer data;
        private final Map<Integer, int[]> tables = new HashMap<>();

        Pcf(byte[] bytes) {
            data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            int count = data.getInt(4);
            for (int entry = 0; entry < count; entry++) {
                int at = 8 + 16 * entry;
                tables.put(data.getInt(at), new int[] {data.getInt(at + 4), data.getInt(at + 8),
                    data.getInt(at + 12)});
            }
            properties();
            int[] accel = tables.containsKey(BDF_ACCELERATORS) ? tables.get(BDF_ACCELERATORS)
                    : tables.get(ACCELERATORS);
            if (accel == null) {
                throw new IllegalStateException("pcf without accelerators");
            }
            ByteBuffer in = table(accel);
            boolean constantWidth = in.get(4 + 3) != 0;
            int fontAscent = in.getInt(4 + 8);
            int fontDescent = in.getInt(4 + 12);
            int[][] metrics = metrics();
            int[] bitmapFormat = new int[1];
            byte[][] images = bitmaps(metrics, bitmapFormat);
            int[] encoding = encodings(metrics, images);

            font.fixedWidth = constantWidth;
            font.interpretStyle();
            font.family = font.atom("FAMILY_NAME");
            font.glyphCount = metrics.length;
            int height = fontAscent + fontDescent;
            int clamped = Math.abs(height) > 0x7FFF ? 0x7FFF : Math.abs((short) height);
            font.sizeFrom(clamped, 0, 0, 0);
            font.size.ascender = fontAscent * 64L;
            font.size.descender = -fontDescent * 64L;
            font.size.maxAdvance = maxBoundsWidth(in) * 64L;
            font.verticalAdvance = fontAscent + fontDescent;
            int pad = 1 << (bitmapFormat[0] & 3);
            font.allocate(metrics.length);
            for (int glyph = 0; glyph < metrics.length; glyph++) {
                int[] metric = metrics[glyph];
                int glyphWidth = metric[1] - metric[0];
                int glyphPitch = switch (pad) {
                    case 1 -> (glyphWidth + 7) >> 3;
                    case 2 -> ((glyphWidth + 15) >> 4) << 1;
                    case 4 -> ((glyphWidth + 31) >> 5) << 2;
                    default -> ((glyphWidth + 63) >> 6) << 3;
                };
                font.store(glyph, new int[] {glyphWidth, metric[3] + metric[4], metric[0],
                    metric[3], metric[2], glyphPitch}, images[glyph]);
            }
            font.grays = 1;
            long[] codes = new long[encoding.length / 2];
            int[] glyphs = new int[encoding.length / 2];
            for (int at = 0; at < codes.length; at++) {
                codes[at] = encoding[2 * at];
                glyphs[at] = encoding[2 * at + 1];
            }
            font.charmapFrom(codes, glyphs, false);
        }

        private static int maxBoundsWidth(ByteBuffer accel) {
            return accel.getShort(4 + 20 + 12 + 4);
        }

        // the table body after its format word, in its byte order
        private ByteBuffer table(int[] entry) {
            int format = data.getInt(entry[2]);
            ByteBuffer body = ByteBuffer.wrap(data.array(), entry[2], entry[1]).slice();
            body.order((format & 4) != 0 ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
            body.position(4);
            return body;
        }

        private int format(int type) {
            return data.getInt(tables.get(type)[2]);
        }

        private void properties() {
            int[] entry = tables.get(PROPERTIES);
            if (entry == null) {
                return;
            }
            ByteBuffer in = table(entry);
            int count = in.getInt(4);
            int records = 8;
            int strings = records + 9 * count;
            strings = (strings + 3) & ~3;
            strings += 4;
            for (int property = 0; property < count; property++) {
                int at = records + 9 * property;
                String name = string(in, strings + in.getInt(at));
                boolean text = in.get(at + 4) != 0;
                int value = in.getInt(at + 5);
                font.properties.put(name, text ? new Property(ATOM, string(in, strings + value), 0)
                        : new Property(INTEGER, null, value));
            }
        }

        private static String string(ByteBuffer in, int at) {
            int end = at;
            while (end < in.limit() && in.get(end) != 0) {
                end++;
            }
            byte[] bytes = new byte[end - at];
            for (int index = 0; index < bytes.length; index++) {
                bytes[index] = in.get(at + index);
            }
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }

        // left, right, width, ascent, descent per glyph; slot 0 holds the default glyph
        private int[][] metrics() {
            ByteBuffer in = table(tables.get(METRICS));
            boolean compressed = (format(METRICS) & 0xFFFFFF00) == COMPRESSED_METRICS;
            int count = compressed ? in.getShort(4) & 0xFFFF : in.getInt(4);
            int at = compressed ? 6 : 8;
            count = Math.min(count, 65534);
            int[][] metrics = new int[count + 1][];
            metrics[0] = new int[5];
            for (int glyph = 1; glyph <= count; glyph++) {
                int[] metric = new int[5];
                for (int field = 0; field < 5; field++) {
                    metric[field] = compressed ? (in.get(at + field) & 0xFF) - 0x80
                            : in.getShort(at + 2 * field);
                }
                at += compressed ? 5 : 12;
                if (metric[0] > metric[1] || metric[3] < -metric[4]) {
                    metric = new int[5];
                }
                metrics[glyph] = metric;
            }
            return metrics;
        }

        private byte[][] bitmaps(int[][] metrics, int[] formatOut) {
            int format = format(BITMAPS);
            formatOut[0] = format;
            ByteBuffer in = table(tables.get(BITMAPS));
            int count = in.getInt(4);
            int offsets = 8;
            int sizes = offsets + 4 * count;
            int imageData = sizes + 16;
            boolean msbBits = (format & 8) != 0;
            boolean msbBytes = (format & 4) != 0;
            int unit = 1 << ((format >> 4) & 3);
            int pad = 1 << (format & 3);
            byte[][] images = new byte[metrics.length][];
            images[0] = new byte[0];
            for (int glyph = 1; glyph < metrics.length; glyph++) {
                int[] metric = metrics[glyph];
                int glyphWidth = metric[1] - metric[0];
                int rowsCount = metric[3] + metric[4];
                int rowBytes = switch (pad) {
                    case 1 -> (glyphWidth + 7) >> 3;
                    case 2 -> ((glyphWidth + 15) >> 4) << 1;
                    case 4 -> ((glyphWidth + 31) >> 5) << 2;
                    default -> ((glyphWidth + 63) >> 6) << 3;
                };
                byte[] image = new byte[rowBytes * rowsCount];
                if (glyph - 1 < count) {
                    int start = imageData + in.getInt(offsets + 4 * (glyph - 1));
                    for (int at = 0; at < image.length && start + at < in.limit(); at++) {
                        image[at] = in.get(start + at);
                    }
                }
                if (!msbBits) {
                    for (int at = 0; at < image.length; at++) {
                        image[at] = (byte) (Integer.reverse(image[at] & 0xFF) >>> 24);
                    }
                }
                if (msbBits != msbBytes && unit > 1) {
                    for (int at = 0; at + unit <= image.length; at += unit) {
                        for (int low = at, high = at + unit - 1; low < high; low++, high--) {
                            byte swap = image[low];
                            image[low] = image[high];
                            image[high] = swap;
                        }
                    }
                }
                images[glyph] = image;
            }
            return images;
        }

        // code and glyph pairs; the default character also fills slot 0
        private int[] encodings(int[][] metrics, byte[][] images) {
            ByteBuffer in = table(tables.get(BDF_ENCODINGS));
            int firstCol = in.getShort(4) & 0xFFFF;
            int lastCol = in.getShort(6) & 0xFFFF;
            int firstRow = in.getShort(8) & 0xFFFF;
            int lastRow = in.getShort(10) & 0xFFFF;
            int defaultChar = in.getShort(12) & 0xFFFF;
            if (firstCol > lastCol || lastCol > 0xFF || firstRow > lastRow || lastRow > 0xFF) {
                throw new IllegalStateException("pcf encodings");
            }
            int columns = lastCol - firstCol + 1;
            int defaultRow = defaultChar >> 8;
            int defaultColumn = defaultChar & 0xFF;
            if (defaultRow < firstRow || defaultRow > lastRow || defaultColumn < firstCol
                    || defaultColumn > lastCol) {
                defaultRow = firstRow;
                defaultColumn = firstCol;
            }
            int offsets = 14;
            int fallback = in.getShort(offsets + 2 * ((defaultRow - firstRow) * columns
                    + defaultColumn - firstCol)) & 0xFFFF;
            fallback = fallback == 0xFFFF || fallback + 1 >= metrics.length ? 1 : fallback + 1;
            if (fallback < metrics.length) {
                metrics[0] = metrics[fallback];
                images[0] = images[fallback];
            }
            List<Integer> pairs = new ArrayList<>();
            for (int row = firstRow; row <= lastRow; row++) {
                for (int column = firstCol; column <= lastCol; column++) {
                    int glyph = in.getShort(offsets + 2 * ((row - firstRow) * columns
                            + column - firstCol)) & 0xFFFF;
                    if (glyph != 0xFFFF && glyph + 1 < metrics.length) {
                        pairs.add(row << 8 | column);
                        pairs.add(glyph + 1);
                    }
                }
            }
            int[] out = new int[pairs.size()];
            for (int at = 0; at < out.length; at++) {
                out[at] = pairs.get(at);
            }
            return out;
        }
    }
}
