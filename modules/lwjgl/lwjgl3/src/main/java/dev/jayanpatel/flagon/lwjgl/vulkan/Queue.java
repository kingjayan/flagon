package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Allocation;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.BufferObject;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Fence;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

// the one vulkan queue: submissions in order, host memory sync, and readbacks
final class Queue {
    final Device device;
    private final List<Submission> inFlight = new ArrayList<>();
    private int submits;

    // work after a submission; its own type, as some steps pause the green thread
    interface Step {
        void run();
    }

    static final class Submission {
        boolean done;
        final List<Step> completions = new ArrayList<>();
    }

    Queue(Device device) {
        this.device = device;
    }

    Submission submit(List<CommandBuffer> buffers, Fence fence, List<Step> signals) {
        submits++;
        int commands = 0;
        for (CommandBuffer buffer : buffers) {
            commands += buffer.slots;
        }
        Submission submission = new Submission();
        Replay replay = new Replay(device, submission, commands);
        for (CommandBuffer buffer : buffers) {
            replay.run(buffer.commands);
        }
        replay.finish();
        submission.completions.addAll(signals);
        if (fence != null) {
            fence.signaled = false;
            fence.pending = submission;
            submission.completions.add(() -> {
                fence.signaled = true;
                fence.pending = null;
            });
        }
        inFlight.add(submission);
        device.gpu.whenDone(() -> submission.done = true);
        return submission;
    }

    // a fence or semaphore signal with no work behind it
    void signal(Fence fence, List<Step> signals) {
        submit(List.of(), fence, signals);
    }

    // runs the completions of finished submissions, oldest first
    void complete() {
        while (!inFlight.isEmpty() && inFlight.getFirst().done) {
            Submission submission = inFlight.removeFirst();
            for (Step completion : submission.completions) {
                completion.run();
            }
        }
    }

    void waitIdle() {
        if (!inFlight.isEmpty()) {
            device.gpu.waitIdle();
            for (Submission submission : inFlight) {
                submission.done = true;
            }
        }
        complete();
    }

    void waitFor(Submission submission) {
        if (submission != null && !submission.done) {
            device.gpu.waitIdle();
            for (Submission each : inFlight) {
                each.done = true;
            }
        }
        complete();
    }

    int submits() {
        return submits;
    }

    // sends what the host wrote into the part of a buffer the current submit uses
    void sync(BufferObject buffer, long offset, long size) {
        Allocation memory = buffer.memory;
        if (memory == null || !memory.coherent || !memory.hostWritten()
                || buffer.synced == submits) {
            return;
        }
        long end = size < 0 ? buffer.size : Math.min(buffer.size, offset + size);
        if (offset == 0 && end == buffer.size) {
            buffer.synced = submits;
        }
        int page = (int) ((buffer.offset + offset) / Allocation.PAGE);
        long last = Math.min(memory.size, buffer.offset + end);
        int start = -1;
        for (; (long) page * Allocation.PAGE < last; page++) {
            boolean changed = memory.changed(page, submits);
            if (changed && start < 0) {
                start = page * Allocation.PAGE;
            } else if (!changed && start >= 0) {
                send(memory, start, page * Allocation.PAGE);
                start = -1;
            }
        }
        if (start >= 0) {
            send(memory, start, (int) Math.min(memory.size, (long) page * Allocation.PAGE));
        }
    }

    // a flushed range; coherent memory is synced by the submits that use it
    void flush(Allocation memory, long offset, long size) {
        if (memory.host && !memory.coherent) {
            send(memory, (int) offset,
                    (int) (size == -1 ? memory.size : Math.min(memory.size, offset + size)));
        }
    }

    private void send(Allocation memory, int start, int end) {
        for (BufferObject buffer : memory.buffers) {
            send(buffer, start, end);
        }
    }

    private void send(BufferObject buffer, long start, long end) {
        long from = Math.max(start, buffer.offset);
        long to = Math.min(end, buffer.offset + buffer.size);
        if (from >= to) {
            return;
        }
        long local = (from - buffer.offset) & ~3L;
        int length = (int) (Math.min(buffer.gpuSize(), (to - buffer.offset + 3) & ~3L) - local);
        int at = (int) (buffer.offset + local);
        ByteBuffer source = buffer.memory.view.duplicate();
        if (at + length > source.capacity()) {
            source = ByteBuffer.allocate(length).put(source.position(at)).clear();
        } else {
            source.position(at).limit(at + length);
        }
        device.gpu.writeBuffer(buffer.gpu(), local, source);
    }

    // the whole of a buffer's memory, when it is first bound
    void upload(BufferObject buffer) {
        if (buffer.memory.hostWritten()) {
            send(buffer, buffer.offset, Math.min(buffer.memory.size, buffer.offset + buffer.size));
        }
    }
}
