package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.browser.js.JsArrays;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import org.teavm.jso.JSObject;

// one command encoder at a time, the render or compute pass open in it, and an upload arena
// for uniforms and staged writes that reaches the gpu just before the encoder is submitted
final class Commands {
    static final int ALIGNMENT = 256;
    private static final int ARENA_START = 1 << 20;
    private static final int KEPT_READBACKS = 2;

    final JSObject device;
    final JSObject queue;
    private JSObject encoder;
    // the open render pass and what it draws into
    JSObject pass;
    Object passTarget;
    JSObject compute;
    // runs before an open render pass ends, so queries inside it can close
    Task passEnding;
    // bumped on every submit; resources remember the epoch that last used them
    int epoch = 1;
    private ByteBuffer arena = ByteBuffer.allocateDirect(ARENA_START);
    private int arenaUsed;
    private JSObject arenaBuffer;
    // bumped when the arena buffer is replaced, so cached bind groups go stale
    int arenaGeneration;
    private final ArrayList<JSObject> doomed = new ArrayList<>();
    private final ArrayList<Task> beforeSubmit = new ArrayList<>();
    private final ArrayList<Task> afterSubmit = new ArrayList<>();
    // unmapped MAP_READ buffers by power-of-two size
    private final HashMap<Integer, ArrayList<JSObject>> readbacks = new HashMap<>();

    // not Runnable, whose pausing implementations would make every caller async
    interface Task {
        void run();
    }

    Commands(JSObject device) {
        this.device = device;
        this.queue = Gpu.queue(device);
        arenaBuffer = createArena(arena.capacity());
    }

    private JSObject createArena(int size) {
        return Gpu.createBuffer(device, size, Gpu.BUFFER_UNIFORM | Gpu.BUFFER_STORAGE
                | Gpu.BUFFER_COPY_SRC | Gpu.BUFFER_COPY_DST);
    }

    JSObject encoder() {
        if (encoder == null) {
            encoder = Gpu.createEncoder(device);
        }
        return encoder;
    }

    boolean pending() {
        return encoder != null;
    }

    JSObject arena() {
        return arenaBuffer;
    }

    int arenaSize() {
        return arena.capacity();
    }

    // ends any open pass so copies can be recorded
    void endPass() {
        if (pass != null) {
            if (passEnding != null) {
                passEnding.run();
            }
            Gpu.end(pass);
            pass = null;
            passTarget = null;
        }
        if (compute != null) {
            Gpu.end(compute);
            compute = null;
        }
    }

    // makes room for allocations of this many bytes without a flush in between
    void reserve(int bytes) {
        if (aligned(arenaUsed) + bytes > arena.capacity()) {
            if (encoder != null || arenaUsed > 0) {
                flush();
            }
            if (bytes > arena.capacity()) {
                grow(bytes);
            }
        }
    }

    // room in the arena, aligned; the caller fills arena bytes before the next submit
    int allocate(int size) {
        reserve(size + ALIGNMENT);
        int at = aligned(arenaUsed);
        arenaUsed = at + size;
        return at;
    }

    private static int aligned(int offset) {
        return (offset + ALIGNMENT - 1) / ALIGNMENT * ALIGNMENT;
    }

    private void grow(int needed) {
        int size = arena.capacity();
        while (size < needed) {
            size *= 2;
        }
        arena = ByteBuffer.allocateDirect(size);
        doomed.add(arenaBuffer);
        arenaBuffer = createArena(size);
        arenaGeneration++;
    }

    int stage(byte[] data) {
        int at = allocate(Math.max(4, (data.length + 3) & ~3));
        arena.position(at).put(data);
        return at;
    }

    int stage(ByteBuffer data) {
        int at = allocate(Math.max(4, (data.remaining() + 3) & ~3));
        arena.position(at).put(data.duplicate());
        return at;
    }

    // tightly packed rows, spread to the row pitch a texture copy needs
    int stageRows(ByteBuffer data, int bytesPerRow, int pitch, int rows) {
        int at = allocate(pitch * rows);
        ByteBuffer source = data.duplicate();
        for (int row = 0; row < rows; row++) {
            int from = data.position() + row * bytesPerRow;
            source.limit(from + bytesPerRow).position(from);
            arena.position(at + row * pitch).put(source);
        }
        return at;
    }

    JSObject takeReadback(long size) {
        int bits = readbackBits(size);
        ArrayList<JSObject> free = readbacks.get(bits);
        if (free != null && !free.isEmpty()) {
            return free.remove(free.size() - 1);
        }
        return Gpu.createBuffer(device, 1L << bits, Gpu.BUFFER_MAP_READ | Gpu.BUFFER_COPY_DST);
    }

    // size is what takeReadback was asked for
    void giveReadback(JSObject buffer, long size) {
        ArrayList<JSObject> free = readbacks.computeIfAbsent(readbackBits(size),
                bits -> new ArrayList<>());
        if (free.size() < KEPT_READBACKS) {
            free.add(buffer);
        } else {
            Gpu.destroy(buffer);
        }
    }

    private static int readbackBits(long size) {
        return Math.max(8, 64 - Long.numberOfLeadingZeros(size - 1));
    }

    void destroyLater(JSObject object) {
        if (object != null) {
            doomed.add(object);
        }
    }

    void beforeSubmit(Task task) {
        beforeSubmit.add(task);
    }

    void afterSubmit(Task task) {
        afterSubmit.add(task);
    }

    void flush() {
        endPass();
        if (!beforeSubmit.isEmpty()) {
            ArrayList<Task> tasks = new ArrayList<>(beforeSubmit);
            beforeSubmit.clear();
            for (int i = 0; i < tasks.size(); i++) {
                tasks.get(i).run();
            }
            endPass();
        }
        if (arenaUsed > 0) {
            Gpu.writeBuffer(queue, arenaBuffer, 0, JsArrays.bytes(arena.position(0)), 0,
                    (arenaUsed + 3) & ~3);
            arenaUsed = 0;
        }
        if (encoder != null) {
            Gpu.submit(queue, encoder);
            encoder = null;
        }
        epoch++;
        for (int i = 0; i < doomed.size(); i++) {
            Gpu.destroy(doomed.get(i));
        }
        doomed.clear();
        if (!afterSubmit.isEmpty()) {
            ArrayList<Task> tasks = new ArrayList<>(afterSubmit);
            afterSubmit.clear();
            for (int i = 0; i < tasks.size(); i++) {
                tasks.get(i).run();
            }
        }
    }
}
