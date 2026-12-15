package dev.jayanpatel.flagon.lwjgl.internal;

import dev.jayanpatel.flagon.platform.graphics.EsContext;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

public final class MappedBuffers {
    private static final int MAP_READ_BIT = 0x0001;
    private static final int MAP_WRITE_BIT = 0x0002;
    private static final int MAP_FLUSH_EXPLICIT_BIT = 0x0010;

    // unmapped staging buffers kept for reuse, by power-of-two size
    private static final int POOLED_BYTES = 64 << 20;

    private record Mapping(ByteBuffer data, ByteBuffer root, long offset, int access) {
    }

    private static final Map<Integer, Mapping> MAPPINGS = new HashMap<>();
    private static final Map<Integer, ArrayDeque<ByteBuffer>> POOL = new HashMap<>();
    private static int pooled;

    private MappedBuffers() {
    }

    public static ByteBuffer map(EsContext context, int target, long offset, long length,
                                 int access) {
        ByteBuffer root = take((int) length);
        ByteBuffer data = Addresses.slice(root, 0, (int) length).order(ByteOrder.nativeOrder());
        if ((access & MAP_READ_BIT) != 0) {
            byte[] read = new byte[(int) length];
            context.getBufferSubData(target, offset, read);
            data.put(read).clear();
        }
        MAPPINGS.put(target, new Mapping(data, root, offset, access));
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
        give(mapping.root());
        return true;
    }

    private static ByteBuffer take(int length) {
        if (length > 1 << 30) {
            return ByteBuffer.allocateDirect(length);
        }
        int size = Integer.highestOneBit(Math.max(length, 64) - 1) << 1;
        ArrayDeque<ByteBuffer> free = POOL.get(size);
        ByteBuffer root = free == null ? null : free.poll();
        if (root == null) {
            return ByteBuffer.allocateDirect(size);
        }
        pooled -= size;
        return root;
    }

    private static void give(ByteBuffer root) {
        int size = root.capacity();
        if (pooled + size <= POOLED_BYTES) {
            POOL.computeIfAbsent(size, key -> new ArrayDeque<>()).push(root);
            pooled += size;
        }
    }

    private static void upload(EsContext context, int target, Mapping mapping, int from,
                               int length) {
        context.bufferSubData(target, mapping.offset() + from,
                mapping.data().duplicate().clear().position(from).limit(from + length));
    }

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
