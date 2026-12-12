package org.lwjgl.opengl;

import org.lwjgl.PointerBuffer;
import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.Buffers;
import dev.jayanpatel.flagon.lwjgl.internal.EsWaits;
import dev.jayanpatel.flagon.lwjgl.internal.GLState;
import dev.jayanpatel.flagon.lwjgl.internal.MappedBuffers;
import dev.jayanpatel.flagon.platform.graphics.BufferTarget;
import dev.jayanpatel.flagon.platform.graphics.BufferUsage;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.DoubleBuffer;
import java.nio.LongBuffer;
import java.nio.ByteOrder;

public class GL15C extends GL14 {
    protected GL15C() {
    }

    public static final int GL_SRC1_ALPHA = 0x8589;
    public static final int GL_ARRAY_BUFFER_BINDING = 0x8894;
    public static final int GL_ELEMENT_ARRAY_BUFFER_BINDING = 0x8895;
    public static final int GL_VERTEX_ATTRIB_ARRAY_BUFFER_BINDING = 0x889F;
    public static final int GL_READ_ONLY = 0x88B8;
    public static final int GL_WRITE_ONLY = 0x88B9;
    public static final int GL_READ_WRITE = 0x88BA;
    public static final int GL_BUFFER_SIZE = 0x8764;
    public static final int GL_BUFFER_USAGE = 0x8765;
    public static final int GL_BUFFER_ACCESS = 0x88BB;
    public static final int GL_BUFFER_MAPPED = 0x88BC;
    public static final int GL_BUFFER_MAP_POINTER = 0x88BD;
    public static final int GL_SAMPLES_PASSED = 0x8914;
    public static final int GL_QUERY_COUNTER_BITS = 0x8864;
    public static final int GL_CURRENT_QUERY = 0x8865;
    public static final int GL_QUERY_RESULT = 0x8866;
    public static final int GL_QUERY_RESULT_AVAILABLE = 0x8867;

    private static final int TEXTURE_BUFFER = 0x8C2A;
    private static final int COPY_WRITE_BUFFER = 0x8F37;

    private static int pixelPack;
    private static int pixelUnpack;
    private static int copyWrite;
    private static int textureBuffer;

    public static final int GL_ARRAY_BUFFER = 0x8892;
    public static final int GL_ELEMENT_ARRAY_BUFFER = 0x8893;
    public static final int GL_STREAM_DRAW = 0x88E0;
    public static final int GL_STREAM_READ = 0x88E1;
    public static final int GL_STREAM_COPY = 0x88E2;
    public static final int GL_STATIC_DRAW = 0x88E4;
    public static final int GL_STATIC_READ = 0x88E5;
    public static final int GL_STATIC_COPY = 0x88E6;
    public static final int GL_DYNAMIC_DRAW = 0x88E8;
    public static final int GL_DYNAMIC_READ = 0x88E9;
    public static final int GL_DYNAMIC_COPY = 0x88EA;
    public static int glGenBuffers() {
        return GLState.get().createBuffer();
    }
    public static void glGenBuffers(IntBuffer buffers) {
        for (int i = buffers.position(); i < buffers.limit(); i++) {
            buffers.put(i, glGenBuffers());
        }
    }
    public static void glDeleteBuffers(int buffer) {
        if (buffer != 0) {
            unbind(buffer);
        }
        GLState.get().deleteBuffer(buffer);
    }

    private static void unbind(int buffer) {
        if (pixelPack == buffer) {
            pixelPack = 0;
        }
        if (pixelUnpack == buffer) {
            pixelUnpack = 0;
        }
        if (copyWrite == buffer) {
            copyWrite = 0;
        }
        if (textureBuffer == buffer) {
            glBindBuffer(TEXTURE_BUFFER, 0);
        }
    }

    public static void glDeleteBuffers(IntBuffer buffers) {
        for (int i = buffers.position(); i < buffers.limit(); i++) {
            glDeleteBuffers(buffers.get(i));
        }
    }
    public static void glBindBuffer(int target, int buffer) {
        if (tracked(target)) {
            GLState.get().bindBuffer(target(target, "glBindBuffer"), buffer);
            return;
        }
        if (target == GL21C.GL_PIXEL_PACK_BUFFER) {
            pixelPack = buffer;
        } else if (target == GL21C.GL_PIXEL_UNPACK_BUFFER) {
            pixelUnpack = buffer;
        } else if (target == COPY_WRITE_BUFFER) {
            copyWrite = buffer;
        } else if (target == TEXTURE_BUFFER) {
            textureBuffer = buffer;
            es().bindBuffer(COPY_WRITE_BUFFER, buffer == 0 ? copyWrite : buffer);
            return;
        }
        es().bindBuffer(target, buffer);
    }

    // webgl has no texture buffer target, so it shares the copy write one
    static int bound(int target) {
        if (target == TEXTURE_BUFFER) {
            es().bindBuffer(COPY_WRITE_BUFFER, textureBuffer);
            return COPY_WRITE_BUFFER;
        }
        if (target == COPY_WRITE_BUFFER && textureBuffer != 0) {
            es().bindBuffer(COPY_WRITE_BUFFER, copyWrite);
        }
        return target;
    }

    public static void glBufferData(int target, long size, int usage) {
        if (size < 0 || size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("buffer size out of range: " + size);
        }
        if (!tracked(target)) {
            es().bufferData(bound(target), size, usage);
            return;
        }
        GLState.get().device().bufferData(target(target, "glBufferData"), (int) size,
                usage(usage, "glBufferData"));
    }
    public static void glBufferData(int target, ByteBuffer data, int usage) {
        upload(target, data, usage);
    }
    public static void glBufferData(int target, ShortBuffer data, int usage) {
        upload(target, data, usage);
    }
    public static void glBufferData(int target, IntBuffer data, int usage) {
        upload(target, data, usage);
    }
    public static void glBufferData(int target, FloatBuffer data, int usage) {
        upload(target, data, usage);
    }
    public static void glBufferSubData(int target, long offset, ByteBuffer data) {
        replace(target, offset, data);
    }
    public static void glBufferSubData(int target, long offset, ShortBuffer data) {
        replace(target, offset, data);
    }
    public static void glBufferSubData(int target, long offset, IntBuffer data) {
        replace(target, offset, data);
    }
    public static void glBufferSubData(int target, long offset, FloatBuffer data) {
        replace(target, offset, data);
    }
    // gl uploads position..limit; the device wants flat bytes
    static void upload(int target, Buffer data, int usage) {
        byte[] bytes = Buffers.readRemaining(data);
        if (!tracked(target)) {
            es().bufferData(bound(target), bytes, usage);
            return;
        }
        GLState.get().device().bufferData(target(target, "glBufferData"), bytes, bytes.length,
                usage(usage, "glBufferData"));
    }
    static void replace(int target, long offset, Buffer data) {
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("buffer offset out of range: " + offset);
        }
        byte[] bytes = Buffers.readRemaining(data);
        if (!tracked(target)) {
            es().bufferSubData(bound(target), offset, bytes);
            return;
        }
        GLState.get().device().bufferSubData(target(target, "glBufferSubData"), (int) offset,
                bytes, bytes.length);
    }
    static boolean tracked(int target) {
        return target == GL_ARRAY_BUFFER || target == GL_ELEMENT_ARRAY_BUFFER;
    }

    static int pixelUnpackBuffer() {
        return pixelUnpack;
    }

    static boolean boundPixelPack() {
        return pixelPack != 0;
    }

    static BufferTarget target(int target, String call) {
        return switch (target) {
            case GL_ARRAY_BUFFER -> BufferTarget.ARRAY;
            case GL_ELEMENT_ARRAY_BUFFER -> BufferTarget.ELEMENT;
            default -> throw new UnsupportedOperationException(
                    call + " emulates GL_ARRAY_BUFFER and GL_ELEMENT_ARRAY_BUFFER only, got 0x"
                            + Integer.toHexString(target));
        };
    }
    static BufferUsage usage(int usage, String call) {
        return switch (usage) {
            case GL_STREAM_DRAW, GL_STREAM_READ, GL_STREAM_COPY -> BufferUsage.STREAM;
            case GL_STATIC_DRAW, GL_STATIC_READ, GL_STATIC_COPY -> BufferUsage.STATIC;
            case GL_DYNAMIC_DRAW, GL_DYNAMIC_READ, GL_DYNAMIC_COPY -> BufferUsage.DYNAMIC;
            default -> throw new IllegalArgumentException(
                    call + ": unknown usage 0x" + Integer.toHexString(usage));
        };
    }

    public static void glBufferData(int target, DoubleBuffer data, int usage) {
        glBufferData(target, GLViews.bytes(data), usage);
    }

    public static void glBufferData(int target, LongBuffer data, int usage) {
        glBufferData(target, GLViews.bytes(data), usage);
    }

    public static void glBufferSubData(int target, long offset, LongBuffer data) {
        glBufferSubData(target, offset, GLViews.bytes(data));
    }

    public static void glBufferSubData(int target, long offset, DoubleBuffer data) {
        glBufferSubData(target, offset, GLViews.bytes(data));
    }

    public static void glDeleteBuffers(int[] buffers) {
        glDeleteBuffers(GLViews.of(buffers));
    }

    public static void glGenBuffers(int[] buffers) {
        glGenBuffers(GLViews.of(buffers));
    }

    public static void glBufferData(int target, double[] data, int usage) {
        glBufferData(target, GLViews.of(data), usage);
    }

    public static void glBufferData(int target, float[] data, int usage) {
        glBufferData(target, GLViews.of(data), usage);
    }

    public static void glBufferData(int target, long[] data, int usage) {
        glBufferData(target, GLViews.of(data), usage);
    }

    public static void glBufferData(int target, short[] data, int usage) {
        glBufferData(target, GLViews.of(data), usage);
    }

    public static void glBufferData(int target, int[] data, int usage) {
        glBufferData(target, GLViews.of(data), usage);
    }

    public static void glBufferSubData(int target, long offset, short[] data) {
        glBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glBufferSubData(int target, long offset, double[] data) {
        glBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glBufferSubData(int target, long offset, float[] data) {
        glBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glBufferSubData(int target, long offset, long[] data) {
        glBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glBufferSubData(int target, long offset, int[] data) {
        glBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferSubData(int target, long offset, ByteBuffer data) {
        readBack(target, offset, data);
    }

    public static void glGetBufferSubData(int target, long offset, ShortBuffer data) {
        readBack(target, offset, data);
    }

    public static void glGetBufferSubData(int target, long offset, IntBuffer data) {
        readBack(target, offset, data);
    }

    public static void glGetBufferSubData(int target, long offset, FloatBuffer data) {
        readBack(target, offset, data);
    }

    public static void glGetBufferSubData(int target, long offset, LongBuffer data) {
        readBack(target, offset, data);
    }

    public static void glGetBufferSubData(int target, long offset, DoubleBuffer data) {
        readBack(target, offset, data);
    }

    static void readBack(int target, long offset, Buffer data) {
        byte[] read = new byte[data.remaining() * Buffers.elementSize(data)];
        es().getBufferSubData(bound(target), offset, read);
        Buffers.write(data, read);
    }

    public static ByteBuffer glMapBuffer(int target, int access) {
        return map(target, access);
    }

    public static ByteBuffer glMapBuffer(int target, int access, ByteBuffer old_buffer) {
        return map(target, access);
    }

    public static ByteBuffer glMapBuffer(int target, int access, long length,
                                         ByteBuffer old_buffer) {
        return map(target, access);
    }

    private static ByteBuffer map(int target, int access) {
        int bits = switch (access) {
            case GL_READ_ONLY -> 0x0001;
            case GL_WRITE_ONLY -> 0x0002;
            default -> 0x0003;
        };
        return MappedBuffers.map(es(), bound(target), 0,
                glGetBufferParameteri(target, GL_BUFFER_SIZE), bits);
    }

    public static boolean glUnmapBuffer(int target) {
        return MappedBuffers.unmap(es(), bound(target));
    }

    public static int glGetBufferParameteri(int target, int pname) {
        int held = bound(target);
        long mapped = MappedBuffers.parameter(held, pname);
        if (mapped >= 0) {
            return pname == GL_BUFFER_ACCESS ? access((int) mapped) : (int) mapped;
        }
        return (int) es().getBufferParameter(held, pname);
    }

    private static int access(int bits) {
        return switch (bits & 0x0003) {
            case 0x0001 -> GL_READ_ONLY;
            case 0x0002 -> GL_WRITE_ONLY;
            default -> GL_READ_WRITE;
        };
    }

    public static void glGetBufferParameteriv(int target, int pname, IntBuffer params) {
        params.put(params.position(), glGetBufferParameteri(target, pname));
    }

    public static void glGetBufferParameter(int target, int pname, IntBuffer params) {
        glGetBufferParameteriv(target, pname, params);
    }

    public static long glGetBufferPointer(int target, int pname) {
        ByteBuffer mapped = MappedBuffers.mapped(bound(target));
        return mapped == null ? 0 : Addresses.of(mapped);
    }

    public static int glGenQueries() {
        return es().createQuery();
    }

    public static void glGenQueries(IntBuffer ids) {
        for (int i = ids.position(); i < ids.limit(); i++) {
            ids.put(i, glGenQueries());
        }
    }

    public static void glDeleteQueries(int id) {
        EsWaits.forget(id);
        es().deleteQuery(id);
    }

    public static void glDeleteQueries(IntBuffer ids) {
        for (int i = ids.position(); i < ids.limit(); i++) {
            glDeleteQueries(ids.get(i));
        }
    }

    public static boolean glIsQuery(int id) {
        return es().isQuery(id);
    }

    public static void glBeginQuery(int target, int id) {
        es().beginQuery(target, id);
    }

    public static void glEndQuery(int target) {
        es().endQuery(target);
    }

    public static int glGetQueryi(int target, int pname) {
        return es().getQuery(target, pname);
    }

    public static void glGetQueryiv(int target, int pname, IntBuffer params) {
        params.put(params.position(), glGetQueryi(target, pname));
    }

    public static void glGetQuery(int target, int pname, IntBuffer params) {
        glGetQueryiv(target, pname, params);
    }

    public static int glGetQueryObjecti(int id, int pname) {
        return (int) EsWaits.queryResult(es(), id, pname);
    }

    public static void glGetQueryObjectiv(int id, int pname, IntBuffer params) {
        params.put(params.position(), glGetQueryObjecti(id, pname));
    }

    public static void glGetQueryObject(int id, int pname, IntBuffer params) {
        glGetQueryObjectiv(id, pname, params);
    }

    public static int glGetQueryObjectui(int id, int pname) {
        return glGetQueryObjecti(id, pname);
    }

    public static void glGetQueryObjectuiv(int id, int pname, IntBuffer params) {
        glGetQueryObjectiv(id, pname, params);
    }

    public static void glGetQueryObjectu(int id, int pname, IntBuffer params) {
        glGetQueryObjectiv(id, pname, params);
    }

    public static void glGetBufferSubData(int target, long offset, double[] data) {
        glGetBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferSubData(int target, long offset, float[] data) {
        glGetBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferSubData(int target, long offset, long[] data) {
        glGetBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferSubData(int target, long offset, int[] data) {
        glGetBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferSubData(int target, long offset, short[] data) {
        glGetBufferSubData(target, offset, GLViews.of(data));
    }

    public static void glGetBufferParameteriv(int target, int pname, int[] params) {
        glGetBufferParameteriv(target, pname, GLViews.of(params));
    }

    public static void glGenQueries(int[] ids) {
        glGenQueries(GLViews.of(ids));
    }

    public static void glDeleteQueries(int[] ids) {
        glDeleteQueries(GLViews.of(ids));
    }

    public static void glGetQueryiv(int target, int pname, int[] params) {
        glGetQueryiv(target, pname, GLViews.of(params));
    }

    public static void glGetQueryObjectiv(int id, int pname, int[] params) {
        glGetQueryObjectiv(id, pname, GLViews.of(params));
    }

    public static void glGetQueryObjectuiv(int id, int pname, int[] params) {
        glGetQueryObjectuiv(id, pname, GLViews.of(params));
    }

    public static void glGetQueryObjectiv(int id, int pname, long params) {
        Addresses.bytes(params, 4).order(ByteOrder.nativeOrder())
                .putInt(0, glGetQueryObjecti(id, pname));
    }

    public static void glGetQueryObjectuiv(int id, int pname, long params) {
        glGetQueryObjectiv(id, pname, params);
    }

    public static void glGetBufferPointerv(int target, int pname, PointerBuffer params) {
        params.put(params.position(), glGetBufferPointer(target, pname));
    }
}
