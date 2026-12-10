package org.lwjgl.util.freetype;

import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.lwjgl.internal.BitmapFont;
import dev.jayanpatel.flagon.lwjgl.internal.TrueType;
import dev.jayanpatel.flagon.lwjgl.system.Handles;
import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;

// sfnt, bdf and pcf faces on a java rasterizer, without hinting
public class FreeType {
    public static final int FT_FACE_FLAG_SCALABLE = 1;
    public static final int FT_FACE_FLAG_FIXED_SIZES = 2;
    public static final int FT_FACE_FLAG_FIXED_WIDTH = 4;
    public static final int FT_FACE_FLAG_SFNT = 8;
    public static final int FT_FACE_FLAG_HORIZONTAL = 0x10;
    public static final int FT_FACE_FLAG_VERTICAL = 0x20;
    public static final int FT_FACE_FLAG_KERNING = 0x40;
    public static final int FT_FACE_FLAG_FAST_GLYPHS = 0x80;
    public static final int FT_FACE_FLAG_MULTIPLE_MASTERS = 0x100;
    public static final int FT_FACE_FLAG_GLYPH_NAMES = 0x200;
    public static final int FT_FACE_FLAG_EXTERNAL_STREAM = 0x400;
    public static final int FT_FACE_FLAG_HINTER = 0x800;
    public static final int FT_FACE_FLAG_CID_KEYED = 0x1000;
    public static final int FT_FACE_FLAG_TRICKY = 0x2000;
    public static final int FT_FACE_FLAG_COLOR = 0x4000;
    public static final int FT_FACE_FLAG_VARIATION = 0x8000;
    public static final int FT_FACE_FLAG_SVG = 0x10000;
    public static final int FT_FACE_FLAG_SBIX = 0x20000;
    public static final int FT_FACE_FLAG_SBIX_OVERLAY = 0x40000;
    public static final int FT_STYLE_FLAG_ITALIC = 1;
    public static final int FT_STYLE_FLAG_BOLD = 2;
    public static final int FT_OPEN_MEMORY = 1;
    public static final int FT_OPEN_STREAM = 2;
    public static final int FT_OPEN_PATHNAME = 4;
    public static final int FT_OPEN_DRIVER = 8;
    public static final int FT_OPEN_PARAMS = 0x10;
    public static final int FT_SIZE_REQUEST_TYPE_NOMINAL = 0;
    public static final int FT_SIZE_REQUEST_TYPE_REAL_DIM = 1;
    public static final int FT_SIZE_REQUEST_TYPE_BBOX = 2;
    public static final int FT_SIZE_REQUEST_TYPE_CELL = 3;
    public static final int FT_SIZE_REQUEST_TYPE_SCALES = 4;
    public static final int FT_SIZE_REQUEST_TYPE_MAX = 5;
    public static final int FT_LOAD_DEFAULT = 0;
    public static final int FT_LOAD_NO_SCALE = 1;
    public static final int FT_LOAD_NO_HINTING = 2;
    public static final int FT_LOAD_RENDER = 4;
    public static final int FT_LOAD_NO_BITMAP = 8;
    public static final int FT_LOAD_VERTICAL_LAYOUT = 0x10;
    public static final int FT_LOAD_FORCE_AUTOHINT = 0x20;
    public static final int FT_LOAD_CROP_BITMAP = 0x40;
    public static final int FT_LOAD_PEDANTIC = 0x80;
    public static final int FT_LOAD_IGNORE_GLOBAL_ADVANCE_WIDTH = 0x200;
    public static final int FT_LOAD_NO_RECURSE = 0x400;
    public static final int FT_LOAD_IGNORE_TRANSFORM = 0x800;
    public static final int FT_LOAD_MONOCHROME = 0x1000;
    public static final int FT_LOAD_LINEAR_DESIGN = 0x2000;
    public static final int FT_LOAD_SBITS_ONLY = 0x4000;
    public static final int FT_LOAD_NO_AUTOHINT = 0x8000;
    public static final int FT_LOAD_COLOR = 0x100000;
    public static final int FT_LOAD_COMPUTE_METRICS = 0x200000;
    public static final int FT_LOAD_BITMAP_METRICS_ONLY = 0x400000;
    public static final int FT_LOAD_NO_SVG = 0x1000000;
    public static final int FT_LOAD_ADVANCE_ONLY = 0x100;
    public static final int FT_LOAD_SVG_ONLY = 0x800000;
    public static final int FT_RENDER_MODE_NORMAL = 0;
    public static final int FT_RENDER_MODE_LIGHT = 1;
    public static final int FT_RENDER_MODE_MONO = 2;
    public static final int FT_RENDER_MODE_LCD = 3;
    public static final int FT_RENDER_MODE_LCD_V = 4;
    public static final int FT_RENDER_MODE_SDF = 5;
    public static final int FT_RENDER_MODE_MAX = 6;
    public static final int FT_KERNING_DEFAULT = 0;
    public static final int FT_KERNING_UNFITTED = 1;
    public static final int FT_KERNING_UNSCALED = 2;
    public static final int FT_SUBGLYPH_FLAG_ARGS_ARE_WORDS = 1;
    public static final int FT_SUBGLYPH_FLAG_ARGS_ARE_XY_VALUES = 2;
    public static final int FT_SUBGLYPH_FLAG_ROUND_XY_TO_GRID = 4;
    public static final int FT_SUBGLYPH_FLAG_SCALE = 8;
    public static final int FT_SUBGLYPH_FLAG_XY_SCALE = 0x40;
    public static final int FT_SUBGLYPH_FLAG_2X2 = 0x80;
    public static final int FT_SUBGLYPH_FLAG_USE_MY_METRICS = 0x200;
    public static final int FT_FSTYPE_INSTALLABLE_EMBEDDING = 0;
    public static final int FT_FSTYPE_RESTRICTED_LICENSE_EMBEDDING = 2;
    public static final int FT_FSTYPE_PREVIEW_AND_PRINT_EMBEDDING = 4;
    public static final int FT_FSTYPE_EDITABLE_EMBEDDING = 8;
    public static final int FT_FSTYPE_NO_SUBSETTING = 0x100;
    public static final int FT_FSTYPE_BITMAP_EMBEDDING_ONLY = 0x200;
    public static final int FREETYPE_MAJOR = 2;
    public static final int FREETYPE_MINOR = 14;
    public static final int FREETYPE_PATCH = 3;
    public static final int FT_ADVANCE_FLAG_FAST_ONLY = 0x20000000;
    public static final int BDF_PROPERTY_TYPE_NONE = 0;
    public static final int BDF_PROPERTY_TYPE_ATOM = 1;
    public static final int BDF_PROPERTY_TYPE_INTEGER = 2;
    public static final int BDF_PROPERTY_TYPE_CARDINAL = 3;
    public static final int FT_PALETTE_FOR_LIGHT_BACKGROUND = 1;
    public static final int FT_PALETTE_FOR_DARK_BACKGROUND = 2;
    public static final int FT_COLR_PAINTFORMAT_COLR_LAYERS = 1;
    public static final int FT_COLR_PAINTFORMAT_SOLID = 2;
    public static final int FT_COLR_PAINTFORMAT_LINEAR_GRADIENT = 4;
    public static final int FT_COLR_PAINTFORMAT_RADIAL_GRADIENT = 6;
    public static final int FT_COLR_PAINTFORMAT_SWEEP_GRADIENT = 8;
    public static final int FT_COLR_PAINTFORMAT_GLYPH = 10;
    public static final int FT_COLR_PAINTFORMAT_COLR_GLYPH = 11;
    public static final int FT_COLR_PAINTFORMAT_TRANSFORM = 12;
    public static final int FT_COLR_PAINTFORMAT_TRANSLATE = 14;
    public static final int FT_COLR_PAINTFORMAT_SCALE = 0x10;
    public static final int FT_COLR_PAINTFORMAT_ROTATE = 24;
    public static final int FT_COLR_PAINTFORMAT_SKEW = 28;
    public static final int FT_COLR_PAINTFORMAT_COMPOSITE = 0x20;
    public static final int FT_COLR_PAINT_FORMAT_MAX = 33;
    public static final int FT_COLR_PAINTFORMAT_UNSUPPORTED = 255;
    public static final int FT_COLR_PAINT_EXTEND_PAD = 0;
    public static final int FT_COLR_PAINT_EXTEND_REPEAT = 1;
    public static final int FT_COLR_PAINT_EXTEND_REFLECT = 2;
    public static final int FT_COLR_COMPOSITE_CLEAR = 0;
    public static final int FT_COLR_COMPOSITE_SRC = 1;
    public static final int FT_COLR_COMPOSITE_DEST = 2;
    public static final int FT_COLR_COMPOSITE_SRC_OVER = 3;
    public static final int FT_COLR_COMPOSITE_DEST_OVER = 4;
    public static final int FT_COLR_COMPOSITE_SRC_IN = 5;
    public static final int FT_COLR_COMPOSITE_DEST_IN = 6;
    public static final int FT_COLR_COMPOSITE_SRC_OUT = 7;
    public static final int FT_COLR_COMPOSITE_DEST_OUT = 8;
    public static final int FT_COLR_COMPOSITE_SRC_ATOP = 9;
    public static final int FT_COLR_COMPOSITE_DEST_ATOP = 10;
    public static final int FT_COLR_COMPOSITE_XOR = 11;
    public static final int FT_COLR_COMPOSITE_PLUS = 12;
    public static final int FT_COLR_COMPOSITE_SCREEN = 13;
    public static final int FT_COLR_COMPOSITE_OVERLAY = 14;
    public static final int FT_COLR_COMPOSITE_DARKEN = 15;
    public static final int FT_COLR_COMPOSITE_LIGHTEN = 0x10;
    public static final int FT_COLR_COMPOSITE_COLOR_DODGE = 17;
    public static final int FT_COLR_COMPOSITE_COLOR_BURN = 18;
    public static final int FT_COLR_COMPOSITE_HARD_LIGHT = 19;
    public static final int FT_COLR_COMPOSITE_SOFT_LIGHT = 20;
    public static final int FT_COLR_COMPOSITE_DIFFERENCE = 21;
    public static final int FT_COLR_COMPOSITE_EXCLUSION = 22;
    public static final int FT_COLR_COMPOSITE_MULTIPLY = 23;
    public static final int FT_COLR_COMPOSITE_HSL_HUE = 24;
    public static final int FT_COLR_COMPOSITE_HSL_SATURATION = 25;
    public static final int FT_COLR_COMPOSITE_HSL_COLOR = 26;
    public static final int FT_COLR_COMPOSITE_HSL_LUMINOSITY = 27;
    public static final int FT_COLR_COMPOSITE_MAX = 28;
    public static final int FT_COLOR_INCLUDE_ROOT_TRANSFORM = 0;
    public static final int FT_COLOR_NO_ROOT_TRANSFORM = 1;
    public static final int FT_COLOR_ROOT_TRANSFORM_MAX = 2;
    public static final int FT_HINTING_FREETYPE = 0;
    public static final int FT_HINTING_ADOBE = 1;
    public static final int TT_INTERPRETER_VERSION_35 = 35;
    public static final int TT_INTERPRETER_VERSION_38 = 38;
    public static final int TT_INTERPRETER_VERSION_40 = 40;
    public static final int FT_AUTOHINTER_SCRIPT_NONE = 0;
    public static final int FT_AUTOHINTER_SCRIPT_LATIN = 1;
    public static final int FT_AUTOHINTER_SCRIPT_CJK = 2;
    public static final int FT_AUTOHINTER_SCRIPT_INDIC = 3;
    public static final int FT_Err_Ok = 0;
    public static final int FT_Err_Cannot_Open_Resource = 1;
    public static final int FT_Err_Unknown_File_Format = 2;
    public static final int FT_Err_Invalid_File_Format = 3;
    public static final int FT_Err_Invalid_Version = 4;
    public static final int FT_Err_Lower_Module_Version = 5;
    public static final int FT_Err_Invalid_Argument = 6;
    public static final int FT_Err_Unimplemented_Feature = 7;
    public static final int FT_Err_Invalid_Table = 8;
    public static final int FT_Err_Invalid_Offset = 9;
    public static final int FT_Err_Array_Too_Large = 10;
    public static final int FT_Err_Missing_Module = 11;
    public static final int FT_Err_Missing_Property = 12;
    public static final int FT_Err_Invalid_Glyph_Index = 0x10;
    public static final int FT_Err_Invalid_Character_Code = 17;
    public static final int FT_Err_Invalid_Glyph_Format = 18;
    public static final int FT_Err_Cannot_Render_Glyph = 19;
    public static final int FT_Err_Invalid_Outline = 20;
    public static final int FT_Err_Invalid_Composite = 21;
    public static final int FT_Err_Too_Many_Hints = 22;
    public static final int FT_Err_Invalid_Pixel_Size = 23;
    public static final int FT_Err_Invalid_SVG_Document = 24;
    public static final int FT_Err_Invalid_Handle = 0x20;
    public static final int FT_Err_Invalid_Library_Handle = 33;
    public static final int FT_Err_Invalid_Driver_Handle = 34;
    public static final int FT_Err_Invalid_Face_Handle = 35;
    public static final int FT_Err_Invalid_Size_Handle = 36;
    public static final int FT_Err_Invalid_Slot_Handle = 37;
    public static final int FT_Err_Invalid_CharMap_Handle = 38;
    public static final int FT_Err_Invalid_Cache_Handle = 39;
    public static final int FT_Err_Invalid_Stream_Handle = 40;
    public static final int FT_Err_Too_Many_Drivers = 48;
    public static final int FT_Err_Too_Many_Extensions = 49;
    public static final int FT_Err_Out_Of_Memory = 0x40;
    public static final int FT_Err_Unlisted_Object = 65;
    public static final int FT_Err_Cannot_Open_Stream = 81;
    public static final int FT_Err_Invalid_Stream_Seek = 82;
    public static final int FT_Err_Invalid_Stream_Skip = 83;
    public static final int FT_Err_Invalid_Stream_Read = 84;
    public static final int FT_Err_Invalid_Stream_Operation = 85;
    public static final int FT_Err_Invalid_Frame_Operation = 86;
    public static final int FT_Err_Nested_Frame_Access = 87;
    public static final int FT_Err_Invalid_Frame_Read = 88;
    public static final int FT_Err_Raster_Uninitialized = 96;
    public static final int FT_Err_Raster_Corrupted = 97;
    public static final int FT_Err_Raster_Overflow = 98;
    public static final int FT_Err_Raster_Negative_Height = 99;
    public static final int FT_Err_Too_Many_Caches = 112;
    public static final int FT_Err_Invalid_Opcode = 0x80;
    public static final int FT_Err_Too_Few_Arguments = 129;
    public static final int FT_Err_Stack_Overflow = 130;
    public static final int FT_Err_Code_Overflow = 131;
    public static final int FT_Err_Bad_Argument = 132;
    public static final int FT_Err_Divide_By_Zero = 133;
    public static final int FT_Err_Invalid_Reference = 134;
    public static final int FT_Err_Debug_OpCode = 135;
    public static final int FT_Err_ENDF_In_Exec_Stream = 136;
    public static final int FT_Err_Nested_DEFS = 137;
    public static final int FT_Err_Invalid_CodeRange = 138;
    public static final int FT_Err_Execution_Too_Long = 139;
    public static final int FT_Err_Too_Many_Function_Defs = 140;
    public static final int FT_Err_Too_Many_Instruction_Defs = 141;
    public static final int FT_Err_Table_Missing = 142;
    public static final int FT_Err_Horiz_Header_Missing = 143;
    public static final int FT_Err_Locations_Missing = 144;
    public static final int FT_Err_Name_Table_Missing = 145;
    public static final int FT_Err_CMap_Table_Missing = 146;
    public static final int FT_Err_Hmtx_Table_Missing = 147;
    public static final int FT_Err_Post_Table_Missing = 148;
    public static final int FT_Err_Invalid_Horiz_Metrics = 149;
    public static final int FT_Err_Invalid_CharMap_Format = 150;
    public static final int FT_Err_Invalid_PPem = 151;
    public static final int FT_Err_Invalid_Vert_Metrics = 152;
    public static final int FT_Err_Could_Not_Find_Context = 153;
    public static final int FT_Err_Invalid_Post_Table_Format = 154;
    public static final int FT_Err_Invalid_Post_Table = 155;
    public static final int FT_Err_DEF_In_Glyf_Bytecode = 156;
    public static final int FT_Err_Missing_Bitmap = 157;
    public static final int FT_Err_Missing_SVG_Hooks = 158;
    public static final int FT_Err_Syntax_Error = 160;
    public static final int FT_Err_Stack_Underflow = 161;
    public static final int FT_Err_Ignore = 162;
    public static final int FT_Err_No_Unicode_Glyph_Name = 163;
    public static final int FT_Err_Glyph_Too_Big = 164;
    public static final int FT_Err_Missing_Startfont_Field = 176;
    public static final int FT_Err_Missing_Font_Field = 177;
    public static final int FT_Err_Missing_Size_Field = 178;
    public static final int FT_Err_Missing_Fontboundingbox_Field = 179;
    public static final int FT_Err_Missing_Chars_Field = 180;
    public static final int FT_Err_Missing_Startchar_Field = 181;
    public static final int FT_Err_Missing_Encoding_Field = 182;
    public static final int FT_Err_Missing_Bbx_Field = 183;
    public static final int FT_Err_Bbx_Too_Big = 184;
    public static final int FT_Err_Corrupted_Font_Header = 185;
    public static final int FT_Err_Corrupted_Font_Glyphs = 186;
    public static final int FT_Err_Max = 187;
    public static final int FT_GASP_NO_TABLE = -1;
    public static final int FT_GASP_DO_GRIDFIT = 1;
    public static final int FT_GASP_DO_GRAY = 2;
    public static final int FT_GASP_SYMMETRIC_GRIDFIT = 4;
    public static final int FT_GASP_SYMMETRIC_SMOOTHING = 8;
    public static final int FT_GLYPH_BBOX_UNSCALED = 0;
    public static final int FT_GLYPH_BBOX_SUBPIXELS = 0;
    public static final int FT_GLYPH_BBOX_GRIDFIT = 1;
    public static final int FT_GLYPH_BBOX_TRUNCATE = 2;
    public static final int FT_GLYPH_BBOX_PIXELS = 3;
    public static final int FT_VALIDATE_feat_INDEX = 0;
    public static final int FT_VALIDATE_mort_INDEX = 1;
    public static final int FT_VALIDATE_morx_INDEX = 2;
    public static final int FT_VALIDATE_bsln_INDEX = 3;
    public static final int FT_VALIDATE_just_INDEX = 4;
    public static final int FT_VALIDATE_kern_INDEX = 5;
    public static final int FT_VALIDATE_opbd_INDEX = 6;
    public static final int FT_VALIDATE_trak_INDEX = 7;
    public static final int FT_VALIDATE_prop_INDEX = 8;
    public static final int FT_VALIDATE_lcar_INDEX = 9;
    public static final int FT_VALIDATE_GX_LAST_INDEX = 9;
    public static final int FT_VALIDATE_GX_LENGTH = 10;
    public static final int FT_VALIDATE_GX_START = 0x4000;
    public static final int FT_VALIDATE_feat = 0x4000;
    public static final int FT_VALIDATE_mort = 0x8000;
    public static final int FT_VALIDATE_morx = 0x10000;
    public static final int FT_VALIDATE_bsln = 0x20000;
    public static final int FT_VALIDATE_just = 0x40000;
    public static final int FT_VALIDATE_kern = 0x80000;
    public static final int FT_VALIDATE_opbd = 0x100000;
    public static final int FT_VALIDATE_trak = 0x200000;
    public static final int FT_VALIDATE_prop = 0x400000;
    public static final int FT_VALIDATE_lcar = 0x800000;
    public static final int FT_FT_VALIDATE_GX = 16760832;
    public static final int FT_VALIDATE_MS = 0x4000;
    public static final int FT_VALIDATE_APPLE = 0x8000;
    public static final int FT_VALIDATE_CKERN = 49152;
    public static final int FT_PIXEL_MODE_NONE = 0;
    public static final int FT_PIXEL_MODE_MONO = 1;
    public static final int FT_PIXEL_MODE_GRAY = 2;
    public static final int FT_PIXEL_MODE_GRAY2 = 3;
    public static final int FT_PIXEL_MODE_GRAY4 = 4;
    public static final int FT_PIXEL_MODE_LCD = 5;
    public static final int FT_PIXEL_MODE_LCD_V = 6;
    public static final int FT_PIXEL_MODE_BGRA = 7;
    public static final int FT_PIXEL_MODE_MAX = 8;
    public static final int FT_OUTLINE_CONTOURS_MAX = 65535;
    public static final int FT_OUTLINE_POINTS_MAX = 65535;
    public static final int FT_OUTLINE_NONE = 0;
    public static final int FT_OUTLINE_OWNER = 1;
    public static final int FT_OUTLINE_EVEN_ODD_FILL = 2;
    public static final int FT_OUTLINE_REVERSE_FILL = 4;
    public static final int FT_OUTLINE_IGNORE_DROPOUTS = 8;
    public static final int FT_OUTLINE_SMART_DROPOUTS = 0x10;
    public static final int FT_OUTLINE_INCLUDE_STUBS = 0x20;
    public static final int FT_OUTLINE_OVERLAP = 0x40;
    public static final int FT_OUTLINE_HIGH_PRECISION = 0x100;
    public static final int FT_OUTLINE_SINGLE_PASS = 0x200;
    public static final int FT_CURVE_TAG_ON = 1;
    public static final int FT_CURVE_TAG_CONIC = 0;
    public static final int FT_CURVE_TAG_CUBIC = 2;
    public static final int FT_CURVE_TAG_HAS_SCANMODE = 4;
    public static final int FT_CURVE_TAG_TOUCH_X = 8;
    public static final int FT_CURVE_TAG_TOUCH_Y = 0x10;
    public static final int FT_CURVE_TAG_TOUCH_BOTH = 24;
    public static final int FT_RASTER_FLAG_DEFAULT = 0;
    public static final int FT_RASTER_FLAG_AA = 1;
    public static final int FT_RASTER_FLAG_DIRECT = 2;
    public static final int FT_RASTER_FLAG_CLIP = 4;
    public static final int FT_RASTER_FLAG_SDF = 8;
    public static final int FT_LCD_FILTER_NONE = 0;
    public static final int FT_LCD_FILTER_DEFAULT = 1;
    public static final int FT_LCD_FILTER_LIGHT = 2;
    public static final int FT_LCD_FILTER_LEGACY1 = 3;
    public static final int FT_LCD_FILTER_LEGACY = 0x10;
    public static final int FT_LCD_FILTER_MAX = 17;
    public static final int FT_LCD_FILTER_FIVE_TAPS = 5;
    public static final int FT_VAR_AXIS_FLAG_HIDDEN = 1;
    public static final int FT_MODULE_FONT_DRIVER = 1;
    public static final int FT_MODULE_RENDERER = 2;
    public static final int FT_MODULE_HINTER = 4;
    public static final int FT_MODULE_STYLER = 8;
    public static final int FT_MODULE_DRIVER_SCALABLE = 0x100;
    public static final int FT_MODULE_DRIVER_NO_OUTLINES = 0x200;
    public static final int FT_MODULE_DRIVER_HAS_HINTER = 0x400;
    public static final int FT_MODULE_DRIVER_HINTS_LIGHTLY = 0x800;
    public static final int FT_DEBUG_HOOK_TRUETYPE = 0;
    public static final int FT_TRUETYPE_ENGINE_TYPE_NONE = 0;
    public static final int FT_TRUETYPE_ENGINE_TYPE_UNPATENTED = 1;
    public static final int FT_TRUETYPE_ENGINE_TYPE_PATENTED = 2;
    public static final int FT_Mod_Err_Base = 0;
    public static final int FT_Mod_Err_Autofit = 0x100;
    public static final int FT_Mod_Err_BDF = 0x200;
    public static final int FT_Mod_Err_Bzip2 = 768;
    public static final int FT_Mod_Err_Cache = 0x400;
    public static final int FT_Mod_Err_CFF = 1280;
    public static final int FT_Mod_Err_CID = 1536;
    public static final int FT_Mod_Err_Gzip = 1792;
    public static final int FT_Mod_Err_LZW = 0x800;
    public static final int FT_Mod_Err_OTvalid = 2304;
    public static final int FT_Mod_Err_PCF = 2560;
    public static final int FT_Mod_Err_PFR = 2816;
    public static final int FT_Mod_Err_PSaux = 3072;
    public static final int FT_Mod_Err_PShinter = 3328;
    public static final int FT_Mod_Err_PSnames = 3584;
    public static final int FT_Mod_Err_Raster = 3840;
    public static final int FT_Mod_Err_SFNT = 0x1000;
    public static final int FT_Mod_Err_Smooth = 4352;
    public static final int FT_Mod_Err_TrueType = 4608;
    public static final int FT_Mod_Err_Type1 = 4864;
    public static final int FT_Mod_Err_Type42 = 5120;
    public static final int FT_Mod_Err_Winfonts = 5376;
    public static final int FT_Mod_Err_GXvalid = 5632;
    public static final int FT_Mod_Err_Sdf = 5888;
    public static final int FT_Mod_Err_Max = 5889;
    public static final int FT_VALIDATE_BASE = 0x100;
    public static final int FT_VALIDATE_GDEF = 0x200;
    public static final int FT_VALIDATE_GPOS = 0x400;
    public static final int FT_VALIDATE_GSUB = 0x800;
    public static final int FT_VALIDATE_JSTF = 0x1000;
    public static final int FT_VALIDATE_MATH = 0x2000;
    public static final int FT_VALIDATE_OT = 16128;
    public static final int FT_ORIENTATION_TRUETYPE = 0;
    public static final int FT_ORIENTATION_POSTSCRIPT = 1;
    public static final int FT_ORIENTATION_FILL_RIGHT = 0;
    public static final int FT_ORIENTATION_FILL_LEFT = 1;
    public static final int FT_ORIENTATION_NONE = 2;
    public static final int FT_STROKER_LINEJOIN_ROUND = 0;
    public static final int FT_STROKER_LINEJOIN_BEVEL = 1;
    public static final int FT_STROKER_LINEJOIN_MITER_VARIABLE = 2;
    public static final int FT_STROKER_LINEJOIN_MITER = 2;
    public static final int FT_STROKER_LINEJOIN_MITER_FIXED = 3;
    public static final int FT_STROKER_LINECAP_BUTT = 0;
    public static final int FT_STROKER_LINECAP_ROUND = 1;
    public static final int FT_STROKER_LINECAP_SQUARE = 2;
    public static final int FT_STROKER_BORDER_LEFT = 0;
    public static final int FT_STROKER_BORDER_RIGHT = 1;
    public static final int FT_ANGLE_PI = 11796480;
    public static final int FT_ANGLE_2PI = 23592960;
    public static final int FT_ANGLE_PI2 = 5898240;
    public static final int FT_ANGLE_PI4 = 2949120;
    public static final int T1_BLEND_UNDERLINE_POSITION = 0;
    public static final int T1_BLEND_UNDERLINE_THICKNESS = 1;
    public static final int T1_BLEND_ITALIC_ANGLE = 2;
    public static final int T1_BLEND_BLUE_VALUES = 3;
    public static final int T1_BLEND_OTHER_BLUES = 4;
    public static final int T1_BLEND_STANDARD_WIDTH = 5;
    public static final int T1_BLEND_STANDARD_HEIGHT = 6;
    public static final int T1_BLEND_STEM_SNAP_WIDTHS = 7;
    public static final int T1_BLEND_STEM_SNAP_HEIGHTS = 8;
    public static final int T1_BLEND_BLUE_SCALE = 9;
    public static final int T1_BLEND_BLUE_SHIFT = 10;
    public static final int T1_BLEND_FAMILY_BLUES = 11;
    public static final int T1_BLEND_FAMILY_OTHER_BLUES = 12;
    public static final int T1_BLEND_FORCE_BOLD = 13;
    public static final int T1_BLEND_MAX = 14;
    public static final int T1_MAX_MM_DESIGNS = 0x10;
    public static final int T1_MAX_MM_AXIS = 4;
    public static final int T1_MAX_MM_MAP_POINTS = 20;
    public static final int T1_ENCODING_TYPE_NONE = 0;
    public static final int T1_ENCODING_TYPE_ARRAY = 1;
    public static final int T1_ENCODING_TYPE_STANDARD = 2;
    public static final int T1_ENCODING_TYPE_ISOLATIN1 = 3;
    public static final int T1_ENCODING_TYPE_EXPERT = 4;
    public static final int PS_DICT_FONT_TYPE = 0;
    public static final int PS_DICT_FONT_MATRIX = 1;
    public static final int PS_DICT_FONT_BBOX = 2;
    public static final int PS_DICT_PAINT_TYPE = 3;
    public static final int PS_DICT_FONT_NAME = 4;
    public static final int PS_DICT_UNIQUE_ID = 5;
    public static final int PS_DICT_NUM_CHAR_STRINGS = 6;
    public static final int PS_DICT_CHAR_STRING_KEY = 7;
    public static final int PS_DICT_CHAR_STRING = 8;
    public static final int PS_DICT_ENCODING_TYPE = 9;
    public static final int PS_DICT_ENCODING_ENTRY = 10;
    public static final int PS_DICT_NUM_SUBRS = 11;
    public static final int PS_DICT_SUBR = 12;
    public static final int PS_DICT_STD_HW = 13;
    public static final int PS_DICT_STD_VW = 14;
    public static final int PS_DICT_NUM_BLUE_VALUES = 15;
    public static final int PS_DICT_BLUE_VALUE = 0x10;
    public static final int PS_DICT_BLUE_FUZZ = 17;
    public static final int PS_DICT_NUM_OTHER_BLUES = 18;
    public static final int PS_DICT_OTHER_BLUE = 19;
    public static final int PS_DICT_NUM_FAMILY_BLUES = 20;
    public static final int PS_DICT_FAMILY_BLUE = 21;
    public static final int PS_DICT_NUM_FAMILY_OTHER_BLUES = 22;
    public static final int PS_DICT_FAMILY_OTHER_BLUE = 23;
    public static final int PS_DICT_BLUE_SCALE = 24;
    public static final int PS_DICT_BLUE_SHIFT = 25;
    public static final int PS_DICT_NUM_STEM_SNAP_H = 26;
    public static final int PS_DICT_STEM_SNAP_H = 27;
    public static final int PS_DICT_NUM_STEM_SNAP_V = 28;
    public static final int PS_DICT_STEM_SNAP_V = 29;
    public static final int PS_DICT_FORCE_BOLD = 30;
    public static final int PS_DICT_RND_STEM_UP = 31;
    public static final int PS_DICT_MIN_FEATURE = 0x20;
    public static final int PS_DICT_LEN_IV = 33;
    public static final int PS_DICT_PASSWORD = 34;
    public static final int PS_DICT_LANGUAGE_GROUP = 35;
    public static final int PS_DICT_VERSION = 36;
    public static final int PS_DICT_NOTICE = 37;
    public static final int PS_DICT_FULL_NAME = 38;
    public static final int PS_DICT_FAMILY_NAME = 39;
    public static final int PS_DICT_WEIGHT = 40;
    public static final int PS_DICT_IS_FIXED_PITCH = 41;
    public static final int PS_DICT_UNDERLINE_POSITION = 42;
    public static final int PS_DICT_UNDERLINE_THICKNESS = 43;
    public static final int PS_DICT_FS_TYPE = 44;
    public static final int PS_DICT_ITALIC_ANGLE = 45;
    public static final int PS_DICT_MAX = 45;
    public static final int TT_PLATFORM_APPLE_UNICODE = 0;
    public static final int TT_PLATFORM_MACINTOSH = 1;
    public static final int TT_PLATFORM_ISO = 2;
    public static final int TT_PLATFORM_MICROSOFT = 3;
    public static final int TT_PLATFORM_CUSTOM = 4;
    public static final int TT_PLATFORM_ADOBE = 7;
    public static final int TT_APPLE_ID_DEFAULT = 0;
    public static final int TT_APPLE_ID_UNICODE_1_1 = 1;
    public static final int TT_APPLE_ID_ISO_10646 = 2;
    public static final int TT_APPLE_ID_UNICODE_2_0 = 3;
    public static final int TT_APPLE_ID_UNICODE_32 = 4;
    public static final int TT_APPLE_ID_VARIANT_SELECTOR = 5;
    public static final int TT_APPLE_ID_FULL_UNICODE = 6;
    public static final int TT_MAC_ID_ROMAN = 0;
    public static final int TT_MAC_ID_JAPANESE = 1;
    public static final int TT_MAC_ID_TRADITIONAL_CHINESE = 2;
    public static final int TT_MAC_ID_KOREAN = 3;
    public static final int TT_MAC_ID_ARABIC = 4;
    public static final int TT_MAC_ID_HEBREW = 5;
    public static final int TT_MAC_ID_GREEK = 6;
    public static final int TT_MAC_ID_RUSSIAN = 7;
    public static final int TT_MAC_ID_RSYMBOL = 8;
    public static final int TT_MAC_ID_DEVANAGARI = 9;
    public static final int TT_MAC_ID_GURMUKHI = 10;
    public static final int TT_MAC_ID_GUJARATI = 11;
    public static final int TT_MAC_ID_ORIYA = 12;
    public static final int TT_MAC_ID_BENGALI = 13;
    public static final int TT_MAC_ID_TAMIL = 14;
    public static final int TT_MAC_ID_TELUGU = 15;
    public static final int TT_MAC_ID_KANNADA = 0x10;
    public static final int TT_MAC_ID_MALAYALAM = 17;
    public static final int TT_MAC_ID_SINHALESE = 18;
    public static final int TT_MAC_ID_BURMESE = 19;
    public static final int TT_MAC_ID_KHMER = 20;
    public static final int TT_MAC_ID_THAI = 21;
    public static final int TT_MAC_ID_LAOTIAN = 22;
    public static final int TT_MAC_ID_GEORGIAN = 23;
    public static final int TT_MAC_ID_ARMENIAN = 24;
    public static final int TT_MAC_ID_MALDIVIAN = 25;
    public static final int TT_MAC_ID_SIMPLIFIED_CHINESE = 26;
    public static final int TT_MAC_ID_TIBETAN = 27;
    public static final int TT_MAC_ID_MONGOLIAN = 28;
    public static final int TT_MAC_ID_GEEZ = 29;
    public static final int TT_MAC_ID_SLAVIC = 30;
    public static final int TT_MAC_ID_VIETNAMESE = 31;
    public static final int TT_MAC_ID_SINDHI = 0x20;
    public static final int TT_MAC_ID_UNINTERP = 33;
    public static final int TT_ISO_ID_7BIT_ASCII = 0;
    public static final int TT_ISO_ID_10646 = 1;
    public static final int TT_ISO_ID_8859_1 = 2;
    public static final int TT_MS_ID_SYMBOL_CS = 0;
    public static final int TT_MS_ID_UNICODE_CS = 1;
    public static final int TT_MS_ID_SJIS = 2;
    public static final int TT_MS_ID_PRC = 3;
    public static final int TT_MS_ID_BIG_5 = 4;
    public static final int TT_MS_ID_WANSUNG = 5;
    public static final int TT_MS_ID_JOHAB = 6;
    public static final int TT_MS_ID_UCS_4 = 10;
    public static final int TT_ADOBE_ID_STANDARD = 0;
    public static final int TT_ADOBE_ID_EXPERT = 1;
    public static final int TT_ADOBE_ID_CUSTOM = 2;
    public static final int TT_ADOBE_ID_LATIN_1 = 3;
    public static final int TT_MAC_LANGID_ENGLISH = 0;
    public static final int TT_MAC_LANGID_FRENCH = 1;
    public static final int TT_MAC_LANGID_GERMAN = 2;
    public static final int TT_MAC_LANGID_ITALIAN = 3;
    public static final int TT_MAC_LANGID_DUTCH = 4;
    public static final int TT_MAC_LANGID_SWEDISH = 5;
    public static final int TT_MAC_LANGID_SPANISH = 6;
    public static final int TT_MAC_LANGID_DANISH = 7;
    public static final int TT_MAC_LANGID_PORTUGUESE = 8;
    public static final int TT_MAC_LANGID_NORWEGIAN = 9;
    public static final int TT_MAC_LANGID_HEBREW = 10;
    public static final int TT_MAC_LANGID_JAPANESE = 11;
    public static final int TT_MAC_LANGID_ARABIC = 12;
    public static final int TT_MAC_LANGID_FINNISH = 13;
    public static final int TT_MAC_LANGID_GREEK = 14;
    public static final int TT_MAC_LANGID_ICELANDIC = 15;
    public static final int TT_MAC_LANGID_MALTESE = 0x10;
    public static final int TT_MAC_LANGID_TURKISH = 17;
    public static final int TT_MAC_LANGID_CROATIAN = 18;
    public static final int TT_MAC_LANGID_CHINESE_TRADITIONAL = 19;
    public static final int TT_MAC_LANGID_URDU = 20;
    public static final int TT_MAC_LANGID_HINDI = 21;
    public static final int TT_MAC_LANGID_THAI = 22;
    public static final int TT_MAC_LANGID_KOREAN = 23;
    public static final int TT_MAC_LANGID_LITHUANIAN = 24;
    public static final int TT_MAC_LANGID_POLISH = 25;
    public static final int TT_MAC_LANGID_HUNGARIAN = 26;
    public static final int TT_MAC_LANGID_ESTONIAN = 27;
    public static final int TT_MAC_LANGID_LETTISH = 28;
    public static final int TT_MAC_LANGID_SAAMISK = 29;
    public static final int TT_MAC_LANGID_FAEROESE = 30;
    public static final int TT_MAC_LANGID_FARSI = 31;
    public static final int TT_MAC_LANGID_RUSSIAN = 0x20;
    public static final int TT_MAC_LANGID_CHINESE_SIMPLIFIED = 33;
    public static final int TT_MAC_LANGID_FLEMISH = 34;
    public static final int TT_MAC_LANGID_IRISH = 35;
    public static final int TT_MAC_LANGID_ALBANIAN = 36;
    public static final int TT_MAC_LANGID_ROMANIAN = 37;
    public static final int TT_MAC_LANGID_CZECH = 38;
    public static final int TT_MAC_LANGID_SLOVAK = 39;
    public static final int TT_MAC_LANGID_SLOVENIAN = 40;
    public static final int TT_MAC_LANGID_YIDDISH = 41;
    public static final int TT_MAC_LANGID_SERBIAN = 42;
    public static final int TT_MAC_LANGID_MACEDONIAN = 43;
    public static final int TT_MAC_LANGID_BULGARIAN = 44;
    public static final int TT_MAC_LANGID_UKRAINIAN = 45;
    public static final int TT_MAC_LANGID_BYELORUSSIAN = 46;
    public static final int TT_MAC_LANGID_UZBEK = 47;
    public static final int TT_MAC_LANGID_KAZAKH = 48;
    public static final int TT_MAC_LANGID_AZERBAIJANI = 49;
    public static final int TT_MAC_LANGID_AZERBAIJANI_CYRILLIC_SCRIPT = 50;
    public static final int TT_MAC_LANGID_AZERBAIJANI_ARABIC_SCRIPT = 51;
    public static final int TT_MAC_LANGID_ARMENIAN = 52;
    public static final int TT_MAC_LANGID_GEORGIAN = 53;
    public static final int TT_MAC_LANGID_MOLDAVIAN = 54;
    public static final int TT_MAC_LANGID_KIRGHIZ = 55;
    public static final int TT_MAC_LANGID_TAJIKI = 56;
    public static final int TT_MAC_LANGID_TURKMEN = 57;
    public static final int TT_MAC_LANGID_MONGOLIAN = 58;
    public static final int TT_MAC_LANGID_MONGOLIAN_MONGOLIAN_SCRIPT = 59;
    public static final int TT_MAC_LANGID_MONGOLIAN_CYRILLIC_SCRIPT = 60;
    public static final int TT_MAC_LANGID_PASHTO = 61;
    public static final int TT_MAC_LANGID_KURDISH = 62;
    public static final int TT_MAC_LANGID_KASHMIRI = 63;
    public static final int TT_MAC_LANGID_SINDHI = 0x40;
    public static final int TT_MAC_LANGID_TIBETAN = 65;
    public static final int TT_MAC_LANGID_NEPALI = 66;
    public static final int TT_MAC_LANGID_SANSKRIT = 67;
    public static final int TT_MAC_LANGID_MARATHI = 68;
    public static final int TT_MAC_LANGID_BENGALI = 69;
    public static final int TT_MAC_LANGID_ASSAMESE = 70;
    public static final int TT_MAC_LANGID_GUJARATI = 71;
    public static final int TT_MAC_LANGID_PUNJABI = 72;
    public static final int TT_MAC_LANGID_ORIYA = 73;
    public static final int TT_MAC_LANGID_MALAYALAM = 74;
    public static final int TT_MAC_LANGID_KANNADA = 75;
    public static final int TT_MAC_LANGID_TAMIL = 76;
    public static final int TT_MAC_LANGID_TELUGU = 77;
    public static final int TT_MAC_LANGID_SINHALESE = 78;
    public static final int TT_MAC_LANGID_BURMESE = 79;
    public static final int TT_MAC_LANGID_KHMER = 80;
    public static final int TT_MAC_LANGID_LAO = 81;
    public static final int TT_MAC_LANGID_VIETNAMESE = 82;
    public static final int TT_MAC_LANGID_INDONESIAN = 83;
    public static final int TT_MAC_LANGID_TAGALOG = 84;
    public static final int TT_MAC_LANGID_MALAY_ROMAN_SCRIPT = 85;
    public static final int TT_MAC_LANGID_MALAY_ARABIC_SCRIPT = 86;
    public static final int TT_MAC_LANGID_AMHARIC = 87;
    public static final int TT_MAC_LANGID_TIGRINYA = 88;
    public static final int TT_MAC_LANGID_GALLA = 89;
    public static final int TT_MAC_LANGID_SOMALI = 90;
    public static final int TT_MAC_LANGID_SWAHILI = 91;
    public static final int TT_MAC_LANGID_RUANDA = 92;
    public static final int TT_MAC_LANGID_RUNDI = 93;
    public static final int TT_MAC_LANGID_CHEWA = 94;
    public static final int TT_MAC_LANGID_MALAGASY = 95;
    public static final int TT_MAC_LANGID_ESPERANTO = 96;
    public static final int TT_MAC_LANGID_WELSH = 0x80;
    public static final int TT_MAC_LANGID_BASQUE = 129;
    public static final int TT_MAC_LANGID_CATALAN = 130;
    public static final int TT_MAC_LANGID_LATIN = 131;
    public static final int TT_MAC_LANGID_QUECHUA = 132;
    public static final int TT_MAC_LANGID_GUARANI = 133;
    public static final int TT_MAC_LANGID_AYMARA = 134;
    public static final int TT_MAC_LANGID_TATAR = 135;
    public static final int TT_MAC_LANGID_UIGHUR = 136;
    public static final int TT_MAC_LANGID_DZONGKHA = 137;
    public static final int TT_MAC_LANGID_JAVANESE = 138;
    public static final int TT_MAC_LANGID_SUNDANESE = 139;
    public static final int TT_MAC_LANGID_GALICIAN = 140;
    public static final int TT_MAC_LANGID_AFRIKAANS = 141;
    public static final int TT_MAC_LANGID_BRETON = 142;
    public static final int TT_MAC_LANGID_INUKTITUT = 143;
    public static final int TT_MAC_LANGID_SCOTTISH_GAELIC = 144;
    public static final int TT_MAC_LANGID_MANX_GAELIC = 145;
    public static final int TT_MAC_LANGID_IRISH_GAELIC = 146;
    public static final int TT_MAC_LANGID_TONGAN = 147;
    public static final int TT_MAC_LANGID_GREEK_POLYTONIC = 148;
    public static final int TT_MAC_LANGID_GREELANDIC = 149;
    public static final int TT_MAC_LANGID_AZERBAIJANI_ROMAN_SCRIPT = 150;
    public static final int TT_MS_LANGID_ARABIC_SAUDI_ARABIA = 1025;
    public static final int TT_MS_LANGID_ARABIC_IRAQ = 2049;
    public static final int TT_MS_LANGID_ARABIC_EGYPT = 3073;
    public static final int TT_MS_LANGID_ARABIC_LIBYA = 4097;
    public static final int TT_MS_LANGID_ARABIC_ALGERIA = 5121;
    public static final int TT_MS_LANGID_ARABIC_MOROCCO = 6145;
    public static final int TT_MS_LANGID_ARABIC_TUNISIA = 7169;
    public static final int TT_MS_LANGID_ARABIC_OMAN = 8193;
    public static final int TT_MS_LANGID_ARABIC_YEMEN = 9217;
    public static final int TT_MS_LANGID_ARABIC_SYRIA = 10241;
    public static final int TT_MS_LANGID_ARABIC_JORDAN = 11265;
    public static final int TT_MS_LANGID_ARABIC_LEBANON = 12289;
    public static final int TT_MS_LANGID_ARABIC_KUWAIT = 13313;
    public static final int TT_MS_LANGID_ARABIC_UAE = 14337;
    public static final int TT_MS_LANGID_ARABIC_BAHRAIN = 15361;
    public static final int TT_MS_LANGID_ARABIC_QATAR = 16385;
    public static final int TT_MS_LANGID_BULGARIAN_BULGARIA = 1026;
    public static final int TT_MS_LANGID_CATALAN_CATALAN = 1027;
    public static final int TT_MS_LANGID_CHINESE_TAIWAN = 1028;
    public static final int TT_MS_LANGID_CHINESE_PRC = 2052;
    public static final int TT_MS_LANGID_CHINESE_HONG_KONG = 3076;
    public static final int TT_MS_LANGID_CHINESE_SINGAPORE = 4100;
    public static final int TT_MS_LANGID_CHINESE_MACAO = 5124;
    public static final int TT_MS_LANGID_CZECH_CZECH_REPUBLIC = 1029;
    public static final int TT_MS_LANGID_DANISH_DENMARK = 1030;
    public static final int TT_MS_LANGID_GERMAN_GERMANY = 1031;
    public static final int TT_MS_LANGID_GERMAN_SWITZERLAND = 2055;
    public static final int TT_MS_LANGID_GERMAN_AUSTRIA = 3079;
    public static final int TT_MS_LANGID_GERMAN_LUXEMBOURG = 4103;
    public static final int TT_MS_LANGID_GERMAN_LIECHTENSTEIN = 5127;
    public static final int TT_MS_LANGID_GREEK_GREECE = 1032;
    public static final int TT_MS_LANGID_ENGLISH_UNITED_STATES = 1033;
    public static final int TT_MS_LANGID_ENGLISH_UNITED_KINGDOM = 2057;
    public static final int TT_MS_LANGID_ENGLISH_AUSTRALIA = 3081;
    public static final int TT_MS_LANGID_ENGLISH_CANADA = 4105;
    public static final int TT_MS_LANGID_ENGLISH_NEW_ZEALAND = 5129;
    public static final int TT_MS_LANGID_ENGLISH_IRELAND = 6153;
    public static final int TT_MS_LANGID_ENGLISH_SOUTH_AFRICA = 7177;
    public static final int TT_MS_LANGID_ENGLISH_JAMAICA = 8201;
    public static final int TT_MS_LANGID_ENGLISH_CARIBBEAN = 9225;
    public static final int TT_MS_LANGID_ENGLISH_BELIZE = 10249;
    public static final int TT_MS_LANGID_ENGLISH_TRINIDAD = 11273;
    public static final int TT_MS_LANGID_ENGLISH_ZIMBABWE = 12297;
    public static final int TT_MS_LANGID_ENGLISH_PHILIPPINES = 13321;
    public static final int TT_MS_LANGID_ENGLISH_INDIA = 16393;
    public static final int TT_MS_LANGID_ENGLISH_MALAYSIA = 17417;
    public static final int TT_MS_LANGID_ENGLISH_SINGAPORE = 18441;
    public static final int TT_MS_LANGID_SPANISH_SPAIN_TRADITIONAL_SORT = 1034;
    public static final int TT_MS_LANGID_SPANISH_MEXICO = 2058;
    public static final int TT_MS_LANGID_SPANISH_SPAIN_MODERN_SORT = 3082;
    public static final int TT_MS_LANGID_SPANISH_GUATEMALA = 4106;
    public static final int TT_MS_LANGID_SPANISH_COSTA_RICA = 5130;
    public static final int TT_MS_LANGID_SPANISH_PANAMA = 6154;
    public static final int TT_MS_LANGID_SPANISH_DOMINICAN_REPUBLIC = 7178;
    public static final int TT_MS_LANGID_SPANISH_VENEZUELA = 8202;
    public static final int TT_MS_LANGID_SPANISH_COLOMBIA = 9226;
    public static final int TT_MS_LANGID_SPANISH_PERU = 10250;
    public static final int TT_MS_LANGID_SPANISH_ARGENTINA = 11274;
    public static final int TT_MS_LANGID_SPANISH_ECUADOR = 12298;
    public static final int TT_MS_LANGID_SPANISH_CHILE = 13322;
    public static final int TT_MS_LANGID_SPANISH_URUGUAY = 14346;
    public static final int TT_MS_LANGID_SPANISH_PARAGUAY = 15370;
    public static final int TT_MS_LANGID_SPANISH_BOLIVIA = 16394;
    public static final int TT_MS_LANGID_SPANISH_EL_SALVADOR = 17418;
    public static final int TT_MS_LANGID_SPANISH_HONDURAS = 18442;
    public static final int TT_MS_LANGID_SPANISH_NICARAGUA = 19466;
    public static final int TT_MS_LANGID_SPANISH_PUERTO_RICO = 20490;
    public static final int TT_MS_LANGID_SPANISH_UNITED_STATES = 21514;
    public static final int TT_MS_LANGID_FINNISH_FINLAND = 1035;
    public static final int TT_MS_LANGID_FRENCH_FRANCE = 1036;
    public static final int TT_MS_LANGID_FRENCH_BELGIUM = 2060;
    public static final int TT_MS_LANGID_FRENCH_CANADA = 3084;
    public static final int TT_MS_LANGID_FRENCH_SWITZERLAND = 4108;
    public static final int TT_MS_LANGID_FRENCH_LUXEMBOURG = 5132;
    public static final int TT_MS_LANGID_FRENCH_MONACO = 6156;
    public static final int TT_MS_LANGID_HEBREW_ISRAEL = 1037;
    public static final int TT_MS_LANGID_HUNGARIAN_HUNGARY = 1038;
    public static final int TT_MS_LANGID_ICELANDIC_ICELAND = 1039;
    public static final int TT_MS_LANGID_ITALIAN_ITALY = 1040;
    public static final int TT_MS_LANGID_ITALIAN_SWITZERLAND = 2064;
    public static final int TT_MS_LANGID_JAPANESE_JAPAN = 1041;
    public static final int TT_MS_LANGID_KOREAN_KOREA = 1042;
    public static final int TT_MS_LANGID_DUTCH_NETHERLANDS = 1043;
    public static final int TT_MS_LANGID_DUTCH_BELGIUM = 2067;
    public static final int TT_MS_LANGID_NORWEGIAN_NORWAY_BOKMAL = 1044;
    public static final int TT_MS_LANGID_NORWEGIAN_NORWAY_NYNORSK = 2068;
    public static final int TT_MS_LANGID_POLISH_POLAND = 1045;
    public static final int TT_MS_LANGID_PORTUGUESE_BRAZIL = 1046;
    public static final int TT_MS_LANGID_PORTUGUESE_PORTUGAL = 2070;
    public static final int TT_MS_LANGID_ROMANSH_SWITZERLAND = 1047;
    public static final int TT_MS_LANGID_ROMANIAN_ROMANIA = 1048;
    public static final int TT_MS_LANGID_RUSSIAN_RUSSIA = 1049;
    public static final int TT_MS_LANGID_CROATIAN_CROATIA = 1050;
    public static final int TT_MS_LANGID_SERBIAN_SERBIA_LATIN = 2074;
    public static final int TT_MS_LANGID_SERBIAN_SERBIA_CYRILLIC = 3098;
    public static final int TT_MS_LANGID_CROATIAN_BOSNIA_HERZEGOVINA = 4122;
    public static final int TT_MS_LANGID_BOSNIAN_BOSNIA_HERZEGOVINA = 5146;
    public static final int TT_MS_LANGID_SERBIAN_BOSNIA_HERZ_LATIN = 6170;
    public static final int TT_MS_LANGID_SERBIAN_BOSNIA_HERZ_CYRILLIC = 7194;
    public static final int TT_MS_LANGID_BOSNIAN_BOSNIA_HERZ_CYRILLIC = 8218;
    public static final int TT_MS_LANGID_SLOVAK_SLOVAKIA = 1051;
    public static final int TT_MS_LANGID_ALBANIAN_ALBANIA = 1052;
    public static final int TT_MS_LANGID_SWEDISH_SWEDEN = 1053;
    public static final int TT_MS_LANGID_SWEDISH_FINLAND = 2077;
    public static final int TT_MS_LANGID_THAI_THAILAND = 1054;
    public static final int TT_MS_LANGID_TURKISH_TURKEY = 1055;
    public static final int TT_MS_LANGID_URDU_PAKISTAN = 1056;
    public static final int TT_MS_LANGID_INDONESIAN_INDONESIA = 1057;
    public static final int TT_MS_LANGID_UKRAINIAN_UKRAINE = 1058;
    public static final int TT_MS_LANGID_BELARUSIAN_BELARUS = 1059;
    public static final int TT_MS_LANGID_SLOVENIAN_SLOVENIA = 1060;
    public static final int TT_MS_LANGID_ESTONIAN_ESTONIA = 1061;
    public static final int TT_MS_LANGID_LATVIAN_LATVIA = 1062;
    public static final int TT_MS_LANGID_LITHUANIAN_LITHUANIA = 1063;
    public static final int TT_MS_LANGID_TAJIK_TAJIKISTAN = 1064;
    public static final int TT_MS_LANGID_VIETNAMESE_VIET_NAM = 1066;
    public static final int TT_MS_LANGID_ARMENIAN_ARMENIA = 1067;
    public static final int TT_MS_LANGID_AZERI_AZERBAIJAN_LATIN = 1068;
    public static final int TT_MS_LANGID_AZERI_AZERBAIJAN_CYRILLIC = 2092;
    public static final int TT_MS_LANGID_BASQUE_BASQUE = 1069;
    public static final int TT_MS_LANGID_UPPER_SORBIAN_GERMANY = 1070;
    public static final int TT_MS_LANGID_LOWER_SORBIAN_GERMANY = 2094;
    public static final int TT_MS_LANGID_MACEDONIAN_MACEDONIA = 1071;
    public static final int TT_MS_LANGID_SETSWANA_SOUTH_AFRICA = 1074;
    public static final int TT_MS_LANGID_ISIXHOSA_SOUTH_AFRICA = 1076;
    public static final int TT_MS_LANGID_ISIZULU_SOUTH_AFRICA = 1077;
    public static final int TT_MS_LANGID_AFRIKAANS_SOUTH_AFRICA = 1078;
    public static final int TT_MS_LANGID_GEORGIAN_GEORGIA = 1079;
    public static final int TT_MS_LANGID_FAEROESE_FAEROE_ISLANDS = 1080;
    public static final int TT_MS_LANGID_HINDI_INDIA = 1081;
    public static final int TT_MS_LANGID_MALTESE_MALTA = 1082;
    public static final int TT_MS_LANGID_SAMI_NORTHERN_NORWAY = 1083;
    public static final int TT_MS_LANGID_SAMI_NORTHERN_SWEDEN = 2107;
    public static final int TT_MS_LANGID_SAMI_NORTHERN_FINLAND = 3131;
    public static final int TT_MS_LANGID_SAMI_LULE_NORWAY = 4155;
    public static final int TT_MS_LANGID_SAMI_LULE_SWEDEN = 5179;
    public static final int TT_MS_LANGID_SAMI_SOUTHERN_NORWAY = 6203;
    public static final int TT_MS_LANGID_SAMI_SOUTHERN_SWEDEN = 7227;
    public static final int TT_MS_LANGID_SAMI_SKOLT_FINLAND = 8251;
    public static final int TT_MS_LANGID_SAMI_INARI_FINLAND = 9275;
    public static final int TT_MS_LANGID_IRISH_IRELAND = 2108;
    public static final int TT_MS_LANGID_MALAY_MALAYSIA = 1086;
    public static final int TT_MS_LANGID_MALAY_BRUNEI_DARUSSALAM = 2110;
    public static final int TT_MS_LANGID_KAZAKH_KAZAKHSTAN = 1087;
    public static final int TT_MS_LANGID_KYRGYZ_KYRGYZSTAN = 1088;
    public static final int TT_MS_LANGID_KISWAHILI_KENYA = 1089;
    public static final int TT_MS_LANGID_TURKMEN_TURKMENISTAN = 1090;
    public static final int TT_MS_LANGID_UZBEK_UZBEKISTAN_LATIN = 1091;
    public static final int TT_MS_LANGID_UZBEK_UZBEKISTAN_CYRILLIC = 2115;
    public static final int TT_MS_LANGID_TATAR_RUSSIA = 1092;
    public static final int TT_MS_LANGID_BENGALI_INDIA = 1093;
    public static final int TT_MS_LANGID_BENGALI_BANGLADESH = 2117;
    public static final int TT_MS_LANGID_PUNJABI_INDIA = 1094;
    public static final int TT_MS_LANGID_GUJARATI_INDIA = 1095;
    public static final int TT_MS_LANGID_ODIA_INDIA = 1096;
    public static final int TT_MS_LANGID_TAMIL_INDIA = 1097;
    public static final int TT_MS_LANGID_TELUGU_INDIA = 1098;
    public static final int TT_MS_LANGID_KANNADA_INDIA = 1099;
    public static final int TT_MS_LANGID_MALAYALAM_INDIA = 1100;
    public static final int TT_MS_LANGID_ASSAMESE_INDIA = 1101;
    public static final int TT_MS_LANGID_MARATHI_INDIA = 1102;
    public static final int TT_MS_LANGID_SANSKRIT_INDIA = 1103;
    public static final int TT_MS_LANGID_MONGOLIAN_MONGOLIA = 1104;
    public static final int TT_MS_LANGID_MONGOLIAN_PRC = 2128;
    public static final int TT_MS_LANGID_TIBETAN_PRC = 1105;
    public static final int TT_MS_LANGID_WELSH_UNITED_KINGDOM = 1106;
    public static final int TT_MS_LANGID_KHMER_CAMBODIA = 1107;
    public static final int TT_MS_LANGID_LAO_LAOS = 1108;
    public static final int TT_MS_LANGID_GALICIAN_GALICIAN = 1110;
    public static final int TT_MS_LANGID_KONKANI_INDIA = 1111;
    public static final int TT_MS_LANGID_SYRIAC_SYRIA = 1114;
    public static final int TT_MS_LANGID_SINHALA_SRI_LANKA = 1115;
    public static final int TT_MS_LANGID_INUKTITUT_CANADA = 1117;
    public static final int TT_MS_LANGID_INUKTITUT_CANADA_LATIN = 2141;
    public static final int TT_MS_LANGID_AMHARIC_ETHIOPIA = 1118;
    public static final int TT_MS_LANGID_TAMAZIGHT_ALGERIA = 2143;
    public static final int TT_MS_LANGID_NEPALI_NEPAL = 1121;
    public static final int TT_MS_LANGID_FRISIAN_NETHERLANDS = 1122;
    public static final int TT_MS_LANGID_PASHTO_AFGHANISTAN = 1123;
    public static final int TT_MS_LANGID_FILIPINO_PHILIPPINES = 1124;
    public static final int TT_MS_LANGID_DHIVEHI_MALDIVES = 1125;
    public static final int TT_MS_LANGID_HAUSA_NIGERIA = 1128;
    public static final int TT_MS_LANGID_YORUBA_NIGERIA = 1130;
    public static final int TT_MS_LANGID_QUECHUA_BOLIVIA = 1131;
    public static final int TT_MS_LANGID_QUECHUA_ECUADOR = 2155;
    public static final int TT_MS_LANGID_QUECHUA_PERU = 3179;
    public static final int TT_MS_LANGID_SESOTHO_SA_LEBOA_SOUTH_AFRICA = 1132;
    public static final int TT_MS_LANGID_BASHKIR_RUSSIA = 1133;
    public static final int TT_MS_LANGID_LUXEMBOURGISH_LUXEMBOURG = 1134;
    public static final int TT_MS_LANGID_GREENLANDIC_GREENLAND = 1135;
    public static final int TT_MS_LANGID_IGBO_NIGERIA = 1136;
    public static final int TT_MS_LANGID_YI_PRC = 1144;
    public static final int TT_MS_LANGID_MAPUDUNGUN_CHILE = 1146;
    public static final int TT_MS_LANGID_MOHAWK_MOHAWK = 1148;
    public static final int TT_MS_LANGID_BRETON_FRANCE = 1150;
    public static final int TT_MS_LANGID_UIGHUR_PRC = 1152;
    public static final int TT_MS_LANGID_MAORI_NEW_ZEALAND = 1153;
    public static final int TT_MS_LANGID_OCCITAN_FRANCE = 1154;
    public static final int TT_MS_LANGID_CORSICAN_FRANCE = 1155;
    public static final int TT_MS_LANGID_ALSATIAN_FRANCE = 1156;
    public static final int TT_MS_LANGID_YAKUT_RUSSIA = 1157;
    public static final int TT_MS_LANGID_KICHE_GUATEMALA = 1158;
    public static final int TT_MS_LANGID_KINYARWANDA_RWANDA = 1159;
    public static final int TT_MS_LANGID_WOLOF_SENEGAL = 1160;
    public static final int TT_MS_LANGID_DARI_AFGHANISTAN = 1164;
    public static final int TT_NAME_ID_COPYRIGHT = 0;
    public static final int TT_NAME_ID_FONT_FAMILY = 1;
    public static final int TT_NAME_ID_FONT_SUBFAMILY = 2;
    public static final int TT_NAME_ID_UNIQUE_ID = 3;
    public static final int TT_NAME_ID_FULL_NAME = 4;
    public static final int TT_NAME_ID_VERSION_STRING = 5;
    public static final int TT_NAME_ID_PS_NAME = 6;
    public static final int TT_NAME_ID_TRADEMARK = 7;
    public static final int TT_NAME_ID_MANUFACTURER = 8;
    public static final int TT_NAME_ID_DESIGNER = 9;
    public static final int TT_NAME_ID_DESCRIPTION = 10;
    public static final int TT_NAME_ID_VENDOR_URL = 11;
    public static final int TT_NAME_ID_DESIGNER_URL = 12;
    public static final int TT_NAME_ID_LICENSE = 13;
    public static final int TT_NAME_ID_LICENSE_URL = 14;
    public static final int TT_NAME_ID_TYPOGRAPHIC_FAMILY = 0x10;
    public static final int TT_NAME_ID_TYPOGRAPHIC_SUBFAMILY = 17;
    public static final int TT_NAME_ID_MAC_FULL_NAME = 18;
    public static final int TT_NAME_ID_SAMPLE_TEXT = 19;
    public static final int TT_NAME_ID_CID_FINDFONT_NAME = 20;
    public static final int TT_NAME_ID_WWS_FAMILY = 21;
    public static final int TT_NAME_ID_WWS_SUBFAMILY = 22;
    public static final int TT_NAME_ID_LIGHT_BACKGROUND = 23;
    public static final int TT_NAME_ID_DARK_BACKGROUND = 24;
    public static final int TT_NAME_ID_VARIATIONS_PREFIX = 25;
    public static final int TT_UCR_BASIC_LATIN = 1;
    public static final int TT_UCR_LATIN1_SUPPLEMENT = 2;
    public static final int TT_UCR_LATIN_EXTENDED_A = 4;
    public static final int TT_UCR_LATIN_EXTENDED_B = 8;
    public static final int TT_UCR_IPA_EXTENSIONS = 0x10;
    public static final int TT_UCR_SPACING_MODIFIER = 0x20;
    public static final int TT_UCR_COMBINING_DIACRITICAL_MARKS = 0x40;
    public static final int TT_UCR_GREEK = 0x80;
    public static final int TT_UCR_COPTIC = 0x100;
    public static final int TT_UCR_CYRILLIC = 0x200;
    public static final int TT_UCR_ARMENIAN = 0x400;
    public static final int TT_UCR_HEBREW = 0x800;
    public static final int TT_UCR_VAI = 0x1000;
    public static final int TT_UCR_ARABIC = 0x2000;
    public static final int TT_UCR_NKO = 0x4000;
    public static final int TT_UCR_DEVANAGARI = 0x8000;
    public static final int TT_UCR_BENGALI = 0x10000;
    public static final int TT_UCR_GURMUKHI = 0x20000;
    public static final int TT_UCR_GUJARATI = 0x40000;
    public static final int TT_UCR_ORIYA = 0x80000;
    public static final int TT_UCR_TAMIL = 0x100000;
    public static final int TT_UCR_TELUGU = 0x200000;
    public static final int TT_UCR_KANNADA = 0x400000;
    public static final int TT_UCR_MALAYALAM = 0x800000;
    public static final int TT_UCR_THAI = 0x1000000;
    public static final int TT_UCR_LAO = 0x2000000;
    public static final int TT_UCR_GEORGIAN = 0x4000000;
    public static final int TT_UCR_BALINESE = 0x8000000;
    public static final int TT_UCR_HANGUL_JAMO = 0x10000000;
    public static final int TT_UCR_LATIN_EXTENDED_ADDITIONAL = 0x20000000;
    public static final int TT_UCR_GREEK_EXTENDED = 0x40000000;
    public static final int TT_UCR_GENERAL_PUNCTUATION = -2147483648;
    public static final int TT_UCR_SUPERSCRIPTS_SUBSCRIPTS = 1;
    public static final int TT_UCR_CURRENCY_SYMBOLS = 2;
    public static final int TT_UCR_COMBINING_DIACRITICAL_MARKS_SYMB = 4;
    public static final int TT_UCR_LETTERLIKE_SYMBOLS = 8;
    public static final int TT_UCR_NUMBER_FORMS = 0x10;
    public static final int TT_UCR_ARROWS = 0x20;
    public static final int TT_UCR_MATHEMATICAL_OPERATORS = 0x40;
    public static final int TT_UCR_MISCELLANEOUS_TECHNICAL = 0x80;
    public static final int TT_UCR_CONTROL_PICTURES = 0x100;
    public static final int TT_UCR_OCR = 0x200;
    public static final int TT_UCR_ENCLOSED_ALPHANUMERICS = 0x400;
    public static final int TT_UCR_BOX_DRAWING = 0x800;
    public static final int TT_UCR_BLOCK_ELEMENTS = 0x1000;
    public static final int TT_UCR_GEOMETRIC_SHAPES = 0x2000;
    public static final int TT_UCR_MISCELLANEOUS_SYMBOLS = 0x4000;
    public static final int TT_UCR_DINGBATS = 0x8000;
    public static final int TT_UCR_CJK_SYMBOLS = 0x10000;
    public static final int TT_UCR_HIRAGANA = 0x20000;
    public static final int TT_UCR_KATAKANA = 0x40000;
    public static final int TT_UCR_BOPOMOFO = 0x80000;
    public static final int TT_UCR_HANGUL_COMPATIBILITY_JAMO = 0x100000;
    public static final int TT_UCR_CJK_MISC = 0x200000;
    public static final int TT_UCR_ENCLOSED_CJK_LETTERS_MONTHS = 0x400000;
    public static final int TT_UCR_CJK_COMPATIBILITY = 0x800000;
    public static final int TT_UCR_HANGUL = 0x1000000;
    public static final int TT_UCR_SURROGATES = 0x2000000;
    public static final int TT_UCR_PHOENICIAN = 0x4000000;
    public static final int TT_UCR_CJK_UNIFIED_IDEOGRAPHS = 0x8000000;
    public static final int TT_UCR_PRIVATE_USE = 0x10000000;
    public static final int TT_UCR_CJK_COMPATIBILITY_IDEOGRAPHS = 0x20000000;
    public static final int TT_UCR_ALPHABETIC_PRESENTATION_FORMS = 0x40000000;
    public static final int TT_UCR_ARABIC_PRESENTATION_FORMS_A = -2147483648;
    public static final int TT_UCR_COMBINING_HALF_MARKS = 1;
    public static final int TT_UCR_CJK_COMPATIBILITY_FORMS = 2;
    public static final int TT_UCR_SMALL_FORM_VARIANTS = 4;
    public static final int TT_UCR_ARABIC_PRESENTATION_FORMS_B = 8;
    public static final int TT_UCR_HALFWIDTH_FULLWIDTH_FORMS = 0x10;
    public static final int TT_UCR_SPECIALS = 0x20;
    public static final int TT_UCR_TIBETAN = 0x40;
    public static final int TT_UCR_SYRIAC = 0x80;
    public static final int TT_UCR_THAANA = 0x100;
    public static final int TT_UCR_SINHALA = 0x200;
    public static final int TT_UCR_MYANMAR = 0x400;
    public static final int TT_UCR_ETHIOPIC = 0x800;
    public static final int TT_UCR_CHEROKEE = 0x1000;
    public static final int TT_UCR_CANADIAN_ABORIGINAL_SYLLABICS = 0x2000;
    public static final int TT_UCR_OGHAM = 0x4000;
    public static final int TT_UCR_RUNIC = 0x8000;
    public static final int TT_UCR_KHMER = 0x10000;
    public static final int TT_UCR_MONGOLIAN = 0x20000;
    public static final int TT_UCR_BRAILLE = 0x40000;
    public static final int TT_UCR_YI = 0x80000;
    public static final int TT_UCR_PHILIPPINE = 0x100000;
    public static final int TT_UCR_OLD_ITALIC = 0x200000;
    public static final int TT_UCR_GOTHIC = 0x400000;
    public static final int TT_UCR_DESERET = 0x800000;
    public static final int TT_UCR_MUSICAL_SYMBOLS = 0x1000000;
    public static final int TT_UCR_MATH_ALPHANUMERIC_SYMBOLS = 0x2000000;
    public static final int TT_UCR_PRIVATE_USE_SUPPLEMENTARY = 0x4000000;
    public static final int TT_UCR_VARIATION_SELECTORS = 0x8000000;
    public static final int TT_UCR_TAGS = 0x10000000;
    public static final int TT_UCR_LIMBU = 0x20000000;
    public static final int TT_UCR_TAI_LE = 0x40000000;
    public static final int TT_UCR_NEW_TAI_LUE = -2147483648;
    public static final int TT_UCR_BUGINESE = 1;
    public static final int TT_UCR_GLAGOLITIC = 2;
    public static final int TT_UCR_TIFINAGH = 4;
    public static final int TT_UCR_YIJING = 8;
    public static final int TT_UCR_SYLOTI_NAGRI = 0x10;
    public static final int TT_UCR_LINEAR_B = 0x20;
    public static final int TT_UCR_ANCIENT_GREEK_NUMBERS = 0x40;
    public static final int TT_UCR_UGARITIC = 0x80;
    public static final int TT_UCR_OLD_PERSIAN = 0x100;
    public static final int TT_UCR_SHAVIAN = 0x200;
    public static final int TT_UCR_OSMANYA = 0x400;
    public static final int TT_UCR_CYPRIOT_SYLLABARY = 0x800;
    public static final int TT_UCR_KHAROSHTHI = 0x1000;
    public static final int TT_UCR_TAI_XUAN_JING = 0x2000;
    public static final int TT_UCR_CUNEIFORM = 0x4000;
    public static final int TT_UCR_COUNTING_ROD_NUMERALS = 0x8000;
    public static final int TT_UCR_SUNDANESE = 0x10000;
    public static final int TT_UCR_LEPCHA = 0x20000;
    public static final int TT_UCR_OL_CHIKI = 0x40000;
    public static final int TT_UCR_SAURASHTRA = 0x80000;
    public static final int TT_UCR_KAYAH_LI = 0x100000;
    public static final int TT_UCR_REJANG = 0x200000;
    public static final int TT_UCR_CHAM = 0x400000;
    public static final int TT_UCR_ANCIENT_SYMBOLS = 0x800000;
    public static final int TT_UCR_PHAISTOS_DISC = 0x1000000;
    public static final int TT_UCR_OLD_ANATOLIAN = 0x2000000;
    public static final int TT_UCR_GAME_TILES = 0x4000000;
    public static final int FT_SFNT_HEAD = 0;
    public static final int FT_SFNT_MAXP = 1;
    public static final int FT_SFNT_OS2 = 2;
    public static final int FT_SFNT_HHEA = 3;
    public static final int FT_SFNT_VHEA = 4;
    public static final int FT_SFNT_POST = 5;
    public static final int FT_SFNT_PCLT = 6;
    public static final int FT_SFNT_MAX = 7;

    public static final int FT_ENCODING_NONE = FT_ENC_TAG(0, 0, 0, 0);
    public static final int FT_ENCODING_MS_SYMBOL = FT_ENC_TAG('s', 'y', 'm', 'b');
    public static final int FT_ENCODING_UNICODE = FT_ENC_TAG('u', 'n', 'i', 'c');
    public static final int FT_ENCODING_SJIS = FT_ENC_TAG('s', 'j', 'i', 's');
    public static final int FT_ENCODING_PRC = FT_ENC_TAG('g', 'b', ' ', ' ');
    public static final int FT_ENCODING_BIG5 = FT_ENC_TAG('b', 'i', 'g', '5');
    public static final int FT_ENCODING_WANSUNG = FT_ENC_TAG('w', 'a', 'n', 's');
    public static final int FT_ENCODING_JOHAB = FT_ENC_TAG('j', 'o', 'h', 'a');
    public static final int FT_ENCODING_ADOBE_STANDARD = FT_ENC_TAG('A', 'D', 'O', 'B');
    public static final int FT_ENCODING_ADOBE_EXPERT = FT_ENC_TAG('A', 'D', 'B', 'E');
    public static final int FT_ENCODING_ADOBE_CUSTOM = FT_ENC_TAG('A', 'D', 'B', 'C');
    public static final int FT_ENCODING_ADOBE_LATIN_1 = FT_ENC_TAG('l', 'a', 't', '1');
    public static final int FT_ENCODING_OLD_LATIN_2 = FT_ENC_TAG('l', 'a', 't', '2');
    public static final int FT_ENCODING_APPLE_ROMAN = FT_ENC_TAG('a', 'r', 'm', 'n');

    public static final int FT_LOAD_TARGET_NORMAL = FT_LOAD_TARGET_(FT_RENDER_MODE_NORMAL);
    public static final int FT_LOAD_TARGET_LIGHT = FT_LOAD_TARGET_(FT_RENDER_MODE_LIGHT);
    public static final int FT_LOAD_TARGET_MONO = FT_LOAD_TARGET_(FT_RENDER_MODE_MONO);
    public static final int FT_LOAD_TARGET_LCD = FT_LOAD_TARGET_(FT_RENDER_MODE_LCD);
    public static final int FT_LOAD_TARGET_LCD_V = FT_LOAD_TARGET_(FT_RENDER_MODE_LCD_V);

    public static final int FT_GLYPH_FORMAT_NONE = FT_IMAGE_TAG(0, 0, 0, 0);
    public static final int FT_GLYPH_FORMAT_COMPOSITE = FT_IMAGE_TAG('c', 'o', 'm', 'p');
    public static final int FT_GLYPH_FORMAT_BITMAP = FT_IMAGE_TAG('b', 'i', 't', 's');
    public static final int FT_GLYPH_FORMAT_OUTLINE = FT_IMAGE_TAG('o', 'u', 't', 'l');
    public static final int FT_GLYPH_FORMAT_PLOTTER = FT_IMAGE_TAG('p', 'l', 'o', 't');
    public static final int FT_GLYPH_FORMAT_SVG = FT_IMAGE_TAG('S', 'V', 'G', ' ');

    private static final SharedLibrary LIBRARY = new PageLibrary("freetype");
    private static final List<Long> LIBRARIES = new ArrayList<>();
    private static final List<Face> FACES = new ArrayList<>();

    protected FreeType() {
        throw new UnsupportedOperationException();
    }

    public static int FT_Init_FreeType(PointerBuffer alibrary) {
        long library = Handles.add(new Library());
        LIBRARIES.add(library);
        alibrary.put(alibrary.position(), library);
        return FT_Err_Ok;
    }

    public static SharedLibrary getLibrary() {
        return LIBRARY;
    }

    public static void FT_Set_Transform(FT_Face face, FT_Matrix matrix, FT_Vector delta) {
        face.face.transform(matrix == null ? new long[] {0x10000, 0, 0, 0x10000}
                        : new long[] {matrix.xx(), matrix.xy(), matrix.yx(), matrix.yy()},
                delta == null ? 0 : delta.x(), delta == null ? 0 : delta.y());
    }

    public static String FT_Error_String(int error_code) {
        return null;
    }

    public static String FT_Get_Font_Format(FT_Face face) {
        Face real = face.face;
        if (real.font == null) {
            return real.bitmaps.format;
        }
        return real.font.isCff() ? "CFF" : "TrueType";
    }

    public static int FT_Done_Library(long library) {
        return FT_Done_FreeType(library);
    }

    public static int FT_Done_FreeType(long library) {
        if (!LIBRARIES.remove(library)) {
            return FT_Err_Invalid_Library_Handle;
        }
        for (Face face : new ArrayList<>(FACES)) {
            if (face.library == library) {
                FACES.remove(face);
                face.drop();
            }
        }
        Handles.drop(library);
        return FT_Err_Ok;
    }

    public static int FT_Property_Set(long library, ByteBuffer module_name,
                                      ByteBuffer property_name, ByteBuffer value) {
        return FT_Property_Set(library, MemoryUtil.memASCII(MemoryUtil.memAddress(module_name)),
                MemoryUtil.memASCII(MemoryUtil.memAddress(property_name)), value);
    }

    public static int FT_Property_Set(long library, CharSequence module_name,
                                      CharSequence property_name, ByteBuffer value) {
        Library settings = LIBRARIES.contains(library) ? Handles.get(library, Library.class) : null;
        if (settings == null) {
            return FT_Err_Invalid_Library_Handle;
        }
        return settings.set(module_name.toString(), property_name.toString(), value);
    }

    public static int FT_Property_Get(long library, ByteBuffer module_name,
                                      ByteBuffer property_name, ByteBuffer value) {
        return FT_Property_Get(library, MemoryUtil.memASCII(MemoryUtil.memAddress(module_name)),
                MemoryUtil.memASCII(MemoryUtil.memAddress(property_name)), value);
    }

    public static int FT_Property_Get(long library, CharSequence module_name,
                                      CharSequence property_name, ByteBuffer value) {
        Library settings = LIBRARIES.contains(library) ? Handles.get(library, Library.class) : null;
        if (settings == null) {
            return FT_Err_Invalid_Library_Handle;
        }
        return settings.get(module_name.toString(), property_name.toString(), value);
    }

    public static void FT_Library_Version(long library, IntBuffer amajor, IntBuffer aminor,
                                          IntBuffer apatch) {
        // the release whose behavior flagon follows, not lwjgl's header constants
        put(amajor, 2);
        put(aminor, 14);
        put(apatch, 3);
    }

    public static int FT_New_Memory_Face(long library, ByteBuffer file_base, long face_index,
                                         PointerBuffer aface) {
        byte[] bytes = new byte[file_base.remaining()];
        for (int at = 0; at < bytes.length; at++) {
            bytes[at] = file_base.get(file_base.position() + at);
        }
        return open(library, bytes, face_index, aface);
    }

    public static int FT_New_Face(long library, ByteBuffer filepathname, long face_index,
                                  PointerBuffer aface) {
        return FT_New_Face(library, MemoryUtil.memUTF8(MemoryUtil.memAddress(filepathname)),
                face_index, aface);
    }

    public static int FT_New_Face(long library, CharSequence filepathname, long face_index,
                                  PointerBuffer aface) {
        byte[] bytes;
        try (InputStream file = new FileInputStream(filepathname.toString())) {
            bytes = file.readAllBytes();
        } catch (IOException unreadable) {
            aface.put(aface.position(), NULL);
            return FT_Err_Cannot_Open_Resource;
        }
        return open(library, bytes, face_index, aface);
    }

    private static int open(long library, byte[] bytes, long faceIndex, PointerBuffer aface) {
        aface.put(aface.position(), NULL);
        if (!LIBRARIES.contains(library)) {
            return FT_Err_Invalid_Library_Handle;
        }
        TrueType font;
        try {
            font = TrueType.parse(bytes, (int) faceIndex);
        } catch (UnsupportedOperationException unknown) {
            return openBitmapFont(library, bytes, faceIndex, aface);
        } catch (TrueType.MissingTable missing) {
            return switch (missing.tag) {
                case "hhea" -> FT_Err_Horiz_Header_Missing;
                case "loca" -> FT_Err_Locations_Missing;
                case "hmtx" -> FT_Err_Hmtx_Table_Missing;
                default -> FT_Err_Table_Missing;
            };
        } catch (IllegalArgumentException outOfRange) {
            return FT_Err_Invalid_Argument;
        } catch (RuntimeException broken) {
            return FT_Err_Invalid_File_Format;
        }
        Face face = new Face(library, font, (int) Math.max(0, faceIndex));
        FACES.add(face);
        aface.put(aface.position(), face.handle);
        return FT_Err_Ok;
    }

    private static int openBitmapFont(long library, byte[] bytes, long faceIndex,
                                      PointerBuffer aface) {
        BitmapFont font;
        try {
            font = BitmapFont.parse(bytes);
        } catch (UnsupportedOperationException unknown) {
            return FT_Err_Unknown_File_Format;
        } catch (RuntimeException broken) {
            return FT_Err_Invalid_File_Format;
        }
        if (faceIndex > 0 && (faceIndex & 0xFFFF) > 0) {
            return FT_Err_Invalid_Argument;
        }
        Face face = new Face(library, font);
        FACES.add(face);
        aface.put(aface.position(), face.handle);
        return FT_Err_Ok;
    }

    public static int FT_Get_Glyph_Name(FT_Face face, int glyph_index, ByteBuffer buffer) {
        if (face == null) {
            return FT_Err_Invalid_Face_Handle;
        }
        int room = buffer == null ? 0 : buffer.remaining();
        if (room == 0) {
            return FT_Err_Invalid_Argument;
        }
        buffer.put(buffer.position(), (byte) 0);
        if (Integer.toUnsignedLong(glyph_index) >= face.face.numGlyphs) {
            return FT_Err_Invalid_Glyph_Index;
        }
        if (!FT_HAS_GLYPH_NAMES(face)) {
            return FT_Err_Invalid_Argument;
        }
        String name = face.face.font.glyphName(glyph_index);
        if (name == null) {
            return FT_Err_Invalid_Glyph_Index;
        }
        int length = Math.min(name.length(), room - 1);
        for (int at = 0; at < length; at++) {
            buffer.put(buffer.position() + at, (byte) name.charAt(at));
        }
        buffer.put(buffer.position() + length, (byte) 0);
        return FT_Err_Ok;
    }

    public static int FT_Get_Name_Index(FT_Face face, ByteBuffer glyph_name) {
        return FT_Get_Name_Index(face, MemoryUtil.memASCII(MemoryUtil.memAddress(glyph_name)));
    }

    public static int FT_Get_Name_Index(FT_Face face, CharSequence glyph_name) {
        if (face == null || glyph_name == null || !FT_HAS_GLYPH_NAMES(face)) {
            return 0;
        }
        return face.face.font.nameIndex(glyph_name.toString());
    }

    public static int FT_Has_PS_Glyph_Names(FT_Face face) {
        return face != null && face.face.font != null && face.face.font.isCff()
                && FT_HAS_GLYPH_NAMES(face) ? 1 : 0;
    }

    public static int FT_Select_Size(FT_Face face, int strike_index) {
        if (face == null || !FACES.contains(face.face)) {
            return FT_Err_Invalid_Face_Handle;
        }
        return face.face.selectSize(strike_index);
    }

    public static int FT_Get_BDF_Charset_ID(FT_Face face, PointerBuffer acharset_encoding,
                                            PointerBuffer acharset_registry) {
        BitmapFont font = face == null ? null : face.face.bitmaps;
        if (font == null) {
            return FT_Err_Invalid_Argument;
        }
        acharset_encoding.put(acharset_encoding.position(), face.face.atom(font.charsetEncoding));
        acharset_registry.put(acharset_registry.position(), face.face.atom(font.charsetRegistry));
        return FT_Err_Ok;
    }

    public static int FT_Get_BDF_Property(FT_Face face, ByteBuffer prop_name,
                                          BDF_Property aproperty) {
        return FT_Get_BDF_Property(face, MemoryUtil.memASCII(MemoryUtil.memAddress(prop_name)),
                aproperty);
    }

    public static int FT_Get_BDF_Property(FT_Face face, CharSequence prop_name,
                                          BDF_Property aproperty) {
        BitmapFont font = face == null ? null : face.face.bitmaps;
        BitmapFont.Property property = font == null ? null
                : font.properties.get(prop_name.toString());
        if (property == null) {
            aproperty.set(BDF_PROPERTY_TYPE_NONE, null, 0);
            return FT_Err_Invalid_Argument;
        }
        int type = switch (property.type) {
            case BitmapFont.ATOM -> BDF_PROPERTY_TYPE_ATOM;
            case BitmapFont.CARDINAL -> BDF_PROPERTY_TYPE_CARDINAL;
            default -> BDF_PROPERTY_TYPE_INTEGER;
        };
        aproperty.set(type, property.atom, property.value);
        return FT_Err_Ok;
    }

    public static int FT_Reference_Face(FT_Face face) {
        if (!FACES.contains(face.face)) {
            return FT_Err_Invalid_Face_Handle;
        }
        face.face.references++;
        return FT_Err_Ok;
    }

    public static int FT_Done_Face(FT_Face face) {
        if (face == null || !FACES.contains(face.face)) {
            return FT_Err_Invalid_Face_Handle;
        }
        if (--face.face.references == 0) {
            FACES.remove(face.face);
            face.face.drop();
        }
        return FT_Err_Ok;
    }

    public static int FT_Set_Char_Size(FT_Face face, long char_width, long char_height,
                                       int horz_resolution, int vert_resolution) {
        return face.face.setCharSize(char_width, char_height, horz_resolution, vert_resolution);
    }

    public static int FT_Set_Pixel_Sizes(FT_Face face, int pixel_width, int pixel_height) {
        return face.face.setPixelSizes(pixel_width, pixel_height);
    }

    public static int FT_Load_Glyph(FT_Face face, int glyph_index, int load_flags) {
        return face.face.load(glyph_index, load_flags);
    }

    public static int FT_Load_Char(FT_Face face, long char_code, int load_flags) {
        Face loaded = face.face;
        int glyph = loaded.charmap < 0 ? (int) char_code : loaded.glyphFor(char_code);
        return loaded.load(glyph, load_flags);
    }

    public static int FT_Render_Glyph(FT_GlyphSlot slot, int render_mode) {
        return slot.face.render(render_mode);
    }

    public static int FT_Get_Kerning(FT_Face face, int left_glyph, int right_glyph,
                                     int kern_mode, FT_Vector akerning) {
        akerning.set(face.face.kerning(left_glyph, right_glyph, kern_mode), 0);
        return FT_Err_Ok;
    }

    public static int FT_Select_Charmap(FT_Face face, int encoding) {
        Face selecting = face.face;
        if (encoding == FT_ENCODING_NONE) {
            return FT_Err_Invalid_Argument;
        }
        int found = -1;
        if (encoding == FT_ENCODING_UNICODE) {
            found = selecting.unicodeCharmap();
        } else {
            for (int at = 0; at < selecting.charmaps.length && found < 0; at++) {
                if (Face.encodingOf(selecting.maps.get(at)) == encoding) {
                    found = at;
                }
            }
        }
        if (found < 0) {
            return FT_Err_Invalid_Argument;
        }
        selecting.charmap = found;
        return FT_Err_Ok;
    }

    public static int FT_Set_Charmap(FT_Face face, FT_CharMap charmap) {
        if (charmap == null || charmap.face != face.face) {
            return FT_Err_Invalid_Argument;
        }
        face.face.charmap = charmap.index;
        return FT_Err_Ok;
    }

    public static int FT_Get_Charmap_Index(FT_CharMap charmap) {
        return charmap.index;
    }

    public static int FT_Get_Char_Index(FT_Face face, long charcode) {
        return face.face.glyphFor(charcode);
    }

    public static long FT_Get_First_Char(FT_Face face, IntBuffer agindex) {
        return FT_Get_Next_Char(face, -1, agindex);
    }

    public static long FT_Get_Next_Char(FT_Face face, long char_code, IntBuffer agindex) {
        Face searched = face.face;
        long next = searched.charmap < 0 ? -1
                : searched.maps.get(searched.charmap).next(char_code);
        put(agindex, next < 0 ? 0 : searched.glyphFor(next));
        return Math.max(0, next);
    }

    public static int FT_ENC_TAG(int a, int b, int c, int d) {
        return ((a & 0xFF) << 24) | ((b & 0xFF) << 16) | ((c & 0xFF) << 8) | (d & 0xFF);
    }

    public static int FT_IMAGE_TAG(int _x1, int _x2, int _x3, int _x4) {
        return FT_ENC_TAG(_x1, _x2, _x3, _x4);
    }

    public static int FT_MAKE_TAG(int _x1, int _x2, int _x3, int _x4) {
        return FT_ENC_TAG(_x1, _x2, _x3, _x4);
    }

    private static int FT_LOAD_TARGET_(int x) {
        return (x & 15) << 16;
    }

    public static int FT_LOAD_TARGET_MODE(int x) {
        return (x >> 16) & 15;
    }

    public static int FT_CURVE_TAG(int flag) {
        return flag & 0x03;
    }

    public static boolean FT_HAS_HORIZONTAL(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_HORIZONTAL) != 0;
    }

    public static boolean FT_HAS_VERTICAL(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_VERTICAL) != 0;
    }

    public static boolean FT_HAS_KERNING(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_KERNING) != 0;
    }

    public static boolean FT_IS_SCALABLE(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_SCALABLE) != 0;
    }

    public static boolean FT_IS_SFNT(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_SFNT) != 0;
    }

    public static boolean FT_IS_FIXED_WIDTH(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_FIXED_WIDTH) != 0;
    }

    public static boolean FT_HAS_FIXED_SIZES(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_FIXED_SIZES) != 0;
    }

    public static boolean FT_HAS_GLYPH_NAMES(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_GLYPH_NAMES) != 0;
    }

    public static boolean FT_HAS_MULTIPLE_MASTERS(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_MULTIPLE_MASTERS) != 0;
    }

    public static boolean FT_IS_CID_KEYED(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_CID_KEYED) != 0;
    }

    public static boolean FT_IS_TRICKY(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_TRICKY) != 0;
    }

    public static boolean FT_HAS_COLOR(FT_Face face) {
        return (face.face_flags() & FT_FACE_FLAG_COLOR) != 0;
    }

    private static void put(IntBuffer target, int value) {
        if (target != null) {
            target.put(target.position(), value);
        }
    }
}
