package dev.jayanpatel.flagon.lwjgl;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// writes small sfnt fonts for tests
public final class FontBuilder {
    public static final int SQUARE = 1;
    public static final int RING = 2;
    public static final int SHIFTED = 3;
    public static final int SPACE = 4;

    private final int unitsPerEm;
    private final int ascender;
    private final int descender;
    private final int lineGap;
    private final List<byte[]> glyphs = new ArrayList<>();
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Integer> advances = new ArrayList<>();
    private final TreeMap<Integer, Integer> codes = new TreeMap<>();
    private final TreeMap<Long, Integer> pairs = new TreeMap<>();
    private final TreeMap<String, byte[]> extra = new TreeMap<>();
    private byte[] cff;
    private String cffTag;
    private String family = "Test";
    private String style = "Regular";
    private int macStyle;

    public FontBuilder(int unitsPerEm, int ascender, int descender, int lineGap) {
        this.unitsPerEm = unitsPerEm;
        this.ascender = ascender;
        this.descender = descender;
        this.lineGap = lineGap;
        glyph(unitsPerEm / 2);
    }

    // a square, a ring with a hole, a shifted square and a space, at 1000 units per em
    public static byte[] sample() {
        FontBuilder font = new FontBuilder(1000, 800, -200, 100).named("Flagon Test", "Bold", 1);
        font.glyph(700, new int[] {100, 0, 1, 100, 700, 1, 600, 700, 1, 600, 0, 1});
        font.glyph(750,
                new int[] {350, 0, 1, 700, 0, 0, 700, 350, 1, 700, 700, 0, 350, 700, 1,
                    0, 700, 0, 0, 350, 1, 0, 0, 0},
                new int[] {250, 250, 1, 250, 450, 1, 450, 450, 1, 450, 250, 1});
        font.composite(800, SQUARE, 100, 0);
        font.glyph(250);
        return font.map('H', SQUARE).map('O', RING).map('i', SHIFTED).map(' ', SPACE)
                .map(0x1F600, SQUARE).kern(SQUARE, RING, -50).build();
    }

    public FontBuilder named(String family, String style, int macStyle) {
        this.family = family;
        this.style = style;
        this.macStyle = macStyle;
        return this;
    }

    // a cff or cff2 table replaces glyf outlines; glyphs then only carry advances
    public FontBuilder cff(String tag, byte[] table) {
        cffTag = tag;
        cff = table;
        return this;
    }

    public FontBuilder table(String tag, byte[] body) {
        extra.put(tag, body);
        return this;
    }

    // each contour is x, y, on triples
    public int glyph(int advance, int[]... contours) {
        return glyph(advance, new byte[0], contours);
    }

    // a simple glyph with its own bytecode
    public int glyph(int advance, byte[] instructions, int[]... contours) {
        if (contours.length == 0) {
            return add(new byte[0], new int[4], advance);
        }
        ByteBuffer body = ByteBuffer.allocate(4096);
        int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        body.putShort((short) contours.length).position(10);
        int end = -1;
        for (int[] contour : contours) {
            end += contour.length / 3;
            body.putShort((short) end);
        }
        body.putShort((short) instructions.length).put(instructions);
        for (int[] contour : contours) {
            for (int point = 0; point < contour.length; point += 3) {
                body.put((byte) contour[point + 2]);
                box[0] = Math.min(box[0], contour[point]);
                box[1] = Math.min(box[1], contour[point + 1]);
                box[2] = Math.max(box[2], contour[point]);
                box[3] = Math.max(box[3], contour[point + 1]);
            }
        }
        for (int axis = 0; axis < 2; axis++) {
            int last = 0;
            for (int[] contour : contours) {
                for (int point = 0; point < contour.length; point += 3) {
                    body.putShort((short) (contour[point + axis] - last));
                    last = contour[point + axis];
                }
            }
        }
        putBox(body, box);
        return add(trimmed(body), box, advance);
    }

    public int composite(int advance, int component, int dx, int dy) {
        int[] inner = boxes.get(component);
        int[] box = {inner[0] + dx, inner[1] + dy, inner[2] + dx, inner[3] + dy};
        ByteBuffer body = ByteBuffer.allocate(18);
        body.putShort((short) -1).position(10);
        body.putShort((short) 0x0003).putShort((short) component)
                .putShort((short) dx).putShort((short) dy);
        putBox(body, box);
        return add(body.array(), box, advance);
    }

    public FontBuilder map(int code, int glyph) {
        codes.put(code, glyph);
        return this;
    }

    public FontBuilder kern(int left, int right, int value) {
        pairs.put(((long) left << 16) | right, value);
        return this;
    }

    public byte[] build() {
        TreeMap<String, byte[]> tables = new TreeMap<>();
        ByteArrayOutputStream glyf = new ByteArrayOutputStream();
        ByteBuffer loca = ByteBuffer.allocate(4 * (glyphs.size() + 1));
        ByteBuffer hmtx = ByteBuffer.allocate(4 * glyphs.size());
        int[] all = {0, 0, 0, 0};
        int widest = 0;
        for (int glyph = 0; glyph < glyphs.size(); glyph++) {
            loca.putInt(glyf.size());
            write(glyf, glyphs.get(glyph));
            while (glyf.size() % 4 != 0) {
                glyf.write(0);
            }
            int[] box = boxes.get(glyph);
            hmtx.putShort(advances.get(glyph).shortValue()).putShort((short) box[0]);
            widest = Math.max(widest, advances.get(glyph));
            for (int side = 0; side < 4; side++) {
                all[side] = side < 2 ? Math.min(all[side], box[side])
                        : Math.max(all[side], box[side]);
            }
        }
        loca.putInt(glyf.size());
        if (cff == null) {
            tables.put("glyf", glyf.toByteArray());
            tables.put("loca", loca.array());
        } else {
            tables.put(cffTag, cff);
        }
        tables.put("hmtx", hmtx.array());

        ByteBuffer head = ByteBuffer.allocate(54);
        head.putInt(0x00010000).putInt(0x00010000).putInt(0).putInt(0x5F0F3CF5)
                .putShort((short) 0x000B).putShort((short) unitsPerEm).putLong(0).putLong(0);
        putShorts(head, all);
        head.putShort((short) macStyle).putShort((short) 8).putShort((short) 2)
                .putShort((short) 1).putShort((short) 0);
        tables.put("head", head.array());

        ByteBuffer hhea = ByteBuffer.allocate(36);
        hhea.putInt(0x00010000).putShort((short) ascender).putShort((short) descender)
                .putShort((short) lineGap).putShort((short) widest).position(18);
        hhea.putShort((short) 1).position(34);
        hhea.putShort((short) glyphs.size());
        tables.put("hhea", hhea.array());

        ByteBuffer maxp = ByteBuffer.allocate(32);
        maxp.putInt(cff == null ? 0x00010000 : 0x00005000).putShort((short) glyphs.size());
        tables.put("maxp", maxp.array());

        ByteBuffer post = ByteBuffer.allocate(32);
        post.putInt(0x00030000).putInt(0).putShort((short) -100).putShort((short) 50);
        tables.put("post", post.array());

        tables.put("cmap", cmap());
        tables.put("name", name());
        if (!pairs.isEmpty()) {
            tables.put("kern", kern());
        }
        tables.putAll(extra);
        return directory(tables, cff == null ? 0x00010000 : 0x4F54544F);
    }

    private byte[] cmap() {
        List<Map.Entry<Integer, Integer>> basic = new ArrayList<>();
        List<Map.Entry<Integer, Integer>> wide = new ArrayList<>(codes.entrySet());
        for (Map.Entry<Integer, Integer> entry : codes.entrySet()) {
            if (entry.getKey() < 0xFFFF) {
                basic.add(entry);
            }
        }
        int segments = basic.size() + 1;
        ByteBuffer four = ByteBuffer.allocate(16 + 8 * segments);
        four.putShort((short) 4).putShort((short) four.capacity()).putShort((short) 0)
                .putShort((short) (2 * segments)).putLong(0).position(14);
        for (Map.Entry<Integer, Integer> entry : basic) {
            four.putShort(entry.getKey().shortValue());
        }
        four.putShort((short) 0xFFFF).putShort((short) 0);
        for (Map.Entry<Integer, Integer> entry : basic) {
            four.putShort(entry.getKey().shortValue());
        }
        four.putShort((short) 0xFFFF);
        for (Map.Entry<Integer, Integer> entry : basic) {
            four.putShort((short) (entry.getValue() - entry.getKey()));
        }
        four.putShort((short) 1);
        ByteBuffer twelve = ByteBuffer.allocate(16 + 12 * wide.size());
        twelve.putShort((short) 12).putShort((short) 0).putInt(twelve.capacity()).putInt(0)
                .putInt(wide.size());
        for (Map.Entry<Integer, Integer> entry : wide) {
            twelve.putInt(entry.getKey()).putInt(entry.getKey()).putInt(entry.getValue());
        }
        ByteBuffer cmap = ByteBuffer.allocate(20 + four.capacity() + twelve.capacity());
        cmap.putShort((short) 0).putShort((short) 2)
                .putShort((short) 3).putShort((short) 1).putInt(20)
                .putShort((short) 3).putShort((short) 10).putInt(20 + four.capacity())
                .put(four.array()).put(twelve.array());
        return cmap.array();
    }

    private byte[] name() {
        byte[] first = family.getBytes(StandardCharsets.UTF_16BE);
        byte[] second = style.getBytes(StandardCharsets.UTF_16BE);
        ByteBuffer name = ByteBuffer.allocate(30 + first.length + second.length);
        name.putShort((short) 0).putShort((short) 2).putShort((short) 30);
        name.putShort((short) 3).putShort((short) 1).putShort((short) 0x409).putShort((short) 1)
                .putShort((short) first.length).putShort((short) 0);
        name.putShort((short) 3).putShort((short) 1).putShort((short) 0x409).putShort((short) 2)
                .putShort((short) second.length).putShort((short) first.length);
        name.put(first).put(second);
        return name.array();
    }

    private byte[] kern() {
        ByteBuffer kern = ByteBuffer.allocate(4 + 14 + 6 * pairs.size());
        kern.putShort((short) 0).putShort((short) 1).putShort((short) 0)
                .putShort((short) (14 + 6 * pairs.size())).putShort((short) 0x0001)
                .putShort((short) pairs.size()).putShort((short) 0).putShort((short) 0)
                .putShort((short) 0);
        for (Map.Entry<Long, Integer> pair : pairs.entrySet()) {
            kern.putInt(pair.getKey().intValue()).putShort(pair.getValue().shortValue());
        }
        return kern.array();
    }

    private static byte[] directory(TreeMap<String, byte[]> tables, int version) {
        int offset = 12 + 16 * tables.size();
        ByteArrayOutputStream bodies = new ByteArrayOutputStream();
        ByteBuffer records = ByteBuffer.allocate(offset);
        records.putInt(version).putShort((short) tables.size()).putShort((short) 0)
                .putShort((short) 0).putShort((short) 0);
        for (Map.Entry<String, byte[]> table : tables.entrySet()) {
            records.put(table.getKey().getBytes(StandardCharsets.US_ASCII)).putInt(0)
                    .putInt(offset + bodies.size()).putInt(table.getValue().length);
            write(bodies, table.getValue());
            while (bodies.size() % 4 != 0) {
                bodies.write(0);
            }
        }
        ByteArrayOutputStream font = new ByteArrayOutputStream();
        write(font, records.array());
        write(font, bodies.toByteArray());
        return font.toByteArray();
    }

    private int add(byte[] body, int[] box, int advance) {
        glyphs.add(body);
        boxes.add(box);
        advances.add(advance);
        return glyphs.size() - 1;
    }

    private static void putBox(ByteBuffer body, int[] box) {
        int end = body.position();
        body.position(2);
        putShorts(body, box);
        body.position(end);
    }

    private static void putShorts(ByteBuffer target, int[] values) {
        for (int value : values) {
            target.putShort((short) value);
        }
    }

    private static byte[] trimmed(ByteBuffer body) {
        byte[] bytes = new byte[body.position()];
        System.arraycopy(body.array(), 0, bytes, 0, bytes.length);
        return bytes;
    }

    private static void write(ByteArrayOutputStream target, byte[] bytes) {
        target.write(bytes, 0, bytes.length);
    }
}
