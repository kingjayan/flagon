package org.lwjgl.opengl;

import org.lwjgl.PointerBuffer;
import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import dev.jayanpatel.flagon.lwjgl.internal.EsWaits;
import dev.jayanpatel.flagon.lwjgl.internal.MappedBuffers;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

public class GL32C extends GL31 {
    protected GL32C() {
    }

    public static final int GL_MAX_VERTEX_OUTPUT_COMPONENTS = 0x9122;
    public static final int GL_MAX_GEOMETRY_INPUT_COMPONENTS = 0x9123;
    public static final int GL_MAX_GEOMETRY_OUTPUT_COMPONENTS = 0x9124;
    public static final int GL_MAX_FRAGMENT_INPUT_COMPONENTS = 0x9125;
    public static final int GL_FIRST_VERTEX_CONVENTION = 0x8E4D;
    public static final int GL_LAST_VERTEX_CONVENTION = 0x8E4E;
    public static final int GL_PROVOKING_VERTEX = 0x8E4F;
    public static final int GL_QUADS_FOLLOW_PROVOKING_VERTEX_CONVENTION = 0x8E4C;
    public static final int GL_TEXTURE_CUBE_MAP_SEAMLESS = 0x884F;
    public static final int GL_SAMPLE_POSITION = 0x8E50;
    public static final int GL_SAMPLE_MASK = 0x8E51;
    public static final int GL_SAMPLE_MASK_VALUE = 0x8E52;
    public static final int GL_PROXY_TEXTURE_2D_MULTISAMPLE = 0x9101;
    public static final int GL_TEXTURE_2D_MULTISAMPLE_ARRAY = 0x9102;
    public static final int GL_PROXY_TEXTURE_2D_MULTISAMPLE_ARRAY = 0x9103;
    public static final int GL_MAX_COLOR_TEXTURE_SAMPLES = 0x910E;
    public static final int GL_MAX_DEPTH_TEXTURE_SAMPLES = 0x910F;
    public static final int GL_MAX_INTEGER_SAMPLES = 0x9110;
    public static final int GL_TEXTURE_BINDING_2D_MULTISAMPLE = 0x9104;
    public static final int GL_TEXTURE_BINDING_2D_MULTISAMPLE_ARRAY = 0x9105;
    public static final int GL_TEXTURE_SAMPLES = 0x9106;
    public static final int GL_TEXTURE_FIXED_SAMPLE_LOCATIONS = 0x9107;
    public static final int GL_SAMPLER_2D_MULTISAMPLE = 0x9108;
    public static final int GL_INT_SAMPLER_2D_MULTISAMPLE = 0x9109;
    public static final int GL_UNSIGNED_INT_SAMPLER_2D_MULTISAMPLE = 0x910A;
    public static final int GL_SAMPLER_2D_MULTISAMPLE_ARRAY = 0x910B;
    public static final int GL_INT_SAMPLER_2D_MULTISAMPLE_ARRAY = 0x910C;
    public static final int GL_UNSIGNED_INT_SAMPLER_2D_MULTISAMPLE_ARRAY = 0x910D;
    public static final int GL_GEOMETRY_SHADER = 0x8DD9;
    public static final int GL_GEOMETRY_VERTICES_OUT = 0x8DDA;
    public static final int GL_GEOMETRY_INPUT_TYPE = 0x8DDB;
    public static final int GL_GEOMETRY_OUTPUT_TYPE = 0x8DDC;
    public static final int GL_MAX_GEOMETRY_TEXTURE_IMAGE_UNITS = 0x8C29;
    public static final int GL_MAX_GEOMETRY_UNIFORM_COMPONENTS = 0x8DDF;
    public static final int GL_MAX_GEOMETRY_OUTPUT_VERTICES = 0x8DE0;
    public static final int GL_MAX_GEOMETRY_TOTAL_OUTPUT_COMPONENTS = 0x8DE1;
    public static final int GL_LINES_ADJACENCY = 0xA;
    public static final int GL_LINE_STRIP_ADJACENCY = 0xB;
    public static final int GL_TRIANGLES_ADJACENCY = 0xC;
    public static final int GL_TRIANGLE_STRIP_ADJACENCY = 0xD;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = 0x8DA8;
    public static final int GL_FRAMEBUFFER_ATTACHMENT_LAYERED = 0x8DA7;
    public static final int GL_PROGRAM_POINT_SIZE = 0x8642;
    public static final int GL_MAX_SERVER_WAIT_TIMEOUT = 0x9111;
    public static final int GL_OBJECT_TYPE = 0x9112;
    public static final int GL_SYNC_CONDITION = 0x9113;
    public static final int GL_SYNC_STATUS = 0x9114;
    public static final int GL_SYNC_FLAGS = 0x9115;
    public static final int GL_SYNC_FENCE = 0x9116;
    public static final int GL_UNSIGNALED = 0x9118;
    public static final int GL_SIGNALED = 0x9119;
    public static final int GL_SYNC_FLUSH_COMMANDS_BIT = 0x1;
    public static final long GL_TIMEOUT_IGNORED = -1L;

    public static final int GL_CONTEXT_PROFILE_MASK = 0x9126;
    public static final int GL_DEPTH_CLAMP = 0x864F;
    public static final int GL_MAX_SAMPLE_MASK_WORDS = 0x8E59;
    public static final int GL_TEXTURE_2D_MULTISAMPLE = 0x9100;
    public static final int GL_SYNC_GPU_COMMANDS_COMPLETE = 0x9117;
    public static final int GL_ALREADY_SIGNALED = 0x911A;
    public static final int GL_TIMEOUT_EXPIRED = 0x911B;
    public static final int GL_CONDITION_SATISFIED = 0x911C;
    public static final int GL_WAIT_FAILED = 0x911D;

    public static void glDrawElementsBaseVertex(int mode, int count, int type, long offset,
                                                int baseVertex) {
        drawElements("glDrawElementsBaseVertex", mode, count, type, offset, 1, baseVertex);
    }
    public static void glDrawRangeElementsBaseVertex(int mode, int start, int end, int count,
                                                     int type, long offset, int baseVertex) {
        glDrawElementsBaseVertex(mode, count, type, offset, baseVertex);
    }
    public static void glDrawElementsInstancedBaseVertex(int mode, int count, int type, long offset,
                                                         int instances, int baseVertex) {
        drawElements("glDrawElementsInstancedBaseVertex", mode, count, type, offset, instances,
                baseVertex);
    }

    public static void glMultiDrawElementsBaseVertex(int mode, IntBuffer count, int type,
                                                     PointerBuffer indices, IntBuffer basevertex) {
        for (int draw = 0; draw < count.remaining(); draw++) {
            glDrawElementsBaseVertex(mode, count.get(count.position() + draw), type,
                    indices.get(indices.position() + draw),
                    basevertex.get(basevertex.position() + draw));
        }
    }

    public static void glMultiDrawElementsBaseVertex(int mode, int[] count, int type,
                                                     PointerBuffer indices, int[] basevertex) {
        glMultiDrawElementsBaseVertex(mode, GLViews.of(count), type, indices,
                GLViews.of(basevertex));
    }

    public static void nglMultiDrawElementsBaseVertex(int mode, long count, int type,
                                                      long indices, int drawcount,
                                                      long basevertex) {
        glMultiDrawElementsBaseVertex(mode, ints(count, drawcount), type,
                PointerBuffer.create(Addresses.bytes(indices, drawcount * Long.BYTES)
                        .order(ByteOrder.nativeOrder())),
                ints(basevertex, drawcount));
    }

    private static IntBuffer ints(long address, int count) {
        return Addresses.bytes(address, count * Integer.BYTES).order(ByteOrder.nativeOrder())
                .asIntBuffer();
    }

    public static void glDrawElementsBaseVertex(int mode, int type, ByteBuffer indices,
                                                int basevertex) {
        drawIndices(mode, type, indices, basevertex, -1);
    }

    public static void glDrawElementsBaseVertex(int mode, ByteBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_BYTE, indices, basevertex, -1);
    }

    public static void glDrawElementsBaseVertex(int mode, ShortBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_SHORT, indices, basevertex, -1);
    }

    public static void glDrawElementsBaseVertex(int mode, IntBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_INT, indices, basevertex, -1);
    }

    public static void glDrawRangeElementsBaseVertex(int mode, int start, int end, int type,
                                                     ByteBuffer indices, int basevertex) {
        drawIndices(mode, type, indices, basevertex, -1);
    }

    public static void glDrawRangeElementsBaseVertex(int mode, int start, int end,
                                                     ByteBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_BYTE, indices, basevertex, -1);
    }

    public static void glDrawRangeElementsBaseVertex(int mode, int start, int end,
                                                     ShortBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_SHORT, indices, basevertex, -1);
    }

    public static void glDrawRangeElementsBaseVertex(int mode, int start, int end,
                                                     IntBuffer indices, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_INT, indices, basevertex, -1);
    }

    public static void glDrawElementsInstancedBaseVertex(int mode, int type, ByteBuffer indices,
                                                         int primcount, int basevertex) {
        drawIndices(mode, type, indices, basevertex, primcount);
    }

    public static void glDrawElementsInstancedBaseVertex(int mode, ByteBuffer indices,
                                                         int primcount, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_BYTE, indices, basevertex, primcount);
    }

    public static void glDrawElementsInstancedBaseVertex(int mode, ShortBuffer indices,
                                                         int primcount, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_SHORT, indices, basevertex, primcount);
    }

    public static void glDrawElementsInstancedBaseVertex(int mode, IntBuffer indices,
                                                         int primcount, int basevertex) {
        drawIndices(mode, GL_UNSIGNED_INT, indices, basevertex, primcount);
    }

    public static long glFenceSync(int condition, int flags) {
        return es().fenceSync(condition, flags);
    }

    public static boolean glIsSync(long sync) {
        return es().isSync((int) sync);
    }

    public static void glDeleteSync(long sync) {
        es().deleteSync((int) sync);
    }

    public static int glClientWaitSync(long sync, int flags, long timeout) {
        return EsWaits.clientWaitSync(es(), (int) sync, flags, timeout);
    }

    public static void glWaitSync(long sync, int flags, long timeout) {
        es().waitSync((int) sync, flags, timeout);
    }

    public static int glGetSynci(long sync, int pname, IntBuffer length) {
        if (length != null) {
            length.put(length.position(), 1);
        }
        return es().getSyncParameter((int) sync, pname);
    }

    public static void glGetSynciv(long sync, int pname, IntBuffer length, IntBuffer values) {
        values.put(values.position(), glGetSynci(sync, pname, length));
    }

    public static long glGetInteger64(int pname) {
        return (long) es().getParameter(pname)[0];
    }

    public static void glGetInteger64v(int pname, LongBuffer data) {
        double[] values = es().getParameter(pname);
        for (int i = 0; i < values.length && i < data.remaining(); i++) {
            data.put(data.position() + i, (long) values[i]);
        }
    }

    public static long glGetInteger64i(int target, int index) {
        return es().getIndexedParameter(target, index);
    }

    public static void glGetInteger64i_v(int target, int index, LongBuffer data) {
        data.put(data.position(), glGetInteger64i(target, index));
    }

    public static long glGetBufferParameteri64(int target, int pname) {
        int held = bound(target);
        long mapped = MappedBuffers.parameter(held, pname);
        return mapped >= 0 ? mapped : es().getBufferParameter(held, pname);
    }

    public static void glGetBufferParameteri64v(int target, int pname, LongBuffer params) {
        params.put(params.position(), glGetBufferParameteri64(target, pname));
    }

    public static void glGetBufferParameteri64v(int target, int pname, long[] params) {
        glGetBufferParameteri64v(target, pname, GLViews.of(params));
    }

    public static void glGetInteger64v(int pname, long[] params) {
        glGetInteger64v(pname, GLViews.of(params));
    }

    public static void glGetInteger64i_v(int pname, int index, long[] params) {
        glGetInteger64i_v(pname, index, GLViews.of(params));
    }

    public static void glGetSynciv(long sync, int pname, int[] length, int[] values) {
        glGetSynciv(sync, pname, GLViews.of(length), GLViews.of(values));
    }
}
