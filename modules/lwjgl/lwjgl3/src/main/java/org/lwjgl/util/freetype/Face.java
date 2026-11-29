package org.lwjgl.util.freetype;

import static org.lwjgl.util.freetype.FreeType.*;

import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.divFix;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulDiv;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulFix;

import dev.jayanpatel.flagon.lwjgl.internal.GlyphRaster;
import dev.jayanpatel.flagon.lwjgl.internal.SignedDistance;
import dev.jayanpatel.flagon.lwjgl.internal.TrueType;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

// one face with its size and glyph slot, scaled and rounded as freetype does
final class Face {
    private static final int UCS4_PLATFORM_ENCODING = 10;

    final long library;
    final TrueType font;
    final int index;
    final long handle;
    final long slotHandle;
    final long faceFlags;
    final long styleFlags;
    final short height;
    final ByteBuffer familyName;
    final ByteBuffer styleName;
    final long[] charmaps;
    final FT_Face view;
    final FT_GlyphSlot slot;
    final FT_Size size;
    int references = 1;
    int charmap = -1;

    int xPpem;
    int yPpem;
    long xScale;
    long yScale;
    long hintedXScale;
    long hintedYScale;
    long ascender;
    long descender;
    long lineHeight;
    long maxAdvance;

    int glyphIndex;
    int format = FT_GLYPH_FORMAT_NONE;
    long glyphWidth;
    long glyphHeight;
    long bearingX;
    long bearingY;
    long horiAdvance;
    long vertBearingX;
    long vertBearingY;
    long vertAdvance;
    long linearHoriAdvance;
    long linearVertAdvance;
    final FT_Vector advance = FT_Vector.create();

    int points;
    int contours;
    boolean overlap;
    long[] x = new long[0];
    long[] y = new long[0];
    byte[] tags = new byte[0];
    short[] ends = new short[0];

    int rows;
    int width;
    int pitch;
    int pixelMode;
    short grays;
    int left;
    int top;
    ByteBuffer pixels;

    Face(long library, TrueType font, int index) {
        this.library = library;
        this.font = font;
        this.index = index;
        long flags = FT_FACE_FLAG_SCALABLE | FT_FACE_FLAG_SFNT | FT_FACE_FLAG_HORIZONTAL;
        if (font.hasKerning()) {
            flags |= FT_FACE_FLAG_KERNING;
        }
        if (font.fixedPitch) {
            flags |= FT_FACE_FLAG_FIXED_WIDTH;
        }
        if (font.hasVertical()) {
            flags |= FT_FACE_FLAG_VERTICAL;
        }
        if (font.isCidKeyed()) {
            flags |= FT_FACE_FLAG_CID_KEYED;
        }
        faceFlags = flags;
        boolean bold = font.hasOs2 ? (font.fsSelection & 32) != 0 : (font.macStyle & 1) != 0;
        boolean italic = font.hasOs2 ? (font.fsSelection & 513) != 0
                : (font.macStyle & 2) != 0;
        styleFlags = (bold ? FT_STYLE_FLAG_BOLD : 0) | (italic ? FT_STYLE_FLAG_ITALIC : 0);
        height = (short) font.height;
        familyName = font.family == null ? null : MemoryUtil.memUTF8(font.family);
        styleName = font.style == null ? null : MemoryUtil.memUTF8(font.style);
        handle = Handles.add(this);
        view = new FT_Face(this);
        slot = new FT_GlyphSlot(this);
        slotHandle = Handles.add(slot);
        size = new FT_Size(this);
        charmaps = new long[font.charmaps.size()];
        for (int at = 0; at < charmaps.length; at++) {
            charmaps[at] = Handles.add(new FT_CharMap(this, at));
        }
        charmap = unicodeCharmap();
        if (charmap < 0 && charmaps.length == 1) {
            charmap = 0;
        }
    }

    void drop() {
        Handles.drop(handle);
        Handles.drop(slotHandle);
        for (long map : charmaps) {
            Handles.drop(map);
        }
    }

    FT_CharMap charmapView(int at) {
        return Handles.get(charmaps[at], FT_CharMap.class);
    }

    static int encodingOf(TrueType.Charmap map) {
        if (map.platform == 0) {
            return FT_ENCODING_UNICODE;
        }
        if (map.platform == 1) {
            return map.encoding == 0 ? FT_ENCODING_APPLE_ROMAN : FT_ENCODING_NONE;
        }
        if (map.platform != 3) {
            return FT_ENCODING_NONE;
        }
        return switch (map.encoding) {
            case 0 -> FT_ENCODING_MS_SYMBOL;
            case 1, UCS4_PLATFORM_ENCODING -> FT_ENCODING_UNICODE;
            case 2 -> FT_ENCODING_SJIS;
            case 3 -> FT_ENCODING_PRC;
            case 4 -> FT_ENCODING_BIG5;
            case 5 -> FT_ENCODING_WANSUNG;
            case 6 -> FT_ENCODING_JOHAB;
            default -> FT_ENCODING_NONE;
        };
    }

    // a full unicode map first, as freetype picks
    int unicodeCharmap() {
        int basic = -1;
        for (int at = font.charmaps.size() - 1; at >= 0; at--) {
            TrueType.Charmap map = font.charmaps.get(at);
            if (encodingOf(map) != FT_ENCODING_UNICODE) {
                continue;
            }
            if ((map.platform == 3 && map.encoding == UCS4_PLATFORM_ENCODING)
                    || (map.platform == 0 && map.encoding >= 4)) {
                return at;
            }
            basic = at;
        }
        return basic;
    }

    int glyphFor(long code) {
        if (charmap < 0) {
            return 0;
        }
        return font.charmaps.get(charmap).glyph(code);
    }

    int setPixelSizes(int pixelWidth, int pixelHeight) {
        int wide = pixelWidth == 0 ? pixelHeight : pixelWidth;
        int high = pixelHeight == 0 ? pixelWidth : pixelHeight;
        return request(Math.max(1, wide) * 64L, Math.max(1, high) * 64L);
    }

    int setCharSize(long charWidth, long charHeight, int horizontal, int vertical) {
        long wide = Math.max(64, charWidth == 0 ? charHeight : charWidth);
        long high = Math.max(64, charHeight == 0 ? charWidth : charHeight);
        int across = horizontal == 0 ? vertical : horizontal;
        int down = vertical == 0 ? horizontal : vertical;
        if (across == 0) {
            across = 72;
            down = 72;
        }
        return request((wide * across + 36) / 72, (high * down + 36) / 72);
    }

    // a nominal request; truetype hints on integer ppem scales when head flag 8 is set
    private int request(long scaledWidth, long scaledHeight) {
        int units = font.unitsPerEm;
        xScale = divFix(scaledWidth, units);
        yScale = divFix(scaledHeight, units);
        xPpem = (int) ((scaledWidth + 32) >> 6);
        yPpem = (int) ((scaledHeight + 32) >> 6);
        if (xPpem == 0 || yPpem == 0) {
            return FT_Err_Invalid_PPem;
        }
        ascender = ceil(mulFix(font.ascender, yScale));
        descender = floor(mulFix(font.descender, yScale));
        lineHeight = round(mulFix(height, yScale));
        maxAdvance = round(mulFix(font.advanceWidthMax, xScale));
        hintedXScale = xScale;
        hintedYScale = yScale;
        if ((font.headFlags & 8) != 0 && !font.isCff()) {
            hintedXScale = divFix(xPpem * 64L, units);
            hintedYScale = divFix(yPpem * 64L, units);
        }
        return FT_Err_Ok;
    }

    int load(int glyph, int flags) {
        if (glyph < 0 || glyph >= font.glyphCount) {
            return FT_Err_Invalid_Argument;
        }
        if (xPpem == 0 || yPpem == 0) {
            flags |= FT_LOAD_NO_SCALE;
        }
        if ((flags & FT_LOAD_NO_RECURSE) != 0) {
            flags |= FT_LOAD_NO_SCALE | FT_LOAD_IGNORE_TRANSFORM;
        }
        if ((flags & FT_LOAD_NO_SCALE) != 0) {
            flags = (flags | FT_LOAD_NO_HINTING | FT_LOAD_NO_BITMAP) & ~FT_LOAD_RENDER;
        }
        if ((flags & FT_LOAD_BITMAP_METRICS_ONLY) != 0) {
            flags &= ~FT_LOAD_RENDER;
        }
        clear();
        TrueType.Outline outline;
        try {
            outline = font.outline(glyph);
        } catch (RuntimeException broken) {
            return FT_Err_Invalid_Outline;
        }
        boolean unscaled = (flags & FT_LOAD_NO_SCALE) != 0;
        boolean hinted = (flags & FT_LOAD_NO_HINTING) == 0;
        long sx = unscaled ? 0x10000 : hinted ? hintedXScale : xScale;
        long sy = unscaled ? 0x10000 : hinted ? hintedYScale : yScale;
        copy(outline, sx, sy, font.isCff());
        glyphIndex = glyph;
        format = FT_GLYPH_FORMAT_OUTLINE;
        if (font.isCff()) {
            cffMetrics(glyph, flags, sx, sy);
        } else {
            glyfMetrics(glyph, unscaled, sx, sy);
        }
        boolean vertical = (flags & FT_LOAD_VERTICAL_LAYOUT) != 0;
        if (hinted) {
            gridFit(vertical);
        }
        if (vertical) {
            advance.set(0, vertAdvance);
        } else {
            advance.set(horiAdvance, 0);
        }
        if ((flags & FT_LOAD_LINEAR_DESIGN) == 0) {
            linearHoriAdvance = mulDiv(linearHoriAdvance, xScale, 64);
            linearVertAdvance = mulDiv(linearVertAdvance, yScale, 64);
        }
        if (unscaled) {
            return FT_Err_Ok;
        }
        int mode = FT_LOAD_TARGET_MODE(flags);
        if (mode == FT_RENDER_MODE_NORMAL && (flags & FT_LOAD_MONOCHROME) != 0) {
            mode = FT_RENDER_MODE_MONO;
        }
        if ((flags & FT_LOAD_RENDER) != 0) {
            return render(mode);
        }
        preset(mode);
        return FT_Err_Ok;
    }

    private void clear() {
        format = FT_GLYPH_FORMAT_NONE;
        glyphWidth = 0;
        glyphHeight = 0;
        bearingX = 0;
        bearingY = 0;
        horiAdvance = 0;
        vertBearingX = 0;
        vertBearingY = 0;
        vertAdvance = 0;
        linearHoriAdvance = 0;
        linearVertAdvance = 0;
        advance.set(0, 0);
        points = 0;
        contours = 0;
        rows = 0;
        width = 0;
        pitch = 0;
        pixelMode = FT_PIXEL_MODE_NONE;
        grays = 0;
        left = 0;
        top = 0;
        pixels = null;
    }

    // cff points are whole font units before scaling, as freetype keeps them
    private void copy(TrueType.Outline outline, long sx, long sy, boolean floor) {
        points = outline.size;
        contours = outline.contours;
        overlap = outline.overlap;
        x = new long[points];
        y = new long[points];
        tags = new byte[points];
        ends = new short[contours];
        for (int point = 0; point < points; point++) {
            long px = floor ? (long) Math.floor(outline.x[point]) : Math.round(outline.x[point]);
            long py = floor ? (long) Math.floor(outline.y[point]) : Math.round(outline.y[point]);
            x[point] = sx == 0x10000 ? px : mulFix(px, sx);
            y[point] = sy == 0x10000 ? py : mulFix(py, sy);
            tags[point] = outline.tags[point];
        }
        for (int contour = 0; contour < contours; contour++) {
            ends[contour] = (short) outline.ends[contour];
        }
        long[] box = box();
        bearingX = box[0];
        bearingY = box[3];
        glyphWidth = box[2] - box[0];
        glyphHeight = box[3] - box[1];
    }

    // control box as xMin, yMin, xMax, yMax
    private long[] box() {
        if (points == 0) {
            return new long[4];
        }
        long[] box = {Long.MAX_VALUE, Long.MAX_VALUE, Long.MIN_VALUE, Long.MIN_VALUE};
        for (int point = 0; point < points; point++) {
            box[0] = Math.min(box[0], x[point]);
            box[1] = Math.min(box[1], y[point]);
            box[2] = Math.max(box[2], x[point]);
            box[3] = Math.max(box[3], y[point]);
        }
        return box;
    }

    private long madeUpVerticalAdvance() {
        return font.hasOs2 ? font.typoAscender - font.typoDescender
                : font.hheaAscender - font.hheaDescender;
    }

    private void glyfMetrics(int glyph, boolean unscaled, long sx, long sy) {
        int units = font.advance(glyph);
        long origin = font.glyphXMin(glyph) - font.leftBearing(glyph);
        long left = unscaled ? origin : mulFix(origin, sx);
        long right = unscaled ? origin + units : mulFix(origin + units, sx);
        horiAdvance = right - left;
        linearHoriAdvance = units;
        long top;
        long vertical;
        if (font.hasVertical()) {
            long above = font.glyphYMax(glyph) + font.topBearing(glyph);
            long below = above - font.verticalAdvance(glyph);
            long scaledAbove = unscaled ? above : mulFix(above, sy);
            long scaledBelow = unscaled ? below : mulFix(below, sy);
            top = (short) divFix(scaledAbove - bearingY, sy);
            vertical = scaledAbove <= scaledBelow ? 0
                    : (divFix(scaledAbove - scaledBelow, sy) & 0xFFFF);
        } else {
            long tall = (short) divFix(glyphHeight, sy);
            vertical = madeUpVerticalAdvance();
            top = (vertical - tall) / 2;
        }
        linearVertAdvance = vertical;
        if (!unscaled) {
            top = mulFix(top, sy);
            vertical = mulFix(vertical, sy);
        }
        vertBearingX = bearingX - horiAdvance / 2;
        vertBearingY = top;
        vertAdvance = vertical;
    }

    private void cffMetrics(int glyph, int flags, long sx, long sy) {
        horiAdvance = font.advance(glyph);
        linearHoriAdvance = horiAdvance;
        long topBearing = 0;
        if (font.hasVertical()) {
            topBearing = font.topBearing(glyph);
            vertAdvance = font.verticalAdvance(glyph);
        } else {
            vertAdvance = madeUpVerticalAdvance();
        }
        linearVertAdvance = vertAdvance;
        horiAdvance = mulFix(horiAdvance, sx);
        vertAdvance = mulFix(vertAdvance, sy);
        if (font.hasVertical()) {
            vertBearingX = bearingX - horiAdvance / 2;
            vertBearingY = mulFix(topBearing, sy);
        } else if ((flags & FT_LOAD_VERTICAL_LAYOUT) != 0) {
            long tall = glyphHeight;
            if (bearingY < 0) {
                tall = Math.max(tall, bearingY);
            } else if (bearingY > 0) {
                tall -= bearingY;
            }
            long vertical = vertAdvance == 0 ? tall * 12 / 10 : vertAdvance;
            vertBearingX = bearingX - horiAdvance / 2;
            vertBearingY = (vertical - tall) / 2;
            vertAdvance = vertical;
        }
    }

    private void gridFit(boolean vertical) {
        if (vertical) {
            bearingX = floor(bearingX);
            bearingY = ceil(bearingY);
            long right = ceil(vertBearingX + glyphWidth);
            long bottom = ceil(vertBearingY + glyphHeight);
            vertBearingX = floor(vertBearingX);
            vertBearingY = floor(vertBearingY);
            glyphWidth = right - vertBearingX;
            glyphHeight = bottom - vertBearingY;
        } else {
            vertBearingX = floor(vertBearingX);
            vertBearingY = floor(vertBearingY);
            long right = ceil(bearingX + glyphWidth);
            long bottom = floor(bearingY - glyphHeight);
            bearingX = floor(bearingX);
            bearingY = ceil(bearingY);
            glyphWidth = right - bearingX;
            glyphHeight = bearingY - bottom;
        }
        horiAdvance = round(horiAdvance);
        vertAdvance = round(vertAdvance);
    }

    // bitmap box and pixel mode as freetype presets them before rendering
    private void preset(int mode) {
        if (format != FT_GLYPH_FORMAT_OUTLINE) {
            return;
        }
        long[] box = box();
        long xMin = box[0] >> 6;
        long yMin = box[1] >> 6;
        long xMax = box[2] >> 6;
        long yMax = box[3] >> 6;
        long restXMin = box[0] & 63;
        long restYMin = box[1] & 63;
        long restXMax = box[2] & 63;
        long restYMax = box[3] & 63;
        boolean mono = mode == FT_RENDER_MODE_MONO;
        if (mono) {
            xMin += (restXMin + 31) >> 6;
            xMax += (restXMax + 32) >> 6;
            if (xMin == xMax) {
                if (((restXMin + 31) & 63) - 31 + ((restXMax + 32) & 63) - 32 < 0) {
                    xMin--;
                } else {
                    xMax++;
                }
            }
            yMin += (restYMin + 31) >> 6;
            yMax += (restYMax + 32) >> 6;
            if (yMin == yMax) {
                if (((restYMin + 31) & 63) - 31 + ((restYMax + 32) & 63) - 32 < 0) {
                    yMin--;
                } else {
                    yMax++;
                }
            }
        } else {
            xMin += restXMin >> 6;
            yMin += restYMin >> 6;
            xMax += (restXMax + 63) >> 6;
            yMax += (restYMax + 63) >> 6;
        }
        left = (int) xMin;
        top = (int) yMax;
        width = (int) (xMax - xMin);
        rows = (int) (yMax - yMin);
        pixelMode = mono ? FT_PIXEL_MODE_MONO : FT_PIXEL_MODE_GRAY;
        grays = 256;
        pitch = mono ? ((width + 15) >> 4) << 1 : width;
    }

    int render(int mode) {
        if (format == FT_GLYPH_FORMAT_BITMAP) {
            return mode == FT_RENDER_MODE_SDF ? bitmapDistance() : FT_Err_Ok;
        }
        if (format == FT_GLYPH_FORMAT_OUTLINE && mode == FT_RENDER_MODE_SDF) {
            return outlineDistance();
        }
        if (format != FT_GLYPH_FORMAT_OUTLINE || mode < FT_RENDER_MODE_NORMAL
                || mode > FT_RENDER_MODE_MONO) {
            return FT_Err_Cannot_Render_Glyph;
        }
        boolean mono = mode == FT_RENDER_MODE_MONO;
        preset(mode);
        format = FT_GLYPH_FORMAT_BITMAP;
        if (width == 0 || rows == 0) {
            return FT_Err_Ok;
        }
        long[] px = new long[points];
        long[] py = new long[points];
        int[] last = new int[contours];
        for (int point = 0; point < points; point++) {
            px[point] = x[point] - left * 64L;
            py[point] = y[point] - (top - rows) * 64L;
        }
        for (int contour = 0; contour < contours; contour++) {
            last[contour] = ends[contour];
        }
        byte[] coverage = GlyphRaster.fill(px, py, tags, last, contours, width, rows, overlap);
        if (mono) {
            pixels = MemoryUtil.memCalloc(pitch * rows);
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < width; column++) {
                    if ((coverage[row * width + column] & 0xFF) >= 128) {
                        int at = row * pitch + (column >> 3);
                        pixels.put(at, (byte) (pixels.get(at) | (0x80 >> (column & 7))));
                    }
                }
            }
        } else {
            pixels = MemoryUtil.memAlloc(coverage.length);
            pixels.put(coverage).flip();
        }
        return FT_Err_Ok;
    }

    // distances from the outline, padded by the spread on each side
    private int outlineDistance() {
        Library.Distance settings = Handles.get(library, Library.class).sdf;
        preset(FT_RENDER_MODE_NORMAL);
        format = FT_GLYPH_FORMAT_BITMAP;
        if (rows == 0 || pitch == 0) {
            return FT_Err_Ok;
        }
        pad(settings.spread);
        long[] px = new long[points];
        long[] py = new long[points];
        int[] last = new int[contours];
        for (int point = 0; point < points; point++) {
            px[point] = x[point] - left * 64L;
            py[point] = y[point] - (top - rows) * 64L;
        }
        for (int contour = 0; contour < contours; contour++) {
            last[contour] = ends[contour];
        }
        byte[] distances = SignedDistance.outline(px, py, tags, last, contours, width, rows,
                settings.spread, settings.flipSign, settings.flipY, settings.overlaps);
        pixels = MemoryUtil.memAlloc(distances.length);
        pixels.put(distances).flip();
        return FT_Err_Ok;
    }

    // distances from a rendered or embedded bitmap
    private int bitmapDistance() {
        if (rows == 0 || pitch == 0 || pixels == null) {
            return FT_Err_Ok;
        }
        if (pixelMode != FT_PIXEL_MODE_GRAY && pixelMode != FT_PIXEL_MODE_MONO) {
            return FT_Err_Unimplemented_Feature;
        }
        Library.Distance settings = Handles.get(library, Library.class).bsdf;
        byte[] source = new byte[pitch * rows];
        for (int at = 0; at < source.length; at++) {
            source[at] = pixels.get(at);
        }
        byte[] distances = SignedDistance.bitmap(source, width, rows, pitch,
                pixelMode == FT_PIXEL_MODE_MONO, settings.spread, settings.flipSign,
                settings.flipY);
        pad(settings.spread);
        pixels = MemoryUtil.memAlloc(distances.length);
        pixels.put(distances).flip();
        return FT_Err_Ok;
    }

    private void pad(int spread) {
        rows += 2 * spread;
        width += 2 * spread;
        pitch = width;
        pixelMode = FT_PIXEL_MODE_GRAY;
        grays = 255;
        top += spread;
        left -= spread;
    }

    long kerning(int leftGlyph, int rightGlyph, int mode) {
        long units = font.kerning(leftGlyph, rightGlyph);
        if (mode == FT_KERNING_UNSCALED) {
            return units;
        }
        long scaled = mulFix(units, xScale);
        if (mode == FT_KERNING_UNFITTED) {
            return scaled;
        }
        if (xPpem < 25) {
            scaled = mulDiv(scaled, xPpem, 25);
        }
        return round(scaled);
    }

    static long floor(long value) {
        return value & -64;
    }

    static long ceil(long value) {
        return (value + 63) & -64;
    }

    static long round(long value) {
        return (value + 32) & -64;
    }
}
