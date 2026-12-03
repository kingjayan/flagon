package dev.jayanpatel.flagon.lwjgl.internal;

import java.nio.ByteBuffer;

// cff and cff2 outlines from type 2 charstrings; cff2 at its default instance
final class Cff {
    private static final int MAX_STACK = 513;
    private static final int MAX_SUBR_DEPTH = 10;
    private static final int TRANSIENTS = 32;

    private static final int CHARSTRINGS = 17;
    private static final int PRIVATE = 18;
    private static final int SUBRS = 19;
    private static final int VSTORE = 24;
    private static final int ROS = 0x0C1E;
    private static final int FD_ARRAY = 0x0C24;
    private static final int FD_SELECT = 0x0C25;
    private static final int CHARSET = 15;
    private static final int DICT_BLEND = 23;
    private static final int DICT_VSINDEX = 22;

    // standard encoding codes 160 to 255 as sids; 32 to 126 map to code - 31
    private static final short[] STANDARD_HIGH = {
        0, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105, 106, 107, 108, 109, 110,
        0, 111, 112, 113, 114, 0, 115, 116, 117, 118, 119, 120, 121, 122, 0, 123,
        0, 124, 125, 126, 127, 128, 129, 130, 131, 0, 132, 133, 0, 134, 135, 136,
        137, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 138, 0, 139, 0, 0, 0, 0, 140, 141, 142, 143, 0, 0, 0, 0,
        0, 144, 0, 0, 0, 145, 0, 0, 146, 147, 148, 149, 0, 0, 0, 0,
    };

    private final ByteBuffer data;
    private final boolean cff2;
    private final Index charstrings;
    private final Index globalSubrs;
    private final Index[] localSubrs;
    private final int fdSelect;
    private final int charset;
    private final int charsetAt;
    private final int[] regionCounts;
    final int glyphCount;
    final boolean cidKeyed;
    private final int[] sids;
    private final Index strings;

    private final float[] stack = new float[MAX_STACK];
    private final float[] transients = new float[TRANSIENTS];
    private int top;
    private int stems;
    private boolean haveWidth;
    private int vsindex;
    private TrueType.Outline out;
    private int contourStart;
    private boolean open;
    private float penX;
    private float penY;

    Cff(ByteBuffer data, int at, boolean cff2) {
        this.data = data;
        this.cff2 = cff2;
        int header = u8(at + 2);
        Dict topDict;
        int afterTop;
        if (cff2) {
            int length = u16(at + 3);
            topDict = new Dict(at + header, at + header + length);
            afterTop = at + header + length;
            strings = null;
        } else {
            Index names = new Index(at + header);
            Index tops = new Index(names.end);
            strings = new Index(tops.end);
            topDict = new Dict(tops.start(0), tops.start(1));
            afterTop = strings.end;
        }
        globalSubrs = new Index(afterTop);
        int charstringsAt = topDict.integer(CHARSTRINGS, -1);
        if (charstringsAt < 0) {
            throw new IllegalStateException("cff has no charstrings");
        }
        charstrings = new Index(at + charstringsAt);
        glyphCount = charstrings.count;
        cidKeyed = topDict.has(ROS);
        charset = cff2 || cidKeyed ? -1 : topDict.integer(CHARSET, 0);
        regionCounts = cff2 && topDict.has(VSTORE)
                ? regionCounts(at + topDict.integer(VSTORE, 0)) : new int[0];
        int fdArray = topDict.integer(FD_ARRAY, -1);
        if (fdArray >= 0) {
            Index fonts = new Index(at + fdArray);
            localSubrs = new Index[fonts.count];
            for (int font = 0; font < fonts.count; font++) {
                Dict dict = new Dict(fonts.start(font), fonts.start(font + 1));
                localSubrs[font] = privateSubrs(at, dict);
            }
            int select = topDict.integer(FD_SELECT, -1);
            fdSelect = select < 0 ? -1 : at + select;
        } else {
            localSubrs = new Index[] {privateSubrs(at, topDict)};
            fdSelect = -1;
        }
        charsetAt = charset > 2 ? at + charset : -1;
        sids = cff2 ? null : sids(at, topDict.integer(CHARSET, 0));
    }

    // cff_charset_load
    private int[] sids(int at, int offset) {
        int[] out = new int[glyphCount];
        switch (offset) {
            case 0, 1, 2 -> {
                int[] predefined = offset == 1 ? GlyphNames.EXPERT
                        : offset == 2 ? GlyphNames.EXPERT_SUBSET : null;
                int limit = predefined == null ? 229 : predefined.length;
                if (glyphCount > limit) {
                    throw new IllegalStateException("implicit charset too small");
                }
                for (int glyph = 0; glyph < glyphCount; glyph++) {
                    out[glyph] = predefined == null ? glyph : predefined[glyph];
                }
                return out;
            }
            default -> {
            }
        }
        int cursor = at + offset;
        int format = u8(cursor++);
        if (format == 0) {
            for (int glyph = 1; glyph < glyphCount; glyph++, cursor += 2) {
                out[glyph] = u16(cursor);
            }
        } else if (format == 1 || format == 2) {
            int glyph = 1;
            while (glyph < glyphCount) {
                int sid = u16(cursor);
                int left = format == 2 ? u16(cursor + 2) : u8(cursor + 2);
                cursor += format == 2 ? 4 : 3;
                left = Math.min(left, 0xFFFF - sid);
                for (int index = 0; glyph < glyphCount && index <= left; index++, glyph++) {
                    out[glyph] = sid++;
                }
            }
        } else {
            throw new IllegalStateException("charset format " + format);
        }
        return out;
    }

    boolean hasNames() {
        return sids != null && !cidKeyed;
    }

    boolean isCff2() {
        return cff2;
    }

    // cff_get_glyph_name: null when the string is missing
    String glyphName(int glyph) {
        return glyph < 0 || glyph >= glyphCount ? null : sidString(sids[glyph]);
    }

    // cff_get_name_index
    int nameIndex(String name) {
        for (int glyph = 0; glyph < glyphCount; glyph++) {
            if (name.equals(sidString(sids[glyph]))) {
                return glyph;
            }
        }
        return 0;
    }

    // cff_index_get_sid_string, up to the first nul as freetype copies it
    private String sidString(int sid) {
        if (sid == 0xFFFF) {
            return null;
        }
        if (sid <= 390) {
            return GlyphNames.STANDARD[sid];
        }
        int element = sid - 391;
        if (element >= strings.count) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        for (int at = strings.start(element); at < strings.start(element + 1); at++) {
            int value = u8(at);
            if (value == 0) {
                break;
            }
            out.append((char) value);
        }
        return out.toString();
    }

    void outline(int glyph, TrueType.Outline into) {
        out = into;
        vsindex = 0;
        open = false;
        run(glyph, 0, 0, false);
        closeContour();
    }

    private void run(int glyph, float originX, float originY, boolean accent) {
        if (glyph < 0 || glyph >= glyphCount) {
            throw new IllegalStateException("seac glyph " + glyph);
        }
        top = 0;
        stems = 0;
        haveWidth = cff2;
        penX = originX;
        penY = originY;
        execute(charstrings.start(glyph), charstrings.start(glyph + 1), localSubrs[fd(glyph)],
                0, accent);
    }

    // true when endchar ends the glyph
    private boolean execute(int at, int end, Index local, int depth, boolean accent) {
        if (depth > MAX_SUBR_DEPTH) {
            throw new IllegalStateException("subroutines nest too deep");
        }
        while (at < end) {
            int op = u8(at++);
            if (op >= 32 || op == 28 || op == 255) {
                if (top == MAX_STACK) {
                    throw new IllegalStateException("charstring stack overflow");
                }
                if (op == 28) {
                    stack[top++] = data.getShort(at);
                    at += 2;
                } else if (op == 255) {
                    stack[top++] = data.getInt(at) / 65536f;
                    at += 4;
                } else if (op <= 246) {
                    stack[top++] = op - 139;
                } else if (op <= 250) {
                    stack[top++] = (op - 247) * 256 + u8(at++) + 108;
                } else {
                    stack[top++] = -(op - 251) * 256 - u8(at++) - 108;
                }
                continue;
            }
            switch (op) {
                case 1, 3, 18, 23 -> {
                    width(top % 2 == 1);
                    stems += top / 2;
                    top = 0;
                }
                case 19, 20 -> {
                    width(top % 2 == 1);
                    stems += top / 2;
                    top = 0;
                    at += (stems + 7) / 8;
                }
                case 21 -> {
                    width(top > 2);
                    moveTo(arg(top - 2), arg(top - 1));
                    top = 0;
                }
                case 22 -> {
                    width(top > 1);
                    moveTo(arg(top - 1), 0);
                    top = 0;
                }
                case 4 -> {
                    width(top > 1);
                    moveTo(0, arg(top - 1));
                    top = 0;
                }
                case 5 -> {
                    for (int index = 0; index + 1 < top; index += 2) {
                        lineTo(stack[index], stack[index + 1]);
                    }
                    top = 0;
                }
                case 6, 7 -> {
                    boolean horizontal = op == 6;
                    for (int index = 0; index < top; index++) {
                        lineTo(horizontal ? stack[index] : 0, horizontal ? 0 : stack[index]);
                        horizontal = !horizontal;
                    }
                    top = 0;
                }
                case 8 -> {
                    for (int index = 0; index + 5 < top; index += 6) {
                        curve(index);
                    }
                    top = 0;
                }
                case 24 -> {
                    int index = 0;
                    for (; index + 5 < top - 2; index += 6) {
                        curve(index);
                    }
                    lineTo(stack[index], stack[index + 1]);
                    top = 0;
                }
                case 25 -> {
                    int index = 0;
                    for (; index + 1 < top - 6; index += 2) {
                        lineTo(stack[index], stack[index + 1]);
                    }
                    curve(index);
                    top = 0;
                }
                case 26, 27 -> {
                    boolean vertical = op == 26;
                    int index = 0;
                    float first = 0;
                    if (top % 4 == 1) {
                        first = stack[index++];
                    }
                    for (; index + 3 < top; index += 4) {
                        if (vertical) {
                            curveTo(first, stack[index], stack[index + 1], stack[index + 2], 0,
                                    stack[index + 3]);
                        } else {
                            curveTo(stack[index], first, stack[index + 1], stack[index + 2],
                                    stack[index + 3], 0);
                        }
                        first = 0;
                    }
                    top = 0;
                }
                case 30, 31 -> {
                    alternate(op == 31);
                    top = 0;
                }
                case 10, 29 -> {
                    if (top == 0) {
                        throw new IllegalStateException("subroutine call with empty stack");
                    }
                    Index subrs = op == 10 ? local : globalSubrs;
                    if (subrs == null) {
                        throw new IllegalStateException("no subroutines");
                    }
                    int number = (int) stack[--top] + bias(subrs.count);
                    if (number < 0 || number >= subrs.count) {
                        throw new IllegalStateException("subroutine " + number);
                    }
                    if (execute(subrs.start(number), subrs.start(number + 1), local, depth + 1,
                            accent)) {
                        return true;
                    }
                }
                case 11 -> {
                    if (!cff2) {
                        return false;
                    }
                }
                case 14 -> {
                    if (cff2) {
                        throw new IllegalStateException("endchar in cff2");
                    }
                    width(top == 1 || top == 5);
                    if (top == 4 && !accent) {
                        seac();
                    }
                    top = 0;
                    return true;
                }
                case 15 -> {
                    if (top > 0) {
                        vsindex = (int) stack[--top];
                    }
                }
                case 16 -> blend();
                case 12 -> {
                    escape(u8(at++));
                }
                default -> throw new IllegalStateException("charstring operator " + op);
            }
        }
        return false;
    }

    private void escape(int op) {
        switch (op) {
            case 3 -> binary((a, b) -> a != 0 && b != 0 ? 1 : 0);
            case 4 -> binary((a, b) -> a != 0 || b != 0 ? 1 : 0);
            case 5 -> unary(a -> a == 0 ? 1 : 0);
            case 9 -> unary(Math::abs);
            case 10 -> binary(Float::sum);
            case 11 -> binary((a, b) -> a - b);
            case 12 -> binary((a, b) -> b == 0 ? 0 : a / b);
            case 14 -> unary(a -> -a);
            case 15 -> binary((a, b) -> a == b ? 1 : 0);
            case 18 -> top = Math.max(0, top - 1);
            case 20 -> {
                need(2);
                int slot = (int) stack[top - 1];
                if (slot >= 0 && slot < TRANSIENTS) {
                    transients[slot] = stack[top - 2];
                }
                top -= 2;
            }
            case 21 -> {
                need(1);
                int slot = (int) stack[top - 1];
                stack[top - 1] = slot >= 0 && slot < TRANSIENTS ? transients[slot] : 0;
            }
            case 22 -> {
                need(4);
                float chosen = stack[top - 2] <= stack[top - 1] ? stack[top - 4] : stack[top - 3];
                top -= 3;
                stack[top - 1] = chosen;
            }
            case 23 -> push(0.5f);
            case 24 -> binary((a, b) -> a * b);
            case 26 -> unary(a -> (float) Math.sqrt(Math.max(0, a)));
            case 27 -> {
                need(1);
                push(stack[top - 1]);
            }
            case 28 -> {
                need(2);
                float swap = stack[top - 1];
                stack[top - 1] = stack[top - 2];
                stack[top - 2] = swap;
            }
            case 29 -> {
                need(1);
                int depth = (int) stack[top - 1];
                int from = depth < 0 ? top - 2 : top - 2 - depth;
                stack[top - 1] = from >= 0 && from < top - 1 ? stack[from] : 0;
            }
            case 30 -> {
                need(2);
                int count = (int) stack[top - 2];
                int shift = (int) stack[top - 1];
                top -= 2;
                if (count > 0 && count <= top) {
                    float[] window = new float[count];
                    for (int index = 0; index < count; index++) {
                        window[Math.floorMod(index + shift, count)] = stack[top - count + index];
                    }
                    System.arraycopy(window, 0, stack, top - count, count);
                }
            }
            case 34 -> {
                need(7);
                float y = penY;
                curveTo(stack[0], 0, stack[1], stack[2], stack[3], 0);
                curveTo(stack[4], 0, stack[5], y - penY, stack[6], 0);
                top = 0;
            }
            case 35 -> {
                need(13);
                curve(0);
                curve(6);
                top = 0;
            }
            case 36 -> {
                need(9);
                float y = penY;
                curveTo(stack[0], stack[1], stack[2], stack[3], stack[4], 0);
                curveTo(stack[5], 0, stack[6], stack[7], stack[8], y - penY - stack[7]);
                top = 0;
            }
            case 37 -> {
                need(11);
                float dx = 0;
                float dy = 0;
                for (int index = 0; index < 10; index += 2) {
                    dx += stack[index];
                    dy += stack[index + 1];
                }
                boolean horizontal = Math.abs(dx) > Math.abs(dy);
                curveTo(stack[0], stack[1], stack[2], stack[3], stack[4], stack[5]);
                curveTo(stack[6], stack[7], stack[8], stack[9], horizontal ? stack[10] : -dx,
                        horizontal ? -dy : stack[10]);
                top = 0;
            }
            default -> throw new IllegalStateException("charstring operator 12 " + op);
        }
    }

    private interface Binary {
        float apply(float a, float b);
    }

    private interface Unary {
        float apply(float a);
    }

    private void binary(Binary operation) {
        need(2);
        stack[top - 2] = operation.apply(stack[top - 2], stack[top - 1]);
        top--;
    }

    private void unary(Unary operation) {
        need(1);
        stack[top - 1] = operation.apply(stack[top - 1]);
    }

    private void push(float value) {
        if (top == MAX_STACK) {
            throw new IllegalStateException("charstring stack overflow");
        }
        stack[top++] = value;
    }

    private void need(int count) {
        if (top < count) {
            throw new IllegalStateException("charstring stack underflow");
        }
    }

    // keeps the default values and drops the region deltas
    private void blend() {
        need(1);
        int count = (int) stack[--top];
        int base = top - count * (regions() + 1);
        if (count < 0 || base < 0) {
            throw new IllegalStateException("bad blend");
        }
        top = base + count;
    }

    private void width(boolean present) {
        if (!haveWidth && present) {
            System.arraycopy(stack, 1, stack, 0, top - 1);
            top--;
        }
        haveWidth = true;
    }

    private float arg(int index) {
        return index >= 0 && index < top ? stack[index] : 0;
    }

    private void curve(int index) {
        curveTo(stack[index], stack[index + 1], stack[index + 2], stack[index + 3],
                stack[index + 4], stack[index + 5]);
    }

    // hvcurveto and vhcurveto alternate their first tangent
    private void alternate(boolean horizontalFirst) {
        int index = 0;
        boolean horizontal = horizontalFirst;
        while (index + 3 < top) {
            float last = index + 5 == top ? stack[index + 4] : 0;
            if (horizontal) {
                curveTo(stack[index], 0, stack[index + 1], stack[index + 2], last,
                        stack[index + 3]);
            } else {
                curveTo(0, stack[index], stack[index + 1], stack[index + 2], stack[index + 3],
                        last);
            }
            index += 4;
            horizontal = !horizontal;
        }
    }

    private void moveTo(float dx, float dy) {
        closeContour();
        penX += dx;
        penY += dy;
        contourStart = out.size;
        out.add(penX, penY, TrueType.ON);
        open = true;
    }

    // zero length lines vanish, as in freetype
    private void lineTo(float dx, float dy) {
        if (dx == 0 && dy == 0 && open) {
            return;
        }
        begin();
        penX += dx;
        penY += dy;
        out.add(penX, penY, TrueType.ON);
    }

    private void curveTo(float dx1, float dy1, float dx2, float dy2, float dx3, float dy3) {
        begin();
        float x1 = penX + dx1;
        float y1 = penY + dy1;
        float x2 = x1 + dx2;
        float y2 = y1 + dy2;
        penX = x2 + dx3;
        penY = y2 + dy3;
        out.add(x1, y1, TrueType.CUBIC);
        out.add(x2, y2, TrueType.CUBIC);
        out.add(penX, penY, TrueType.ON);
    }

    // a path without a moveto starts at the pen
    private void begin() {
        if (!open) {
            contourStart = out.size;
            out.add(penX, penY, TrueType.ON);
            open = true;
        }
    }

    // drops a last point on the first, as freetype does
    private void closeContour() {
        if (!open) {
            return;
        }
        open = false;
        int last = out.size - 1;
        if (last > contourStart && out.tags[last] == TrueType.ON
                && out.x[last] == out.x[contourStart] && out.y[last] == out.y[contourStart]) {
            out.size--;
            last--;
        }
        if (last == contourStart) {
            out.size--;
            return;
        }
        out.close(last);
    }

    // accent first at its offset, then the base at the origin
    private void seac() {
        int base = standardGlyph((int) stack[2]);
        int accent = standardGlyph((int) stack[3]);
        float adx = stack[0];
        float ady = stack[1];
        if (base < 0 || accent < 0) {
            throw new IllegalStateException("seac component missing");
        }
        closeContour();
        run(accent, adx, ady, true);
        closeContour();
        run(base, 0, 0, true);
    }

    private int standardGlyph(int code) {
        int sid = code >= 32 && code <= 126 ? code - 31
                : code >= 160 && code <= 255 ? STANDARD_HIGH[code - 160] : 0;
        if (sid == 0 || cidKeyed) {
            return -1;
        }
        if (charsetAt < 0) {
            return charset == 0 && sid < glyphCount ? sid : -1;
        }
        int format = u8(charsetAt);
        int at = charsetAt + 1;
        int glyph = 1;
        while (glyph < glyphCount) {
            if (format == 0) {
                if (u16(at) == sid) {
                    return glyph;
                }
                at += 2;
                glyph++;
            } else {
                int first = u16(at);
                int left = format == 1 ? u8(at + 2) : u16(at + 2);
                if (sid >= first && sid <= first + left) {
                    return glyph + sid - first;
                }
                at += format == 1 ? 3 : 4;
                glyph += left + 1;
            }
        }
        return -1;
    }

    private int fd(int glyph) {
        if (fdSelect < 0) {
            return 0;
        }
        int format = u8(fdSelect);
        int chosen;
        if (format == 0) {
            chosen = u8(fdSelect + 1 + glyph);
        } else if (format == 3 || format == 4) {
            boolean wide = format == 4;
            int ranges = wide ? data.getInt(fdSelect + 1) : u16(fdSelect + 1);
            int at = fdSelect + (wide ? 5 : 3);
            int step = wide ? 6 : 3;
            chosen = 0;
            for (int range = 0; range < ranges; range++) {
                int first = wide ? data.getInt(at) : u16(at);
                int next = wide ? data.getInt(at + step) : u16(at + step);
                if (glyph >= first && glyph < next) {
                    chosen = wide ? u16(at + 4) : u8(at + 2);
                    break;
                }
                at += step;
            }
        } else {
            throw new IllegalStateException("fdselect format " + format);
        }
        return chosen < localSubrs.length ? chosen : 0;
    }

    private Index privateSubrs(int cff, Dict dict) {
        if (!dict.has(PRIVATE)) {
            return null;
        }
        int size = (int) dict.value(PRIVATE, 0);
        int offset = (int) dict.value(PRIVATE, 1);
        Dict privateDict = new Dict(cff + offset, cff + offset + size);
        int subrs = privateDict.integer(SUBRS, -1);
        return subrs < 0 ? null : new Index(cff + offset + subrs);
    }

    private int regions() {
        return regionCounts != null && vsindex >= 0 && vsindex < regionCounts.length
                ? regionCounts[vsindex] : 0;
    }

    private int[] regionCounts(int store) {
        int count = u16(store + 2 + 2 + 4);
        int[] counts = new int[count];
        for (int item = 0; item < count; item++) {
            int at = store + 2 + data.getInt(store + 2 + 2 + 4 + 2 + 4 * item);
            counts[item] = u16(at + 4);
        }
        return counts;
    }

    private static int bias(int count) {
        return count < 1240 ? 107 : count < 33900 ? 1131 : 32768;
    }

    private int u8(int at) {
        return data.get(at) & 0xFF;
    }

    private int u16(int at) {
        return data.getShort(at) & 0xFFFF;
    }

    private final class Index {
        final int count;
        final int end;
        private final int offsets;
        private final int size;
        private final int base;

        Index(int at) {
            int countSize = cff2 ? 4 : 2;
            count = cff2 ? data.getInt(at) : u16(at);
            if (count == 0) {
                offsets = 0;
                size = 0;
                base = 0;
                end = at + countSize;
                return;
            }
            size = u8(at + countSize);
            offsets = at + countSize + 1;
            base = offsets + (count + 1) * size - 1;
            end = start(count);
        }

        int start(int index) {
            int value = 0;
            for (int at = offsets + index * size, last = at + size; at < last; at++) {
                value = value << 8 | u8(at);
            }
            return base + value;
        }
    }

    // operators keyed as op or 0x0c00 | escaped op; operands as floats
    private final class Dict {
        private final int start;
        private final int end;

        Dict(int start, int end) {
            this.start = start;
            this.end = end;
        }

        boolean has(int key) {
            return find(key, null) >= 0;
        }

        int integer(int key, int fallback) {
            float[] operands = new float[MAX_STACK];
            return find(key, operands) > 0 ? (int) operands[0] : fallback;
        }

        float value(int key, int index) {
            float[] operands = new float[MAX_STACK];
            return find(key, operands) > index ? operands[index] : 0;
        }

        private int find(int key, float[] operands) {
            float[] values = new float[MAX_STACK];
            int count = 0;
            int at = start;
            while (at < end) {
                int b = u8(at++);
                if (b <= 27 || b == 31) {
                    int op = b;
                    if (b == 12) {
                        op = 0x0C00 | u8(at++);
                    }
                    if (op == DICT_VSINDEX && cff2) {
                        vsindex = count == 0 ? 0 : (int) values[0];
                    }
                    if (op == DICT_BLEND && cff2) {
                        int blended = count == 0 ? 0 : (int) values[count - 1];
                        count = Math.max(0, count - 1 - blended * regions());
                        continue;
                    }
                    if (op == key) {
                        if (operands != null) {
                            System.arraycopy(values, 0, operands, 0, count);
                        }
                        return count;
                    }
                    count = 0;
                    continue;
                }
                float value;
                if (b == 28) {
                    value = data.getShort(at);
                    at += 2;
                } else if (b == 29) {
                    value = data.getInt(at);
                    at += 4;
                } else if (b == 30) {
                    at = real(at);
                    value = 0;
                } else if (b >= 32 && b <= 246) {
                    value = b - 139;
                } else if (b >= 247 && b <= 250) {
                    value = (b - 247) * 256 + u8(at++) + 108;
                } else if (b >= 251 && b <= 254) {
                    value = -(b - 251) * 256 - u8(at++) - 108;
                } else {
                    throw new IllegalStateException("dict byte " + b);
                }
                if (count < MAX_STACK) {
                    values[count++] = value;
                }
            }
            return -1;
        }

        // skips a packed decimal real
        private int real(int at) {
            while (at < end) {
                int b = u8(at++);
                if ((b & 0x0F) == 0x0F || (b >> 4) == 0x0F) {
                    break;
                }
            }
            return at;
        }
    }
}
