package org.lwjgl.util.shaderc;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Struct;

public class ShadercIncludeResult extends Struct<ShadercIncludeResult> implements NativeResource {
    public static final int SIZEOF = 40;
    public static final int SOURCE_NAME = 0;
    public static final int SOURCE_NAME_LENGTH = 8;
    public static final int CONTENT = 16;
    public static final int CONTENT_LENGTH = 24;
    public static final int USER_DATA = 32;

    public ShadercIncludeResult(ByteBuffer container) {
        super(container);
    }

    @Override
    public int sizeof() {
        return SIZEOF;
    }

    public static ShadercIncludeResult malloc() {
        return new ShadercIncludeResult(MemoryUtil.memCalloc(SIZEOF));
    }

    public static ShadercIncludeResult calloc() {
        return malloc();
    }

    public static ShadercIncludeResult create() {
        return new ShadercIncludeResult(BufferUtils.createByteBuffer(SIZEOF));
    }

    public static ShadercIncludeResult malloc(MemoryStack stack) {
        return new ShadercIncludeResult(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static ShadercIncludeResult calloc(MemoryStack stack) {
        return new ShadercIncludeResult(stack.calloc(Long.BYTES, SIZEOF));
    }

    public static ShadercIncludeResult create(long address) {
        return new ShadercIncludeResult(MemoryUtil.memByteBuffer(address, SIZEOF));
    }

    public ByteBuffer source_name() {
        return bytes(SOURCE_NAME, SOURCE_NAME_LENGTH);
    }

    public String source_nameString() {
        return MemoryUtil.memUTF8(source_name());
    }

    public long source_name_length() {
        return container.getLong(SOURCE_NAME_LENGTH);
    }

    public ByteBuffer content() {
        return bytes(CONTENT, CONTENT_LENGTH);
    }

    public String contentString() {
        return MemoryUtil.memUTF8(content());
    }

    public long content_length() {
        return container.getLong(CONTENT_LENGTH);
    }

    public long user_data() {
        return container.getLong(USER_DATA);
    }

    public ShadercIncludeResult source_name(ByteBuffer value) {
        container.putLong(SOURCE_NAME, MemoryUtil.memAddress(value));
        container.putLong(SOURCE_NAME_LENGTH, value.remaining());
        return this;
    }

    public ShadercIncludeResult content(ByteBuffer value) {
        container.putLong(CONTENT, MemoryUtil.memAddress(value));
        container.putLong(CONTENT_LENGTH, value.remaining());
        return this;
    }

    public ShadercIncludeResult user_data(long value) {
        container.putLong(USER_DATA, value);
        return this;
    }

    public ShadercIncludeResult set(ByteBuffer source_name, ByteBuffer content, long user_data) {
        return source_name(source_name).content(content).user_data(user_data);
    }

    private ByteBuffer bytes(int pointer, int length) {
        int size = (int) container.getLong(length);
        return size == 0 ? BufferUtils.createByteBuffer(0)
                : MemoryUtil.memByteBuffer(container.getLong(pointer), size);
    }
}
