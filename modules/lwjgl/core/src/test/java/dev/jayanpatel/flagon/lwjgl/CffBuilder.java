package dev.jayanpatel.flagon.lwjgl;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// writes cff tables from charstrings in text, such as "100 0 rmoveto 500 hlineto endchar"
public final class CffBuilder {
    private static final Map<String, int[]> OPERATORS = Map.ofEntries(
            Map.entry("hstem", new int[] {1}), Map.entry("vstem", new int[] {3}),
            Map.entry("vmoveto", new int[] {4}), Map.entry("rlineto", new int[] {5}),
            Map.entry("hlineto", new int[] {6}), Map.entry("vlineto", new int[] {7}),
            Map.entry("rrcurveto", new int[] {8}), Map.entry("callsubr", new int[] {10}),
            Map.entry("return", new int[] {11}), Map.entry("endchar", new int[] {14}),
            Map.entry("blend", new int[] {16}), Map.entry("hstemhm", new int[] {18}),
            Map.entry("hintmask", new int[] {19}), Map.entry("rmoveto", new int[] {21}),
            Map.entry("hmoveto", new int[] {22}), Map.entry("vstemhm", new int[] {23}),
            Map.entry("rcurveline", new int[] {24}), Map.entry("rlinecurve", new int[] {25}),
            Map.entry("vvcurveto", new int[] {26}), Map.entry("hhcurveto", new int[] {27}),
            Map.entry("callgsubr", new int[] {29}), Map.entry("vhcurveto", new int[] {30}),
            Map.entry("hvcurveto", new int[] {31}), Map.entry("hflex", new int[] {12, 34}),
            Map.entry("flex", new int[] {12, 35}), Map.entry("hflex1", new int[] {12, 36}),
            Map.entry("flex1", new int[] {12, 37}), Map.entry("add", new int[] {12, 10}),
            Map.entry("mul", new int[] {12, 24}), Map.entry("exch", new int[] {12, 28}));

    private final List<byte[]> charstrings = new ArrayList<>();
    private final List<byte[]> local = new ArrayList<>();
    private final List<byte[]> global = new ArrayList<>();
    private final List<Integer> sids = new ArrayList<>();

    public CffBuilder glyph(String charstring) {
        return glyph(charstring, 400 + charstrings.size());
    }

    // sid names the glyph for seac lookups
    public CffBuilder glyph(String charstring, int sid) {
        charstrings.add(charstring(charstring));
        if (charstrings.size() > 1) {
            sids.add(sid);
        }
        return this;
    }

    public CffBuilder localSubr(String charstring) {
        local.add(charstring(charstring));
        return this;
    }

    public CffBuilder globalSubr(String charstring) {
        global.add(charstring(charstring));
        return this;
    }

    public byte[] build() {
        byte[] names = index(List.of("Test".getBytes()), false);
        byte[] strings = index(List.of(), false);
        byte[] globals = index(global, false);
        ByteArrayOutputStream charset = new ByteArrayOutputStream();
        charset.write(0);
        for (int sid : sids) {
            charset.write(sid >> 8);
            charset.write(sid);
        }
        byte[] glyphs = index(charstrings, false);
        byte[] privateDict = local.isEmpty() ? new byte[0] : dict(19, 6);
        byte[] subrs = local.isEmpty() ? new byte[0] : index(local, false);
        int topSize = dict(15, 0, 17, 0, 18, 0, 0).length;
        int top = 4 + names.length + index(List.of(new byte[topSize]), false).length
                + strings.length + globals.length;
        int charsetAt = top;
        int glyphsAt = charsetAt + charset.size();
        int privateAt = glyphsAt + glyphs.length;
        byte[] topDict = dict(15, charsetAt, 17, glyphsAt, 18, privateDict.length, privateAt);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, new byte[] {1, 0, 4, 4});
        write(out, names);
        write(out, index(List.of(topDict), false));
        write(out, strings);
        write(out, globals);
        write(out, charset.toByteArray());
        write(out, glyphs);
        write(out, privateDict);
        write(out, subrs);
        return out.toByteArray();
    }

    // a cff2 table with one font dict and one variation region
    public byte[] buildCff2() {
        byte[] globals = index(global, true);
        byte[] glyphs = index(charstrings, true);
        byte[] store = {0, 30, 0, 1, 0, 0, 0, 12, 0, 1, 0, 0, 0, 22, 0, 1, 0, 1, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 1, 0, 0};
        byte[] privateDict = local.isEmpty() ? new byte[0] : dict(19, 6);
        byte[] subrs = local.isEmpty() ? new byte[0] : index(local, true);
        int topSize = dict(17, 0, 24, 0).length + 7;
        int glyphsAt = 5 + topSize + globals.length;
        int storeAt = glyphsAt + glyphs.length;
        int fontsAt = storeAt + store.length;
        byte[] fontDict = dict(18, privateDict.length, 0);
        byte[] fonts = index(List.of(fontDict), true);
        int privateAt = fontsAt + fonts.length;
        fontDict = dict(18, privateDict.length, privateAt);
        fonts = index(List.of(fontDict), true);
        ByteArrayOutputStream topDict = new ByteArrayOutputStream();
        write(topDict, dict(17, glyphsAt, 24, storeAt));
        write(topDict, new byte[] {29, (byte) (fontsAt >> 24), (byte) (fontsAt >> 16),
            (byte) (fontsAt >> 8), (byte) fontsAt, 12, 36});
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, new byte[] {2, 0, 5, 0, (byte) topDict.size()});
        write(out, topDict.toByteArray());
        write(out, globals);
        write(out, glyphs);
        write(out, store);
        write(out, fonts);
        write(out, privateDict);
        write(out, subrs);
        return out.toByteArray();
    }

    static byte[] charstring(String text) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (text.isBlank()) {
            return out.toByteArray();
        }
        for (String token : text.trim().split("\\s+")) {
            if (token.startsWith("hintmask:")) {
                out.write(19);
                out.write(Integer.parseInt(token.substring(9), 16));
            } else if (OPERATORS.containsKey(token)) {
                for (int b : OPERATORS.get(token)) {
                    out.write(b);
                }
            } else if (token.contains(".")) {
                int fixed = Math.round(Float.parseFloat(token) * 65536);
                write(out, new byte[] {(byte) 255, (byte) (fixed >> 24), (byte) (fixed >> 16),
                    (byte) (fixed >> 8), (byte) fixed});
            } else {
                int value = Integer.parseInt(token);
                write(out, new byte[] {28, (byte) (value >> 8), (byte) value});
            }
        }
        return out.toByteArray();
    }

    // operator and operand pairs; operands as 5 byte integers
    private static byte[] dict(int... entries) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int at = 0;
        while (at < entries.length) {
            int op = entries[at++];
            int operands = op == 18 ? 2 : 1;
            for (int operand = 0; operand < operands; operand++) {
                int value = entries[at++];
                write(out, new byte[] {29, (byte) (value >> 24), (byte) (value >> 16),
                    (byte) (value >> 8), (byte) value});
            }
            out.write(op);
        }
        return out.toByteArray();
    }

    private static byte[] index(List<byte[]> items, boolean wide) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int count = items.size();
        if (wide) {
            write(out, new byte[] {(byte) (count >> 24), (byte) (count >> 16), (byte) (count >> 8),
                (byte) count});
        } else {
            write(out, new byte[] {(byte) (count >> 8), (byte) count});
        }
        if (count == 0) {
            return out.toByteArray();
        }
        out.write(4);
        int offset = 1;
        for (int item = 0; item <= count; item++) {
            write(out, new byte[] {(byte) (offset >> 24), (byte) (offset >> 16),
                (byte) (offset >> 8), (byte) offset});
            if (item < count) {
                offset += items.get(item).length;
            }
        }
        for (byte[] item : items) {
            write(out, item);
        }
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, byte[] bytes) {
        out.write(bytes, 0, bytes.length);
    }
}
