package dev.jayanpatel.flagon.lwjgl.internal;

// freetype's 16.16 arithmetic, rounded as its 64-bit build rounds
public final class Fixed {
    public static final long ONE = 0x10000;

    private static final long TRIG_SCALE = 0xDBD95B16L;
    private static final int TRIG_SAFE_MSB = 29;
    private static final int TRIG_MAX_ITERS = 23;

    private Fixed() {
    }

    public static long mulFix(long a, long b) {
        long result = (Math.abs(a) * Math.abs(b) + 0x8000) >> 16;
        return (a < 0) != (b < 0) ? -result : result;
    }

    public static long divFix(long a, long b) {
        long result = b == 0 ? 0x7FFFFFFFL
                : ((Math.abs(a) << 16) + (Math.abs(b) >> 1)) / Math.abs(b);
        return (a < 0) != (b < 0) ? -result : result;
    }

    public static long mulDiv(long a, long b, long c) {
        long result = c == 0 ? 0x7FFFFFFFL
                : (Math.abs(a) * Math.abs(b) + (Math.abs(c) >> 1)) / Math.abs(c);
        return ((a < 0) != (b < 0)) != (c < 0) ? -result : result;
    }

    // FT_Vector_Length by cordic
    public static long length(long x, long y) {
        if (x == 0) {
            return Math.abs(y);
        }
        if (y == 0) {
            return Math.abs(x);
        }
        int shift = msb((int) (Math.abs(x) | Math.abs(y)));
        if (shift <= TRIG_SAFE_MSB) {
            shift = TRIG_SAFE_MSB - shift;
            x <<= shift;
            y <<= shift;
        } else {
            shift -= TRIG_SAFE_MSB;
            x >>= shift;
            y >>= shift;
            shift = -shift;
        }
        long swap;
        if (y > x) {
            if (y > -x) {
                swap = y;
                y = -x;
                x = swap;
            } else {
                x = -x;
                y = -y;
            }
        } else if (y < -x) {
            swap = -y;
            y = x;
            x = swap;
        }
        long b = 1;
        for (int i = 1; i < TRIG_MAX_ITERS; b <<= 1, i++) {
            if (y > 0) {
                swap = x + ((y + b) >> i);
                y = y - ((x + b) >> i);
            } else {
                swap = x - ((y + b) >> i);
                y = y + ((x + b) >> i);
            }
            x = swap;
        }
        long scaled = (Math.abs(x) * TRIG_SCALE + 0x40000000L) >>> 32;
        x = x < 0 ? -scaled : scaled;
        if (shift > 0) {
            return (x + (1L << (shift - 1))) >> shift;
        }
        return (x << -shift) & 0xFFFFFFFFL;
    }

    // FT_Vector_NormLen: makes the vector unit length in 16.16 and returns its old length
    public static long normalize(long[] vector) {
        int signedX = (int) vector[0];
        int signedY = (int) vector[1];
        int x = Math.abs(signedX);
        int y = Math.abs(signedY);
        int sx = signedX < 0 ? -1 : 1;
        int sy = signedY < 0 ? -1 : 1;
        if (x == 0) {
            if (y != 0) {
                vector[1] = sy * ONE;
            }
            return y & 0xFFFFFFFFL;
        }
        if (y == 0) {
            vector[0] = sx * ONE;
            return x & 0xFFFFFFFFL;
        }
        int l = Integer.compareUnsigned(x, y) > 0 ? x + (y >>> 1) : y + (x >>> 1);
        int shift = 31 - msb(l);
        shift -= 15 + (Integer.compareUnsigned(l, 0xAAAAAAAA >>> shift) >= 0 ? 1 : 0);
        if (shift > 0) {
            x <<= shift;
            y <<= shift;
            l = Integer.compareUnsigned(x, y) > 0 ? x + (y >>> 1) : y + (x >>> 1);
        } else {
            x >>>= -shift;
            y >>>= -shift;
            l >>>= -shift;
        }
        int b = 0x10000 - l;
        int u;
        int v;
        int z;
        do {
            u = x + (x * b >> 16);
            v = y + (y * b >> 16);
            z = -(u * u + v * v) / 0x200;
            z = z * ((0x10000 + b) >> 8) / 0x10000;
            b += z;
        } while (z > 0);
        vector[0] = sx < 0 ? -(u & 0xFFFFFFFFL) : u & 0xFFFFFFFFL;
        vector[1] = sy < 0 ? -(v & 0xFFFFFFFFL) : v & 0xFFFFFFFFL;
        l = 0x10000 + (u * x + v * y) / 0x10000;
        if (shift > 0) {
            l = (l + (1 << (shift - 1))) >>> shift;
        } else {
            l <<= -shift;
        }
        return l & 0xFFFFFFFFL;
    }

    // 16.16 square root, bit by bit
    public static long squareRoot(long value) {
        long r = value & 0xFFFFFFFFL;
        long b = 0x40000000L;
        long q = 0;
        while (b > 0x40L) {
            long t = q + b;
            if (r >= t) {
                r -= t;
                q = t + b;
            }
            r <<= 1;
            b >>= 1;
        }
        return (int) (q >> 8);
    }

    static int msb(int value) {
        return 31 - Integer.numberOfLeadingZeros(value);
    }
}
