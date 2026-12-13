package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class Lwjgl3DemoProgram implements Program {
    @Override
    public String id() {
        return "lwjgl3";
    }

    @Override
    public String description() {
        return "runs the lwjgl 3 memory model";
    }

    @Override
    public void run(String[] arguments) {
        ConsoleSink console = Platforms.get().console();
        addresses(console);
        frees(console);
        stack(console);
    }

    private void addresses(ConsoleSink console) {
        ByteBuffer buffer = MemoryUtil.memAlloc(8);
        buffer.put(3, (byte) 42);
        long address = MemoryUtil.memAddress(buffer);

        console.info("lwjgl3: address reads back " + MemoryUtil.memByteBuffer(address, 8).get(3));
        console.info("lwjgl3: address plus four reads back "
                + MemoryUtil.memByteBuffer(address + 4, 4).get(0));
        console.info("lwjgl3: nothing has address " + MemoryUtil.memAddressSafe((ByteBuffer) null));

        try {
            MemoryUtil.memByteBuffer(0x7FFF_0000_0000L, 4);
            console.info("lwjgl3: an invented address was followed");
        } catch (IllegalArgumentException refused) {
            console.info("lwjgl3: an invented address is refused");
        }

        console.info("lwjgl3: text round trips as "
                + MemoryUtil.memUTF8(MemoryUtil.memAddress(MemoryUtil.memUTF8("flagon"))));
    }

    private void frees(ConsoleSink console) {
        long[] used = new long[3];
        for (int at = 0; at < used.length; at++) {
            ByteBuffer buffer = MemoryUtil.memAlloc(1 << 16);
            used[at] = MemoryUtil.memAddress(buffer);
            MemoryUtil.memFree(buffer);
            MemoryUtil.memFree(buffer);
        }

        IntBuffer second = MemoryUtil.memAllocInt(1 << 14);
        ByteBuffer third = MemoryUtil.memAlloc(1 << 16);
        console.info("lwjgl3: freed memory is used again "
                + (used[1] == used[2]));
        console.info("lwjgl3: freeing twice frees once "
                + (MemoryUtil.memAddress(second) != MemoryUtil.memAddress(third)));

        MemoryUtil.memPutInt(MemoryUtil.memAddress(second, 5), 0x01020304);
        MemoryUtil.memCopy(MemoryUtil.memAddress(second), MemoryUtil.memAddress(third), 64);
        MemoryUtil.memSet(MemoryUtil.memAddress(third) + 22, 9, 1);
        console.info("lwjgl3: copied " + Integer.toHexString(second.get(5)) + " and wrote "
                + Integer.toHexString(MemoryUtil.memGetInt(MemoryUtil.memAddress(third) + 20)));
        MemoryUtil.memFree(second);
        MemoryUtil.memFree(third);
    }

    private void stack(ConsoleSink console) {
        MemoryStack shared = MemoryStack.stackGet();
        int before = shared.getPointer();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            width.put(0, 854);
            height.put(0, 480);

            PointerBuffer pointers = stack.pointers(MemoryUtil.memAddress(width));
            console.info("lwjgl3: the stack holds " + width.get(0) + "x" + height.get(0)
                    + ", reached again as " + pointers.getByteBuffer(0, 4).asIntBuffer().get(0));
        }

        console.info("lwjgl3: the frame gave back " + (shared.getPointer() == before
                ? "every byte" : "some of its bytes"));
    }
}
