package dev.jayanpatel.flagon.lwjgl.internal;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

public final class Buffers {
    private static final boolean LITTLE = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    private Buffers() {
    }

    public static int elementSize(Buffer buffer) {
        if (buffer instanceof ByteBuffer) {
            return 1;
        }
        if (buffer instanceof ShortBuffer || buffer instanceof java.nio.CharBuffer) {
            return 2;
        }
        if (buffer instanceof IntBuffer || buffer instanceof FloatBuffer) {
            return 4;
        }
        if (buffer instanceof java.nio.LongBuffer || buffer instanceof DoubleBuffer) {
            return 8;
        }
        throw new IllegalArgumentException("unsupported buffer type "
                + buffer.getClass().getName());
    }

    public static int readAll(Buffer source, byte[] into) {
        return copy(source, 0, source.limit(), into);
    }

    public static byte[] readAll(Buffer source) {
        byte[] bytes = new byte[source.capacity() * elementSize(source)];
        readAll(source, bytes);
        return bytes;
    }

    public static byte[] readRemaining(Buffer source) {
        byte[] bytes = new byte[source.remaining() * elementSize(source)];
        copy(source, source.position(), source.limit(), bytes);
        return bytes;
    }

    // position to limit as bytes; shares memory with byte buffers and, on wasm, direct buffers
    public static ByteBuffer bytes(Buffer source) {
        if (source instanceof ByteBuffer bytes) {
            return bytes;
        }
        int size = elementSize(source);
        ByteBuffer view = Addresses.linearBytes(source, source.position() * size,
                source.remaining() * size);
        if (view != null) {
            return view;
        }
        return ByteBuffer.wrap(readRemaining(source));
    }

    public static void write(Buffer target, byte[] bytes) {
        ByteBuffer source = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder());
        int at = target.position();
        if (target instanceof ByteBuffer into) {
            into.duplicate().put(source.limit(Math.min(bytes.length, into.remaining())));
        } else if (target instanceof ShortBuffer into) {
            put(into.duplicate().position(at), source.asShortBuffer());
        } else if (target instanceof IntBuffer into) {
            put(into.duplicate().position(at), source.asIntBuffer());
        } else if (target instanceof FloatBuffer into) {
            put(into.duplicate().position(at), source.asFloatBuffer());
        } else if (target instanceof DoubleBuffer into) {
            put(into.duplicate().position(at), source.asDoubleBuffer());
        } else {
            throw new IllegalArgumentException(
                    "unsupported buffer type " + target.getClass().getName());
        }
    }

    private static void put(Buffer into, Buffer from) {
        from.limit(Math.min(from.remaining(), into.remaining()));
        switch (into) {
            case ShortBuffer shorts -> shorts.put((ShortBuffer) from);
            case IntBuffer ints -> ints.put((IntBuffer) from);
            case FloatBuffer floats -> floats.put((FloatBuffer) from);
            case DoubleBuffer doubles -> doubles.put((DoubleBuffer) from);
            default -> throw new IllegalArgumentException("unsupported buffer type");
        }
    }

    public static int copy(Buffer source, int from, int to, byte[] into) {
        int count = to - from;
        if (count <= 0) {
            return 0;
        }
        if (source instanceof ByteBuffer bytes) {
            read(bytes, from, into, count);
            return count;
        }
        if (source instanceof ShortBuffer shorts) {
            short[] read = new short[count];
            read(shorts, from, read, count);
            for (int i = 0; i < count; i++) {
                putShort(into, i * 2, read[i]);
            }
            return count * 2;
        }
        if (source instanceof IntBuffer ints) {
            int[] read = new int[count];
            read(ints, from, read, count);
            for (int i = 0; i < count; i++) {
                putInt(into, i * 4, read[i]);
            }
            return count * 4;
        }
        if (source instanceof FloatBuffer floats) {
            float[] read = new float[count];
            read(floats, from, read, count);
            for (int i = 0; i < count; i++) {
                putInt(into, i * 4, Float.floatToRawIntBits(read[i]));
            }
            return count * 4;
        }
        if (source instanceof java.nio.LongBuffer longs) {
            java.nio.LongBuffer view = longs.duplicate();
            view.position(from);
            for (int i = 0; i < count; i++) {
                putLong(into, i * 8, view.get());
            }
            return count * 8;
        }
        if (source instanceof DoubleBuffer doubles) {
            DoubleBuffer view = doubles.duplicate();
            view.position(from);
            for (int i = 0; i < count; i++) {
                putLong(into, i * 8, Double.doubleToRawLongBits(view.get()));
            }
            return count * 8;
        }
        throw new IllegalArgumentException(
                "unsupported buffer type " + source.getClass().getName());
    }

    private static void putLong(byte[] into, int at, long value) {
        if (LITTLE) {
            putInt(into, at, (int) value);
            putInt(into, at + 4, (int) (value >>> 32));
        } else {
            putInt(into, at, (int) (value >>> 32));
            putInt(into, at + 4, (int) value);
        }
    }

    private static void read(ByteBuffer source, int from, byte[] into, int count) {
        ByteBuffer view = source.duplicate();
        view.position(from);
        view.get(into, 0, count);
    }

    private static void read(ShortBuffer source, int from, short[] into, int count) {
        ShortBuffer view = source.duplicate();
        view.position(from);
        view.get(into, 0, count);
    }

    private static void read(IntBuffer source, int from, int[] into, int count) {
        IntBuffer view = source.duplicate();
        view.position(from);
        view.get(into, 0, count);
    }

    private static void read(FloatBuffer source, int from, float[] into, int count) {
        FloatBuffer view = source.duplicate();
        view.position(from);
        view.get(into, 0, count);
    }

    private static void putShort(byte[] into, int at, short value) {
        if (LITTLE) {
            into[at] = (byte) value;
            into[at + 1] = (byte) (value >> 8);
        } else {
            into[at] = (byte) (value >> 8);
            into[at + 1] = (byte) value;
        }
    }

    private static void putInt(byte[] into, int at, int value) {
        if (LITTLE) {
            into[at] = (byte) value;
            into[at + 1] = (byte) (value >> 8);
            into[at + 2] = (byte) (value >> 16);
            into[at + 3] = (byte) (value >> 24);
        } else {
            into[at] = (byte) (value >> 24);
            into[at + 1] = (byte) (value >> 16);
            into[at + 2] = (byte) (value >> 8);
            into[at + 3] = (byte) value;
        }
    }
}
