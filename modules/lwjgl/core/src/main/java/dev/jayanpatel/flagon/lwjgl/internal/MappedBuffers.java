package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.EsContext;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

/**
 * gl's mapped buffer ranges over webgl, which cannot map: a mapping is a copy that goes back to
 * the buffer at flush or unmap. mappings are kept by target, as gl unmaps by target.
 */
public final class MappedBuffers {

    private static final int MAP_READ_BIT = 0x0001;
    private static final int MAP_WRITE_BIT = 0x0002;
    private static final int MAP_FLUSH_EXPLICIT_BIT = 0x0010;

    private record Mapping(ByteBuffer data, long offset, int access) {
    }

    private static final Map<Integer, Mapping> MAPPINGS = new HashMap<>();

    private MappedBuffers() {
    }

    public static ByteBuffer map(EsContext context, int target, long offset, long length,
                                 int access) {
        ByteBuffer data = ByteBuffer.allocateDirect((int) length).order(ByteOrder.nativeOrder());
        if ((access & MAP_READ_BIT) != 0) {
            byte[] read = new byte[(int) length];
            context.getBufferSubData(target, offset, read);
            data.put(read).clear();
        }
        MAPPINGS.put(target, new Mapping(data, offset, access));
        return data;
    }

    public static ByteBuffer mapped(int target) {
        Mapping mapping = MAPPINGS.get(target);
        return mapping == null ? null : mapping.data();
    }

    public static void flush(EsContext context, int target, long offset, long length) {
        Mapping mapping = MAPPINGS.get(target);
        if (mapping != null) {
            upload(context, target, mapping, (int) offset, (int) length);
        }
    }

    public static boolean unmap(EsContext context, int target) {
        Mapping mapping = MAPPINGS.remove(target);
        if (mapping == null) {
            return false;
        }
        if ((mapping.access() & MAP_WRITE_BIT) != 0
                && (mapping.access() & MAP_FLUSH_EXPLICIT_BIT) == 0) {
            upload(context, target, mapping, 0, mapping.data().capacity());
        }
        return true;
    }

    private static void upload(EsContext context, int target, Mapping mapping, int from,
                               int length) {
        byte[] bytes = new byte[length];
        mapping.data().duplicate().clear().position(from).get(bytes);
        context.bufferSubData(target, mapping.offset() + from, bytes);
    }

    /** a buffer parameter the mapping answers, or -1 for one the buffer answers */
    public static long parameter(int target, int name) {
        Mapping mapping = MAPPINGS.get(target);
        return switch (name) {
            case 0x88BC -> mapping == null ? 0 : 1;
            case 0x88BB, 0x911F -> mapping == null ? 0 : mapping.access();
            case 0x9120 -> mapping == null ? 0 : mapping.data().capacity();
            case 0x9121 -> mapping == null ? 0 : mapping.offset();
            default -> -1;
        };
    }
}
