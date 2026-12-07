package org.lwjgl.opengl;

import org.lwjgl.PointerBuffer;
import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

import dev.jayanpatel.flagon.lwjgl.internal.GLEnums;
import dev.jayanpatel.flagon.lwjgl.internal.GLState;

public class GL31C extends GL30 {
    protected GL31C() {
    }

    public static final int GL_R8_SNORM = 0x8F94;
    public static final int GL_RG8_SNORM = 0x8F95;
    public static final int GL_RGB8_SNORM = 0x8F96;
    public static final int GL_RGBA8_SNORM = 0x8F97;
    public static final int GL_R16_SNORM = 0x8F98;
    public static final int GL_RG16_SNORM = 0x8F99;
    public static final int GL_RGB16_SNORM = 0x8F9A;
    public static final int GL_RGBA16_SNORM = 0x8F9B;
    public static final int GL_SIGNED_NORMALIZED = 0x8F9C;
    public static final int GL_SAMPLER_BUFFER = 0x8DC2;
    public static final int GL_INT_SAMPLER_2D_RECT = 0x8DCD;
    public static final int GL_INT_SAMPLER_BUFFER = 0x8DD0;
    public static final int GL_UNSIGNED_INT_SAMPLER_2D_RECT = 0x8DD5;
    public static final int GL_UNSIGNED_INT_SAMPLER_BUFFER = 0x8DD8;
    public static final int GL_COPY_READ_BUFFER = 0x8F36;
    public static final int GL_COPY_WRITE_BUFFER = 0x8F37;
    public static final int GL_MAX_TEXTURE_BUFFER_SIZE = 0x8C2B;
    public static final int GL_TEXTURE_BINDING_BUFFER = 0x8C2C;
    public static final int GL_TEXTURE_BUFFER_DATA_STORE_BINDING = 0x8C2D;
    public static final int GL_TEXTURE_RECTANGLE = 0x84F5;
    public static final int GL_TEXTURE_BINDING_RECTANGLE = 0x84F6;
    public static final int GL_PROXY_TEXTURE_RECTANGLE = 0x84F7;
    public static final int GL_MAX_RECTANGLE_TEXTURE_SIZE = 0x84F8;
    public static final int GL_SAMPLER_2D_RECT = 0x8B63;
    public static final int GL_SAMPLER_2D_RECT_SHADOW = 0x8B64;
    public static final int GL_UNIFORM_BUFFER_BINDING = 0x8A28;
    public static final int GL_UNIFORM_BUFFER_START = 0x8A29;
    public static final int GL_UNIFORM_BUFFER_SIZE = 0x8A2A;
    public static final int GL_MAX_VERTEX_UNIFORM_BLOCKS = 0x8A2B;
    public static final int GL_MAX_GEOMETRY_UNIFORM_BLOCKS = 0x8A2C;
    public static final int GL_MAX_FRAGMENT_UNIFORM_BLOCKS = 0x8A2D;
    public static final int GL_MAX_COMBINED_UNIFORM_BLOCKS = 0x8A2E;
    public static final int GL_MAX_UNIFORM_BUFFER_BINDINGS = 0x8A2F;
    public static final int GL_MAX_UNIFORM_BLOCK_SIZE = 0x8A30;
    public static final int GL_MAX_COMBINED_VERTEX_UNIFORM_COMPONENTS = 0x8A31;
    public static final int GL_MAX_COMBINED_GEOMETRY_UNIFORM_COMPONENTS = 0x8A32;
    public static final int GL_MAX_COMBINED_FRAGMENT_UNIFORM_COMPONENTS = 0x8A33;
    public static final int GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT = 0x8A34;
    public static final int GL_ACTIVE_UNIFORM_BLOCK_MAX_NAME_LENGTH = 0x8A35;
    public static final int GL_ACTIVE_UNIFORM_BLOCKS = 0x8A36;
    public static final int GL_UNIFORM_TYPE = 0x8A37;
    public static final int GL_UNIFORM_SIZE = 0x8A38;
    public static final int GL_UNIFORM_NAME_LENGTH = 0x8A39;
    public static final int GL_UNIFORM_BLOCK_INDEX = 0x8A3A;
    public static final int GL_UNIFORM_OFFSET = 0x8A3B;
    public static final int GL_UNIFORM_ARRAY_STRIDE = 0x8A3C;
    public static final int GL_UNIFORM_MATRIX_STRIDE = 0x8A3D;
    public static final int GL_UNIFORM_IS_ROW_MAJOR = 0x8A3E;
    public static final int GL_UNIFORM_BLOCK_BINDING = 0x8A3F;
    public static final int GL_UNIFORM_BLOCK_DATA_SIZE = 0x8A40;
    public static final int GL_UNIFORM_BLOCK_NAME_LENGTH = 0x8A41;
    public static final int GL_UNIFORM_BLOCK_ACTIVE_UNIFORMS = 0x8A42;
    public static final int GL_UNIFORM_BLOCK_ACTIVE_UNIFORM_INDICES = 0x8A43;
    public static final int GL_UNIFORM_BLOCK_REFERENCED_BY_VERTEX_SHADER = 0x8A44;
    public static final int GL_UNIFORM_BLOCK_REFERENCED_BY_GEOMETRY_SHADER = 0x8A45;
    public static final int GL_UNIFORM_BLOCK_REFERENCED_BY_FRAGMENT_SHADER = 0x8A46;
    public static final int GL_INVALID_INDEX = -1;

    public static final int GL_TEXTURE_BUFFER = 0x8C2A;
    public static final int GL_UNIFORM_BUFFER = 0x8A11;
    public static final int GL_PRIMITIVE_RESTART = 0x8F9D;
    public static final int GL_PRIMITIVE_RESTART_INDEX = 0x8F9E;
    public static void glTexBuffer(int target, int internalformat, int buffer) {
        throw new UnsupportedOperationException(
                "glTexBuffer is not emulated; webgl2 has no buffer textures. store the data in a "
                        + "2d texture instead");
    }

    public static void glDrawArraysInstanced(int mode, int first, int count, int instances) {
        GLState.get().drawArraysInstanced(
                GLEnums.drawMode(mode, "glDrawArraysInstanced"), first, count, instances);
    }
    public static void glDrawElementsInstanced(int mode, int count, int type, long offset,
                                               int instances) {
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "glDrawElementsInstanced: offset out of range: " + offset);
        }
        GLState.get().drawElementsInstanced(
                GLEnums.drawMode(mode, "glDrawElementsInstanced"), count,
                GLEnums.indexType(type, "glDrawElementsInstanced"), (int) offset, instances);
    }

    public static void glDrawElementsInstanced(int mode, int type, ByteBuffer indices,
                                               int primcount) {
        drawIndices(mode, type, indices, 0, primcount);
    }

    public static void glDrawElementsInstanced(int mode, ByteBuffer indices, int primcount) {
        drawIndices(mode, GL_UNSIGNED_BYTE, indices, 0, primcount);
    }

    public static void glDrawElementsInstanced(int mode, ShortBuffer indices, int primcount) {
        drawIndices(mode, GL_UNSIGNED_SHORT, indices, 0, primcount);
    }

    public static void glDrawElementsInstanced(int mode, IntBuffer indices, int primcount) {
        drawIndices(mode, GL_UNSIGNED_INT, indices, 0, primcount);
    }

    public static void glCopyBufferSubData(int readTarget, int writeTarget, long readOffset,
                                           long writeOffset, long size) {
        es().copyBufferSubData(readTarget, writeTarget, readOffset, writeOffset, size);
    }

    public static int glGetUniformBlockIndex(int program, CharSequence uniformBlockName) {
        return es().getUniformBlockIndex(program, uniformBlockName.toString());
    }

    public static int glGetUniformBlockIndex(int program, ByteBuffer uniformBlockName) {
        return glGetUniformBlockIndex(program, text(uniformBlockName));
    }

    public static void glUniformBlockBinding(int program, int uniformBlockIndex,
                                             int uniformBlockBinding) {
        es().uniformBlockBinding(program, uniformBlockIndex, uniformBlockBinding);
    }

    public static int glGetActiveUniformBlocki(int program, int uniformBlockIndex, int pname) {
        int[] values = es().getActiveUniformBlockParameter(program, uniformBlockIndex, pname);
        return values.length == 0 ? 0 : values[0];
    }

    public static void glGetActiveUniformBlockiv(int program, int uniformBlockIndex, int pname,
                                                 IntBuffer params) {
        int[] values = es().getActiveUniformBlockParameter(program, uniformBlockIndex, pname);
        for (int i = 0; i < values.length && i < params.remaining(); i++) {
            params.put(params.position() + i, values[i]);
        }
    }

    public static String glGetActiveUniformBlockName(int program, int uniformBlockIndex) {
        return es().getActiveUniformBlockName(program, uniformBlockIndex);
    }

    public static String glGetActiveUniformBlockName(int program, int uniformBlockIndex,
                                                     int bufSize) {
        String name = glGetActiveUniformBlockName(program, uniformBlockIndex);
        return name.length() < bufSize ? name : name.substring(0, Math.max(0, bufSize - 1));
    }

    public static void glGetActiveUniformBlockName(int program, int uniformBlockIndex,
                                                   IntBuffer length,
                                                   ByteBuffer uniformBlockName) {
        writeText(glGetActiveUniformBlockName(program, uniformBlockIndex), length,
                uniformBlockName);
    }

    public static void glGetUniformIndices(int program, PointerBuffer uniformNames,
                                           IntBuffer uniformIndices) {
        String[] names = new String[uniformNames.remaining()];
        for (int i = 0; i < names.length; i++) {
            names[i] = text(Addresses.bytesToEnd(uniformNames.get(uniformNames.position() + i)));
        }
        glGetUniformIndices(program, names, uniformIndices);
    }

    public static void glGetUniformIndices(int program, CharSequence[] uniformNames,
                                           IntBuffer uniformIndices) {
        String[] names = new String[uniformNames.length];
        for (int i = 0; i < names.length; i++) {
            names[i] = uniformNames[i].toString();
        }
        int[] indices = es().getUniformIndices(program, names);
        for (int i = 0; i < indices.length && i < uniformIndices.remaining(); i++) {
            uniformIndices.put(uniformIndices.position() + i, indices[i]);
        }
    }

    public static int glGetUniformIndices(int program, CharSequence uniformName) {
        return es().getUniformIndices(program, new String[] {uniformName.toString()})[0];
    }

    public static void glGetActiveUniformsiv(int program, IntBuffer uniformIndices, int pname,
                                             IntBuffer params) {
        int[] indices = new int[uniformIndices.remaining()];
        uniformIndices.duplicate().get(indices);
        int[] values = es().getActiveUniforms(program, indices, pname);
        for (int i = 0; i < values.length && i < params.remaining(); i++) {
            params.put(params.position() + i, values[i]);
        }
    }

    public static int glGetActiveUniformsi(int program, int uniformIndex, int pname) {
        return es().getActiveUniforms(program, new int[] {uniformIndex}, pname)[0];
    }

    public static String glGetActiveUniformName(int program, int uniformIndex) {
        var uniform = es().getActiveUniform(program, uniformIndex);
        return uniform == null ? "" : uniform.name();
    }

    public static String glGetActiveUniformName(int program, int uniformIndex, int bufSize) {
        String name = glGetActiveUniformName(program, uniformIndex);
        return name.length() < bufSize ? name : name.substring(0, Math.max(0, bufSize - 1));
    }

    public static void glGetActiveUniformName(int program, int uniformIndex, IntBuffer length,
                                              ByteBuffer uniformName) {
        writeText(glGetActiveUniformName(program, uniformIndex), length, uniformName);
    }

    public static void glGetUniformIndices(int program, PointerBuffer uniformNames,
                                           int[] uniformIndices) {
        glGetUniformIndices(program, uniformNames, GLViews.of(uniformIndices));
    }

    public static void glGetActiveUniformsiv(int program, int[] uniformIndices, int pname,
                                             int[] params) {
        glGetActiveUniformsiv(program, GLViews.of(uniformIndices), pname, GLViews.of(params));
    }

    public static void glGetActiveUniformName(int program, int uniformIndex, int[] length,
                                              ByteBuffer uniformName) {
        glGetActiveUniformName(program, uniformIndex, GLViews.of(length), uniformName);
    }

    public static void glGetActiveUniformBlockiv(int program, int uniformBlockIndex, int pname,
                                                 int[] params) {
        glGetActiveUniformBlockiv(program, uniformBlockIndex, pname, GLViews.of(params));
    }

    public static void glGetActiveUniformBlockName(int program, int uniformBlockIndex, int[] length,
                                                   ByteBuffer uniformBlockName) {
        glGetActiveUniformBlockName(program, uniformBlockIndex, GLViews.of(length),
                uniformBlockName);
    }
}
