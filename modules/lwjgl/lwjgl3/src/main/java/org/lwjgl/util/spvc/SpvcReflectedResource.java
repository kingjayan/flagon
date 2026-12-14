package org.lwjgl.util.spvc;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Struct;
import org.lwjgl.system.StructBuffer;

public class SpvcReflectedResource extends Struct<SpvcReflectedResource> {
    public static final int SIZEOF = 24;
    public static final int ID = 0;
    public static final int BASE_TYPE_ID = 4;
    public static final int TYPE_ID = 8;
    public static final int NAME = 16;

    public SpvcReflectedResource(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static SpvcReflectedResource malloc() {
        return new SpvcReflectedResource(MemoryUtil.memCalloc(SIZEOF));
    }

    public static SpvcReflectedResource calloc() {
        return malloc();
    }

    public static SpvcReflectedResource create() {
        return new SpvcReflectedResource(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static SpvcReflectedResource malloc(MemoryStack stack) {
        return new SpvcReflectedResource(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SpvcReflectedResource calloc(MemoryStack stack) {
        return new SpvcReflectedResource(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static SpvcReflectedResource create(long address) {
        return new SpvcReflectedResource(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public static Buffer malloc(int capacity) {
        return new Buffer(MemoryUtil.memCalloc(capacity * SIZEOF));
    }

    public static Buffer calloc(int capacity) {
        return malloc(capacity);
    }

    public static Buffer create(int capacity) {
        return new Buffer(BufferUtils.createByteBuffer(capacity * SIZEOF));
    }

    public static Buffer create(long address, int capacity) {
        return new Buffer(MemoryUtil.memByteBuffer(address, capacity * SIZEOF));
    }

    public static Buffer malloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public static Buffer calloc(int capacity, MemoryStack stack) {
        return new Buffer(stack.calloc(Long.BYTES, capacity * SIZEOF));
    }

    public int id() {
        return container.getInt(ID);
    }

    public int base_type_id() {
        return container.getInt(BASE_TYPE_ID);
    }

    public int type_id() {
        return container.getInt(TYPE_ID);
    }

    public ByteBuffer name() {
        long address = container.getLong(NAME);
        return MemoryUtil.memByteBuffer(address,
                MemoryUtil.memUTF8(address).getBytes(StandardCharsets.UTF_8).length);
    }

    public String nameString() {
        return MemoryUtil.memUTF8(container.getLong(NAME));
    }

    public SpvcReflectedResource id(int value) {
        container.putInt(ID, value);
        return this;
    }

    public SpvcReflectedResource base_type_id(int value) {
        container.putInt(BASE_TYPE_ID, value);
        return this;
    }

    public SpvcReflectedResource type_id(int value) {
        container.putInt(TYPE_ID, value);
        return this;
    }

    // a nul-terminated name
    public SpvcReflectedResource name(ByteBuffer value) {
        container.putLong(NAME, MemoryUtil.memAddress(value));
        return this;
    }

    public SpvcReflectedResource set(int id, int base_type_id, int type_id, ByteBuffer name) {
        return id(id).base_type_id(base_type_id).type_id(type_id).name(name);
    }

    public SpvcReflectedResource set(SpvcReflectedResource src) {
        container.putLong(NAME, src.container.getLong(NAME));
        return id(src.id()).base_type_id(src.base_type_id()).type_id(src.type_id());
    }

    public static class Buffer extends StructBuffer<SpvcReflectedResource, Buffer> {
        public Buffer(ByteBuffer container) {
            super(container, SIZEOF, SpvcReflectedResource::new);
        }

        @Override
        protected Buffer wrap(ByteBuffer container) {
            return new Buffer(container);
        }

        public int id() {
            return get(position()).id();
        }

        public int base_type_id() {
            return get(position()).base_type_id();
        }

        public int type_id() {
            return get(position()).type_id();
        }

        public ByteBuffer name() {
            return get(position()).name();
        }

        public String nameString() {
            return get(position()).nameString();
        }
    }
}
