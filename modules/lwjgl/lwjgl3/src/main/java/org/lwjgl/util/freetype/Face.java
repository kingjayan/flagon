package org.lwjgl.util.freetype;

import static org.lwjgl.util.freetype.FreeType.*;

import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.divFix;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulDiv;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulFix;

import dev.jayanpatel.flagon.lwjgl.internal.BitmapFont;
import dev.jayanpatel.flagon.lwjgl.internal.GlyphRaster;
import dev.jayanpatel.flagon.lwjgl.internal.SignedDistance;
import dev.jayanpatel.flagon.lwjgl.internal.Strikes;
import dev.jayanpatel.flagon.lwjgl.internal.TrueType;
import java.nio.ByteBuffer;
import java.util.List;
import org.lwjgl.system.MemoryUtil;

// one sfnt, bdf or pcf face with its size and glyph slot, scaled and rounded as freetype does
final class Face {
    private static final int UCS4_PLATFORM_ENCODING = 10;
    private static final int OUTLINE = Integer.MIN_VALUE;

    final long library;
    final TrueType font;
    final BitmapFont bitmaps;
    final int index;
    final boolean scalable;
    final List<TrueType.Charmap> maps;
    final Strikes.Size[] sizes;
    final long numFaces;
    final long numGlyphs;
    final String family;
    final String style;
    final short unitsPerEm;
    final short unitsAscender;
    final short unitsDescender;
    final short maxAdvanceWidth;
    final short maxAdvanceHeight;
    final short underlinePosition;
    final short underlineThickness;
    final int[] box;
    int strike = -1;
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
        this(library, font, null, index);
    }

    Face(long library, BitmapFont bitmaps) {
        this(library, null, bitmaps, 0);
    }

    private Face(long library, TrueType font, BitmapFont bitmaps, int index) {
        this.library = library;
        this.font = font;
        this.bitmaps = bitmaps;
        this.index = index;
        long flags;
        if (font != null) {
            Strikes strikes = font.strikes;
            boolean sbix = strikes != null && strikes.isSbix();
            scalable = font.scalable && !sbix;
            flags = FT_FACE_FLAG_SFNT | FT_FACE_FLAG_HORIZONTAL;
            if (scalable) {
                flags |= FT_FACE_FLAG_SCALABLE;
            } else if (font.scalable) {
                flags |= FT_FACE_FLAG_SBIX;
            }
            if (strikes != null) {
                flags |= FT_FACE_FLAG_FIXED_SIZES;
                flags |= strikes.color ? FT_FACE_FLAG_COLOR : 0;
                flags |= strikes.overlay ? FT_FACE_FLAG_SBIX_OVERLAY : 0;
            }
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
            boolean bold = font.hasOs2 ? (font.fsSelection & 32) != 0 : (font.macStyle & 1) != 0;
            boolean italic = font.hasOs2 ? (font.fsSelection & 513) != 0
                    : (font.macStyle & 2) != 0;
            styleFlags = (bold ? FT_STYLE_FLAG_BOLD : 0) | (italic ? FT_STYLE_FLAG_ITALIC : 0);
            boolean metrics = font.scalable;
            maps = font.charmaps;
            sizes = strikes == null ? new Strikes.Size[0] : strikes.sizes;
            numFaces = font.faceCount;
            numGlyphs = font.glyphCount;
            family = font.family;
            style = font.style;
            height = (short) (metrics ? font.height : 0);
            unitsPerEm = (short) (metrics ? font.unitsPerEm : 0);
            unitsAscender = (short) (metrics ? font.ascender : 0);
            unitsDescender = (short) (metrics ? font.descender : 0);
            maxAdvanceWidth = (short) (metrics ? font.advanceWidthMax : 0);
            maxAdvanceHeight = (short) (metrics ? font.advanceHeightMax : 0);
            underlinePosition = (short) (metrics
                    ? font.underlinePosition - font.underlineThickness / 2 : 0);
            underlineThickness = (short) (metrics ? font.underlineThickness : 0);
            box = metrics ? new int[] {font.xMin, font.yMin, font.xMax, font.yMax} : new int[4];
        } else {
            scalable = false;
            flags = FT_FACE_FLAG_FIXED_SIZES | FT_FACE_FLAG_HORIZONTAL;
            if (bitmaps.fixedWidth) {
                flags |= FT_FACE_FLAG_FIXED_WIDTH;
            }
            styleFlags = ((bitmaps.styleFlags & BitmapFont.BOLD) != 0 ? FT_STYLE_FLAG_BOLD : 0)
                    | ((bitmaps.styleFlags & BitmapFont.ITALIC) != 0 ? FT_STYLE_FLAG_ITALIC : 0);
            maps = bitmaps.charmap == null ? List.of() : List.of(bitmaps.charmap);
            sizes = new Strikes.Size[] {bitmaps.size};
            numFaces = 1;
            numGlyphs = bitmaps.glyphCount;
            family = bitmaps.family;
            style = bitmaps.style;
            height = 0;
            unitsPerEm = 0;
            unitsAscender = 0;
            unitsDescender = 0;
            maxAdvanceWidth = 0;
            maxAdvanceHeight = 0;
            underlinePosition = 0;
            underlineThickness = 0;
            box = new int[4];
        }
        faceFlags = flags;
        familyName = family == null ? null : MemoryUtil.memUTF8(family);
        styleName = style == null ? null : MemoryUtil.memUTF8(style);
        handle = Handles.add(this);
        view = new FT_Face(this);
        slot = new FT_GlyphSlot(this);
        slotHandle = Handles.add(slot);
        size = new FT_Size(this);
        charmaps = new long[maps.size()];
        for (int at = 0; at < charmaps.length; at++) {
            charmaps[at] = Handles.add(new FT_CharMap(this, at));
        }
        charmap = unicodeCharmap();
        if (charmap < 0 && charmaps.length == 1) {
            charmap = 0;
        }
    }

    // a terminated string that lives as long as the face
    long atom(String text) {
        if (text == null) {
            return MemoryUtil.NULL;
        }
        ByteBuffer bytes = atoms.computeIfAbsent(text, MemoryUtil::memASCII);
        return MemoryUtil.memAddress(bytes);
    }

    private final java.util.Map<String, ByteBuffer> atoms = new java.util.HashMap<>();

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
        switch (map.kind) {
            case TrueType.Charmap.UNICODE -> {
                return FT_ENCODING_UNICODE;
            }
            case TrueType.Charmap.NONE -> {
                return FT_ENCODING_NONE;
            }
            case TrueType.Charmap.ADOBE_STANDARD -> {
                return FT_ENCODING_ADOBE_STANDARD;
            }
            default -> {
            }
        }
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
        for (int at = maps.size() - 1; at >= 0; at--) {
            TrueType.Charmap map = maps.get(at);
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
        return maps.get(charmap).glyph(code);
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

    // a nominal request, matched against strikes first
    private int request(long scaledWidth, long scaledHeight) {
        strike = -1;
        if (bitmaps != null) {
            if (((scaledHeight + 32) >> 6) != ((sizes[0].yPpem + 32) >> 6)) {
                return FT_Err_Invalid_Pixel_Size;
            }
            return select(0);
        }
        if (sizes.length > 0) {
            int match = font.strikes.match(scaledWidth, scaledHeight);
            if (match >= 0) {
                return select(match);
            }
        }
        if (!scalable) {
            xPpem = 0;
            yPpem = 0;
            xScale = 0x10000;
            yScale = 0x10000;
            ascender = 0;
            descender = 0;
            lineHeight = 0;
            maxAdvance = 0;
            return FT_Err_Invalid_Pixel_Size;
        }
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
        hint();
        return FT_Err_Ok;
    }

    // truetype hints on integer ppem scales when head flag 8 is set
    private void hint() {
        hintedXScale = xScale;
        hintedYScale = yScale;
        if (scalable && (font.headFlags & 8) != 0 && !font.isCff()) {
            hintedXScale = divFix(xPpem * 64L, font.unitsPerEm);
            hintedYScale = divFix(yPpem * 64L, font.unitsPerEm);
        }
    }

    int selectSize(int index) {
        if (sizes.length == 0) {
            return FT_Err_Invalid_Face_Handle;
        }
        if (index < 0 || index >= sizes.length) {
            return FT_Err_Invalid_Argument;
        }
        return select(index);
    }

    // FT_Select_Metrics, or the strike's own metrics for a face without outlines
    private int select(int index) {
        Strikes.Size chosen = sizes[index];
        strike = index;
        xPpem = (int) ((chosen.xPpem + 32) >> 6);
        yPpem = (int) ((chosen.yPpem + 32) >> 6);
        if (scalable) {
            xScale = divFix(chosen.xPpem, font.unitsPerEm);
            yScale = divFix(chosen.yPpem, font.unitsPerEm);
            ascender = ceil(mulFix(font.ascender, yScale));
            descender = floor(mulFix(font.descender, yScale));
            lineHeight = round(mulFix(height, yScale));
            maxAdvance = round(mulFix(font.advanceWidthMax, xScale));
        } else {
            xScale = chosen.xScale;
            yScale = chosen.yScale;
            ascender = chosen.ascender;
            descender = chosen.descender;
            lineHeight = chosen.lineHeight;
            maxAdvance = chosen.maxAdvance;
        }
        hint();
        return FT_Err_Ok;
    }

    int load(int glyph, int flags) {
        if (glyph < 0 || glyph >= numGlyphs) {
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
        if (bitmaps != null) {
            return finish(bitmapGlyph(glyph), flags);
        }
        if (strike >= 0 && ((flags & FT_LOAD_NO_BITMAP) == 0 || !scalable)) {
            int loaded = strikeGlyph(glyph, flags);
            if (loaded != OUTLINE) {
                return finish(loaded, flags);
            }
            clear();
        }
        if ((flags & FT_LOAD_SBITS_ONLY) != 0) {
            return FT_Err_Invalid_Argument;
        }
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
        linear(flags);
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

    private void linear(int flags) {
        if ((flags & FT_LOAD_LINEAR_DESIGN) == 0 && scalable) {
            linearHoriAdvance = mulDiv(linearHoriAdvance, xScale, 64);
            linearVertAdvance = mulDiv(linearVertAdvance, yScale, 64);
        }
    }

    // FT_Load_Glyph's tail for a bitmap glyph
    private int finish(int error, int flags) {
        if (error != FT_Err_Ok) {
            return error;
        }
        if ((flags & FT_LOAD_VERTICAL_LAYOUT) != 0) {
            advance.set(0, vertAdvance);
        } else {
            advance.set(horiAdvance, 0);
        }
        linear(flags);
        return FT_Err_Ok;
    }

    private int bitmapGlyph(int glyph) {
        Strikes.Glyph image = bitmaps.glyph(glyph);
        show(image, false);
        horiAdvance = image.horiAdvance * 64L;
        bearingX = image.horiBearingX * 64L;
        bearingY = image.horiBearingY * 64L;
        glyphWidth = width * 64L;
        glyphHeight = rows * 64L;
        synthesizeVertical(bitmaps.verticalAdvance * 64L);
        return FT_Err_Ok;
    }

    // an embedded bitmap, or OUTLINE when the outline should load instead
    private int strikeGlyph(int glyph, int flags) {
        boolean sbix = font.strikes.isSbix();
        int vertical = font.hasVertical() ? font.verticalAdvance(glyph)
                : (int) Math.abs(madeUpVerticalAdvance());
        try {
            Strikes.Glyph image = font.strikes.load(strike, glyph,
                    (flags & FT_LOAD_BITMAP_METRICS_ONLY) != 0, (int) numGlyphs,
                    font.advance(glyph), vertical, xPpem);
            if (image.pixelMode == FT_PIXEL_MODE_BGRA && (flags & FT_LOAD_COLOR) == 0
                    && (flags & FT_LOAD_BITMAP_METRICS_ONLY) == 0) {
                image.pixels = Strikes.gray(image);
                image.pixelMode = FT_PIXEL_MODE_GRAY;
                image.pitch = image.width;
                image.grays = 256;
            }
            show(image, (flags & FT_LOAD_VERTICAL_LAYOUT) != 0);
            glyphWidth = image.width * 64L;
            glyphHeight = image.rows * 64L;
            bearingX = image.horiBearingX * 64L;
            bearingY = image.horiBearingY * 64L;
            horiAdvance = image.horiAdvance * 64L;
            vertBearingX = image.vertBearingX * 64L;
            vertBearingY = image.vertBearingY * 64L;
            vertAdvance = image.vertAdvance * 64L;
        } catch (Strikes.BitmapError failed) {
            if (scalable) {
                return OUTLINE;
            }
            if (failed.failure != Strikes.Failure.MISSING || !font.hasHorizontalMetrics()) {
                return code(failed.failure);
            }
            emptyBitmap(glyph);
        }
        if (scalable || sbix) {
            linearHoriAdvance = font.advance(glyph);
            linearVertAdvance = vertical;
            if (sbix && font.glyphContours(glyph) > 0) {
                boolean upright = (flags & FT_LOAD_VERTICAL_LAYOUT) != 0;
                left += (int) (mulFix(upright ? font.glyphXMin(glyph) : font.leftBearing(glyph),
                        xScale) >> 6);
                top += (int) (mulFix(upright ? font.topBearing(glyph) : font.glyphYMin(glyph),
                        yScale) >> 6);
            }
            if (horiAdvance == 0 && linearHoriAdvance != 0) {
                horiAdvance = mulFix(linearHoriAdvance, xScale);
            }
            if (vertAdvance == 0 && linearVertAdvance != 0) {
                vertAdvance = mulFix(linearVertAdvance, yScale);
            }
        }
        return FT_Err_Ok;
    }

    // a glyph with no bitmap in a face with no outlines keeps its hmtx metrics
    private void emptyBitmap(int glyph) {
        format = FT_GLYPH_FORMAT_BITMAP;
        pixelMode = FT_PIXEL_MODE_MONO;
        bearingX = mulFix(font.leftBearing(glyph), xScale);
        horiAdvance = mulFix(font.advance(glyph), xScale);
        long top = font.hasVertical() ? font.topBearing(glyph)
                : (font.hasOs2 ? font.typoAscender : font.hheaAscender);
        vertBearingY = mulFix(top, yScale);
        vertAdvance = mulFix(font.hasVertical() ? font.verticalAdvance(glyph)
                : Math.abs(madeUpVerticalAdvance()), yScale);
    }

    private void show(Strikes.Glyph image, boolean vertical) {
        format = FT_GLYPH_FORMAT_BITMAP;
        width = image.width;
        rows = image.rows;
        pitch = image.pitch;
        pixelMode = image.pixelMode;
        grays = (short) image.grays;
        left = vertical ? image.vertBearingX : image.horiBearingX;
        top = vertical ? image.vertBearingY : image.horiBearingY;
        if (image.pixels != null && image.pixels.length > 0) {
            pixels = MemoryUtil.memAlloc(image.pixels.length);
            pixels.put(image.pixels).flip();
        }
    }

    private static int code(Strikes.Failure failure) {
        return switch (failure) {
            case MISSING -> FT_Err_Missing_Bitmap;
            case INVALID_COMPOSITE -> FT_Err_Invalid_Composite;
            case INVALID_TABLE -> FT_Err_Invalid_Table;
            case INVALID_FORMAT -> FT_Err_Invalid_File_Format;
            case INVALID_ARGUMENT -> FT_Err_Invalid_Argument;
            case UNIMPLEMENTED -> FT_Err_Unimplemented_Feature;
            case UNKNOWN_FORMAT -> FT_Err_Unknown_File_Format;
        };
    }

    // ft_synthesize_vertical_metrics
    private void synthesizeVertical(long given) {
        long tall = glyphHeight;
        if (bearingY < 0) {
            tall = Math.max(tall, bearingY);
        } else if (bearingY > 0) {
            tall -= bearingY;
        }
        long vertical = given == 0 ? tall * 12 / 10 : given;
        vertBearingX = bearingX - horiAdvance / 2;
        vertBearingY = (vertical - tall) / 2;
        vertAdvance = vertical;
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
            synthesizeVertical(vertAdvance);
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
        long units = font == null ? 0 : font.kerning(leftGlyph, rightGlyph);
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
