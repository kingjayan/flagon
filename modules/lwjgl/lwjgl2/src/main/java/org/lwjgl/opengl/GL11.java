package org.lwjgl.opengl;

import dev.jayanpatel.flagon.lwjgl.internal.ClientArray;
import dev.jayanpatel.flagon.lwjgl.internal.Lighting;
import dev.jayanpatel.flagon.lwjgl.internal.Ops;
import dev.jayanpatel.flagon.lwjgl.internal.TextureEnvironment;
import dev.jayanpatel.flagon.lwjgl.internal.TextureGeneration;
import dev.jayanpatel.flagon.lwjgl.internal.VertexArrays;
import dev.jayanpatel.flagon.platform.graphics.AttributeType;
import dev.jayanpatel.flagon.platform.graphics.CompareFunc;
import dev.jayanpatel.flagon.platform.graphics.GraphicsError;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;

/**
 * gl 1.1 over webgl2: the core profile of {@link GL11C}, and the fixed-function half here
 */
public class GL11 extends GL11C {

    protected GL11() {
    }

    public static final int GL_ACCUM = 0x100;
    public static final int GL_LOAD = 0x101;
    public static final int GL_RETURN = 0x102;
    public static final int GL_MULT = 0x103;
    public static final int GL_POINT_BIT = 0x2;
    public static final int GL_LINE_BIT = 0x4;
    public static final int GL_POLYGON_STIPPLE_BIT = 0x10;
    public static final int GL_PIXEL_MODE_BIT = 0x20;
    public static final int GL_LIGHTING_BIT = 0x40;
    public static final int GL_FOG_BIT = 0x80;
    public static final int GL_ACCUM_BUFFER_BIT = 0x200;
    public static final int GL_HINT_BIT = 0x8000;
    public static final int GL_EVAL_BIT = 0x10000;
    public static final int GL_LIST_BIT = 0x20000;
    public static final int GL_QUAD_STRIP = 0x8;
    public static final int GL_POLYGON = 0x9;
    public static final int GL_CLIP_PLANE0 = 0x3000;
    public static final int GL_CLIP_PLANE1 = 0x3001;
    public static final int GL_CLIP_PLANE2 = 0x3002;
    public static final int GL_CLIP_PLANE3 = 0x3003;
    public static final int GL_CLIP_PLANE4 = 0x3004;
    public static final int GL_CLIP_PLANE5 = 0x3005;
    public static final int GL_2_BYTES = 0x1407;
    public static final int GL_3_BYTES = 0x1408;
    public static final int GL_4_BYTES = 0x1409;
    public static final int GL_AUX0 = 0x409;
    public static final int GL_AUX1 = 0x40A;
    public static final int GL_AUX2 = 0x40B;
    public static final int GL_AUX3 = 0x40C;
    public static final int GL_2D = 0x600;
    public static final int GL_3D = 0x601;
    public static final int GL_3D_COLOR = 0x602;
    public static final int GL_3D_COLOR_TEXTURE = 0x603;
    public static final int GL_4D_COLOR_TEXTURE = 0x604;
    public static final int GL_PASS_THROUGH_TOKEN = 0x700;
    public static final int GL_POINT_TOKEN = 0x701;
    public static final int GL_LINE_TOKEN = 0x702;
    public static final int GL_POLYGON_TOKEN = 0x703;
    public static final int GL_BITMAP_TOKEN = 0x704;
    public static final int GL_DRAW_PIXEL_TOKEN = 0x705;
    public static final int GL_COPY_PIXEL_TOKEN = 0x706;
    public static final int GL_LINE_RESET_TOKEN = 0x707;
    public static final int GL_COEFF = 0xA00;
    public static final int GL_ORDER = 0xA01;
    public static final int GL_DOMAIN = 0xA02;
    public static final int GL_CURRENT_INDEX = 0xB01;
    public static final int GL_CURRENT_NORMAL = 0xB02;
    public static final int GL_CURRENT_TEXTURE_COORDS = 0xB03;
    public static final int GL_CURRENT_RASTER_COLOR = 0xB04;
    public static final int GL_CURRENT_RASTER_INDEX = 0xB05;
    public static final int GL_CURRENT_RASTER_TEXTURE_COORDS = 0xB06;
    public static final int GL_CURRENT_RASTER_POSITION = 0xB07;
    public static final int GL_CURRENT_RASTER_POSITION_VALID = 0xB08;
    public static final int GL_CURRENT_RASTER_DISTANCE = 0xB09;
    public static final int GL_POINT_SMOOTH = 0xB10;
    public static final int GL_LINE_STIPPLE = 0xB24;
    public static final int GL_LINE_STIPPLE_PATTERN = 0xB25;
    public static final int GL_LINE_STIPPLE_REPEAT = 0xB26;
    public static final int GL_LIST_MODE = 0xB30;
    public static final int GL_MAX_LIST_NESTING = 0xB31;
    public static final int GL_LIST_BASE = 0xB32;
    public static final int GL_LIST_INDEX = 0xB33;
    public static final int GL_POLYGON_STIPPLE = 0xB42;
    public static final int GL_EDGE_FLAG = 0xB43;
    public static final int GL_LIGHT_MODEL_LOCAL_VIEWER = 0xB51;
    public static final int GL_LIGHT_MODEL_TWO_SIDE = 0xB52;
    public static final int GL_SHADE_MODEL = 0xB54;
    public static final int GL_COLOR_MATERIAL_FACE = 0xB55;
    public static final int GL_COLOR_MATERIAL_PARAMETER = 0xB56;
    public static final int GL_FOG_INDEX = 0xB61;
    public static final int GL_ACCUM_CLEAR_VALUE = 0xB80;
    public static final int GL_MODELVIEW_STACK_DEPTH = 0xBA3;
    public static final int GL_PROJECTION_STACK_DEPTH = 0xBA4;
    public static final int GL_TEXTURE_STACK_DEPTH = 0xBA5;
    public static final int GL_ATTRIB_STACK_DEPTH = 0xBB0;
    public static final int GL_CLIENT_ATTRIB_STACK_DEPTH = 0xBB1;
    public static final int GL_ALPHA_TEST_FUNC = 0xBC1;
    public static final int GL_ALPHA_TEST_REF = 0xBC2;
    public static final int GL_INDEX_LOGIC_OP = 0xBF1;
    public static final int GL_LOGIC_OP = 0xBF1;
    public static final int GL_AUX_BUFFERS = 0xC00;
    public static final int GL_INDEX_CLEAR_VALUE = 0xC20;
    public static final int GL_INDEX_WRITEMASK = 0xC21;
    public static final int GL_INDEX_MODE = 0xC30;
    public static final int GL_RGBA_MODE = 0xC31;
    public static final int GL_RENDER_MODE = 0xC40;
    public static final int GL_PIXEL_MAP_I_TO_I = 0xC70;
    public static final int GL_PIXEL_MAP_S_TO_S = 0xC71;
    public static final int GL_PIXEL_MAP_I_TO_R = 0xC72;
    public static final int GL_PIXEL_MAP_I_TO_G = 0xC73;
    public static final int GL_PIXEL_MAP_I_TO_B = 0xC74;
    public static final int GL_PIXEL_MAP_I_TO_A = 0xC75;
    public static final int GL_PIXEL_MAP_R_TO_R = 0xC76;
    public static final int GL_PIXEL_MAP_G_TO_G = 0xC77;
    public static final int GL_PIXEL_MAP_B_TO_B = 0xC78;
    public static final int GL_PIXEL_MAP_A_TO_A = 0xC79;
    public static final int GL_PIXEL_MAP_I_TO_I_SIZE = 0xCB0;
    public static final int GL_PIXEL_MAP_S_TO_S_SIZE = 0xCB1;
    public static final int GL_PIXEL_MAP_I_TO_R_SIZE = 0xCB2;
    public static final int GL_PIXEL_MAP_I_TO_G_SIZE = 0xCB3;
    public static final int GL_PIXEL_MAP_I_TO_B_SIZE = 0xCB4;
    public static final int GL_PIXEL_MAP_I_TO_A_SIZE = 0xCB5;
    public static final int GL_PIXEL_MAP_R_TO_R_SIZE = 0xCB6;
    public static final int GL_PIXEL_MAP_G_TO_G_SIZE = 0xCB7;
    public static final int GL_PIXEL_MAP_B_TO_B_SIZE = 0xCB8;
    public static final int GL_PIXEL_MAP_A_TO_A_SIZE = 0xCB9;
    public static final int GL_MAP_COLOR = 0xD10;
    public static final int GL_MAP_STENCIL = 0xD11;
    public static final int GL_INDEX_SHIFT = 0xD12;
    public static final int GL_INDEX_OFFSET = 0xD13;
    public static final int GL_RED_SCALE = 0xD14;
    public static final int GL_RED_BIAS = 0xD15;
    public static final int GL_ZOOM_X = 0xD16;
    public static final int GL_ZOOM_Y = 0xD17;
    public static final int GL_GREEN_SCALE = 0xD18;
    public static final int GL_GREEN_BIAS = 0xD19;
    public static final int GL_BLUE_SCALE = 0xD1A;
    public static final int GL_BLUE_BIAS = 0xD1B;
    public static final int GL_ALPHA_BIAS = 0xD1D;
    public static final int GL_DEPTH_SCALE = 0xD1E;
    public static final int GL_DEPTH_BIAS = 0xD1F;
    public static final int GL_MAX_EVAL_ORDER = 0xD30;
    public static final int GL_MAX_LIGHTS = 0xD31;
    public static final int GL_MAX_CLIP_PLANES = 0xD32;
    public static final int GL_MAX_PIXEL_MAP_TABLE = 0xD34;
    public static final int GL_MAX_ATTRIB_STACK_DEPTH = 0xD35;
    public static final int GL_MAX_MODELVIEW_STACK_DEPTH = 0xD36;
    public static final int GL_MAX_NAME_STACK_DEPTH = 0xD37;
    public static final int GL_MAX_PROJECTION_STACK_DEPTH = 0xD38;
    public static final int GL_MAX_TEXTURE_STACK_DEPTH = 0xD39;
    public static final int GL_MAX_CLIENT_ATTRIB_STACK_DEPTH = 0xD3B;
    public static final int GL_INDEX_BITS = 0xD51;
    public static final int GL_RED_BITS = 0xD52;
    public static final int GL_GREEN_BITS = 0xD53;
    public static final int GL_BLUE_BITS = 0xD54;
    public static final int GL_ALPHA_BITS = 0xD55;
    public static final int GL_DEPTH_BITS = 0xD56;
    public static final int GL_STENCIL_BITS = 0xD57;
    public static final int GL_ACCUM_RED_BITS = 0xD58;
    public static final int GL_ACCUM_GREEN_BITS = 0xD59;
    public static final int GL_ACCUM_BLUE_BITS = 0xD5A;
    public static final int GL_ACCUM_ALPHA_BITS = 0xD5B;
    public static final int GL_NAME_STACK_DEPTH = 0xD70;
    public static final int GL_AUTO_NORMAL = 0xD80;
    public static final int GL_MAP1_COLOR_4 = 0xD90;
    public static final int GL_MAP1_INDEX = 0xD91;
    public static final int GL_MAP1_NORMAL = 0xD92;
    public static final int GL_MAP1_TEXTURE_COORD_1 = 0xD93;
    public static final int GL_MAP1_TEXTURE_COORD_2 = 0xD94;
    public static final int GL_MAP1_TEXTURE_COORD_3 = 0xD95;
    public static final int GL_MAP1_TEXTURE_COORD_4 = 0xD96;
    public static final int GL_MAP1_VERTEX_3 = 0xD97;
    public static final int GL_MAP1_VERTEX_4 = 0xD98;
    public static final int GL_MAP2_COLOR_4 = 0xDB0;
    public static final int GL_MAP2_INDEX = 0xDB1;
    public static final int GL_MAP2_NORMAL = 0xDB2;
    public static final int GL_MAP2_TEXTURE_COORD_1 = 0xDB3;
    public static final int GL_MAP2_TEXTURE_COORD_2 = 0xDB4;
    public static final int GL_MAP2_TEXTURE_COORD_3 = 0xDB5;
    public static final int GL_MAP2_TEXTURE_COORD_4 = 0xDB6;
    public static final int GL_MAP2_VERTEX_3 = 0xDB7;
    public static final int GL_MAP2_VERTEX_4 = 0xDB8;
    public static final int GL_MAP1_GRID_DOMAIN = 0xDD0;
    public static final int GL_MAP1_GRID_SEGMENTS = 0xDD1;
    public static final int GL_MAP2_GRID_DOMAIN = 0xDD2;
    public static final int GL_MAP2_GRID_SEGMENTS = 0xDD3;
    public static final int GL_FEEDBACK_BUFFER_POINTER = 0xDF0;
    public static final int GL_FEEDBACK_BUFFER_SIZE = 0xDF1;
    public static final int GL_FEEDBACK_BUFFER_TYPE = 0xDF2;
    public static final int GL_SELECTION_BUFFER_POINTER = 0xDF3;
    public static final int GL_SELECTION_BUFFER_SIZE = 0xDF4;
    public static final int GL_TEXTURE_COMPONENTS = 0x1003;
    public static final int GL_SPOT_DIRECTION = 0x1204;
    public static final int GL_SPOT_EXPONENT = 0x1205;
    public static final int GL_SPOT_CUTOFF = 0x1206;
    public static final int GL_COLOR_INDEXES = 0x1603;
    public static final int GL_COLOR_INDEX = 0x1900;
    public static final int GL_BITMAP = 0x1A00;
    public static final int GL_RENDER = 0x1C00;
    public static final int GL_FEEDBACK = 0x1C01;
    public static final int GL_SELECT = 0x1C02;
    public static final int GL_CLIENT_PIXEL_STORE_BIT = 0x1;
    public static final int GL_CLIENT_VERTEX_ARRAY_BIT = 0x2;
    public static final int GL_CLIENT_ALL_ATTRIB_BITS = -1;
    public static final int GL_ALPHA4 = 0x803B;
    public static final int GL_ALPHA8 = 0x803C;
    public static final int GL_ALPHA12 = 0x803D;
    public static final int GL_ALPHA16 = 0x803E;
    public static final int GL_LUMINANCE4 = 0x803F;
    public static final int GL_LUMINANCE8 = 0x8040;
    public static final int GL_LUMINANCE12 = 0x8041;
    public static final int GL_LUMINANCE16 = 0x8042;
    public static final int GL_LUMINANCE4_ALPHA4 = 0x8043;
    public static final int GL_LUMINANCE6_ALPHA2 = 0x8044;
    public static final int GL_LUMINANCE8_ALPHA8 = 0x8045;
    public static final int GL_LUMINANCE12_ALPHA4 = 0x8046;
    public static final int GL_LUMINANCE12_ALPHA12 = 0x8047;
    public static final int GL_LUMINANCE16_ALPHA16 = 0x8048;
    public static final int GL_INTENSITY = 0x8049;
    public static final int GL_INTENSITY4 = 0x804A;
    public static final int GL_INTENSITY8 = 0x804B;
    public static final int GL_INTENSITY12 = 0x804C;
    public static final int GL_INTENSITY16 = 0x804D;
    public static final int GL_TEXTURE_LUMINANCE_SIZE = 0x8060;
    public static final int GL_TEXTURE_INTENSITY_SIZE = 0x8061;
    public static final int GL_TEXTURE_PRIORITY = 0x8066;
    public static final int GL_TEXTURE_RESIDENT = 0x8067;
    public static final int GL_INDEX_ARRAY = 0x8077;
    public static final int GL_EDGE_FLAG_ARRAY = 0x8079;
    public static final int GL_VERTEX_ARRAY_SIZE = 0x807A;
    public static final int GL_VERTEX_ARRAY_TYPE = 0x807B;
    public static final int GL_VERTEX_ARRAY_STRIDE = 0x807C;
    public static final int GL_NORMAL_ARRAY_TYPE = 0x807E;
    public static final int GL_NORMAL_ARRAY_STRIDE = 0x807F;
    public static final int GL_COLOR_ARRAY_SIZE = 0x8081;
    public static final int GL_COLOR_ARRAY_TYPE = 0x8082;
    public static final int GL_COLOR_ARRAY_STRIDE = 0x8083;
    public static final int GL_INDEX_ARRAY_TYPE = 0x8085;
    public static final int GL_INDEX_ARRAY_STRIDE = 0x8086;
    public static final int GL_TEXTURE_COORD_ARRAY_SIZE = 0x8088;
    public static final int GL_TEXTURE_COORD_ARRAY_TYPE = 0x8089;
    public static final int GL_TEXTURE_COORD_ARRAY_STRIDE = 0x808A;
    public static final int GL_EDGE_FLAG_ARRAY_STRIDE = 0x808C;
    public static final int GL_VERTEX_ARRAY_POINTER = 0x808E;
    public static final int GL_NORMAL_ARRAY_POINTER = 0x808F;
    public static final int GL_COLOR_ARRAY_POINTER = 0x8090;
    public static final int GL_INDEX_ARRAY_POINTER = 0x8091;
    public static final int GL_TEXTURE_COORD_ARRAY_POINTER = 0x8092;
    public static final int GL_EDGE_FLAG_ARRAY_POINTER = 0x8093;
    public static final int GL_V2F = 0x2A20;
    public static final int GL_V3F = 0x2A21;
    public static final int GL_C4UB_V2F = 0x2A22;
    public static final int GL_C4UB_V3F = 0x2A23;
    public static final int GL_C3F_V3F = 0x2A24;
    public static final int GL_N3F_V3F = 0x2A25;
    public static final int GL_C4F_N3F_V3F = 0x2A26;
    public static final int GL_T2F_V3F = 0x2A27;
    public static final int GL_T4F_V4F = 0x2A28;
    public static final int GL_T2F_C4UB_V3F = 0x2A29;
    public static final int GL_T2F_C3F_V3F = 0x2A2A;
    public static final int GL_T2F_N3F_V3F = 0x2A2B;
    public static final int GL_T2F_C4F_N3F_V3F = 0x2A2C;
    public static final int GL_T4F_C4F_N3F_V4F = 0x2A2D;

    public static final int GL_MODELVIEW = 0x1700;
    public static final int GL_PROJECTION = 0x1701;
    public static final int GL_TEXTURE = 0x1702;
    public static final int GL_TEXTURE_MATRIX = 0x0BA8;
    public static final int GL_ALPHA_SCALE = 0x0D1C;
    public static final int GL_TEXTURE_ENV = 0x2300;
    public static final int GL_TEXTURE_ENV_MODE = 0x2200;
    public static final int GL_TEXTURE_ENV_COLOR = 0x2201;
    public static final int GL_TEXTURE_GEN_S = 0x0C60;
    public static final int GL_TEXTURE_GEN_T = 0x0C61;
    public static final int GL_TEXTURE_GEN_R = 0x0C62;
    public static final int GL_TEXTURE_GEN_Q = 0x0C63;
    public static final int GL_TEXTURE_GEN_MODE = 0x2500;
    public static final int GL_OBJECT_LINEAR = 0x2401;
    public static final int GL_OBJECT_PLANE = 0x2501;
    public static final int GL_EYE_LINEAR = 0x2400;
    public static final int GL_EYE_PLANE = 0x2502;
    public static final int GL_SPHERE_MAP = 0x2402;
    public static final int GL_S = 0x2000;
    public static final int GL_T = 0x2001;
    public static final int GL_R = 0x2002;
    public static final int GL_Q = 0x2003;
    public static final int GL_COLOR_LOGIC_OP = 0x0BF2;
    public static final int GL_CLEAR = 0x1500;
    public static final int GL_AND = 0x1501;
    public static final int GL_COPY = 0x1503;
    public static final int GL_XOR = 0x1506;
    public static final int GL_OR = 0x1507;
    public static final int GL_INVERT = 0x150A;
    public static final int GL_OR_REVERSE = 0x150B;
    public static final int GL_SET = 0x150F;
    public static final int GL_MODULATE = 0x2100;
    public static final int GL_ADD = 0x0104;
    public static final int GL_DECAL = 0x2101;
    public static final int GL_COMBINE = 0x8570;
    public static final int GL_VERTEX_ARRAY = 0x8074;
    public static final int GL_NORMAL_ARRAY = 0x8075;
    public static final int GL_COLOR_ARRAY = 0x8076;
    public static final int GL_TEXTURE_COORD_ARRAY = 0x8078;
    public static final int GL_LIGHT_MODEL_AMBIENT = 0x0B53;
    public static final int GL_SHININESS = 0x1601;
    public static final int GL_FOG_COLOR = 0x0B66;
    public static final int GL_FLAT = 0x1D00;
    public static final int GL_SMOOTH = 0x1D01;
    public static final int GL_COMPILE = 0x1300;
    public static final int GL_COMPILE_AND_EXECUTE = 0x1301;
    public static final int GL_CURRENT_BIT = 0x00000001;
    public static final int GL_POLYGON_BIT = 0x00000008;
    public static final int GL_VIEWPORT_BIT = 0x00000800;
    public static final int GL_TRANSFORM_BIT = 0x00001000;
    public static final int GL_ENABLE_BIT = 0x00002000;
    public static final int GL_TEXTURE_BIT = 0x00040000;
    public static final int GL_SCISSOR_BIT = 0x00080000;
    public static final int GL_ALL_ATTRIB_BITS = 0x000FFFFF;
    public static void glAlphaFunc(int func, float reference) {
        CompareFunc compare = compareFunc(func, "glAlphaFunc");
        if (recording() && state().record(Ops.ALPHA_FUNC, compare.ordinal(), reference)) {
            return;
        }
        state().alphaFunc(compare, reference);
    }
    // display lists

    public static int glGenLists(int count) {
        return state().lists().generate(count);
    }
    /** names are unsigned, so only 0 is refused; minecraft names -1 for an empty chunk layer */
    public static void glNewList(int list, int mode) {
        if (list == 0) {
            state().fail(GraphicsError.INVALID_VALUE);
            return;
        }
        state().lists().onPlay(GL11C::play);
        state().lists().begin(list, mode);
    }
    public static void glEndList() {
        if (!state().lists().isRecording()) {
            state().fail(GraphicsError.INVALID_OPERATION);
            return;
        }
        state().lists().end();
    }
    public static void glCallList(int list) {
        if (recording() && state().record(Ops.CALL_LIST, list)) {
            return;
        }
        state().lists().call(list);
    }
    public static void glDeleteLists(int list, int count) {
        state().lists().delete(list, count);
    }
    public static boolean glIsList(int list) {
        return state().lists().exists(list);
    }
    // matrices

    public static void glMatrixMode(int mode) {
        if (recording() && state().record(Ops.MATRIX_MODE, mode)) {
            return;
        }
        state().matrixMode(mode);
    }
    public static void glLoadIdentity() {
        if (recording() && state().record(Ops.LOAD_IDENTITY)) {
            return;
        }
        state().loadIdentity();
    }
    public static void glPushMatrix() {
        if (recording() && state().record(Ops.PUSH_MATRIX)) {
            return;
        }
        state().pushMatrix();
    }
    public static void glPopMatrix() {
        if (recording() && state().record(Ops.POP_MATRIX)) {
            return;
        }
        state().popMatrix();
    }
    public static void glTranslatef(float x, float y, float z) {
        if (recording() && state().record(Ops.TRANSLATE, x, y, z)) {
            return;
        }
        state().translate(x, y, z);
    }
    public static void glRotatef(float degrees, float x, float y, float z) {
        if (recording() && state().record(Ops.ROTATE, degrees, x, y, z)) {
            return;
        }
        state().rotate(degrees, x, y, z);
    }
    public static void glTranslated(double x, double y, double z) {
        glTranslatef((float) x, (float) y, (float) z);
    }
    public static void glScaled(double x, double y, double z) {
        glScalef((float) x, (float) y, (float) z);
    }
    public static void glScalef(float x, float y, float z) {
        if (recording() && state().record(Ops.SCALE, x, y, z)) {
            return;
        }
        state().scale(x, y, z);
    }
    public static void glOrtho(double left, double right, double bottom, double top,
                               double near, double far) {
        float l = (float) left;
        float r = (float) right;
        float b = (float) bottom;
        float tp = (float) top;
        float n = (float) near;
        float f = (float) far;
        if (recording() && state().record(Ops.ORTHO, l, r, b, tp, n, f)) {
            return;
        }
        state().ortho(l, r, b, tp, n, f);
    }
    public static void glFrustum(double left, double right, double bottom, double top,
                                 double near, double far) {
        float l = (float) left;
        float r = (float) right;
        float b = (float) bottom;
        float tp = (float) top;
        float n = (float) near;
        float f = (float) far;
        if (recording() && state().record(Ops.FRUSTUM, l, r, b, tp, n, f)) {
            return;
        }
        state().frustum(l, r, b, tp, n, f);
    }
    /** the matrix is column-major, sixteen floats read from the buffer's current position. */
    public static void glLoadMatrix(FloatBuffer matrix) {
        loadMatrix(read16(matrix, "glLoadMatrix"));
    }
    public static void glLoadMatrixf(float[] matrix) {
        loadMatrix(require16(matrix, "glLoadMatrixf"));
    }
    public static void glMultMatrix(FloatBuffer matrix) {
        multMatrix(read16(matrix, "glMultMatrix"));
    }
    public static void glMultMatrixf(float[] matrix) {
        multMatrix(require16(matrix, "glMultMatrixf"));
    }
    // the attribute stack

    public static void glPushAttrib(int mask) {
        if (recording() && state().record(Ops.PUSH_ATTRIB, mask)) {
            return;
        }
        state().pushAttrib(mask);
    }
    public static void glPopAttrib() {
        if (recording() && state().record(Ops.POP_ATTRIB)) {
            return;
        }
        state().popAttrib();
    }
    // immediate mode

    public static void glBegin(int mode) {
        state().begin(primitive(mode));
    }
    public static void glEnd() {
        state().end();
    }
    public static void glVertex2f(float x, float y) {
        state().vertex(x, y, 0.0f);
    }
    public static void glVertex3f(float x, float y, float z) {
        state().vertex(x, y, z);
    }
    public static void glColor3f(float red, float green, float blue) {
        glColor4f(red, green, blue, 1.0f);
    }
    public static void glColor4f(float red, float green, float blue, float alpha) {
        if (recording() && !state().isBuilding()
                && state().record(Ops.COLOR, red, green, blue, alpha)) {
            return;
        }
        state().color(red, green, blue, alpha);
    }
    public static void glTexCoord2f(float s, float t) {
        texCoord(0, s, t);
    }
    public static void glNormal3f(float x, float y, float z) {
        if (recording() && !state().isBuilding()
                && state().record(Ops.NORMAL, x, y, z)) {
            return;
        }
        state().normal(x, y, z);
    }
    // lighting, materials and fog

    public static void glLightf(int light, int parameter, float value) {
        int index = lightIndex(light, "glLightf");
        if (recording() && state().record(Ops.LIGHT_SCALAR, index, parameter, value)) {
            return;
        }
        lightScalar(index, parameter, value);
    }
    public static void glLighti(int light, int parameter, int value) {
        glLightf(light, parameter, value);
    }
    public static void glLight(int light, int parameter, FloatBuffer values) {
        glLight(light, parameter, read4(values, "glLight"));
    }
    public static void glLightfv(int light, int parameter, float[] values) {
        glLight(light, parameter, require4(values, "glLightfv"));
    }
    private static void glLight(int light, int parameter, float[] values) {
        int index = lightIndex(light, "glLight");
        if (recording() && state().record(Ops.LIGHT_VECTOR, index, parameter,
                values[0], values[1], values[2], values[3])) {
            return;
        }
        lightVector(index, parameter, values);
    }
    public static void glLightModel(int parameter, FloatBuffer values) {
        glLightModel(parameter, read4(values, "glLightModel"));
    }
    public static void glLightModelfv(int parameter, float[] values) {
        glLightModel(parameter, require4(values, "glLightModelfv"));
    }
    private static void glLightModel(int parameter, float[] values) {
        if (parameter != GL_LIGHT_MODEL_AMBIENT) {
            throw new UnsupportedOperationException(
                    "glLightModel emulates GL_LIGHT_MODEL_AMBIENT only, got 0x"
                            + Integer.toHexString(parameter));
        }
        if (recording() && state().record(Ops.MODEL_AMBIENT,
                values[0], values[1], values[2], values[3])) {
            return;
        }
        state().lighting().setModelAmbient(values);
    }
    public static void glMaterialf(int face, int parameter, float value) {
        if (parameter != GL_SHININESS) {
            throw new UnsupportedOperationException(
                    "glMaterialf emulates GL_SHININESS only, got 0x"
                            + Integer.toHexString(parameter));
        }
        if (!reachesFront(face, "glMaterialf")) {
            return;
        }
        if (recording() && state().record(Ops.SHININESS, value)) {
            return;
        }
        state().lighting().setShininess(value);
    }
    public static void glMateriali(int face, int parameter, int value) {
        glMaterialf(face, parameter, value);
    }
    public static void glMaterial(int face, int parameter, FloatBuffer values) {
        glMaterial(face, parameter, read4(values, "glMaterial"));
    }
    public static void glMaterialfv(int face, int parameter, float[] values) {
        glMaterial(face, parameter, require4(values, "glMaterialfv"));
    }
    private static void glMaterial(int face, int parameter, float[] values) {
        if (parameter == GL_SHININESS) {
            glMaterialf(face, parameter, values[0]);
            return;
        }
        if (!reachesFront(face, "glMaterial")) {
            return;
        }
        if (recording() && state().record(Ops.MATERIAL, parameter,
                values[0], values[1], values[2], values[3])) {
            return;
        }
        material(parameter, values);
    }
    public static void glColorMaterial(int face, int mode) {
        int tracks = switch (mode) {
            case GL_AMBIENT -> Lighting.TRACKS_AMBIENT;
            case GL_DIFFUSE -> Lighting.TRACKS_DIFFUSE;
            case GL_SPECULAR -> Lighting.TRACKS_SPECULAR;
            case GL_EMISSION -> Lighting.TRACKS_EMISSION;
            case GL_AMBIENT_AND_DIFFUSE -> Lighting.TRACKS_AMBIENT | Lighting.TRACKS_DIFFUSE;
            default -> throw new UnsupportedOperationException(
                    "glColorMaterial takes a material, got 0x" + Integer.toHexString(mode));
        };
        if (!reachesFront(face, "glColorMaterial")) {
            tracks = 0;
        }
        if (recording() && state().record(Ops.COLOR_MATERIAL, tracks)) {
            return;
        }
        state().lighting().setColorMaterialTracks(tracks);
    }
    public static void glShadeModel(int model) {
        if (model != GL_SMOOTH && model != GL_FLAT) {
            throw new IllegalArgumentException(
                    "glShadeModel takes GL_SMOOTH or GL_FLAT, got 0x" + Integer.toHexString(model));
        }
        if (recording() && state().record(Ops.SHADE_MODEL, model == GL_FLAT ? 1 : 0)) {
            return;
        }
        state().lighting().setFlatShading(model == GL_FLAT);
    }
    public static void glFogf(int parameter, float value) {
        if (recording() && state().record(Ops.FOG, parameter, value)) {
            return;
        }
        fog(parameter, value);
    }
    public static void glFogi(int parameter, int value) {
        glFogf(parameter, value);
    }
    public static void glFog(int parameter, FloatBuffer values) {
        glFog(parameter, read4(values, "glFog"));
    }
    public static void glFogfv(int parameter, float[] values) {
        glFog(parameter, require4(values, "glFogfv"));
    }
    private static void glFog(int parameter, float[] values) {
        if (parameter != GL_FOG_COLOR) {
            glFogf(parameter, values[0]);
            return;
        }
        if (recording() && state().record(Ops.FOG_COLOR,
                values[0], values[1], values[2], values[3])) {
            return;
        }
        state().lighting().setFogColor(values);
    }
    // vertex arrays

    public static void glEnableClientState(int array) {
        clientArray(array, "glEnableClientState").setEnabled(true);
    }
    public static void glDisableClientState(int array) {
        clientArray(array, "glDisableClientState").setEnabled(false);
    }
    public static void glVertexPointer(int size, int stride, FloatBuffer pointer) {
        state().arrays().position().pointAt(pointer, size, AttributeType.FLOAT, false, stride);
    }
    public static void glVertexPointer(int size, int type, int stride, ByteBuffer pointer) {
        state().arrays().position().pointAt(pointer, size,
                componentType(type, "glVertexPointer"), false, stride);
    }
    public static void glVertexPointer(int size, int type, int stride, long offset) {
        pointIntoBuffer(state().arrays().position(), size, componentType(type, "glVertexPointer"),
                false, stride, offset, "glVertexPointer");
    }
    public static void glColorPointer(int size, int stride, FloatBuffer pointer) {
        state().arrays().color().pointAt(pointer, size, AttributeType.FLOAT, false, stride);
    }
    /** the byte form is always normalised: gl reads integer color components as 0..1. */
    public static void glColorPointer(int size, boolean unsigned, int stride, ByteBuffer pointer) {
        AttributeType type = unsigned ? AttributeType.UNSIGNED_BYTE : AttributeType.BYTE;
        state().arrays().color().pointAt(pointer, size, type, true, stride);
    }
    public static void glColorPointer(int size, int type, int stride, ByteBuffer pointer) {
        AttributeType component = componentType(type, "glColorPointer");
        state().arrays().color().pointAt(pointer, size, component,
                component != AttributeType.FLOAT, stride);
    }
    public static void glColorPointer(int size, int type, int stride, long offset) {
        AttributeType component = componentType(type, "glColorPointer");
        pointIntoBuffer(state().arrays().color(), size, component,
                component != AttributeType.FLOAT, stride, offset, "glColorPointer");
    }
    public static void glNormalPointer(int stride, FloatBuffer pointer) {
        state().arrays().normal().pointAt(pointer, 3, AttributeType.FLOAT, false, stride);
    }
    public static void glNormalPointer(int type, int stride, ByteBuffer pointer) {
        state().arrays().normal().pointAt(pointer, 3,
                componentType(type, "glNormalPointer"), false, stride);
    }
    public static void glNormalPointer(int type, int stride, long offset) {
        pointIntoBuffer(state().arrays().normal(), 3, componentType(type, "glNormalPointer"),
                false, stride, offset, "glNormalPointer");
    }
    public static void glTexCoordPointer(int size, int stride, FloatBuffer pointer) {
        state().arrays().texCoord(state().clientActiveTexture()).pointAt(pointer, size,
                AttributeType.FLOAT, false, stride);
    }
    public static void glTexCoordPointer(int size, int type, int stride, ByteBuffer pointer) {
        state().arrays().texCoord(state().clientActiveTexture()).pointAt(pointer, size,
                componentType(type, "glTexCoordPointer"), false, stride);
    }
    public static void glTexCoordPointer(int size, int type, int stride, long offset) {
        pointIntoBuffer(state().arrays().texCoord(state().clientActiveTexture()), size,
                componentType(type, "glTexCoordPointer"), false, stride, offset,
                "glTexCoordPointer");
    }
    private static ClientArray clientArray(int array, String call) {
        VertexArrays arrays = state().arrays();
        return switch (array) {
            case GL_VERTEX_ARRAY -> arrays.position();
            case GL_COLOR_ARRAY -> arrays.color();
            case GL_TEXTURE_COORD_ARRAY -> arrays.texCoord(state().clientActiveTexture());
            case GL_NORMAL_ARRAY -> arrays.normal();
            default -> throw new UnsupportedOperationException(
                    call + " does not yet emulate array 0x" + Integer.toHexString(array));
        };
    }
    /**
     * the texture environment decides how a unit's sample is folded into the color: a mode, and
     * for GL_COMBINE the function, sources and operands for rgb and alpha.
     */
    public static void glTexEnvi(int target, int name, int value) {
        requireTextureEnv(target, "glTexEnvi");
        if (name == GL13.GL_RGB_SCALE || name == GL_ALPHA_SCALE) {
            glTexEnvf(target, name, value);
            return;
        }
        if (name == GL_TEXTURE_ENV_MODE) {
            int mode = switch (value) {
                case GL_MODULATE -> TextureEnvironment.MODULATE;
                case GL_REPLACE -> TextureEnvironment.REPLACE;
                case GL_ADD -> TextureEnvironment.ADD;
                case GL13.GL_COMBINE -> TextureEnvironment.COMBINE;
                case GL_DECAL -> TextureEnvironment.DECAL;
                case GL_BLEND -> TextureEnvironment.BLEND;
                default -> throw new UnsupportedOperationException(
                        "glTexEnvi does not emulate mode 0x" + Integer.toHexString(value));
            };
            if (recording() && state().record(Ops.TEXTURE_ENV, mode)) {
                return;
            }
            state().setTextureEnv(mode);
            return;
        }
        int at = combineSlot(name);
        int code = switch (at) {
            case TextureEnvironment.RGB_FUNCTION, TextureEnvironment.ALPHA_FUNCTION ->
                    combineFunction(value);
            case TextureEnvironment.RGB_OPERAND, TextureEnvironment.RGB_OPERAND + 1,
                 TextureEnvironment.RGB_OPERAND + 2 -> operand(value, false);
            case TextureEnvironment.ALPHA_OPERAND, TextureEnvironment.ALPHA_OPERAND + 1,
                 TextureEnvironment.ALPHA_OPERAND + 2 -> operand(value, true);
            default -> combineSource(value);
        };
        if (recording() && state().record(Ops.TEXTURE_COMBINE, at, code)) {
            return;
        }
        state().setTextureCombine(at, code);
    }
    public static void glTexEnvf(int target, int name, float value) {
        if (name != GL13.GL_RGB_SCALE && name != GL_ALPHA_SCALE) {
            glTexEnvi(target, name, (int) value);
            return;
        }
        requireTextureEnv(target, "glTexEnvf");
        if (value != 1.0f && value != 2.0f && value != 4.0f) {
            throw new IllegalArgumentException("a combine scale is 1, 2 or 4, got " + value);
        }
        boolean alpha = name == GL_ALPHA_SCALE;
        if (recording() && state().record(Ops.TEXTURE_SCALE, alpha ? 1 : 0, value)) {
            return;
        }
        state().setTextureScale(alpha, value);
    }
    public static void glTexEnv(int target, int name, FloatBuffer values) {
        if (name != GL_TEXTURE_ENV_COLOR) {
            glTexEnvf(target, name, values.get(values.position()));
            return;
        }
        requireTextureEnv(target, "glTexEnv");
        float[] color = read4(values, "glTexEnv");
        if (recording() && state().record(Ops.TEXTURE_ENV_COLOR,
                color[0], color[1], color[2], color[3])) {
            return;
        }
        state().setTextureEnvColor(color[0], color[1], color[2], color[3]);
    }
    private static void requireTextureEnv(int target, String call) {
        if (target != GL_TEXTURE_ENV) {
            throw new UnsupportedOperationException(
                    call + " emulates GL_TEXTURE_ENV only, got 0x" + Integer.toHexString(target));
        }
    }
    private static int combineSlot(int name) {
        return switch (name) {
            case GL13.GL_COMBINE_RGB -> TextureEnvironment.RGB_FUNCTION;
            case GL13.GL_COMBINE_ALPHA -> TextureEnvironment.ALPHA_FUNCTION;
            case GL13.GL_SOURCE0_RGB, GL13.GL_SOURCE1_RGB, GL13.GL_SOURCE2_RGB ->
                    TextureEnvironment.RGB_SOURCE + name - GL13.GL_SOURCE0_RGB;
            case GL13.GL_SOURCE0_ALPHA, GL13.GL_SOURCE1_ALPHA, GL13.GL_SOURCE2_ALPHA ->
                    TextureEnvironment.ALPHA_SOURCE + name - GL13.GL_SOURCE0_ALPHA;
            case GL13.GL_OPERAND0_RGB, GL13.GL_OPERAND1_RGB, GL13.GL_OPERAND2_RGB ->
                    TextureEnvironment.RGB_OPERAND + name - GL13.GL_OPERAND0_RGB;
            case GL13.GL_OPERAND0_ALPHA, GL13.GL_OPERAND1_ALPHA, GL13.GL_OPERAND2_ALPHA ->
                    TextureEnvironment.ALPHA_OPERAND + name - GL13.GL_OPERAND0_ALPHA;
            default -> throw new UnsupportedOperationException(
                    "glTexEnv does not emulate parameter 0x" + Integer.toHexString(name));
        };
    }
    private static int combineFunction(int function) {
        return switch (function) {
            case GL_REPLACE -> TextureEnvironment.FUNCTION_REPLACE;
            case GL_MODULATE -> TextureEnvironment.FUNCTION_MODULATE;
            case GL_ADD -> TextureEnvironment.FUNCTION_ADD;
            case GL13.GL_ADD_SIGNED -> TextureEnvironment.FUNCTION_ADD_SIGNED;
            case GL13.GL_INTERPOLATE -> TextureEnvironment.FUNCTION_INTERPOLATE;
            case GL13.GL_SUBTRACT -> TextureEnvironment.FUNCTION_SUBTRACT;
            default -> throw new UnsupportedOperationException(
                    "glTexEnv does not emulate combine function 0x"
                            + Integer.toHexString(function));
        };
    }
    private static int combineSource(int source) {
        if (source >= GL13.GL_TEXTURE0 && source < GL13.GL_TEXTURE0 + VertexArrays.UNITS) {
            return TextureEnvironment.SOURCE_UNIT + source - GL13.GL_TEXTURE0;
        }
        return switch (source) {
            case GL_TEXTURE -> TextureEnvironment.SOURCE_TEXTURE;
            case GL13.GL_CONSTANT -> TextureEnvironment.SOURCE_CONSTANT;
            case GL13.GL_PRIMARY_COLOR -> TextureEnvironment.SOURCE_PRIMARY_COLOR;
            case GL13.GL_PREVIOUS -> TextureEnvironment.SOURCE_PREVIOUS;
            default -> throw new UnsupportedOperationException(
                    "glTexEnv does not emulate combine source 0x" + Integer.toHexString(source));
        };
    }
    private static int operand(int operand, boolean alpha) {
        return switch (operand) {
            case GL_SRC_COLOR, GL_ONE_MINUS_SRC_COLOR -> {
                if (alpha) {
                    throw new IllegalArgumentException(
                            "an alpha operand reads alpha, got 0x" + Integer.toHexString(operand));
                }
                yield operand == GL_SRC_COLOR ? TextureEnvironment.OPERAND_COLOR
                        : TextureEnvironment.OPERAND_ONE_MINUS_COLOR;
            }
            case GL_SRC_ALPHA -> TextureEnvironment.OPERAND_ALPHA;
            case GL_ONE_MINUS_SRC_ALPHA -> TextureEnvironment.OPERAND_ONE_MINUS_ALPHA;
            default -> throw new UnsupportedOperationException(
                    "glTexEnv does not emulate operand 0x" + Integer.toHexString(operand));
        };
    }
    /**
     * the vertex shader makes a generated coordinate from the position: object linear, eye linear
     * or sphere map. gl 1.3's normal and reflection maps are not emulated.
     */
    public static void glTexGeni(int coordinate, int name, int value) {
        int at = texGenCoordinate(coordinate);
        if (name != GL_TEXTURE_GEN_MODE) {
            throw new IllegalArgumentException(
                    "glTexGeni sets GL_TEXTURE_GEN_MODE, got 0x" + Integer.toHexString(name));
        }
        int mode = switch (value) {
            case GL_OBJECT_LINEAR -> TextureGeneration.OBJECT_LINEAR;
            case GL_EYE_LINEAR -> TextureGeneration.EYE_LINEAR;
            case GL_SPHERE_MAP -> TextureGeneration.SPHERE_MAP;
            default -> throw new UnsupportedOperationException(
                    "glTexGen does not emulate mode 0x" + Integer.toHexString(value));
        };
        if (recording() && state().record(Ops.TEXTURE_GEN_MODE, at, mode)) {
            return;
        }
        state().setTextureGenMode(at, mode);
    }
    public static void glTexGenf(int coordinate, int name, float value) {
        glTexGeni(coordinate, name, (int) value);
    }
    public static void glTexGen(int coordinate, int name, FloatBuffer values) {
        if (name == GL_TEXTURE_GEN_MODE) {
            glTexGenf(coordinate, name, values.get(values.position()));
            return;
        }
        if (name != GL_OBJECT_PLANE && name != GL_EYE_PLANE) {
            throw new IllegalArgumentException(
                    "glTexGen takes a mode or a plane, got 0x" + Integer.toHexString(name));
        }
        int at = texGenCoordinate(coordinate);
        int from = values.position();
        float a = values.get(from);
        float b = values.get(from + 1);
        float c = values.get(from + 2);
        float d = values.get(from + 3);
        boolean eye = name == GL_EYE_PLANE;
        if (recording() && state().record(Ops.TEXTURE_GEN_PLANE, at, eye ? 1 : 0, a, b, c, d)) {
            return;
        }
        state().setTextureGenPlane(at, eye, a, b, c, d);
    }
    private static int texGenCoordinate(int coordinate) {
        if (coordinate < GL_S || coordinate > GL_Q) {
            throw new IllegalArgumentException(
                    "glTexGen takes GL_S, GL_T, GL_R or GL_Q, got 0x"
                            + Integer.toHexString(coordinate));
        }
        return coordinate - GL_S;
    }
    /**
     * webgl has no logic op stage and blending cannot stand in for one, so every operation draws as
     * GL_COPY: a text caret drawn with GL_OR_REVERSE shows in its own color rather than inverted.
     */
    public static void glLogicOp(int operation) {
        if (operation < GL_CLEAR || operation > GL_SET) {
            throw new IllegalArgumentException(
                    "glLogicOp takes GL_CLEAR to GL_SET, got 0x" + Integer.toHexString(operation));
        }
    }
    /** builds every level below the base from it. */
    public static void glGenerateMipmap(int target) {
        requireTexture2D(target, "glGenerateMipmap");
        state().refuseWhileRecording("glGenerateMipmap");
        device().generateMipmap();
    }

    public static void glColorPointer(int size, int type, int stride, FloatBuffer pointer) {
        glColorPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glColorPointer(int size, int type, int stride, ShortBuffer pointer) {
        glColorPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glColorPointer(int size, int type, int stride, IntBuffer pointer) {
        glColorPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glNormalPointer(int type, int stride, FloatBuffer pointer) {
        glNormalPointer(type, stride, GLViews.bytes(pointer));
    }

    public static void glNormalPointer(int type, int stride, ShortBuffer pointer) {
        glNormalPointer(type, stride, GLViews.bytes(pointer));
    }

    public static void glNormalPointer(int type, int stride, IntBuffer pointer) {
        glNormalPointer(type, stride, GLViews.bytes(pointer));
    }

    public static void glTexCoordPointer(int size, int type, int stride, ShortBuffer pointer) {
        glTexCoordPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glTexCoordPointer(int size, int type, int stride, IntBuffer pointer) {
        glTexCoordPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glTexCoordPointer(int size, int type, int stride, FloatBuffer pointer) {
        glTexCoordPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glTexEnvfv(int target, int pname, FloatBuffer params) {
        glTexEnv(target, pname, params);
    }

    public static void glTexGenfv(int coord, int pname, FloatBuffer params) {
        glTexGen(coord, pname, params);
    }

    public static void glVertexPointer(int size, int type, int stride, ShortBuffer pointer) {
        glVertexPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glVertexPointer(int size, int type, int stride, IntBuffer pointer) {
        glVertexPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glVertexPointer(int size, int type, int stride, FloatBuffer pointer) {
        glVertexPointer(size, type, stride, GLViews.bytes(pointer));
    }

    public static void glTexEnvfv(int target, int pname, float[] params) {
        glTexEnvfv(target, pname, GLViews.of(params));
    }

    public static void glTexGenfv(int coord, int pname, float[] params) {
        glTexGenfv(coord, pname, GLViews.of(params));
    }

    public static void glFogfv(int pname, FloatBuffer params) {
        glFog(pname, params);
    }

    public static void glLightModelfv(int pname, FloatBuffer params) {
        glLightModel(pname, params);
    }

    public static void glLightfv(int light, int pname, FloatBuffer params) {
        glLight(light, pname, params);
    }

    public static void glLoadMatrixf(FloatBuffer m) {
        glLoadMatrix(m);
    }

    public static void glMaterialfv(int face, int pname, FloatBuffer params) {
        glMaterial(face, pname, params);
    }

    public static void glMultMatrixf(FloatBuffer m) {
        glMultMatrix(m);
    }

    public static void glColor3fv(FloatBuffer v) {
        int at = v.position();
        glColor3f(v.get(at), v.get(at + 1), v.get(at + 2));
    }

    public static void glColor4fv(FloatBuffer v) {
        int at = v.position();
        glColor4f(v.get(at), v.get(at + 1), v.get(at + 2), v.get(at + 3));
    }

    public static void glNormal3fv(FloatBuffer v) {
        int at = v.position();
        glNormal3f(v.get(at), v.get(at + 1), v.get(at + 2));
    }

    public static void glTexCoord2fv(FloatBuffer v) {
        int at = v.position();
        glTexCoord2f(v.get(at), v.get(at + 1));
    }

    public static void glVertex2fv(FloatBuffer v) {
        int at = v.position();
        glVertex2f(v.get(at), v.get(at + 1));
    }

    public static void glVertex3fv(FloatBuffer v) {
        int at = v.position();
        glVertex3f(v.get(at), v.get(at + 1), v.get(at + 2));
    }

    public static void glCallLists(int type, ByteBuffer lists) {
        ByteBuffer view = lists.duplicate().order(ByteOrder.nativeOrder());
        int size = type == GL_UNSIGNED_BYTE || type == GL_BYTE ? 1
                : type == GL_UNSIGNED_SHORT || type == GL_SHORT ? 2 : 4;
        for (int at = view.position(); at + size <= view.limit(); at += size) {
            glCallList(switch (type) {
                case GL_BYTE -> view.get(at);
                case GL_UNSIGNED_BYTE -> view.get(at) & 0xFF;
                case GL_SHORT -> view.getShort(at);
                case GL_UNSIGNED_SHORT -> view.getShort(at) & 0xFFFF;
                default -> view.getInt(at);
            });
        }
    }

    public static void glCallLists(ByteBuffer lists) {
        glCallLists(GL_UNSIGNED_BYTE, lists);
    }

    public static void glCallLists(ShortBuffer lists) {
        for (int i = lists.position(); i < lists.limit(); i++) {
            glCallList(lists.get(i) & 0xFFFF);
        }
    }

    public static void glCallLists(IntBuffer lists) {
        for (int i = lists.position(); i < lists.limit(); i++) {
            glCallList(lists.get(i));
        }
    }

    public static void glFogiv(int pname, IntBuffer params) {
        if (pname == GL_FOG_COLOR) {
            glFog(pname, colour(params));
        } else {
            glFogi(pname, params.get(params.position()));
        }
    }

    public static void glLightModelf(int pname, float param) {
        glLightModel(pname, FloatBuffer.wrap(new float[] {param, 0, 0, 0}));
    }

    public static void glLightModeli(int pname, int param) {
        glLightModelf(pname, param);
    }

    public static void glLightModeliv(int pname, IntBuffer params) {
        glLightModel(pname, pname == GL_LIGHT_MODEL_AMBIENT ? colour(params) : floats(params));
    }

    public static void glLightiv(int light, int pname, IntBuffer params) {
        glLight(light, pname, isColour(pname) ? colour(params) : floats(params));
    }

    public static void glMaterialiv(int face, int pname, IntBuffer params) {
        glMaterial(face, pname, isColour(pname) ? colour(params) : floats(params));
    }

    public static void glTexEnviv(int target, int pname, IntBuffer params) {
        if (pname == GL_TEXTURE_ENV_COLOR) {
            glTexEnv(target, pname, colour(params));
        } else {
            glTexEnvi(target, pname, params.get(params.position()));
        }
    }

    public static void glTexGend(int coord, int pname, double param) {
        glTexGenf(coord, pname, (float) param);
    }

    public static void glTexGendv(int coord, int pname, DoubleBuffer params) {
        FloatBuffer values = FloatBuffer.allocate(params.remaining());
        for (int i = params.position(); i < params.limit(); i++) {
            values.put((float) params.get(i));
        }
        glTexGen(coord, pname, values.flip());
    }

    public static void glTexGeniv(int coord, int pname, IntBuffer params) {
        glTexGeni(coord, pname, params.get(params.position()));
    }

    public static void glLoadMatrixd(DoubleBuffer m) {
        glLoadMatrix(matrix(m));
    }

    public static void glMultMatrixd(DoubleBuffer m) {
        glMultMatrix(matrix(m));
    }

    private static FloatBuffer matrix(DoubleBuffer m) {
        FloatBuffer values = FloatBuffer.allocate(16);
        for (int i = 0; i < 16; i++) {
            values.put(i, (float) m.get(m.position() + i));
        }
        return values;
    }

    private static boolean isColour(int pname) {
        return pname == GL_AMBIENT || pname == GL_DIFFUSE || pname == GL_SPECULAR
                || pname == GL_EMISSION || pname == GL_AMBIENT_AND_DIFFUSE;
    }

    /** gl maps an integer colour linearly, so the largest int is 1.0 */
    private static FloatBuffer colour(IntBuffer params) {
        FloatBuffer values = FloatBuffer.allocate(4);
        for (int i = 0; i < 4 && i < params.remaining(); i++) {
            values.put(i, (float) (params.get(params.position() + i) / (double) Integer.MAX_VALUE));
        }
        return values;
    }

    private static FloatBuffer floats(IntBuffer params) {
        FloatBuffer values = FloatBuffer.allocate(4);
        for (int i = 0; i < 4 && i < params.remaining(); i++) {
            values.put(i, params.get(params.position() + i));
        }
        return values;
    }

    public static void glColor3fv(float[] v) {
        glColor3fv(GLViews.of(v));
    }

    public static void glColor4fv(float[] v) {
        glColor4fv(GLViews.of(v));
    }

    public static void glFogiv(int pname, int[] params) {
        glFogiv(pname, GLViews.of(params));
    }

    public static void glLightModeliv(int pname, int[] params) {
        glLightModeliv(pname, GLViews.of(params));
    }

    public static void glLightiv(int light, int pname, int[] params) {
        glLightiv(light, pname, GLViews.of(params));
    }

    public static void glLoadMatrixd(double[] m) {
        glLoadMatrixd(GLViews.of(m));
    }

    public static void glMaterialiv(int face, int pname, int[] params) {
        glMaterialiv(face, pname, GLViews.of(params));
    }

    public static void glMultMatrixd(double[] m) {
        glMultMatrixd(GLViews.of(m));
    }

    public static void glNormal3fv(float[] v) {
        glNormal3fv(GLViews.of(v));
    }

    public static void glTexCoord2fv(float[] v) {
        glTexCoord2fv(GLViews.of(v));
    }

    public static void glTexEnviv(int target, int pname, int[] params) {
        glTexEnviv(target, pname, GLViews.of(params));
    }

    public static void glTexGeniv(int coord, int pname, int[] params) {
        glTexGeniv(coord, pname, GLViews.of(params));
    }

    public static void glTexGendv(int coord, int pname, double[] params) {
        glTexGendv(coord, pname, GLViews.of(params));
    }

    public static void glVertex2fv(float[] coords) {
        glVertex2fv(GLViews.of(coords));
    }

    public static void glVertex3fv(float[] coords) {
        glVertex3fv(GLViews.of(coords));
    }
}
