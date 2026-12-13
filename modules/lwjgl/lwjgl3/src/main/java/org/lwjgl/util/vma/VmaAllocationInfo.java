package org.lwjgl.util.vma;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Struct;

public class VmaAllocationInfo extends Struct<VmaAllocationInfo> {
    public static final int SIZEOF = 56;
    public static final int MEMORYTYPE = 0;
    public static final int DEVICEMEMORY = 8;
    public static final int OFFSET = 16;
    public static final int SIZE = 24;
    public static final int PMAPPEDDATA = 32;
    public static final int PUSERDATA = 40;
    public static final int PNAME = 48;

    public VmaAllocationInfo(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static VmaAllocationInfo malloc() {
        return new VmaAllocationInfo(MemoryUtil.memCalloc(SIZEOF));
    }

    public static VmaAllocationInfo calloc() {
        return malloc();
    }

    public static VmaAllocationInfo create() {
        return new VmaAllocationInfo(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static VmaAllocationInfo malloc(MemoryStack stack) {
        return new VmaAllocationInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocationInfo calloc(MemoryStack stack) {
        return new VmaAllocationInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocationInfo create(long address) {
        return new VmaAllocationInfo(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int memoryType() {
        return container.getInt(MEMORYTYPE);
    }

    public long deviceMemory() {
        return container.getLong(DEVICEMEMORY);
    }

    public long offset() {
        return container.getLong(OFFSET);
    }

    public long size() {
        return container.getLong(SIZE);
    }

    public long pMappedData() {
        return container.getLong(PMAPPEDDATA);
    }

    public long pUserData() {
        return container.getLong(PUSERDATA);
    }

    public String pNameString() {
        return MemoryUtil.memUTF8Safe(container.getLong(PNAME));
    }

    void fill(int memoryType, long deviceMemory, long size, long mapped, long userData) {
        container.putInt(MEMORYTYPE, memoryType);
        container.putLong(DEVICEMEMORY, deviceMemory);
        container.putLong(OFFSET, 0);
        container.putLong(SIZE, size);
        container.putLong(PMAPPEDDATA, mapped);
        container.putLong(PUSERDATA, userData);
    }
}
