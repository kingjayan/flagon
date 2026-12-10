package dev.jayanpatel.flagon.lwjgl.spirv;

import java.util.List;
import java.util.Map;

public record Shader(String code, List<Resource> resources, int[] outputs, int[] workgroupSize) {
    public static final int VERTEX = Op.VERTEX;
    public static final int FRAGMENT = Op.FRAGMENT;
    public static final int COMPUTE = Op.GL_COMPUTE;

    public static int binding(int vulkan) {
        return vulkan * 2;
    }

    public record Resource(int set, int binding, String kind, String sampleType,
                           String dimension, boolean multisampled, String format, String access,
                           boolean comparison) {
    }

    public record Options(String entryPoint, int stage, int pushGroup, boolean flipY,
                          Map<Integer, Integer> specialization) {
    }

    public static Shader translate(Module module, Options options) {
        return new Translator(module, options).translate();
    }
}
