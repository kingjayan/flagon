package org.lwjgl.util.vma;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Struct;

public class VmaAllocationCreateInfo extends Struct<VmaAllocationCreateInfo> {
    public static final int SIZEOF = 56;
    public static final int FLAGS = 0;
    public static final int USAGE = 4;
    public static final int REQUIREDFLAGS = 8;
    public static final int PREFERREDFLAGS = 12;
    public static final int MEMORYTYPEBITS = 16;
    public static final int POOL = 24;
    public static final int PUSERDATA = 32;
    public static final int PRIORITY = 40;
    public static final int MINALIGNMENT = 48;

    public VmaAllocationCreateInfo(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static VmaAllocationCreateInfo malloc() {
        return new VmaAllocationCreateInfo(MemoryUtil.memCalloc(SIZEOF));
    }

    public static VmaAllocationCreateInfo calloc() {
        return malloc();
    }

    public static VmaAllocationCreateInfo create() {
        return new VmaAllocationCreateInfo(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static VmaAllocationCreateInfo malloc(MemoryStack stack) {
        return new VmaAllocationCreateInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocationCreateInfo calloc(MemoryStack stack) {
        return new VmaAllocationCreateInfo(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static VmaAllocationCreateInfo create(long address) {
        return new VmaAllocationCreateInfo(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public int flags() {
        return container.getInt(FLAGS);
    }

    public VmaAllocationCreateInfo flags(int value) {
        container.putInt(FLAGS, value);
        return this;
    }

    public int usage() {
        return container.getInt(USAGE);
    }

    public VmaAllocationCreateInfo usage(int value) {
        container.putInt(USAGE, value);
        return this;
    }

    public int requiredFlags() {
        return container.getInt(REQUIREDFLAGS);
    }

    public VmaAllocationCreateInfo requiredFlags(int value) {
        container.putInt(REQUIREDFLAGS, value);
        return this;
    }

    public int preferredFlags() {
        return container.getInt(PREFERREDFLAGS);
    }

    public VmaAllocationCreateInfo preferredFlags(int value) {
        container.putInt(PREFERREDFLAGS, value);
        return this;
    }

    public int memoryTypeBits() {
        return container.getInt(MEMORYTYPEBITS);
    }

    public VmaAllocationCreateInfo memoryTypeBits(int value) {
        container.putInt(MEMORYTYPEBITS, value);
        return this;
    }

    public long pool() {
        return container.getLong(POOL);
    }

    public VmaAllocationCreateInfo pool(long value) {
        container.putLong(POOL, value);
        return this;
    }

    public long pUserData() {
        return container.getLong(PUSERDATA);
    }

    public VmaAllocationCreateInfo pUserData(long value) {
        container.putLong(PUSERDATA, value);
        return this;
    }

    public long minAlignment() {
        return container.getLong(MINALIGNMENT);
    }

    public VmaAllocationCreateInfo minAlignment(long value) {
        container.putLong(MINALIGNMENT, value);
        return this;
    }

    public float priority() {
        return container.getFloat(PRIORITY);
    }

    public VmaAllocationCreateInfo priority(float value) {
        container.putFloat(PRIORITY, value);
        return this;
    }

    public VmaAllocationCreateInfo set(VmaAllocationCreateInfo src) {
        MemoryUtil.memCopy(src.container, container);
        return this;
    }
}
