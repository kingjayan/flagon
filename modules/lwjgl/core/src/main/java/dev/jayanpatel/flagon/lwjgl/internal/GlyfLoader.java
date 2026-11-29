package dev.jayanpatel.flagon.lwjgl.internal;

import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulFix;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

// freetype 2.14's glyf loader (ttgload.c load_truetype_glyph), hinting through Hinter
public final class GlyfLoader {
    public static final int INVALID_TABLE = 0x08;
    public static final int INVALID_GLYPH_INDEX = 0x10;
    public static final int INVALID_OUTLINE = 0x14;
    public static final int INVALID_COMPOSITE = 0x15;
    public static final int TOO_MANY_HINTS = 0x16;
    public static final int INVALID_STREAM_OPERATION = 0x55;

    private static final int ARGS_ARE_WORDS = 0x0001;
    private static final int ARGS_ARE_XY_VALUES = 0x0002;
    private static final int ROUND_XY_TO_GRID = 0x0004;
    private static final int WE_HAVE_A_SCALE = 0x0008;
    private static final int MORE_COMPONENTS = 0x0020;
    private static final int WE_HAVE_AN_XY_SCALE = 0x0040;
    private static final int WE_HAVE_A_2X2 = 0x0080;
    private static final int WE_HAVE_INSTR = 0x0100;
    private static final int USE_MY_METRICS = 0x0200;
    private static final int OVERLAP_COMPOUND = 0x0400;
    private static final int SCALED_COMPONENT_OFFSET = 0x0800;

    private static final int REPEAT_FLAG = 0x08;
    private static final int X_SHORT_VECTOR = 0x02;
    private static final int Y_SHORT_VECTOR = 0x04;
    private static final int X_POSITIVE = 0x10;
    private static final int Y_POSITIVE = 0x20;
    private static final int OVERLAP_SIMPLE = 0x40;

    private final TrueType font;
    private final ByteBuffer data;

    // load settings
    private boolean noScale;
    private boolean hinted;
    private boolean noRecurse;
    private long xScale;
    private long yScale;
    private Hinter exec;
    private boolean halfAdvancePhantoms;

    // the outline so far; phantom points sit past points
    public long[] x = new long[64];
    public long[] y = new long[64];
    public byte[] tags = new byte[64];
    public int[] contours = new int[16];
    private long[] orgX = new long[64];
    private long[] orgY = new long[64];
    private long[] orusX = new long[64];
    private long[] orusY = new long[64];
    public int points;
    public int contourCount;
    public boolean overlap;
    public boolean composite;
    public int subglyphCount;

    // TT_Loader fields
    public long pp1x;
    public long pp1y;
    public long pp2x;
    public long pp2y;
    public long pp3x;
    public long pp3y;
    public long pp4x;
    public long pp4y;
    public long linear;
    private boolean linearDefined;
    public long vadvance;
    private long advance;
    private long leftBearing;
    private long topBearing;
    public int boxXMin;
    public int boxYMin;
    public int boxXMax;
    public int boxYMax;
    private int contoursHeader;
    private long byteLength;
    private long instructionsAt;
    private final List<Integer> composites = new ArrayList<>();
    private int firstSubglyphFlags;

    public GlyfLoader(TrueType font) {
        this.font = font;
        this.data = font.data();
    }

    // tt_loader_init's part that does not touch the bytecode: exec is null when unhinted
    public void reset(boolean noScale, boolean hinted, boolean noRecurse, long xScale, long yScale,
                      Hinter exec, boolean halfAdvancePhantoms) {
        this.noScale = noScale;
        this.hinted = hinted;
        this.noRecurse = noRecurse;
        this.xScale = noScale ? 0x10000 : xScale;
        this.yScale = noScale ? 0x10000 : yScale;
        this.exec = exec;
        this.halfAdvancePhantoms = halfAdvancePhantoms;
        points = 0;
        contourCount = 0;
        overlap = false;
        composite = false;
        subglyphCount = 0;
        linear = 0;
        linearDefined = false;
        composites.clear();
        firstSubglyphFlags = -1;
        pp1x = 0;
        pp1y = 0;
        pp2x = 0;
        pp2y = 0;
        pp3x = 0;
        pp3y = 0;
        pp4x = 0;
        pp4y = 0;
        vadvance = 0;
        advance = 0;
        leftBearing = 0;
        topBearing = 0;
        boxXMin = 0;
        boxYMin = 0;
        boxXMax = 0;
        boxYMax = 0;
    }

    private void reserve(int count) {
        if (count > x.length) {
            int size = Math.max(count, 2 * x.length);
            x = java.util.Arrays.copyOf(x, size);
            y = java.util.Arrays.copyOf(y, size);
            tags = java.util.Arrays.copyOf(tags, size);
            orgX = java.util.Arrays.copyOf(orgX, size);
            orgY = java.util.Arrays.copyOf(orgY, size);
            orusX = java.util.Arrays.copyOf(orusX, size);
            orusY = java.util.Arrays.copyOf(orusY, size);
        }
    }

    private void reserveContours(int count) {
        if (count > contours.length) {
            contours = java.util.Arrays.copyOf(contours, Math.max(count, 2 * contours.length));
        }
    }

    // load_truetype_glyph
    public int load(int glyph, int depth, boolean headerOnly) {
        if (depth > 100) {
            return INVALID_COMPOSITE;
        }
        if (glyph < 0 || glyph >= font.glyphCount) {
            return INVALID_GLYPH_INDEX;
        }
        long[] place = font.location(glyph);
        long offset = place[0];
        byteLength = place[1];
        long start = font.glyfStart() + offset;
        if (byteLength > 0) {
            if (font.glyfStart() <= 0) {
                return INVALID_TABLE;
            }
            if (start + byteLength > data.limit()) {
                return INVALID_STREAM_OPERATION;
            }
            if (byteLength < 10) {
                return INVALID_OUTLINE;
            }
            int at = (int) start;
            contoursHeader = data.getShort(at);
            boxXMin = data.getShort(at + 2);
            boxYMin = data.getShort(at + 4);
            boxXMax = data.getShort(at + 6);
            boxYMax = data.getShort(at + 8);
        }
        if (byteLength == 0 || contoursHeader == 0) {
            boxXMin = 0;
            boxYMin = 0;
            boxXMax = 0;
            boxYMax = 0;
        }
        metrics(glyph);
        if (headerOnly) {
            return 0;
        }
        setPhantoms();
        if (byteLength == 0 || contoursHeader == 0) {
            if (!noScale) {
                scalePhantoms();
            }
            return 0;
        }
        int limit = (int) (start + byteLength);
        if (contoursHeader > 0) {
            int error = readSimple((int) start + 10, limit);
            if (error != 0) {
                return error;
            }
            return processSimple();
        }
        contoursHeader = -1;
        return loadComposite(glyph, depth, (int) start + 10, limit);
    }

    // tt_get_metrics
    private void metrics(int glyph) {
        int[] horizontal = font.metrics(false, glyph);
        leftBearing = horizontal[0];
        advance = horizontal[1];
        if (font.hasVertical()) {
            int[] vertical = font.metrics(true, glyph);
            topBearing = vertical[0];
            vadvance = vertical[1];
        } else if (font.hasOs2) {
            topBearing = (short) (font.typoAscender - boxYMax);
            vadvance = Math.abs(font.typoAscender - font.typoDescender) & 0xFFFF;
        } else {
            topBearing = (short) (font.hheaAscender - boxYMax);
            vadvance = Math.abs(font.hheaAscender - font.hheaDescender) & 0xFFFF;
        }
        if (!linearDefined) {
            linearDefined = true;
            linear = advance;
        }
    }

    // tt_loader_set_pp
    private void setPhantoms() {
        pp1x = boxXMin - leftBearing;
        pp1y = 0;
        pp2x = pp1x + advance;
        pp2y = 0;
        pp3x = 0;
        pp3y = boxYMax + topBearing;
        pp4x = 0;
        pp4y = pp3y - vadvance;
        if (halfAdvancePhantoms) {
            pp3x = advance / 2;
            pp4x = advance / 2;
        }
    }

    private void scalePhantoms() {
        pp1x = mulFix(pp1x, xScale);
        pp2x = mulFix(pp2x, xScale);
        pp3x = mulFix(pp3x, xScale);
        pp3y = mulFix(pp3y, yScale);
        pp4x = mulFix(pp4x, xScale);
        pp4y = mulFix(pp4y, yScale);
    }

    // TT_Load_Simple_Glyph, appending at points
    private int readSimple(int at, int limit) {
        int count = contoursHeader;
        if (count >= 0xFFF || at + 2 * count + 2 > limit) {
            return INVALID_OUTLINE;
        }
        reserveContours(contourCount + count);
        int last = -1;
        for (int contour = 0; contour < count; contour++) {
            int end = data.getShort(at) & 0xFFFF;
            at += 2;
            if (end <= last) {
                return INVALID_OUTLINE;
            }
            last = end;
            contours[contourCount + contour] = end;
        }
        int total = last + 1;
        reserve(points + total + 4);
        int instructions = data.getShort(at) & 0xFFFF;
        at += 2;
        if (at + instructions > limit) {
            return TOO_MANY_HINTS;
        }
        if (hinted) {
            byte[] code = new byte[instructions];
            for (int index = 0; index < instructions; index++) {
                code[index] = data.get(at + index);
            }
            exec.glyphInstructions = code;
        }
        at += instructions;
        int base = points;
        int flag = base;
        int flagLimit = base + total;
        while (flag < flagLimit) {
            if (at + 1 > limit) {
                return INVALID_OUTLINE;
            }
            byte value = data.get(at++);
            tags[flag++] = value;
            if ((value & REPEAT_FLAG) != 0) {
                if (at + 1 > limit) {
                    return INVALID_OUTLINE;
                }
                int repeat = data.get(at++) & 0xFF;
                if (flag + repeat > flagLimit) {
                    return INVALID_OUTLINE;
                }
                for (; repeat > 0; repeat--) {
                    tags[flag++] = value;
                }
            }
        }
        if (total > 0 && (tags[base] & OVERLAP_SIMPLE) != 0) {
            overlap = true;
        }
        long position = 0;
        for (int point = base; point < flagLimit; point++) {
            int value = tags[point];
            long delta = 0;
            if ((value & X_SHORT_VECTOR) != 0) {
                if (at + 1 > limit) {
                    return INVALID_OUTLINE;
                }
                delta = data.get(at++) & 0xFF;
                if ((value & X_POSITIVE) == 0) {
                    delta = -delta;
                }
            } else if ((value & X_POSITIVE) == 0) {
                if (at + 2 > limit) {
                    return INVALID_OUTLINE;
                }
                delta = data.getShort(at);
                at += 2;
            }
            position += delta;
            x[point] = position;
        }
        position = 0;
        for (int point = base; point < flagLimit; point++) {
            int value = tags[point];
            long delta = 0;
            if ((value & Y_SHORT_VECTOR) != 0) {
                if (at + 1 > limit) {
                    return INVALID_OUTLINE;
                }
                delta = data.get(at++) & 0xFF;
                if ((value & Y_POSITIVE) == 0) {
                    delta = -delta;
                }
            } else if ((value & Y_POSITIVE) == 0) {
                if (at + 2 > limit) {
                    return INVALID_OUTLINE;
                }
                delta = data.getShort(at);
                at += 2;
            }
            position += delta;
            y[point] = position;
            tags[point] = (byte) (value & 1);
        }
        pendingPoints = total;
        pendingContours = count;
        return 0;
    }

    private int pendingPoints;
    private int pendingContours;

    // TT_Process_Simple_Glyph, then FT_GlyphLoader_Add
    private int processSimple() {
        int base = points;
        int total = pendingPoints;
        int count = pendingContours;
        x[base + total] = pp1x;
        y[base + total] = pp1y;
        x[base + total + 1] = pp2x;
        y[base + total + 1] = pp2y;
        x[base + total + 2] = pp3x;
        y[base + total + 2] = pp3y;
        x[base + total + 3] = pp4x;
        y[base + total + 3] = pp4y;
        int all = total + 4;
        if (hinted) {
            System.arraycopy(x, base, orusX, base, all);
            System.arraycopy(y, base, orusY, base, all);
        }
        if (!noScale) {
            for (int point = base; point < base + all; point++) {
                x[point] = mulFix(x[point], xScale);
                y[point] = mulFix(y[point], yScale);
            }
        }
        pp1x = x[base + all - 4];
        pp1y = y[base + all - 4];
        pp2x = x[base + all - 3];
        pp2y = y[base + all - 3];
        pp3x = x[base + all - 2];
        pp3y = y[base + all - 2];
        pp4x = x[base + all - 1];
        pp4y = y[base + all - 1];
        if (hinted) {
            Hinter.Zone zone = exec.pts;
            zone.orgX = orgX;
            zone.orgY = orgY;
            zone.curX = x;
            zone.curY = y;
            zone.orusX = orusX;
            zone.orusY = orusY;
            zone.tags = tags;
            zone.contours = contours;
            zone.start = base;
            zone.contourStart = contourCount;
            zone.points = all;
            zone.contourCount = count;
            zone.firstPoint = 0;
            int error = hint(false, base);
            if (error != 0) {
                return error;
            }
        }
        for (int contour = contourCount; contour < contourCount + count; contour++) {
            contours[contour] += base;
        }
        points += total;
        contourCount += count;
        return 0;
    }

    // TT_Hint_Glyph over exec.pts; scanTag is where freetype stores the scan mode
    private int hint(boolean compound, int scanTag) {
        Hinter.Zone zone = exec.pts;
        int instructions = exec.glyphInstructions.length;
        int s = zone.start;
        if (instructions > 0) {
            System.arraycopy(zone.curX, s, zone.orgX, s, zone.points);
            System.arraycopy(zone.curY, s, zone.orgY, s, zone.points);
        }
        if (compound) {
            exec.xScale = 0x10000;
            exec.yScale = 0x10000;
            System.arraycopy(zone.curX, s, zone.orusX, s, zone.points);
            System.arraycopy(zone.curY, s, zone.orusY, s, zone.points);
        } else {
            exec.xScale = xScale;
            exec.yScale = yScale;
        }
        int n = s + zone.points;
        zone.curX[n - 4] = (zone.curX[n - 4] + 32) & ~63L;
        zone.curX[n - 3] = (zone.curX[n - 3] + 32) & ~63L;
        zone.curY[n - 2] = (zone.curY[n - 2] + 32) & ~63L;
        zone.curY[n - 1] = (zone.curY[n - 1] + 32) & ~63L;
        if (instructions > 0) {
            int error = exec.runGlyph(compound);
            if (error != 0 && exec.isPedantic()) {
                return error;
            }
            tags[scanTag] |= (byte) (exec.state.scanType << 5 | Hinter.HAS_SCANMODE);
        }
        if (exec.backwardCompatibility != 0) {
            return 0;
        }
        pp1x = zone.curX[n - 4];
        pp1y = zone.curY[n - 4];
        pp2x = zone.curX[n - 3];
        pp2y = zone.curY[n - 3];
        pp3x = zone.curX[n - 2];
        pp3y = zone.curY[n - 2];
        pp4x = zone.curX[n - 1];
        pp4y = zone.curY[n - 1];
        return 0;
    }

    private static final class Subglyph {
        int flags;
        int index;
        int arg1;
        int arg2;
        long xx = 0x10000;
        long xy;
        long yx;
        long yy = 0x10000;
    }

    private int loadComposite(int glyph, int depth, int at, int limit) {
        for (int level = depth; level < composites.size(); level++) {
            composites.set(level, -1);
        }
        if (composites.contains(glyph)) {
            return INVALID_COMPOSITE;
        }
        if (depth < composites.size()) {
            composites.set(depth, glyph);
        } else {
            composites.add(glyph);
        }
        int startPoint = points;
        int startContour = contourCount;
        List<Subglyph> parts = new ArrayList<>();
        Subglyph part;
        do {
            if (at + 4 > limit) {
                return INVALID_COMPOSITE;
            }
            part = new Subglyph();
            part.flags = data.getShort(at) & 0xFFFF;
            part.index = data.getShort(at + 2) & 0xFFFF;
            at += 4;
            if (part.index >= font.glyphCount) {
                return INVALID_COMPOSITE;
            }
            int count = 2;
            if ((part.flags & ARGS_ARE_WORDS) != 0) {
                count += 2;
            }
            if ((part.flags & WE_HAVE_A_SCALE) != 0) {
                count += 2;
            } else if ((part.flags & WE_HAVE_AN_XY_SCALE) != 0) {
                count += 4;
            } else if ((part.flags & WE_HAVE_A_2X2) != 0) {
                count += 8;
            }
            if (at + count > limit) {
                return INVALID_COMPOSITE;
            }
            boolean words = (part.flags & ARGS_ARE_WORDS) != 0;
            if ((part.flags & ARGS_ARE_XY_VALUES) != 0) {
                part.arg1 = words ? data.getShort(at) : data.get(at);
                part.arg2 = words ? data.getShort(at + 2) : data.get(at + 1);
            } else {
                part.arg1 = words ? data.getShort(at) & 0xFFFF : data.get(at) & 0xFF;
                part.arg2 = words ? data.getShort(at + 2) & 0xFFFF : data.get(at + 1) & 0xFF;
            }
            at += words ? 4 : 2;
            if ((part.flags & WE_HAVE_A_SCALE) != 0) {
                part.xx = data.getShort(at) * 4L;
                part.yy = part.xx;
                at += 2;
            } else if ((part.flags & WE_HAVE_AN_XY_SCALE) != 0) {
                part.xx = data.getShort(at) * 4L;
                part.yy = data.getShort(at + 2) * 4L;
                at += 4;
            } else if ((part.flags & WE_HAVE_A_2X2) != 0) {
                part.xx = data.getShort(at) * 4L;
                part.yx = data.getShort(at + 2) * 4L;
                part.xy = data.getShort(at + 4) * 4L;
                part.yy = data.getShort(at + 6) * 4L;
                at += 8;
            }
            parts.add(part);
        } while ((part.flags & MORE_COMPONENTS) != 0);
        if (firstSubglyphFlags < 0) {
            firstSubglyphFlags = parts.get(0).flags;
        }
        long instructions = at;
        if (!noScale) {
            scalePhantoms();
        }
        if (noRecurse) {
            composite = true;
            subglyphCount += parts.size();
            return 0;
        }
        long ownLength = byteLength;
        int numPoints = startPoint;
        Subglyph last = null;
        for (Subglyph sub : parts) {
            long[] saved = {pp1x, pp1y, pp2x, pp2y, pp3x, pp3y, pp4x, pp4y};
            long savedLinear = linear;
            long savedVertical = vadvance;
            int basePoints = points;
            int error = load(sub.index, depth + 1, false);
            if (error != 0) {
                return error;
            }
            if ((sub.flags & USE_MY_METRICS) == 0) {
                pp1x = saved[0];
                pp1y = saved[1];
                pp2x = saved[2];
                pp2y = saved[3];
                pp3x = saved[4];
                pp3y = saved[5];
                pp4x = saved[6];
                pp4y = saved[7];
                linear = savedLinear;
                vadvance = savedVertical;
            }
            last = sub;
            numPoints = points;
            if (numPoints == basePoints) {
                continue;
            }
            error = component(sub, startPoint, basePoints);
            if (error != 0) {
                return error;
            }
        }
        byteLength = ownLength;
        instructionsAt = instructions;
        if (hinted && last != null && (last.flags & WE_HAVE_INSTR) != 0
                && numPoints > startPoint) {
            int error = processComposite(startPoint, startContour);
            if (error != 0) {
                return error;
            }
        }
        if ((firstSubglyphFlags & OVERLAP_COMPOUND) != 0) {
            overlap = true;
        }
        return 0;
    }

    // TT_Process_Composite_Component
    private int component(Subglyph sub, int startPoint, int basePoints) {
        boolean scaled = (sub.flags & (WE_HAVE_A_SCALE | WE_HAVE_AN_XY_SCALE | WE_HAVE_A_2X2))
                != 0;
        if (scaled) {
            for (int point = basePoints; point < points; point++) {
                long px = x[point];
                long py = y[point];
                x[point] = mulFix(px, sub.xx) + mulFix(py, sub.xy);
                y[point] = mulFix(px, sub.yx) + mulFix(py, sub.yy);
            }
        }
        long dx;
        long dy;
        if ((sub.flags & ARGS_ARE_XY_VALUES) == 0) {
            long k = Integer.toUnsignedLong(sub.arg1) + startPoint;
            long l = Integer.toUnsignedLong(sub.arg2) + basePoints;
            if (k >= basePoints || l >= points) {
                return INVALID_COMPOSITE;
            }
            dx = x[(int) k] - x[(int) l];
            dy = y[(int) k] - y[(int) l];
        } else {
            dx = sub.arg1;
            dy = sub.arg2;
            if (dx == 0 && dy == 0) {
                return 0;
            }
            if (scaled && (sub.flags & SCALED_COMPONENT_OFFSET) != 0) {
                dx = mulFix(dx, Fixed.length(sub.xx, sub.xy));
                dy = mulFix(dy, Fixed.length(sub.yy, sub.yx));
            }
            if (!noScale) {
                dx = mulFix(dx, xScale);
                dy = mulFix(dy, yScale);
                if ((sub.flags & ROUND_XY_TO_GRID) != 0 && hinted) {
                    if (exec.backwardCompatibility == 0) {
                        dx = (dx + 32) & ~63L;
                    }
                    dy = (dy + 32) & ~63L;
                }
            }
        }
        if (dx != 0 || dy != 0) {
            for (int point = basePoints; point < points; point++) {
                x[point] += dx;
                y[point] += dy;
            }
        }
        return 0;
    }

    // TT_Process_Composite_Glyph
    private int processComposite(int startPoint, int startContour) {
        reserve(points + 4);
        x[points] = pp1x;
        y[points] = pp1y;
        x[points + 1] = pp2x;
        y[points + 1] = pp2y;
        x[points + 2] = pp3x;
        y[points + 2] = pp3y;
        x[points + 3] = pp4x;
        y[points + 3] = pp4y;
        exec.glyphInstructions = new byte[0];
        if (instructionsAt + 2 > data.limit()) {
            return INVALID_STREAM_OPERATION;
        }
        int count = data.getShort((int) instructionsAt) & 0xFFFF;
        if (count == 0) {
            return 0;
        }
        if (count > byteLength) {
            return TOO_MANY_HINTS;
        }
        if (instructionsAt + 2 + count > data.limit()) {
            return INVALID_STREAM_OPERATION;
        }
        byte[] code = new byte[count];
        for (int index = 0; index < count; index++) {
            code[index] = data.get((int) instructionsAt + 2 + index);
        }
        exec.glyphInstructions = code;
        Hinter.Zone zone = exec.pts;
        zone.orgX = orgX;
        zone.orgY = orgY;
        zone.curX = x;
        zone.curY = y;
        zone.orusX = orusX;
        zone.orusY = orusY;
        zone.tags = tags;
        zone.contours = contours;
        zone.start = startPoint;
        zone.contourStart = startContour;
        zone.points = points + 4 - startPoint;
        zone.contourCount = contourCount - startContour;
        zone.firstPoint = startPoint;
        for (int point = startPoint; point < points; point++) {
            tags[point] &= ~Hinter.TOUCH_BOTH;
        }
        return hint(true, points);
    }
}
