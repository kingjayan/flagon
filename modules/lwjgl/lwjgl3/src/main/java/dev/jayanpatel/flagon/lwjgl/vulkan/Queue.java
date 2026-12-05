package dev.jayanpatel.flagon.lwjgl.vulkan;

import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Allocation;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.BufferObject;
import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Fence;
import java.util.ArrayList;
import java.util.List;

// the one vulkan queue: submissions in order, host memory sync, and readbacks
final class Queue {
    private static final int PAGE = 4096;

    final Device device;
    private final List<Submission> inFlight = new ArrayList<>();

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
        upload();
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

    // sends what the host wrote into mapped memory since the last submit
    void upload() {
        for (Allocation memory : device.hostMemory) {
            if (memory.buffers.isEmpty() || !memory.mapped && !memory.touched) {
                continue;
            }
            memory.touched = false;
            int size = memory.bytes.length;
            int start = -1;
            for (int page = 0; page < size; page += PAGE) {
                int end = Math.min(size, page + PAGE);
                boolean changed = !java.util.Arrays.equals(memory.bytes, page, end,
                        memory.uploaded, page, end);
                if (changed && start < 0) {
                    start = page;
                }
                if (!changed && start >= 0) {
                    send(memory, start, page);
                    start = -1;
                }
            }
            if (start >= 0) {
                send(memory, start, size);
            }
        }
    }

    private void send(Allocation memory, int start, int end) {
        System.arraycopy(memory.bytes, start, memory.uploaded, start, end - start);
        for (BufferObject buffer : memory.buffers) {
            long from = Math.max(start, buffer.offset);
            long to = Math.min(end, buffer.offset + buffer.size);
            if (from >= to) {
                continue;
            }
            long local = (from - buffer.offset) & ~3L;
            long localEnd = Math.min(buffer.gpuSize(), (to - buffer.offset + 3) & ~3L);
            int length = (int) (localEnd - local);
            byte[] source = memory.bytes;
            int at = (int) (buffer.offset + local);
            if (at + length > source.length) {
                byte[] padded = new byte[length];
                System.arraycopy(source, at, padded, 0, source.length - at);
                device.gpu.writeBuffer(buffer.gpu(), local, padded, 0, length);
            } else {
                device.gpu.writeBuffer(buffer.gpu(), local, source, at, length);
            }
        }
    }

    // the whole of a buffer's memory, when it is first bound
    void upload(BufferObject buffer) {
        Allocation memory = buffer.memory;
        if (memory == null || !memory.host) {
            return;
        }
        int start = (int) buffer.offset;
        int end = (int) Math.min(memory.size, buffer.offset + buffer.size);
        send(memory, start, end);
    }
}
