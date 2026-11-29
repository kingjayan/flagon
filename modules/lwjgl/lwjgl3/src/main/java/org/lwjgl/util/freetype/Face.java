package org.lwjgl.util.freetype;

import static org.lwjgl.util.freetype.FreeType.*;

import dev.jayanpatel.flagon.lwjgl.internal.GlyphRaster;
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
        faceFlags = flags;
        styleFlags = ((font.macStyle & 1) != 0 ? FT_STYLE_FLAG_BOLD : 0)
                | ((font.macStyle & 2) != 0 ? FT_STYLE_FLAG_ITALIC : 0);
        height = (short) (font.ascender - font.descender + font.lineGap);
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

    private int request(long scaledWidth, long scaledHeight) {
        int units = font.unitsPerEm;
        xScale = divFix(scaledWidth, units);
        yScale = divFix(scaledHeight, units);
        xPpem = (int) ((mulFix(units, xScale) + 32) >> 6);
        yPpem = (int) ((mulFix(units, yScale) + 32) >> 6);
        if (xPpem == 0 || yPpem == 0) {
            return FT_Err_Invalid_Pixel_Size;
        }
        ascender = ceil(mulFix(font.ascender, yScale));
        descender = floor(mulFix(font.descender, yScale));
        lineHeight = round(mulFix(height, yScale));
        maxAdvance = round(mulFix(font.advanceWidthMax, xScale));
        if ((font.headFlags & 8) != 0) {
            ascender = round(mulFix(font.ascender, yScale));
            descender = round(mulFix(font.descender, yScale));
            lineHeight = round(mulFix(height, yScale));
            xScale = divFix(xPpem * 64L, units);
            yScale = divFix(yPpem * 64L, units);
            maxAdvance = round(mulFix(font.advanceWidthMax, xScale));
        }
        return FT_Err_Ok;
    }

    int load(int glyph, int flags) {
        if (glyph < 0 || glyph >= font.glyphCount) {
            return FT_Err_Invalid_Argument;
        }
        boolean unscaled = (flags & FT_LOAD_NO_SCALE) != 0;
        if (!unscaled && xPpem == 0) {
            return FT_Err_Invalid_Size_Handle;
        }
        TrueType.Outline outline;
        try {
            outline = font.outline(glyph);
        } catch (RuntimeException broken) {
            return FT_Err_Invalid_Outline;
        }
        long sx = unscaled ? 0x10000 : xScale;
        long sy = unscaled ? 0x10000 : yScale;
        points = outline.size;
        contours = outline.contours;
        x = new long[points];
        y = new long[points];
        tags = new byte[points];
        ends = new short[contours];
        long minX = Long.MAX_VALUE;
        long minY = Long.MAX_VALUE;
        long maxX = Long.MIN_VALUE;
        long maxY = Long.MIN_VALUE;
        for (int point = 0; point < points; point++) {
            x[point] = Math.round(outline.x[point] * sx / 65536.0);
            y[point] = Math.round(outline.y[point] * sy / 65536.0);
            tags[point] = (byte) (outline.on[point] ? FT_CURVE_TAG_ON : FT_CURVE_TAG_CONIC);
            minX = Math.min(minX, x[point]);
            minY = Math.min(minY, y[point]);
            maxX = Math.max(maxX, x[point]);
            maxY = Math.max(maxY, y[point]);
        }
        for (int contour = 0; contour < contours; contour++) {
            ends[contour] = (short) outline.ends[contour];
        }
        if (points == 0) {
            minX = 0;
            minY = 0;
            maxX = 0;
            maxY = 0;
        }

        int units = font.advance(glyph);
        int vertical = font.ascender - font.descender;
        glyphIndex = glyph;
        format = FT_GLYPH_FORMAT_OUTLINE;
        glyphWidth = maxX - minX;
        glyphHeight = maxY - minY;
        bearingX = minX;
        bearingY = maxY;
        horiAdvance = unscaled ? units : mulFix(units, xScale);
        vertAdvance = unscaled ? vertical : mulFix(vertical, yScale);
        vertBearingX = bearingX - horiAdvance / 2;
        vertBearingY = (vertAdvance - glyphHeight) / 2;
        boolean design = unscaled || (flags & FT_LOAD_LINEAR_DESIGN) != 0;
        linearHoriAdvance = design ? units : mulDiv(units, xScale, 64);
        linearVertAdvance = design ? vertical : mulDiv(vertical, yScale, 64);
        if (!unscaled && (flags & FT_LOAD_NO_HINTING) == 0) {
            long right = ceil(bearingX + glyphWidth);
            long bottom = floor(bearingY - glyphHeight);
            bearingX = floor(bearingX);
            bearingY = ceil(bearingY);
            glyphWidth = right - bearingX;
            glyphHeight = bearingY - bottom;
            horiAdvance = round(horiAdvance);
            vertBearingX = floor(vertBearingX);
            vertBearingY = floor(vertBearingY);
            vertAdvance = round(vertAdvance);
        }
        if ((flags & FT_LOAD_VERTICAL_LAYOUT) != 0) {
            advance.set(0, vertAdvance);
        } else {
            advance.set(horiAdvance, 0);
        }
        rows = 0;
        width = 0;
        pitch = 0;
        pixelMode = FT_PIXEL_MODE_NONE;
        grays = 0;
        left = 0;
        top = 0;
        pixels = null;

        if (!unscaled && (flags & FT_LOAD_RENDER) != 0) {
            boolean mono = (flags & FT_LOAD_MONOCHROME) != 0
                    || FT_LOAD_TARGET_MODE(flags) == FT_RENDER_MODE_MONO;
            return render(mono ? FT_RENDER_MODE_MONO : FT_RENDER_MODE_NORMAL);
        }
        return FT_Err_Ok;
    }

    int render(int mode) {
        if (format == FT_GLYPH_FORMAT_BITMAP) {
            return FT_Err_Ok;
        }
        if (format != FT_GLYPH_FORMAT_OUTLINE || mode < 0 || mode > FT_RENDER_MODE_MONO) {
            return FT_Err_Cannot_Render_Glyph;
        }
        boolean mono = mode == FT_RENDER_MODE_MONO;
        format = FT_GLYPH_FORMAT_BITMAP;
        pixelMode = mono ? FT_PIXEL_MODE_MONO : FT_PIXEL_MODE_GRAY;
        grays = (short) (mono ? 2 : 256);
        if (points == 0) {
            return FT_Err_Ok;
        }
        long minX = Long.MAX_VALUE;
        long minY = Long.MAX_VALUE;
        long maxX = Long.MIN_VALUE;
        long maxY = Long.MIN_VALUE;
        for (int point = 0; point < points; point++) {
            minX = Math.min(minX, x[point]);
            minY = Math.min(minY, y[point]);
            maxX = Math.max(maxX, x[point]);
            maxY = Math.max(maxY, y[point]);
        }
        if (mono) {
            minX = round(minX);
            minY = round(minY);
            maxX = Math.max(round(maxX), minX + 64);
            maxY = Math.max(round(maxY), minY + 64);
        } else {
            minX = floor(minX);
            minY = floor(minY);
            maxX = ceil(maxX);
            maxY = ceil(maxY);
        }
        width = (int) ((maxX - minX) >> 6);
        rows = (int) ((maxY - minY) >> 6);
        left = (int) (minX >> 6);
        top = (int) (maxY >> 6);
        if (width == 0 || rows == 0) {
            return FT_Err_Ok;
        }

        float[] px = new float[points];
        float[] py = new float[points];
        boolean[] on = new boolean[points];
        int[] last = new int[contours];
        for (int point = 0; point < points; point++) {
            px[point] = (x[point] - minX) / 64f;
            py[point] = (maxY - y[point]) / 64f;
            on[point] = (tags[point] & 1) != 0;
        }
        for (int contour = 0; contour < contours; contour++) {
            last[contour] = ends[contour];
        }
        byte[] coverage = GlyphRaster.fill(px, py, on, last, contours, width, rows);
        if (mono) {
            pitch = ((width + 15) >> 4) << 1;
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
            pitch = width;
            pixels = MemoryUtil.memAlloc(coverage.length);
            pixels.put(coverage).flip();
        }
        return FT_Err_Ok;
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

    static long mulFix(long a, long b) {
        long product = Math.abs(a) * Math.abs(b);
        long result = (product + 0x8000) >> 16;
        return (a < 0) != (b < 0) ? -result : result;
    }

    static long divFix(long a, long b) {
        long result = ((Math.abs(a) << 16) + Math.abs(b) / 2) / Math.abs(b);
        return (a < 0) != (b < 0) ? -result : result;
    }

    static long mulDiv(long a, long b, long c) {
        long result = (Math.abs(a) * Math.abs(b) + Math.abs(c) / 2) / Math.abs(c);
        return ((a < 0) != (b < 0)) != (c < 0) ? -result : result;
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
