package dev.jayanpatel.flagon.lwjgl.internal;

import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.divFix;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulDiv;
import static dev.jayanpatel.flagon.lwjgl.internal.Fixed.mulFix;

// freetype 2.14's truetype bytecode interpreter (ttinterp.c) with the size state of ttobjs.c
public final class Hinter {
    public static final int V35 = 35;
    public static final int V40 = 40;
    public static final int MODE_MONO = 2;
    public static final int MODE_LCD = 3;
    public static final int MODE_LCD_V = 4;

    public static final byte ON = 1;
    public static final byte HAS_SCANMODE = 4;
    public static final byte TOUCH_X = 8;
    public static final byte TOUCH_Y = 16;
    public static final byte TOUCH_BOTH = 24;

    static final int INVALID_OPCODE = 0x80;
    static final int TOO_FEW_ARGUMENTS = 0x81;
    static final int STACK_OVERFLOW = 0x82;
    static final int CODE_OVERFLOW = 0x83;
    static final int BAD_ARGUMENT = 0x84;
    static final int DIVIDE_BY_ZERO = 0x85;
    static final int INVALID_REFERENCE = 0x86;
    static final int DEBUG_OPCODE = 0x87;
    static final int ENDF_IN_EXEC_STREAM = 0x88;
    static final int NESTED_DEFS = 0x89;
    static final int INVALID_CODERANGE = 0x8A;
    static final int EXECUTION_TOO_LONG = 0x8B;
    static final int TOO_MANY_FUNCTION_DEFS = 0x8C;
    static final int TOO_MANY_INSTRUCTION_DEFS = 0x8D;
    static final int DEF_IN_GLYF_BYTECODE = 0x9C;

    private static final int RANGE_FONT = 1;
    private static final int RANGE_CVT = 2;
    private static final int RANGE_GLYPH = 3;
    private static final int ROUND_TO_HALF_GRID = 0;
    private static final int ROUND_TO_GRID = 1;
    private static final int ROUND_TO_DOUBLE_GRID = 2;
    private static final int ROUND_DOWN_TO_GRID = 3;
    private static final int ROUND_UP_TO_GRID = 4;
    private static final int ROUND_OFF = 5;
    private static final int ROUND_SUPER = 6;
    private static final int ROUND_SUPER_45 = 7;
    private static final int MOVE_X = 1;
    private static final int MOVE_Y = 2;
    private static final int MOVE_ANY = 3;
    private static final int PROJECT_X = 1;
    private static final int PROJECT_Y = 2;
    private static final int PROJECT_ANY = 3;
    private static final long MAX_RUNNABLE_OPCODES = 1000000L;
    private static final int CALL_SIZE = 32;

    // high nibble pops, low nibble pushes
    private static final byte[] POP_PUSH = {
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x20, 0x20,
        0x20, 0x20, 0x20, 0x20, 0x02, 0x02, 0x00, 0x50,
        0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x00, 0x00, 0x10, 0x00, 0x10, 0x10, 0x10, 0x10,
        0x12, 0x10, 0x00, 0x22, 0x01, 0x11, 0x10, 0x20,
        0x00, 0x10, 0x20, 0x10, 0x10, 0x00, 0x10, 0x10,
        0x00, 0x00, 0x00, 0x00, 0x10, 0x10, 0x10, 0x10,
        0x10, 0x00, 0x20, 0x20, 0x00, 0x00, 0x20, 0x20,
        0x00, 0x00, 0x20, 0x11, 0x20, 0x11, 0x11, 0x11,
        0x20, 0x21, 0x21, 0x01, 0x01, 0x00, 0x00, 0x10,
        0x21, 0x21, 0x21, 0x21, 0x21, 0x21, 0x11, 0x11,
        0x10, 0x00, 0x21, 0x21, 0x11, 0x10, 0x10, 0x10,
        0x21, 0x21, 0x21, 0x21, 0x11, 0x11, 0x11, 0x11,
        0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x11,
        0x20, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x20, 0x20, 0x00, 0x00, 0x00, 0x00, 0x10, 0x10,
        0x00, 0x20, 0x20, 0x00, 0x00, 0x10, 0x20, 0x20,
        0x11, 0x10, 0x33, 0x21, 0x21, 0x10, 0x20, 0x00,
        0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
        0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x10,
        0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20,
        0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20,
        0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20,
        0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20, 0x20,
    };

    // a point set: glyph zones index arrays from start, twilight from zero
    public static final class Zone {
        public long[] orgX;
        public long[] orgY;
        public long[] curX;
        public long[] curY;
        public long[] orusX;
        public long[] orusY;
        public byte[] tags;
        public int[] contours;
        public int start;
        public int contourStart;
        public int points;
        public int contourCount;
        public int firstPoint;

        Zone() {
        }

        Zone(int size) {
            orgX = new long[size];
            orgY = new long[size];
            curX = new long[size];
            curY = new long[size];
            orusX = new long[size];
            orusY = new long[size];
            tags = new byte[size];
            contours = new int[0];
            points = size;
        }

        void copy(Zone from) {
            orgX = from.orgX;
            orgY = from.orgY;
            curX = from.curX;
            curY = from.curY;
            orusX = from.orusX;
            orusY = from.orusY;
            tags = from.tags;
            contours = from.contours;
            start = from.start;
            contourStart = from.contourStart;
            points = from.points;
            contourCount = from.contourCount;
            firstPoint = from.firstPoint;
        }

        int contour(int index) {
            return contours[contourStart + index];
        }
    }

    static final class State {
        int rp0;
        int rp1;
        int rp2;
        int gep0 = 1;
        int gep1 = 1;
        int gep2 = 1;
        int dualX = 0x4000;
        int dualY;
        int projX = 0x4000;
        int projY;
        int freeX = 0x4000;
        int freeY;
        long loop = 1;
        int roundState = ROUND_TO_GRID;
        long minimumDistance = 64;
        long controlValueCutIn = 68;
        long singleWidthCutIn;
        long singleWidthValue;
        int deltaBase = 9;
        int deltaShift = 3;
        boolean autoFlip = true;
        int instructControl;
        boolean scanControl;
        int scanType;

        State copy() {
            State out = new State();
            out.rp0 = rp0;
            out.rp1 = rp1;
            out.rp2 = rp2;
            out.gep0 = gep0;
            out.gep1 = gep1;
            out.gep2 = gep2;
            out.dualX = dualX;
            out.dualY = dualY;
            out.projX = projX;
            out.projY = projY;
            out.freeX = freeX;
            out.freeY = freeY;
            out.loop = loop;
            out.roundState = roundState;
            out.minimumDistance = minimumDistance;
            out.controlValueCutIn = controlValueCutIn;
            out.singleWidthCutIn = singleWidthCutIn;
            out.singleWidthValue = singleWidthValue;
            out.deltaBase = deltaBase;
            out.deltaShift = deltaShift;
            out.autoFlip = autoFlip;
            out.instructControl = instructControl;
            out.scanControl = scanControl;
            out.scanType = scanType;
            return out;
        }

        // TT_Save_Context keeps only what fpgm and prep may set
        void save(State from) {
            minimumDistance = from.minimumDistance;
            controlValueCutIn = from.controlValueCutIn;
            singleWidthCutIn = from.singleWidthCutIn;
            singleWidthValue = from.singleWidthValue;
            deltaBase = from.deltaBase;
            deltaShift = from.deltaShift;
            autoFlip = from.autoFlip;
            instructControl = from.instructControl;
            scanControl = from.scanControl;
            scanType = from.scanType;
        }
    }

    private static final class Def {
        int range;
        long start;
        long end;
        int opc;
        boolean active;
    }

    private static final class Call {
        int callerRange;
        long callerIp;
        long count;
        Def def;
    }

    private final TrueType font;
    private final byte[] fontProgram;
    private final byte[] cvtProgram;
    private final short[] fontCvt;
    private final int glyphCount;
    private final boolean pedantic;

    // size state
    public int bytecodeReady = -1;
    public int cvtReady = -1;
    public State sizeState = new State();
    public final Zone sizeTwilight;
    public long scale;
    public int ppem;
    public long xRatio;
    public long yRatio;
    public long pointSize;
    public long sizeXScale;
    public long sizeYScale;
    public int sizeXPpem;
    public int sizeYPpem;
    private long ratio;
    private final long[] sizeStorage;
    private final long[] sizeCvt;

    // context state
    private final Def[] fdefs;
    private final Def[] idefs;
    private int numFDefs;
    private int numIDefs;
    private int maxFunc;
    private int maxIns;
    private final long[] stack;
    private final int stackSize;
    private final Call[] callStack = new Call[CALL_SIZE];
    private int callTop;
    private final byte[][] ranges = new byte[3][];
    private long[] storage;
    private long[] cvt;
    private long[] glyphStorage;
    private long[] glyphCvt;
    public State state = new State();
    public final Zone twilight = new Zone();
    public final Zone pts = new Zone();
    private Zone zp0;
    private Zone zp1;
    private Zone zp2;
    public long xScale;
    public long yScale;
    private int xPpem;
    private int yPpem;
    private long top;
    private long args;
    private long newTop;
    private int iniRange;
    private int curRange;
    private byte[] code;
    private long ip;
    private long codeSize;
    private int opcode;
    private long length;
    private int error;
    private boolean isComposite;
    private int rounding = ROUND_TO_GRID;
    private long period;
    private long phase;
    private long threshold;
    private long moveX;
    private long moveY;
    private int move;
    private int project;
    private int dualProject;
    private boolean stretched;
    public boolean grayscale;
    public int mode;
    public int backwardCompatibility;
    public int version = V40;
    private long loopcallCounter;
    private long loopcallCounterMax;
    private long negJumpCounter;
    private long negJumpCounterMax;
    public byte[] glyphInstructions = new byte[0];

    public Hinter(TrueType font, boolean pedantic) {
        this.font = font;
        this.pedantic = pedantic;
        fontProgram = font.table("fpgm");
        cvtProgram = font.table("prep");
        fontCvt = font.cvt();
        glyphCount = font.glyphCount;
        fdefs = defs(font.maxFunctionDefs);
        idefs = defs(font.maxInstructionDefs);
        stackSize = font.maxStackElements + Math.max(font.maxStackElements / 2, 128);
        stack = new long[stackSize];
        sizeStorage = new long[font.maxStorage];
        sizeCvt = new long[fontCvt.length];
        sizeTwilight = new Zone(font.maxTwilightPoints + 4);
        for (int at = 0; at < CALL_SIZE; at++) {
            callStack[at] = new Call();
        }
    }

    public int instructControl() {
        return sizeState.instructControl;
    }

    // size->GS = tt_default_graphics_state
    public void resetState() {
        sizeState = new State();
    }

    public boolean scanControl() {
        return state.scanControl;
    }

    public int scanType() {
        return state.scanType;
    }

    public boolean isPedantic() {
        return pedantic;
    }

    private static Def[] defs(int count) {
        Def[] out = new Def[count];
        for (int at = 0; at < count; at++) {
            out[at] = new Def();
        }
        return out;
    }

    // tt_size_init_bytecode then tt_size_run_fpgm
    public int initBytecode() {
        numFDefs = 0;
        numIDefs = 0;
        maxFunc = 0;
        maxIns = 0;
        sizeState = new State();
        cvtReady = -1;
        loadContext();
        ranges[RANGE_CVT - 1] = null;
        ranges[RANGE_GLYPH - 1] = null;
        int result = 0;
        if (fontProgram.length > 0) {
            setRange(RANGE_FONT, fontProgram);
            pts.points = 0;
            pts.contourCount = 0;
            result = runContext();
        }
        bytecodeReady = result;
        if (result == 0) {
            sizeState.save(state);
        }
        return result;
    }

    // tt_size_run_prep
    public int runPrep() {
        sizeState = new State();
        java.util.Arrays.fill(sizeTwilight.orgX, 0);
        java.util.Arrays.fill(sizeTwilight.orgY, 0);
        java.util.Arrays.fill(sizeTwilight.curX, 0);
        java.util.Arrays.fill(sizeTwilight.curY, 0);
        loadContext();
        java.util.Arrays.fill(storage, 0);
        for (int at = 0; at < cvt.length; at++) {
            cvt[at] = mulFix(fontCvt[at], scale);
        }
        ranges[RANGE_GLYPH - 1] = null;
        int result = 0;
        if (cvtProgram.length > 0) {
            setRange(RANGE_CVT, cvtProgram);
            pts.points = 0;
            pts.contourCount = 0;
            result = runContext();
        }
        cvtReady = result;
        if (result == 0) {
            sizeState.save(state);
        }
        return result;
    }

    // TT_Load_Context
    public void loadContext() {
        storage = sizeStorage;
        cvt = sizeCvt;
        glyphInstructions = new byte[0];
        twilight.copy(sizeTwilight);
        xScale = sizeXScale;
        yScale = sizeYScale;
        xPpem = sizeXPpem;
        yPpem = sizeYPpem;
        ratio = 0;
    }

    // TT_Hint_Glyph's bytecode run over pts
    public int runGlyph(boolean composite) {
        setRange(RANGE_GLYPH, glyphInstructions);
        isComposite = composite;
        return runContext();
    }

    private void setRange(int range, byte[] bytes) {
        ranges[range - 1] = bytes;
        code = bytes;
        codeSize = bytes.length;
        ip = 0;
        curRange = range;
        iniRange = range;
    }

    private int runContext() {
        zp0 = pts;
        zp1 = pts;
        zp2 = pts;
        long twilightPoints = Math.max(30, 2 * ((long) pts.points + cvt.length));
        if (twilight.points > twilightPoints) {
            twilight.points = (int) Math.min(twilightPoints, 0xFFFF);
        }
        loopcallCounter = 0;
        negJumpCounter = 0;
        if (pts.points != 0) {
            loopcallCounterMax = Math.max(50, 10L * pts.points) + Math.max(50, cvt.length / 10);
        } else {
            loopcallCounterMax = 300 + 22L * cvt.length;
        }
        if (loopcallCounterMax > 100L * glyphCount) {
            loopcallCounterMax = 100L * glyphCount;
        }
        negJumpCounterMax = loopcallCounterMax;
        stretched = xPpem != yPpem;
        state = sizeState.copy();
        rounding = ROUND_TO_GRID;
        computeFuncs();
        backwardCompatibility &= ~0x3;
        top = 0;
        callTop = 0;
        return run();
    }

    // Current_Ratio
    private long currentRatio() {
        if (ratio == 0) {
            if (state.projY == 0) {
                ratio = xRatio;
            } else if (state.projX == 0) {
                ratio = yRatio;
            } else {
                long x = mulFix14(xRatio, state.projX);
                long y = mulFix14(yRatio, state.projY);
                ratio = Fixed.length(x, y);
            }
        }
        return ratio;
    }

    private long currentPpem() {
        return stretched ? mulFix(ppem, currentRatio()) : ppem;
    }

    private long readCvt(long index) {
        return stretched ? mulFix(cvt[(int) index], currentRatio()) : cvt[(int) index];
    }

    private void modifyCvtCheck() {
        if (iniRange == RANGE_GLYPH && cvt != glyphCvt) {
            if (glyphCvt == null || glyphCvt.length != cvt.length) {
                glyphCvt = new long[cvt.length];
            }
            System.arraycopy(cvt, 0, glyphCvt, 0, cvt.length);
            cvt = glyphCvt;
        }
    }

    private void writeCvt(long index, long value) {
        modifyCvtCheck();
        cvt[(int) index] = stretched ? divFix(value, currentRatio()) : value;
    }

    private void moveCvt(long index, long value) {
        modifyCvtCheck();
        cvt[(int) index] += stretched ? divFix(value, currentRatio()) : value;
    }

    private boolean gotoRange(int range, long target) {
        if (range < 1 || range > 3) {
            error = BAD_ARGUMENT;
            return false;
        }
        byte[] bytes = ranges[range - 1];
        if (bytes == null) {
            error = INVALID_CODERANGE;
            return false;
        }
        if (target > bytes.length) {
            error = CODE_OVERFLOW;
            return false;
        }
        code = bytes;
        codeSize = bytes.length;
        ip = target;
        length = 0;
        curRange = range;
        return true;
    }

    // func_move
    private void move(Zone zone, int point, long distance) {
        int at = zone.start + point;
        switch (move) {
            case MOVE_X -> {
                if (backwardCompatibility == 0) {
                    zone.curX[at] += distance;
                }
                zone.tags[at] |= TOUCH_X;
            }
            case MOVE_Y -> {
                if (backwardCompatibility != 0x7) {
                    zone.curY[at] += distance;
                }
                zone.tags[at] |= TOUCH_Y;
            }
            default -> {
                if (moveX != 0) {
                    if (backwardCompatibility == 0) {
                        zone.curX[at] += mulFix(distance, moveX);
                    }
                    zone.tags[at] |= TOUCH_X;
                }
                if (moveY != 0) {
                    if (backwardCompatibility != 0x7) {
                        zone.curY[at] += mulFix(distance, moveY);
                    }
                    zone.tags[at] |= TOUCH_Y;
                }
            }
        }
    }

    // func_move_orig
    private void moveOriginal(Zone zone, int point, long distance) {
        int at = zone.start + point;
        switch (move) {
            case MOVE_X -> zone.orgX[at] += distance;
            case MOVE_Y -> zone.orgY[at] += distance;
            default -> {
                if (moveX != 0) {
                    zone.orgX[at] += mulFix(distance, moveX);
                }
                if (moveY != 0) {
                    zone.orgY[at] += mulFix(distance, moveY);
                }
            }
        }
    }

    private static long roundNone(long distance, long compensation) {
        long value;
        if (distance >= 0) {
            value = distance + compensation;
            if (value < 0) {
                value = 0;
            }
        } else {
            value = distance - compensation;
            if (value > 0) {
                value = 0;
            }
        }
        return value;
    }

    // func_round
    private long round(long distance, long compensation) {
        long value;
        boolean positive = distance >= 0;
        long magnitude = positive ? distance + compensation : compensation - distance;
        switch (rounding) {
            case ROUND_TO_HALF_GRID -> {
                value = (magnitude & ~63L) + 32;
                return positive ? (value < 0 ? 32 : value) : (-value > 0 ? -32 : -value);
            }
            case ROUND_TO_GRID -> value = (magnitude + 32) & ~63L;
            case ROUND_TO_DOUBLE_GRID -> value = (magnitude + 16) & ~31L;
            case ROUND_DOWN_TO_GRID -> value = magnitude & ~63L;
            case ROUND_UP_TO_GRID -> value = (magnitude + 63) & ~63L;
            case ROUND_SUPER -> {
                if (positive) {
                    value = ((distance + threshold - phase + compensation) & -period) + phase;
                    return value < 0 ? phase : value;
                }
                value = -((threshold - phase + compensation - distance) & -period) - phase;
                return value > 0 ? -phase : value;
            }
            case ROUND_SUPER_45 -> {
                if (positive) {
                    value = (distance + threshold - phase + compensation) / period * period
                            + phase;
                    return value < 0 ? phase : value;
                }
                value = -((threshold - phase + compensation - distance) / period * period)
                        - phase;
                return value > 0 ? -phase : value;
            }
            default -> {
                return roundNone(distance, compensation);
            }
        }
        if (positive) {
            return value < 0 ? 0 : value;
        }
        return -value > 0 ? 0 : -value;
    }

    private void superRound(long gridPeriod, long selector) {
        switch ((int) (selector & 0xC0)) {
            case 0 -> period = gridPeriod / 2;
            case 0x80 -> period = gridPeriod * 2;
            default -> period = gridPeriod;
        }
        switch ((int) (selector & 0x30)) {
            case 0 -> phase = 0;
            case 0x10 -> phase = period / 4;
            case 0x20 -> phase = period / 2;
            default -> phase = period * 3 / 4;
        }
        if ((selector & 0x0F) == 0) {
            threshold = period - 1;
        } else {
            threshold = ((int) (selector & 0x0F) - 4) * period / 8;
        }
        period >>= 8;
        phase >>= 8;
        threshold >>= 8;
    }

    private static long mulFix14(long a, long b) {
        long product = a * b;
        product += 0x2000 + (product >> 63);
        return product >> 14;
    }

    private static long dotFix14(long ax, long ay, long bx, long by) {
        long product = ax * bx + ay * by;
        product += 0x2000 + (product >> 63);
        return product >> 14;
    }

    private long project(long dx, long dy) {
        return switch (project) {
            case PROJECT_X -> dx;
            case PROJECT_Y -> dy;
            default -> dotFix14(dx, dy, state.projX, state.projY);
        };
    }

    private long dualProject(long dx, long dy) {
        return switch (dualProject) {
            case PROJECT_X -> dx;
            case PROJECT_Y -> dy;
            default -> dotFix14(dx, dy, state.dualX, state.dualY);
        };
    }

    private void computeFuncs() {
        long dot = ((long) state.projX * state.freeX + (long) state.projY * state.freeY + 0x2000L)
                >> 14;
        if (dot >= 0x3FFEL) {
            moveX = state.freeX * 4L;
            moveY = state.freeY * 4L;
        } else if (-0x400L < dot && dot < 0x400L) {
            moveX = 0;
            moveY = 0;
        } else {
            moveX = state.freeX * 0x10000L / dot;
            moveY = state.freeY * 0x10000L / dot;
        }
        if (dot >= 0x3FFEL && state.freeX == 0x4000) {
            move = MOVE_X;
        } else if (dot >= 0x3FFEL && state.freeY == 0x4000) {
            move = MOVE_Y;
        } else {
            move = MOVE_ANY;
        }
        project = state.projX == 0x4000 ? PROJECT_X : state.projY == 0x4000 ? PROJECT_Y
                : PROJECT_ANY;
        dualProject = state.dualX == 0x4000 ? PROJECT_X : state.dualY == 0x4000 ? PROJECT_Y
                : PROJECT_ANY;
        ratio = 0;
    }

    // Normalize into a unit vector, x then y
    private static int[] normalize(long x, long y) {
        if (x == 0 && y == 0) {
            return null;
        }
        long[] vector = {x, y};
        Fixed.normalize(vector);
        return new int[] {(short) (vector[0] / 4), (short) (vector[1] / 4)};
    }

    private static boolean bounds(long value, long count) {
        return Integer.toUnsignedLong((int) value) >= Integer.toUnsignedLong((int) count);
    }

    private static boolean boundsLong(long value, long count) {
        return Long.compareUnsigned(value, count) >= 0;
    }

    private void invalidReference() {
        if (pedantic) {
            error = INVALID_REFERENCE;
        }
    }

    private long arg(int index) {
        return stack[(int) (args + index)];
    }

    private void setArg(int index, long value) {
        stack[(int) (args + index)] = value;
    }

    private int run() {
        long counter = 0;
        do {
            if (++counter > MAX_RUNNABLE_OPCODES) {
                return EXECUTION_TOO_LONG;
            }
            error = 0;
            opcode = code[(int) ip] & 0xFF;
            length = 1;
            int pops = POP_PUSH[opcode] >> 4;
            args = top - pops;
            if (args < 0) {
                if (pedantic) {
                    return TOO_FEW_ARGUMENTS;
                }
                for (int at = 0; at < pops; at++) {
                    stack[at] = 0;
                }
                args = 0;
            }
            newTop = args + (POP_PUSH[opcode] & 15);
            if (newTop > stackSize) {
                return STACK_OVERFLOW;
            }
            execute();
            if (error != 0) {
                if (error == INVALID_OPCODE) {
                    boolean found = false;
                    for (int at = 0; at < numIDefs; at++) {
                        Def def = idefs[at];
                        if (def.active && opcode == (def.opc & 0xFF)) {
                            if (callTop >= CALL_SIZE) {
                                return INVALID_REFERENCE;
                            }
                            Call call = callStack[callTop];
                            call.callerRange = curRange;
                            call.callerIp = ip + 1;
                            call.count = 1;
                            call.def = def;
                            if (!gotoRange(def.range, def.start)) {
                                return error;
                            }
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        return error;
                    }
                } else {
                    return error;
                }
            } else {
                top = newTop;
                ip += length;
            }
            if (ip >= codeSize) {
                if (callTop > 0) {
                    return CODE_OVERFLOW;
                }
                return 0;
            }
        } while (true);
    }

    private void execute() {
        switch (opcode) {
            case 0x00, 0x01, 0x02, 0x03, 0x04, 0x05 -> setVectorsToAxis();
            case 0x06, 0x07 -> {
                int[] vector = vectorToLine((int) arg(1) & 0xFFFF, (int) arg(0) & 0xFFFF);
                if (vector != null) {
                    state.projX = vector[0];
                    state.projY = vector[1];
                    state.dualX = vector[0];
                    state.dualY = vector[1];
                    computeFuncs();
                }
            }
            case 0x08, 0x09 -> {
                int[] vector = vectorToLine((int) arg(1) & 0xFFFF, (int) arg(0) & 0xFFFF);
                if (vector != null) {
                    state.freeX = vector[0];
                    state.freeY = vector[1];
                    computeFuncs();
                }
            }
            case 0x0A -> {
                int[] vector = normalize((short) arg(0), (short) arg(1));
                if (vector != null) {
                    state.projX = vector[0];
                    state.projY = vector[1];
                }
                state.dualX = state.projX;
                state.dualY = state.projY;
                computeFuncs();
            }
            case 0x0B -> {
                int[] vector = normalize((short) arg(0), (short) arg(1));
                if (vector != null) {
                    state.freeX = vector[0];
                    state.freeY = vector[1];
                }
                computeFuncs();
            }
            case 0x0C -> {
                setArg(0, state.projX);
                setArg(1, state.projY);
            }
            case 0x0D -> {
                setArg(0, state.freeX);
                setArg(1, state.freeY);
            }
            case 0x0E -> {
                state.freeX = state.projX;
                state.freeY = state.projY;
                computeFuncs();
            }
            case 0x0F -> intersect();
            case 0x10 -> state.rp0 = (int) arg(0) & 0xFFFF;
            case 0x11 -> state.rp1 = (int) arg(0) & 0xFFFF;
            case 0x12 -> state.rp2 = (int) arg(0) & 0xFFFF;
            case 0x13, 0x14, 0x15, 0x16 -> setZonePointer();
            case 0x17 -> {
                if (arg(0) < 0) {
                    error = BAD_ARGUMENT;
                } else {
                    state.loop = Math.min(arg(0), 0xFFFFL);
                }
            }
            case 0x18 -> setRounding(ROUND_TO_GRID);
            case 0x19 -> setRounding(ROUND_TO_HALF_GRID);
            case 0x1A -> state.minimumDistance = arg(0);
            case 0x1B -> skipElse();
            case 0x1C -> jumpRelative();
            case 0x1D -> state.controlValueCutIn = arg(0);
            case 0x1E -> state.singleWidthCutIn = arg(0);
            case 0x1F -> state.singleWidthValue = mulFix(arg(0), scale);
            case 0x20 -> setArg(1, arg(0));
            case 0x21 -> {
            }
            case 0x22 -> newTop = 0;
            case 0x23 -> {
                long swap = arg(0);
                setArg(0, arg(1));
                setArg(1, swap);
            }
            case 0x24 -> setArg(0, top);
            case 0x25 -> copyIndex();
            case 0x26 -> moveIndex();
            case 0x27 -> alignPoints();
            case 0x29 -> untouch();
            case 0x2A -> loopCall();
            case 0x2B -> call();
            case 0x2C -> functionDef();
            case 0x2D -> endFunction();
            case 0x2E, 0x2F -> moveDirectAbsolute();
            case 0x30, 0x31 -> interpolateUntouched();
            case 0x32, 0x33 -> shiftPoints();
            case 0x34, 0x35 -> shiftContour();
            case 0x36, 0x37 -> shiftZone();
            case 0x38 -> shiftPixels();
            case 0x39 -> interpolatePoints();
            case 0x3A, 0x3B -> moveStackIndirect();
            case 0x3C -> alignRelative();
            case 0x3D -> setRounding(ROUND_TO_DOUBLE_GRID);
            case 0x3E, 0x3F -> moveIndirectAbsolute();
            case 0x40 -> pushBytes(true);
            case 0x41 -> pushWords(true);
            case 0x42 -> writeStore();
            case 0x43 -> readStore();
            case 0x44 -> {
                if (boundsLong(arg(0), cvt.length)) {
                    invalidReference();
                } else {
                    writeCvt(arg(0), arg(1));
                }
            }
            case 0x45 -> {
                if (boundsLong(arg(0), cvt.length)) {
                    invalidReference();
                    setArg(0, 0);
                } else {
                    setArg(0, readCvt(arg(0)));
                }
            }
            case 0x46, 0x47 -> getCoordinate();
            case 0x48 -> setCoordinate();
            case 0x49, 0x4A -> measureDistance();
            case 0x4B -> setArg(0, currentPpem());
            case 0x4C -> setArg(0, version == V35 ? currentPpem() : pointSize);
            case 0x4D -> state.autoFlip = true;
            case 0x4E -> state.autoFlip = false;
            case 0x4F -> error = DEBUG_OPCODE;
            case 0x50 -> setArg(0, arg(0) < arg(1) ? 1 : 0);
            case 0x51 -> setArg(0, arg(0) <= arg(1) ? 1 : 0);
            case 0x52 -> setArg(0, arg(0) > arg(1) ? 1 : 0);
            case 0x53 -> setArg(0, arg(0) >= arg(1) ? 1 : 0);
            case 0x54 -> setArg(0, arg(0) == arg(1) ? 1 : 0);
            case 0x55 -> setArg(0, arg(0) != arg(1) ? 1 : 0);
            case 0x56 -> setArg(0, (round(arg(0), 0) & 64) == 64 ? 1 : 0);
            case 0x57 -> setArg(0, (round(arg(0), 0) & 64) == 0 ? 1 : 0);
            case 0x58 -> skipIf();
            case 0x59 -> {
            }
            case 0x5A -> setArg(0, arg(0) != 0 && arg(1) != 0 ? 1 : 0);
            case 0x5B -> setArg(0, arg(0) != 0 || arg(1) != 0 ? 1 : 0);
            case 0x5C -> setArg(0, arg(0) == 0 ? 1 : 0);
            case 0x5D, 0x71, 0x72 -> deltaPoint();
            case 0x5E -> state.deltaBase = (int) arg(0) & 0xFFFF;
            case 0x5F -> {
                if (Long.compareUnsigned(arg(0), 6) > 0) {
                    error = BAD_ARGUMENT;
                } else {
                    state.deltaShift = (int) arg(0);
                }
            }
            case 0x60 -> setArg(0, arg(0) + arg(1));
            case 0x61 -> setArg(0, arg(0) - arg(1));
            case 0x62 -> {
                if (arg(1) == 0) {
                    error = DIVIDE_BY_ZERO;
                } else {
                    setArg(0, mulDivNoRound(arg(0), 64, arg(1)));
                }
            }
            case 0x63 -> setArg(0, mulDiv(arg(0), arg(1), 64));
            case 0x64 -> setArg(0, Math.abs(arg(0)));
            case 0x65 -> setArg(0, -arg(0));
            case 0x66 -> setArg(0, arg(0) & ~63L);
            case 0x67 -> setArg(0, (arg(0) + 63) & ~63L);
            case 0x68, 0x69, 0x6A, 0x6B -> setArg(0, round(arg(0), 0));
            case 0x6C, 0x6D, 0x6E, 0x6F -> setArg(0, roundNone(arg(0), 0));
            case 0x70 -> {
                if (boundsLong(arg(0), cvt.length)) {
                    invalidReference();
                } else {
                    cvt[(int) arg(0)] = mulFix(arg(1), scale);
                }
            }
            case 0x73, 0x74, 0x75 -> deltaCvt();
            case 0x76 -> {
                superRound(0x4000, arg(0));
                setRounding(ROUND_SUPER);
            }
            case 0x77 -> {
                superRound(0x2D41, arg(0));
                setRounding(ROUND_SUPER_45);
            }
            case 0x78 -> {
                if (arg(1) != 0) {
                    jumpRelative();
                }
            }
            case 0x79 -> {
                if (arg(1) == 0) {
                    jumpRelative();
                }
            }
            case 0x7A -> setRounding(ROUND_OFF);
            case 0x7C -> setRounding(ROUND_UP_TO_GRID);
            case 0x7D -> setRounding(ROUND_DOWN_TO_GRID);
            case 0x7E, 0x7F -> {
            }
            case 0x80 -> flipPoints();
            case 0x81, 0x82 -> flipRange(opcode == 0x81);
            case 0x85 -> setScanControl();
            case 0x86, 0x87 -> setDualVectorToLine();
            case 0x88 -> getInfo();
            case 0x89 -> instructionDef();
            case 0x8A -> {
                long a = arg(2);
                long b = arg(1);
                long c = arg(0);
                setArg(2, c);
                setArg(1, a);
                setArg(0, b);
            }
            case 0x8B -> {
                if (arg(1) > arg(0)) {
                    setArg(0, arg(1));
                }
            }
            case 0x8C -> {
                if (arg(1) < arg(0)) {
                    setArg(0, arg(1));
                }
            }
            case 0x8D -> {
                if (arg(0) >= 0) {
                    state.scanType = (int) arg(0) & 0xFFFF;
                }
            }
            case 0x8E -> setInstructControl();
            default -> {
                if (opcode >= 0xE0) {
                    moveIndirectRelative();
                } else if (opcode >= 0xC0) {
                    moveDirectRelative();
                } else if (opcode >= 0xB8) {
                    pushWords(false);
                } else if (opcode >= 0xB0) {
                    pushBytes(false);
                } else {
                    unknown();
                }
            }
        }
    }

    private static long mulDivNoRound(long a, long b, long c) {
        long result = c == 0 ? 0x7FFFFFFFL
                : Long.divideUnsigned(Math.abs(a) * Math.abs(b), Math.abs(c));
        return ((a < 0) != (b < 0)) != (c < 0) ? -result : result;
    }

    private void setRounding(int mode) {
        state.roundState = mode;
        rounding = mode;
    }

    private void setVectorsToAxis() {
        int a = (opcode & 1) << 14;
        int b = a ^ 0x4000;
        if (opcode < 4) {
            state.projX = a;
            state.projY = b;
            state.dualX = a;
            state.dualY = b;
        }
        if ((opcode & 2) == 0) {
            state.freeX = a;
            state.freeY = b;
        }
        computeFuncs();
    }

    // Ins_SxVTL: null when the points are out of range
    private int[] vectorToLine(int index1, int index2) {
        if (bounds(index1, zp2.points) || bounds(index2, zp1.points)) {
            invalidReference();
            return null;
        }
        long a = zp1.curX[zp1.start + index2] - zp2.curX[zp2.start + index1];
        long b = zp1.curY[zp1.start + index2] - zp2.curY[zp2.start + index1];
        int code = opcode;
        if (a == 0 && b == 0) {
            a = 0x4000;
            code = 0;
        }
        if ((code & 1) != 0) {
            long c = b;
            b = a;
            a = -c;
        }
        int[] vector = normalize(a, b);
        return vector == null ? new int[] {state.projX, state.projY} : vector;
    }

    private void setDualVectorToLine() {
        int p1 = (int) arg(1) & 0xFFFF;
        int p2 = (int) arg(0) & 0xFFFF;
        if (bounds(p2, zp1.points) || bounds(p1, zp2.points)) {
            invalidReference();
            return;
        }
        int code = opcode;
        long a = zp1.orgX[zp1.start + p2] - zp2.orgX[zp2.start + p1];
        long b = zp1.orgY[zp1.start + p2] - zp2.orgY[zp2.start + p1];
        if (a == 0 && b == 0) {
            a = 0x4000;
            code = 0;
        }
        if ((code & 1) != 0) {
            long c = b;
            b = a;
            a = -c;
        }
        int[] dual = normalize(a, b);
        if (dual != null) {
            state.dualX = dual[0];
            state.dualY = dual[1];
        }
        a = zp1.curX[zp1.start + p2] - zp2.curX[zp2.start + p1];
        b = zp1.curY[zp1.start + p2] - zp2.curY[zp2.start + p1];
        if (a == 0 && b == 0) {
            a = 0x4000;
            code = 0;
        }
        if ((code & 1) != 0) {
            long c = b;
            b = a;
            a = -c;
        }
        int[] projection = normalize(a, b);
        if (projection != null) {
            state.projX = projection[0];
            state.projY = projection[1];
        }
        computeFuncs();
    }

    private void setZonePointer() {
        Zone zone;
        switch ((int) arg(0)) {
            case 0 -> zone = twilight;
            case 1 -> zone = pts;
            default -> {
                invalidReference();
                return;
            }
        }
        int gep = (int) arg(0) & 0xFFFF;
        switch (opcode) {
            case 0x13 -> {
                zp0 = zone;
                state.gep0 = gep;
            }
            case 0x14 -> {
                zp1 = zone;
                state.gep1 = gep;
            }
            case 0x15 -> {
                zp2 = zone;
                state.gep2 = gep;
            }
            default -> {
                zp0 = zone;
                zp1 = zone;
                zp2 = zone;
                state.gep0 = gep;
                state.gep1 = gep;
                state.gep2 = gep;
            }
        }
    }

    private void copyIndex() {
        long count = arg(0);
        if (count <= 0 || count > args) {
            invalidReference();
            setArg(0, 0);
        } else {
            setArg(0, stack[(int) (args - count)]);
        }
    }

    private void moveIndex() {
        long count = arg(0);
        if (count <= 0 || count > args) {
            invalidReference();
            return;
        }
        int from = (int) (args - count);
        long value = stack[from];
        System.arraycopy(stack, from + 1, stack, from, (int) count - 1);
        stack[(int) args - 1] = value;
    }

    // SkipCode
    private boolean skip() {
        ip += length;
        if (ip < codeSize) {
            opcode = code[(int) ip] & 0xFF;
            length = OPCODE_LENGTH[opcode];
            if (length < 0) {
                if (ip + 1 >= codeSize) {
                    error = CODE_OVERFLOW;
                    return false;
                }
                length = 2 - length * (code[(int) ip + 1] & 0xFF);
            }
            return true;
        }
        error = CODE_OVERFLOW;
        return false;
    }

    private static final byte[] OPCODE_LENGTH = new byte[256];

    static {
        java.util.Arrays.fill(OPCODE_LENGTH, (byte) 1);
        OPCODE_LENGTH[0x40] = -1;
        OPCODE_LENGTH[0x41] = -2;
        for (int at = 0; at < 8; at++) {
            OPCODE_LENGTH[0xB0 + at] = (byte) (2 + at);
            OPCODE_LENGTH[0xB8 + at] = (byte) (3 + 2 * at);
        }
    }

    private void skipIf() {
        if (arg(0) != 0) {
            return;
        }
        int depth = 1;
        boolean out = false;
        do {
            if (!skip()) {
                return;
            }
            switch (opcode) {
                case 0x58 -> depth++;
                case 0x1B -> out = depth == 1;
                case 0x59 -> {
                    depth--;
                    out = depth == 0;
                }
                default -> {
                }
            }
        } while (!out);
    }

    private void skipElse() {
        int depth = 1;
        do {
            if (!skip()) {
                return;
            }
            switch (opcode) {
                case 0x58 -> depth++;
                case 0x59 -> depth--;
                default -> {
                }
            }
        } while (depth != 0);
    }

    private void jumpRelative() {
        if (arg(0) == 0 && args == 0) {
            error = BAD_ARGUMENT;
            return;
        }
        ip += arg(0);
        if (ip < 0 || callTop > 0 && ip > callStack[callTop - 1].def.end) {
            error = BAD_ARGUMENT;
            return;
        }
        length = 0;
        if (arg(0) < 0 && ++negJumpCounter > negJumpCounterMax) {
            error = EXECUTION_TOO_LONG;
        }
    }

    private void functionDef() {
        if (iniRange == RANGE_GLYPH) {
            error = DEF_IN_GLYF_BYTECODE;
            return;
        }
        long number = arg(0);
        int found = 0;
        while (found < numFDefs && Integer.toUnsignedLong(fdefs[found].opc) != number) {
            found++;
        }
        if (found == numFDefs) {
            if (numFDefs >= fdefs.length) {
                error = TOO_MANY_FUNCTION_DEFS;
                return;
            }
            numFDefs++;
        }
        if (Long.compareUnsigned(number, 0xFFFF) > 0) {
            error = TOO_MANY_FUNCTION_DEFS;
            return;
        }
        Def def = fdefs[found];
        def.range = curRange;
        def.opc = (int) number;
        def.start = ip + 1;
        def.active = true;
        if (number > maxFunc) {
            maxFunc = (int) number;
        }
        while (skip()) {
            switch (opcode) {
                case 0x89, 0x2C -> {
                    error = NESTED_DEFS;
                    return;
                }
                case 0x2D -> {
                    def.end = ip;
                    return;
                }
                default -> {
                }
            }
        }
    }

    private void instructionDef() {
        if (iniRange == RANGE_GLYPH) {
            error = DEF_IN_GLYF_BYTECODE;
            return;
        }
        int found = 0;
        while (found < numIDefs && Integer.toUnsignedLong(idefs[found].opc) != arg(0)) {
            found++;
        }
        if (found == numIDefs) {
            if (numIDefs >= idefs.length) {
                error = TOO_MANY_INSTRUCTION_DEFS;
                return;
            }
            numIDefs++;
        }
        if (arg(0) < 0 || arg(0) > 0xFF) {
            error = TOO_MANY_INSTRUCTION_DEFS;
            return;
        }
        Def def = idefs[found];
        def.opc = (int) arg(0);
        def.start = ip + 1;
        def.range = curRange;
        def.active = true;
        if (arg(0) > maxIns) {
            maxIns = (int) arg(0);
        }
        while (skip()) {
            switch (opcode) {
                case 0x89, 0x2C -> {
                    error = NESTED_DEFS;
                    return;
                }
                case 0x2D -> {
                    def.end = ip;
                    return;
                }
                default -> {
                }
            }
        }
    }

    private void endFunction() {
        if (callTop <= 0) {
            error = ENDF_IN_EXEC_STREAM;
            return;
        }
        callTop--;
        Call record = callStack[callTop];
        record.count--;
        if (record.count > 0) {
            callTop++;
            ip = record.def.start;
            length = 0;
        } else {
            gotoRange(record.callerRange, record.callerIp);
        }
    }

    // the definition for a function number, or null
    private Def function(long number) {
        if (boundsLong(number, maxFunc + 1L) || fdefs.length == 0) {
            return null;
        }
        Def def = number < fdefs.length ? fdefs[(int) number] : null;
        if (def == null || maxFunc + 1 != numFDefs || def.opc != number) {
            def = null;
            for (int at = 0; at < numFDefs; at++) {
                if (fdefs[at].opc == number) {
                    def = fdefs[at];
                    break;
                }
            }
        }
        return def != null && def.active ? def : null;
    }

    private void call() {
        Def def = function(arg(0));
        if (def == null) {
            error = INVALID_REFERENCE;
            return;
        }
        if (callTop >= CALL_SIZE) {
            error = STACK_OVERFLOW;
            return;
        }
        Call record = callStack[callTop];
        record.callerRange = curRange;
        record.callerIp = ip + 1;
        record.count = 1;
        record.def = def;
        callTop++;
        gotoRange(def.range, def.start);
    }

    private void loopCall() {
        Def def = function(arg(1));
        if (def == null) {
            error = INVALID_REFERENCE;
            return;
        }
        if (callTop >= CALL_SIZE) {
            error = STACK_OVERFLOW;
            return;
        }
        if (arg(0) > 0) {
            Call record = callStack[callTop];
            record.callerRange = curRange;
            record.callerIp = ip + 1;
            record.count = (int) arg(0);
            record.def = def;
            callTop++;
            gotoRange(def.range, def.start);
            loopcallCounter += arg(0);
            if (loopcallCounter > loopcallCounterMax) {
                error = EXECUTION_TOO_LONG;
            }
        }
    }

    private void unknown() {
        for (int at = 0; at < numIDefs; at++) {
            Def def = idefs[at];
            if ((def.opc & 0xFF) == opcode && def.active) {
                if (callTop >= CALL_SIZE) {
                    error = STACK_OVERFLOW;
                    return;
                }
                Call record = callStack[callTop++];
                record.callerRange = curRange;
                record.callerIp = ip + 1;
                record.count = 1;
                record.def = def;
                gotoRange(def.range, def.start);
                return;
            }
        }
        error = INVALID_OPCODE;
    }

    private void pushBytes(boolean counted) {
        long at = ip;
        int count;
        if (counted) {
            if (++at >= codeSize) {
                error = CODE_OVERFLOW;
                return;
            }
            count = code[(int) at] & 0xFF;
        } else {
            count = opcode - 0xB0 + 1;
        }
        if (at + count >= codeSize) {
            error = CODE_OVERFLOW;
            return;
        }
        if (bounds(count, stackSize + 1 - top)) {
            error = STACK_OVERFLOW;
            return;
        }
        for (int index = 0; index < count; index++) {
            setArg(index, code[(int) ++at] & 0xFF);
        }
        if (counted) {
            newTop += count;
        }
        ip = at;
    }

    private void pushWords(boolean counted) {
        long at = ip;
        int count;
        if (counted) {
            if (++at >= codeSize) {
                error = CODE_OVERFLOW;
                return;
            }
            count = code[(int) at] & 0xFF;
        } else {
            count = opcode - 0xB8 + 1;
        }
        if (at + 2L * count >= codeSize) {
            error = CODE_OVERFLOW;
            return;
        }
        if (bounds(count, stackSize + 1 - top)) {
            error = STACK_OVERFLOW;
            return;
        }
        for (int index = 0; index < count; index++, at += 2) {
            setArg(index, (short) ((code[(int) at + 1] & 0xFF) << 8 | code[(int) at + 2] & 0xFF));
        }
        if (counted) {
            newTop += count;
        }
        ip = at;
    }

    private void readStore() {
        long index = arg(0);
        if (boundsLong(index, storage.length)) {
            if (pedantic) {
                error = INVALID_REFERENCE;
            } else {
                setArg(0, 0);
            }
        } else {
            setArg(0, storage[(int) index]);
        }
    }

    private void writeStore() {
        long index = arg(0);
        if (boundsLong(index, storage.length)) {
            invalidReference();
            return;
        }
        if (iniRange == RANGE_GLYPH && storage != glyphStorage) {
            if (glyphStorage == null || glyphStorage.length != storage.length) {
                glyphStorage = new long[storage.length];
            }
            System.arraycopy(storage, 0, glyphStorage, 0, storage.length);
            storage = glyphStorage;
        }
        storage[(int) index] = arg(1);
    }

    private void getCoordinate() {
        long index = arg(0);
        long result;
        if (boundsLong(index, zp2.points)) {
            invalidReference();
            result = 0;
        } else {
            int at = zp2.start + (int) index;
            result = (opcode & 1) != 0 ? dualProject(zp2.orgX[at], zp2.orgY[at])
                    : project(zp2.curX[at], zp2.curY[at]);
        }
        setArg(0, result);
    }

    private void setCoordinate() {
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp2.points)) {
            invalidReference();
            return;
        }
        int at = zp2.start + point;
        long current = project(zp2.curX[at], zp2.curY[at]);
        move(zp2, point, arg(1) - current);
        if (state.gep2 == 0) {
            zp2.orgX[at] = zp2.curX[at];
            zp2.orgY[at] = zp2.curY[at];
        }
    }

    // the scaled original distance between two points, from orus outside the twilight zone
    private long originalDistance(Zone first, int a, Zone second, int b, boolean twilightZone) {
        int i = first.start + a;
        int j = second.start + b;
        if (twilightZone) {
            return dualProject(first.orgX[i] - second.orgX[j], first.orgY[i] - second.orgY[j]);
        }
        if (xScale == yScale) {
            return mulFix(dualProject(first.orusX[i] - second.orusX[j],
                    first.orusY[i] - second.orusY[j]), xScale);
        }
        return dualProject(mulFix(first.orusX[i] - second.orusX[j], xScale),
                mulFix(first.orusY[i] - second.orusY[j], yScale));
    }

    private void measureDistance() {
        int k = (int) arg(1) & 0xFFFF;
        int l = (int) arg(0) & 0xFFFF;
        long distance;
        if (bounds(l, zp0.points) || bounds(k, zp1.points)) {
            invalidReference();
            distance = 0;
        } else if ((opcode & 1) != 0) {
            int i = zp0.start + l;
            int j = zp1.start + k;
            distance = project(zp0.curX[i] - zp1.curX[j], zp0.curY[i] - zp1.curY[j]);
        } else {
            distance = originalDistance(zp0, l, zp1, k, state.gep0 == 0 || state.gep1 == 0);
        }
        setArg(0, distance);
    }

    private void setInstructControl() {
        long k = arg(1);
        long l = arg(0);
        if (k < 1 || k > 3) {
            invalidReference();
            return;
        }
        long flag = 1L << (k - 1);
        if (l != 0 && l != flag) {
            invalidReference();
            return;
        }
        if (iniRange == RANGE_CVT) {
            state.instructControl &= ~(int) flag;
            state.instructControl |= (int) l;
            state.instructControl &= 0xFF;
        } else if (iniRange == RANGE_GLYPH && k == 3) {
            if (version == V40) {
                backwardCompatibility = (int) ((l & 4) ^ 4);
            }
        } else {
            invalidReference();
        }
    }

    private void setScanControl() {
        int a = (int) (arg(0) & 0xFF);
        if (a == 0xFF) {
            state.scanControl = true;
            return;
        }
        if (a == 0) {
            state.scanControl = false;
            return;
        }
        if ((arg(0) & 0x100) != 0 && ppem <= a) {
            state.scanControl = true;
        }
        if ((arg(0) & 0x800) != 0 && ppem > a) {
            state.scanControl = false;
        }
    }

    private void flipPoints() {
        long loop = state.loop;
        if (newTop < loop) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            state.loop = 1;
            return;
        }
        newTop -= loop;
        if (backwardCompatibility != 0x7) {
            long at = args;
            while (loop-- > 0) {
                int point = (int) stack[(int) --at] & 0xFFFF;
                if (bounds(point, pts.points)) {
                    if (pedantic) {
                        error = INVALID_REFERENCE;
                        return;
                    }
                } else {
                    pts.tags[pts.start + point] ^= ON;
                }
            }
        }
        state.loop = 1;
    }

    private void flipRange(boolean on) {
        if (backwardCompatibility == 0x7) {
            return;
        }
        int k = (int) arg(1) & 0xFFFF;
        int l = (int) arg(0) & 0xFFFF;
        if (bounds(k, pts.points) || bounds(l, pts.points)) {
            invalidReference();
            return;
        }
        for (int point = l; point <= k; point++) {
            if (on) {
                pts.tags[pts.start + point] |= ON;
            } else {
                pts.tags[pts.start + point] &= ~ON;
            }
        }
    }

    // Compute_Point_Displacement: dx, dy, the reference zone and point, or null
    private long[] displacement(Zone[] zone) {
        Zone reference = (opcode & 1) != 0 ? zp0 : zp1;
        int point = (opcode & 1) != 0 ? state.rp1 : state.rp2;
        if (bounds(point, reference.points)) {
            invalidReference();
            return null;
        }
        zone[0] = reference;
        int at = reference.start + point;
        long distance = project(reference.curX[at] - reference.orgX[at],
                reference.curY[at] - reference.orgY[at]);
        return new long[] {mulFix(distance, moveX), mulFix(distance, moveY), point};
    }

    private void moveZp2Point(int point, long dx, long dy, boolean touch) {
        int at = zp2.start + point;
        if (state.freeX != 0) {
            if (backwardCompatibility == 0) {
                zp2.curX[at] += dx;
            }
            if (touch) {
                zp2.tags[at] |= TOUCH_X;
            }
        }
        if (state.freeY != 0) {
            if (backwardCompatibility != 0x7) {
                zp2.curY[at] += dy;
            }
            if (touch) {
                zp2.tags[at] |= TOUCH_Y;
            }
        }
    }

    private static boolean sameZone(Zone a, Zone b) {
        return a.curX == b.curX && a.start == b.start;
    }

    private void shiftPoints() {
        long loop = state.loop;
        if (newTop < loop) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            state.loop = 1;
            return;
        }
        newTop -= loop;
        Zone[] zone = new Zone[1];
        long[] shift = displacement(zone);
        if (shift == null) {
            return;
        }
        long at = args;
        while (loop-- > 0) {
            int point = (int) stack[(int) --at] & 0xFFFF;
            if (bounds(point, zp2.points)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
            } else {
                moveZp2Point(point, shift[0], shift[1], true);
            }
        }
        state.loop = 1;
    }

    private void shiftContour() {
        int contour = (int) arg(0) & 0xFFFF;
        int limitContours = state.gep2 == 0 ? 1 : zp2.contourCount;
        if (bounds(contour, limitContours)) {
            invalidReference();
            return;
        }
        Zone[] zone = new Zone[1];
        long[] shift = displacement(zone);
        if (shift == null) {
            return;
        }
        int begin = contour == 0 ? 0 : (zp2.contour(contour - 1) + 1 - zp2.firstPoint) & 0xFFFF;
        int end = state.gep2 == 0 ? zp2.points
                : (zp2.contour(contour) + 1 - zp2.firstPoint) & 0xFFFF;
        for (int point = begin; point < end; point++) {
            if (!sameZone(zone[0], zp2) || shift[2] != point) {
                moveZp2Point(point, shift[0], shift[1], true);
            }
        }
    }

    private void shiftZone() {
        if (bounds(arg(0), 2)) {
            invalidReference();
            return;
        }
        Zone[] zone = new Zone[1];
        long[] shift = displacement(zone);
        if (shift == null) {
            return;
        }
        int end;
        if (state.gep2 == 0) {
            end = zp2.points;
        } else if (state.gep2 == 1 && zp2.contourCount > 0) {
            end = (zp2.contour(zp2.contourCount - 1) + 1) & 0xFFFF;
        } else {
            end = 0;
        }
        for (int point = 0; point < end; point++) {
            if (!sameZone(zone[0], zp2) || shift[2] != point) {
                moveZp2Point(point, shift[0], shift[1], false);
            }
        }
    }

    private void shiftPixels() {
        long loop = state.loop;
        boolean inTwilight = state.gep0 == 0 || state.gep1 == 0 || state.gep2 == 0;
        if (newTop < loop) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            state.loop = 1;
            return;
        }
        newTop -= loop;
        long dx = mulFix14(arg(0), state.freeX);
        long dy = mulFix14(arg(0), state.freeY);
        long at = args;
        while (loop-- > 0) {
            int point = (int) stack[(int) --at] & 0xFFFF;
            if (bounds(point, zp2.points)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
            } else if (backwardCompatibility != 0) {
                if (inTwilight || backwardCompatibility != 0x7
                        && (isComposite && state.freeY != 0
                        || (zp2.tags[zp2.start + point] & TOUCH_Y) != 0)) {
                    moveZp2Point(point, 0, dy, true);
                }
            } else {
                moveZp2Point(point, dx, dy, true);
            }
        }
        state.loop = 1;
    }

    private void moveStackIndirect() {
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp1.points) || bounds(state.rp0, zp0.points)) {
            invalidReference();
            return;
        }
        int at = zp1.start + point;
        int reference = zp0.start + state.rp0;
        if (state.gep1 == 0) {
            zp1.orgX[at] = zp0.orgX[reference];
            zp1.orgY[at] = zp0.orgY[reference];
            moveOriginal(zp1, point, arg(1));
            zp1.curX[at] = zp1.orgX[at];
            zp1.curY[at] = zp1.orgY[at];
        }
        long distance = project(zp1.curX[at] - zp0.curX[reference],
                zp1.curY[at] - zp0.curY[reference]);
        move(zp1, point, arg(1) - distance);
        state.rp1 = state.rp0;
        state.rp2 = point;
        if ((opcode & 1) != 0) {
            state.rp0 = point;
        }
    }

    private void moveDirectAbsolute() {
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp0.points)) {
            invalidReference();
            return;
        }
        long distance = 0;
        if ((opcode & 1) != 0) {
            int at = zp0.start + point;
            long current = project(zp0.curX[at], zp0.curY[at]);
            distance = round(current, 0) - current;
        }
        move(zp0, point, distance);
        state.rp0 = point;
        state.rp1 = point;
    }

    private void moveIndirectAbsolute() {
        long entry = arg(1);
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp0.points) || boundsLong(entry, cvt.length)) {
            invalidReference();
        } else {
            long distance = readCvt(entry);
            int at = zp0.start + point;
            if (state.gep0 == 0) {
                zp0.orgX[at] = mulFix14(distance, state.freeX);
                zp0.orgY[at] = mulFix14(distance, state.freeY);
                zp0.curX[at] = zp0.orgX[at];
                zp0.curY[at] = zp0.orgY[at];
            }
            long original = project(zp0.curX[at], zp0.curY[at]);
            if ((opcode & 1) != 0) {
                if (Math.abs(distance - original) > state.controlValueCutIn) {
                    distance = original;
                }
                distance = round(distance, 0);
            }
            move(zp0, point, distance - original);
        }
        state.rp0 = point;
        state.rp1 = point;
    }

    private void moveDirectRelative() {
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp1.points) || bounds(state.rp0, zp0.points)) {
            invalidReference();
        } else {
            long original = originalDistance(zp1, point, zp0, state.rp0,
                    state.gep0 == 0 || state.gep1 == 0);
            if (state.singleWidthCutIn > 0
                    && original < state.singleWidthValue + state.singleWidthCutIn
                    && original > state.singleWidthValue - state.singleWidthCutIn) {
                original = original >= 0 ? state.singleWidthValue : -state.singleWidthValue;
            }
            long distance = (opcode & 4) != 0 ? round(original, 0) : roundNone(original, 0);
            if ((opcode & 8) != 0) {
                distance = minimum(original, distance);
            }
            int at = zp1.start + point;
            int reference = zp0.start + state.rp0;
            long current = project(zp1.curX[at] - zp0.curX[reference],
                    zp1.curY[at] - zp0.curY[reference]);
            move(zp1, point, distance - current);
        }
        state.rp1 = state.rp0;
        state.rp2 = point;
        if ((opcode & 16) != 0) {
            state.rp0 = point;
        }
    }

    private long minimum(long original, long distance) {
        long least = state.minimumDistance;
        if (original >= 0) {
            return distance < least ? least : distance;
        }
        return distance > -least ? -least : distance;
    }

    private void moveIndirectRelative() {
        int point = (int) arg(0) & 0xFFFF;
        long entry = arg(1) + 1;
        if (bounds(point, zp1.points) || boundsLong(entry, cvt.length + 1L)
                || bounds(state.rp0, zp0.points)) {
            invalidReference();
        } else {
            long cvtDistance = entry == 0 ? 0 : readCvt(entry - 1);
            if (Math.abs(cvtDistance - state.singleWidthValue) < state.singleWidthCutIn) {
                cvtDistance = cvtDistance >= 0 ? state.singleWidthValue : -state.singleWidthValue;
            }
            int at = zp1.start + point;
            int reference = zp0.start + state.rp0;
            if (state.gep1 == 0) {
                zp1.orgX[at] = zp0.orgX[reference] + mulFix14(cvtDistance, state.freeX);
                zp1.orgY[at] = zp0.orgY[reference] + mulFix14(cvtDistance, state.freeY);
                zp1.curX[at] = zp1.orgX[at];
                zp1.curY[at] = zp1.orgY[at];
            }
            long original = dualProject(zp1.orgX[at] - zp0.orgX[reference],
                    zp1.orgY[at] - zp0.orgY[reference]);
            long current = project(zp1.curX[at] - zp0.curX[reference],
                    zp1.curY[at] - zp0.curY[reference]);
            if (state.autoFlip && (original ^ cvtDistance) < 0) {
                cvtDistance = -cvtDistance;
            }
            long distance;
            if ((opcode & 4) != 0) {
                if (state.gep0 == state.gep1
                        && Math.abs(cvtDistance - original) > state.controlValueCutIn) {
                    cvtDistance = original;
                }
                distance = round(cvtDistance, 0);
            } else {
                distance = roundNone(cvtDistance, 0);
            }
            if ((opcode & 8) != 0) {
                distance = minimum(original, distance);
            }
            move(zp1, point, distance - current);
        }
        state.rp1 = state.rp0;
        state.rp2 = point;
        if ((opcode & 16) != 0) {
            state.rp0 = point;
        }
    }

    private void alignRelative() {
        long loop = state.loop;
        if (newTop < loop) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            state.loop = 1;
            return;
        }
        newTop -= loop;
        if (bounds(state.rp0, zp0.points)) {
            invalidReference();
            state.loop = 1;
            return;
        }
        int reference = zp0.start + state.rp0;
        long at = args;
        while (loop-- > 0) {
            int point = (int) stack[(int) --at] & 0xFFFF;
            if (bounds(point, zp1.points)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
            } else {
                int i = zp1.start + point;
                long distance = project(zp1.curX[i] - zp0.curX[reference],
                        zp1.curY[i] - zp0.curY[reference]);
                move(zp1, point, -distance);
            }
        }
        state.loop = 1;
    }

    private void intersect() {
        int point = (int) arg(0) & 0xFFFF;
        int a0 = (int) arg(1) & 0xFFFF;
        int a1 = (int) arg(2) & 0xFFFF;
        int b0 = (int) arg(3) & 0xFFFF;
        int b1 = (int) arg(4) & 0xFFFF;
        if (bounds(b0, zp0.points) || bounds(b1, zp0.points) || bounds(a0, zp1.points)
                || bounds(a1, zp1.points) || bounds(point, zp2.points)) {
            invalidReference();
            return;
        }
        int ia0 = zp1.start + a0;
        int ia1 = zp1.start + a1;
        int ib0 = zp0.start + b0;
        int ib1 = zp0.start + b1;
        long dbx = zp0.curX[ib1] - zp0.curX[ib0];
        long dby = zp0.curY[ib1] - zp0.curY[ib0];
        long dax = zp1.curX[ia1] - zp1.curX[ia0];
        long day = zp1.curY[ia1] - zp1.curY[ia0];
        long dx = zp0.curX[ib0] - zp1.curX[ia0];
        long dy = zp0.curY[ib0] - zp1.curY[ia0];
        long discriminant = mulDiv(dax, -dby, 0x40) + mulDiv(day, dbx, 0x40);
        long product = mulDiv(dax, dbx, 0x40) + mulDiv(day, dby, 0x40);
        int target = zp2.start + point;
        if (19 * Math.abs(discriminant) > Math.abs(product)) {
            long value = mulDiv(dx, -dby, 0x40) + mulDiv(dy, dbx, 0x40);
            zp2.curX[target] = zp1.curX[ia0] + mulDiv(value, dax, discriminant);
            zp2.curY[target] = zp1.curY[ia0] + mulDiv(value, day, discriminant);
        } else {
            zp2.curX[target] = (zp1.curX[ia0] + zp1.curX[ia1] + (zp0.curX[ib0] + zp0.curX[ib1]))
                    / 4;
            zp2.curY[target] = (zp1.curY[ia0] + zp1.curY[ia1] + (zp0.curY[ib0] + zp0.curY[ib1]))
                    / 4;
        }
        zp2.tags[target] |= TOUCH_BOTH;
    }

    private void alignPoints() {
        int p1 = (int) arg(0) & 0xFFFF;
        int p2 = (int) arg(1) & 0xFFFF;
        if (bounds(p1, zp1.points) || bounds(p2, zp0.points)) {
            invalidReference();
            return;
        }
        int i = zp0.start + p2;
        int j = zp1.start + p1;
        long distance = project(zp0.curX[i] - zp1.curX[j], zp0.curY[i] - zp1.curY[j]) / 2;
        move(zp1, p1, distance);
        move(zp0, p2, -distance);
    }

    private void interpolatePoints() {
        long loop = state.loop;
        if (newTop < loop) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            state.loop = 1;
            return;
        }
        newTop -= loop;
        if (bounds(state.rp1, zp0.points)) {
            invalidReference();
            state.loop = 1;
            return;
        }
        boolean twilightZone = state.gep0 == 0 || state.gep1 == 0 || state.gep2 == 0;
        int base = zp0.start + state.rp1;
        long baseX = twilightZone ? zp0.orgX[base] : zp0.orusX[base];
        long baseY = twilightZone ? zp0.orgY[base] : zp0.orusY[base];
        long curBaseX = zp0.curX[base];
        long curBaseY = zp0.curY[base];
        long oldRange;
        long curRange;
        if (bounds(state.rp2, zp1.points)) {
            oldRange = 0;
            curRange = 0;
        } else {
            int second = zp1.start + state.rp2;
            oldRange = rangeFrom(zp1, second, baseX, baseY, twilightZone);
            curRange = project(zp1.curX[second] - curBaseX, zp1.curY[second] - curBaseY);
        }
        long at = args;
        while (loop-- > 0) {
            int point = (int) stack[(int) --at];
            if (bounds(point, zp2.points)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
                continue;
            }
            int index = zp2.start + point;
            long original = rangeFrom(zp2, index, baseX, baseY, twilightZone);
            long current = project(zp2.curX[index] - curBaseX, zp2.curY[index] - curBaseY);
            long distance;
            if (original != 0) {
                distance = oldRange != 0 ? mulDiv(original, curRange, oldRange) : original;
            } else {
                distance = 0;
            }
            move(zp2, point & 0xFFFF, distance - current);
        }
        state.loop = 1;
    }

    private long rangeFrom(Zone zone, int index, long baseX, long baseY, boolean twilightZone) {
        if (twilightZone) {
            return dualProject(zone.orgX[index] - baseX, zone.orgY[index] - baseY);
        }
        if (xScale == yScale) {
            return dualProject(zone.orusX[index] - baseX, zone.orusY[index] - baseY);
        }
        return dualProject(mulFix(zone.orusX[index] - baseX, xScale),
                mulFix(zone.orusY[index] - baseY, yScale));
    }

    private void untouch() {
        int point = (int) arg(0) & 0xFFFF;
        if (bounds(point, zp0.points)) {
            invalidReference();
            return;
        }
        int mask = 0xFF;
        if (state.freeX != 0) {
            mask &= ~TOUCH_X;
        }
        if (state.freeY != 0) {
            mask &= ~TOUCH_Y;
        }
        zp0.tags[zp0.start + point] &= (byte) mask;
    }

    private void shiftRange(long[] org, long[] cur, int first, int last, int point) {
        long delta = cur[pts.start + point] - org[pts.start + point];
        if (delta != 0) {
            for (int i = first; i < point; i++) {
                cur[pts.start + i] += delta;
            }
            for (int i = point + 1; i <= last; i++) {
                cur[pts.start + i] += delta;
            }
        }
    }

    private void interpolateRange(long[] org, long[] cur, long[] orus, int p1, int p2,
                                  int ref1, int ref2) {
        if (p1 > p2) {
            return;
        }
        if (bounds(ref1, pts.points) || bounds(ref2, pts.points)) {
            return;
        }
        int s = pts.start;
        long orus1 = orus[s + ref1];
        long orus2 = orus[s + ref2];
        if (orus1 > orus2) {
            long swap = orus1;
            orus1 = orus2;
            orus2 = swap;
            int index = ref1;
            ref1 = ref2;
            ref2 = index;
        }
        long org1 = org[s + ref1];
        long org2 = org[s + ref2];
        long cur1 = cur[s + ref1];
        long cur2 = cur[s + ref2];
        long delta1 = cur1 - org1;
        long delta2 = cur2 - org2;
        if (cur1 == cur2 || orus1 == orus2) {
            for (int i = p1; i <= p2; i++) {
                long x = org[s + i];
                if (x <= org1) {
                    x += delta1;
                } else if (x >= org2) {
                    x += delta2;
                } else {
                    x = cur1;
                }
                cur[s + i] = x;
            }
            return;
        }
        long factor = 0;
        boolean valid = false;
        for (int i = p1; i <= p2; i++) {
            long x = org[s + i];
            if (x <= org1) {
                x += delta1;
            } else if (x >= org2) {
                x += delta2;
            } else {
                if (!valid) {
                    valid = true;
                    factor = divFix(cur2 - cur1, orus2 - orus1);
                }
                x = cur1 + mulFix(orus[s + i] - orus1, factor);
            }
            cur[s + i] = x;
        }
    }

    private void interpolateUntouched() {
        if (backwardCompatibility == 0x7) {
            return;
        } else if (backwardCompatibility != 0) {
            backwardCompatibility |= 1 << (opcode & 1);
        }
        if (pts.contourCount == 0) {
            return;
        }
        boolean horizontal = (opcode & 1) != 0;
        byte mask = horizontal ? TOUCH_X : TOUCH_Y;
        long[] org = horizontal ? pts.orgX : pts.orgY;
        long[] cur = horizontal ? pts.curX : pts.curY;
        long[] orus = horizontal ? pts.orusX : pts.orusY;
        int contour = 0;
        int point = 0;
        do {
            int last = (pts.contour(contour) - pts.firstPoint) & 0xFFFF;
            int first = point;
            if (bounds(last, pts.points)) {
                last = pts.points - 1;
            }
            while (point <= last && (pts.tags[pts.start + point] & mask) == 0) {
                point++;
            }
            if (point <= last) {
                int firstTouched = point;
                int curTouched = point;
                point++;
                while (point <= last) {
                    if ((pts.tags[pts.start + point] & mask) != 0) {
                        interpolateRange(org, cur, orus, curTouched + 1, point - 1, curTouched,
                                point);
                        curTouched = point;
                    }
                    point++;
                }
                if (curTouched == firstTouched) {
                    shiftRange(org, cur, first, last, curTouched);
                } else {
                    interpolateRange(org, cur, orus, (curTouched + 1) & 0xFFFF, last, curTouched,
                            firstTouched);
                    if (firstTouched > 0) {
                        interpolateRange(org, cur, orus, first, firstTouched - 1, curTouched,
                                firstTouched);
                    }
                }
            }
            contour++;
        } while (contour < pts.contourCount);
    }

    private void deltaPoint() {
        long count = arg(0);
        if (count < 0 || count > newTop / 2) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            count = newTop / 2;
        }
        newTop -= 2 * count;
        long base = currentPpem() - state.deltaBase;
        if (opcode == 0x71) {
            base -= 16;
        } else if (opcode == 0x72) {
            base -= 32;
        }
        if ((base & ~0xF) != 0) {
            return;
        }
        base <<= 4;
        long step = 1L << (6 - state.deltaShift);
        long at = args;
        while (count-- > 0) {
            int point = (int) stack[(int) --at] & 0xFFFF;
            long value = stack[(int) --at];
            if (bounds(point, zp0.points)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
            } else if ((value & 0xF0) == base) {
                value = (value & 0xF) - 8;
                if (value >= 0) {
                    value++;
                }
                value *= step;
                if (backwardCompatibility != 0) {
                    if (backwardCompatibility != 0x7 && (isComposite && state.freeY != 0
                            || (zp0.tags[zp0.start + point] & TOUCH_Y) != 0)) {
                        move(zp0, point, value);
                    }
                } else {
                    move(zp0, point, value);
                }
            }
        }
    }

    private void deltaCvt() {
        long count = arg(0);
        if (count < 0 || count > newTop / 2) {
            if (pedantic) {
                error = TOO_FEW_ARGUMENTS;
            }
            count = newTop / 2;
        }
        newTop -= 2 * count;
        long base = currentPpem() - state.deltaBase;
        if (opcode == 0x74) {
            base -= 16;
        } else if (opcode == 0x75) {
            base -= 32;
        }
        if ((base & ~0xF) != 0) {
            return;
        }
        base <<= 4;
        long step = 1L << (6 - state.deltaShift);
        long at = args;
        while (count-- > 0) {
            long entry = stack[(int) --at];
            long value = stack[(int) --at];
            if (boundsLong(entry, cvt.length)) {
                if (pedantic) {
                    error = INVALID_REFERENCE;
                    return;
                }
            } else if ((value & 0xF0) == base) {
                value = (value & 0xF) - 8;
                if (value >= 0) {
                    value++;
                }
                moveCvt(entry, value * step);
            }
        }
    }

    private void getInfo() {
        long selector = arg(0);
        long result = 0;
        if ((selector & 1) != 0) {
            result = version;
        }
        if ((selector & 32) != 0 && grayscale) {
            result |= 1 << 12;
        }
        if (version == V40 && mode != MODE_MONO) {
            if ((selector & 64) != 0) {
                result |= 1 << 13;
            }
            if ((selector & 256) != 0 && mode == MODE_LCD_V) {
                result |= 1 << 15;
            }
            if ((selector & 1024) != 0) {
                result |= 1 << 17;
            }
            if ((selector & 2048) != 0) {
                result |= 1 << 18;
            }
            if ((selector & 4096) != 0 && mode != MODE_LCD && mode != MODE_LCD_V) {
                result |= 1 << 19;
            }
        }
        setArg(0, result);
    }
}
