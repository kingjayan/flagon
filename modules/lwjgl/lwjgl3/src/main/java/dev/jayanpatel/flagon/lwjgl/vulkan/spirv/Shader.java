package dev.jayanpatel.flagon.lwjgl.vulkan.spirv;

import java.util.List;
import java.util.Map;

// one entry point as wgsl, with what its bind groups must hold
public record Shader(String code, List<Resource> resources, int[] outputs, int[] workgroupSize) {
    public static final int VERTEX = Op.VERTEX;
    public static final int FRAGMENT = Op.FRAGMENT;
    public static final int COMPUTE = Op.GL_COMPUTE;

    // wgsl binding of a vulkan binding: twice it, and one more for a combined sampler
    public static int binding(int vulkan) {
        return vulkan * 2;
    }

    // kind is uniform, storage, read-only-storage, texture, storage-texture, sampler or
    // combined; a combined texture's sampler sits at the next wgsl binding
    public record Resource(int set, int binding, String kind, String sampleType,
                           String dimension, boolean multisampled, String format, String access,
                           boolean comparison) {
    }

    // stage is VERTEX, FRAGMENT or COMPUTE; push constants go to group pushGroup, binding 0
    public record Options(String entryPoint, int stage, int pushGroup, boolean flipY,
                          Map<Integer, Integer> specialization) {
    }

    public static Shader translate(Module module, Options options) {
        return new Translator(module, options).translate();
    }
}
