package dev.jayanpatel.flagon.lwjgl.vulkan;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Module;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.Shader;
import dev.jayanpatel.flagon.lwjgl.vulkan.spirv.ShaderException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SpirvTest {
    static Module module(String name) throws IOException {
        try (InputStream in = SpirvTest.class.getResourceAsStream("/spirv/" + name + ".spv")) {
            ByteBuffer bytes = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            int[] words = new int[bytes.remaining() / 4];
            bytes.asIntBuffer().get(words);
            return Module.parse(words);
        }
    }

    // -Dflagon.print=true prints the wgsl
    static Shader translate(String name, int stage, int pushGroup) throws IOException {
        Shader shader = Shader.translate(module(name), new Shader.Options("main", stage,
                pushGroup, true, Map.of()));
        if (Boolean.getBoolean("flagon.print")) {
            System.out.println("==== " + name + "\n" + shader.code());
        }
        return shader;
    }

    @Test
    void flipsAndInterpolatesVertexOutputs() throws IOException {
        Shader shader = translate("basic.vert", Shader.VERTEX, 1);
        assertEquals(List.of(new Shader.Resource(0, 0, "uniform", null, null, false, null, null,
                false)), shader.resources());
        assertTrue(shader.code().contains("@group(1) @binding(0) var<uniform>"));
        assertTrue(shader.code().contains("@location(2) @interpolate(flat) o"));
        assertTrue(shader.code().contains("@builtin(vertex_index) i"));
        assertTrue(shader.code().matches("(?s).*outputs\\.position = vec4<f32>\\((\\w+)\\.m0\\.x,"
                + " -\\1\\.m0\\.y.*"));
    }

    @Test
    void splitsCombinedSamplers() throws IOException {
        Shader shader = translate("textured.frag", Shader.FRAGMENT, 1);
        assertEquals(List.of(new Shader.Resource(0, 1, "combined", "float", "2d", false, null,
                null, false)), shader.resources());
        assertTrue(shader.code().contains("@group(0) @binding(2) var g"));
        assertTrue(shader.code().contains("@group(0) @binding(3) var g"));
        assertTrue(shader.code().contains("discard;"));
        assertArrayEquals(new int[] {0}, shader.outputs());
    }

    @Test
    void structuresLoopsSwitchesAndAtomics() throws IOException {
        Shader shader = translate("flow.comp", Shader.COMPUTE, 1);
        assertArrayEquals(new int[] {64, 1, 1}, shader.workgroupSize());
        assertEquals("storage", shader.resources().getFirst().kind());
        String code = shader.code();
        assertTrue(code.contains("var<workgroup> g"));
        assertTrue(code.contains(": atomic<u32>;"));
        assertTrue(code.contains("atomicAdd(&g"));
        assertTrue(code.contains("loop {"));
        assertTrue(code.contains("continuing {"));
        assertTrue(code.contains("switch ("));
        assertTrue(code.contains("default: {"));
        assertTrue(code.contains("workgroupBarrier();"));
    }

    @Test
    void comparesDepthAndPadsStd140() throws IOException {
        Shader shader = translate("shadow.frag", Shader.FRAGMENT, 2);
        String code = shader.code();
        assertTrue(code.contains(": texture_depth_2d;"));
        assertTrue(code.contains(": sampler_comparison;"));
        assertTrue(code.contains("textureSampleCompare(g"));
        assertTrue(code.contains("struct W6_16 { @size(16) v: f32 }"));
        assertTrue(code.contains("m1: array<vec4<f32>, 2>,"));
        assertTrue(code.contains("mat2x2<f32>(g"));
        assertTrue(shader.resources().stream().anyMatch(resource -> resource.comparison()
                && resource.kind().equals("sampler")));
        assertTrue(shader.resources().stream().anyMatch(resource -> resource.set() == 1
                && resource.kind().equals("combined")));
    }

    @Test
    void refusesWhatWebGpuLacks() throws IOException {
        assertThrows(ShaderException.class, () -> Module.parse(new int[] {1, 2, 3, 4, 5}));
        assertThrows(ShaderException.class, () -> Shader.translate(module("basic.vert"),
                new Shader.Options("main", Shader.FRAGMENT, 1, true, Map.of())));
    }
}
