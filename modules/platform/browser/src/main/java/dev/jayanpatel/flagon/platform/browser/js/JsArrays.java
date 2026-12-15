package dev.jayanpatel.flagon.platform.browser.js;

import org.teavm.interop.PlatformMarker;
import org.teavm.interop.Platforms;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.typedarrays.Uint32Array;
import org.teavm.jso.JSBody;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class JsArrays {

    private JsArrays() {
    }

    public static byte[] bytesOf(Int8Array values) {
        return values.copyToJavaArray();
    }

    public static Int8Array bytes(byte[] values, int length) {
        require(length, values.length);
        if (copies()) {
            return Int8Array.copyFromJavaArray(prefix(values, length));
        }
        Int8Array whole = Int8Array.fromJavaArray(values);
        return Int8Array.create(whole.getBuffer(), whole.getByteOffset(), length);
    }

    // position to limit; direct buffers are not copied, so use the view before memory can grow
    public static Int8Array bytes(ByteBuffer values) {
        if (values.isDirect()) {
            Int8Array whole = Int8Array.fromJavaBuffer(values);
            return new Int8Array(whole.getBuffer(), whole.getByteOffset() + values.position(),
                    values.remaining());
        }
        if (copies() || !values.hasArray()) {
            byte[] copied = new byte[values.remaining()];
            values.duplicate().get(copied);
            return bytes(copied, copied.length);
        }
        Int8Array whole = Int8Array.fromJavaArray(values.array());
        return new Int8Array(whole.getBuffer(),
                whole.getByteOffset() + values.arrayOffset() + values.position(),
                values.remaining());
    }

    public static Float32Array floats(float[] values, int length) {
        require(length, values.length);
        if (copies()) {
            if (length > STORED) {
                return Float32Array.copyFromJavaArray(prefix(values, length));
            }
            if (floatStore == null || floatStore.capacity() < length) {
                floatStore = direct(length * Float.BYTES).asFloatBuffer();
            }
            floatStore.position(0);
            floatStore.put(values, 0, length);
            Float32Array store = Float32Array.fromJavaBuffer(floatStore);
            return new Float32Array(store.getBuffer(), store.getByteOffset(), length);
        }
        Float32Array whole = Float32Array.fromJavaArray(values);
        return Float32Array.create(whole.getBuffer(), whole.getByteOffset(), length);
    }

    public static Int32Array ints(int[] values, int length) {
        require(length, values.length);
        if (copies()) {
            if (length > STORED) {
                return Int32Array.copyFromJavaArray(prefix(values, length));
            }
            if (intStore == null || intStore.capacity() < length) {
                intStore = direct(length * Integer.BYTES).asIntBuffer();
            }
            intStore.position(0);
            intStore.put(values, 0, length);
            Int32Array store = Int32Array.fromJavaBuffer(intStore);
            return new Int32Array(store.getBuffer(), store.getByteOffset(), length);
        }
        Int32Array whole = Int32Array.fromJavaArray(values);
        return Int32Array.create(whole.getBuffer(), whole.getByteOffset(), length);
    }

    public static Uint32Array unsignedInts(int[] values, int length) {
        require(length, values.length);
        if (copies()) {
            return Uint32Array.copyFromJavaArray(prefix(values, length));
        }
        Uint32Array whole = Uint32Array.fromJavaArray(values);
        return new Uint32Array(whole.getBuffer(), whole.getByteOffset(), length);
    }

    // valid until the next call
    public static Uint8Array rgba(int[] argb, int count) {
        require(count, argb.length);
        if (copies()) {
            Uint32Array swapped = unsignedInts(swapped(argb, count), count);
            return Uint8Array.create(swapped.getBuffer(), swapped.getByteOffset(), count * 4);
        }
        if (swizzled == null || swizzled.getLength() < count) {
            swizzled = new Uint32Array(count);
        }
        return swappedInJs(unsignedInts(argb, count), count, swizzled);
    }

    private static int[] swapped(int[] argb, int count) {
        int[] rgba = new int[count];
        for (int at = 0; at < count; at++) {
            int pixel = argb[at];
            rgba[at] = (pixel & 0xFF00FF00) | ((pixel >>> 16) & 0x000000FF)
                    | ((pixel & 0x000000FF) << 16);
        }
        return rgba;
    }

    @JSBody(params = {"argb", "count", "into"}, script = """
            for (var at = 0; at < count; at++) {
                var pixel = argb[at];
                into[at] = (pixel & 0xFF00FF00) | ((pixel & 0x00FF0000) >>> 16)
                        | ((pixel & 0x000000FF) << 16);
            }
            return new Uint8Array(into.buffer, into.byteOffset, count * 4);
            """)
    private static native Uint8Array swappedInJs(Uint32Array argb, int count, Uint32Array into);

    private static final int STORED = 64 * 1024;

    private static FloatBuffer floatStore;
    // js only: wasm swaps into a fresh array
    private static Uint32Array swizzled;
    private static IntBuffer intStore;

    private static ByteBuffer direct(int bytes) {
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
    }

    private static byte[] prefix(byte[] values, int length) {
        if (length == values.length) {
            return values;
        }
        byte[] cut = new byte[length];
        System.arraycopy(values, 0, cut, 0, length);
        return cut;
    }

    private static float[] prefix(float[] values, int length) {
        if (length == values.length) {
            return values;
        }
        float[] cut = new float[length];
        System.arraycopy(values, 0, cut, 0, length);
        return cut;
    }

    private static int[] prefix(int[] values, int length) {
        if (length == values.length) {
            return values;
        }
        int[] cut = new int[length];
        System.arraycopy(values, 0, cut, 0, length);
        return cut;
    }

    private static void require(int length, int available) {
        if (length > available) {
            throw new IllegalArgumentException("length " + length + " exceeds array " + available);
        }
    }

    @PlatformMarker(Platforms.WEBASSEMBLY_GC)
    private static boolean copies() {
        return false;
    }
}
