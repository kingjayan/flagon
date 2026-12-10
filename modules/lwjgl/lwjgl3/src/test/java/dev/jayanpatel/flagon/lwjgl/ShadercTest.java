package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.util.shaderc.Shaderc.*;

import dev.jayanpatel.flagon.lwjgl.spirv.Module;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import dev.jayanpatel.flagon.lwjgl.spirv.Reflection;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.ShadercIncludeResolve;
import org.lwjgl.util.shaderc.ShadercIncludeResult;
import org.lwjgl.util.shaderc.ShadercIncludeResultRelease;

class ShadercTest {

    static String resource(String name) throws IOException {
        try (InputStream in = ShadercTest.class.getResourceAsStream("/spirv/" + name)) {
            return new String(in.readAllBytes());
        }
    }

    static int[] words(ByteBuffer bytes) {
        int[] words = new int[bytes.remaining() / 4];
        bytes.duplicate().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(words);
        return words;
    }

    static int[] glslang(String name) throws IOException {
        try (InputStream in = ShadercTest.class.getResourceAsStream("/spirv/" + name + ".spv")) {
            return words(ByteBuffer.wrap(in.readAllBytes()));
        }
    }

    // stage inputs follow first use in glslang, so lines are sorted
    static List<String> reflect(int[] words) {
        Reflection reflection = new Reflection(Module.parse(words));
        List<String> lines = new ArrayList<>();
        for (int kind = Reflection.UNIFORM_BUFFER; kind <= Reflection.SEPARATE_SAMPLERS; kind++) {
            for (Reflection.Resource resource : reflection.resources(kind)) {
                int id = resource.id();
                int type = resource.type();
                String line = kind + " " + resource.name()
                        + " location=" + reflection.decoration(id, Op.LOCATION)
                        + " set=" + reflection.decoration(id, Op.DESCRIPTOR_SET)
                        + " binding=" + reflection.decoration(id, Op.BINDING)
                        + " base=" + reflection.baseType(type)
                        + " vector=" + reflection.vectorSize(type)
                        + " dims=" + Arrays.toString(reflection.arrayDimensions(type));
                if (kind == Reflection.UNIFORM_BUFFER || kind == Reflection.STORAGE_BUFFER
                        || kind == Reflection.PUSH_CONSTANT) {
                    line += " size=" + reflection.declaredStructSize(resource.baseType());
                }
                lines.add(line);
            }
        }
        lines.sort(null);
        return lines;
    }

    static long options() {
        long options = shaderc_compile_options_initialize();
        shaderc_compile_options_set_target_env(options, shaderc_target_env_vulkan,
                shaderc_env_version_vulkan_1_2);
        return options;
    }

    static int[] compile(String source, int kind, String name, long options) {
        long compiler = shaderc_compiler_initialize();
        long result = shaderc_compile_into_spv(compiler, source, kind, name, "main", options);
        try {
            assertEquals(shaderc_compilation_status_success,
                    shaderc_result_get_compilation_status(result),
                    shaderc_result_get_error_message(result));
            ByteBuffer bytes = shaderc_result_get_bytes(result);
            assertEquals(shaderc_result_get_length(result), bytes.remaining());
            return words(bytes);
        } finally {
            shaderc_result_release(result);
            shaderc_compiler_release(compiler);
        }
    }

    @Test
    void reflectsLikeGlslang() throws IOException {
        long options = options();
        for (String name : List.of("basic.vert", "textured.frag", "triangle.vert",
                "shadow.frag", "flow.comp")) {
            int kind = name.endsWith("vert") ? shaderc_vertex_shader
                    : name.endsWith("frag") ? shaderc_fragment_shader : shaderc_compute_shader;
            assertEquals(reflect(glslang(name)), reflect(compile(resource(name), kind, name,
                    options)), name);
        }
        shaderc_compile_options_release(options);
    }

    @Test
    void autoBindsInDeclarationOrder() {
        long options = options();
        shaderc_compile_options_set_auto_bind_uniforms(options, true);
        int[] words = compile("""
                #version 450
                layout(location = 0) out vec4 color;
                uniform sampler2D unused;
                uniform sampler2D first;
                layout(std140) uniform Tint { vec4 tint; };
                uniform sampler2D second;
                void main() { color = texture(first, vec2(0)) * texture(second, vec2(1)) * tint; }
                """, shaderc_fragment_shader, "bind.frag", options);
        shaderc_compile_options_release(options);
        Reflection reflection = new Reflection(Module.parse(words));
        List<String> bindings = new ArrayList<>();
        for (int kind : new int[] {Reflection.SAMPLED_IMAGE, Reflection.UNIFORM_BUFFER}) {
            for (Reflection.Resource resource : reflection.resources(kind)) {
                bindings.add(resource.name() + "="
                        + reflection.decoration(resource.id(), Op.BINDING));
            }
        }
        assertEquals(List.of("unused=0", "first=0", "second=2", "Tint=1"), bindings);
    }

    @Test
    void resolvesIncludesThroughCallbacks() {
        List<String> asked = new ArrayList<>();
        int[] released = {0};
        ShadercIncludeResult result = ShadercIncludeResult.calloc();
        ByteBuffer file = MemoryUtil.memUTF8("tint.glsl", false);
        ByteBuffer content = MemoryUtil.memUTF8("const vec4 TINT = vec4(0.5);", false);
        result.source_name(file).content(content);
        long options = options();
        shaderc_compile_options_set_include_callbacks(options,
                ShadercIncludeResolve.create((user, requested, type, requesting, depth) -> {
                    asked.add(MemoryUtil.memASCII(requested) + " " + type + " "
                            + MemoryUtil.memASCII(requesting) + " " + depth + " " + user);
                    return result.address();
                }), ShadercIncludeResultRelease.create((user, include) -> released[0]++), 42);
        compile("""
                #version 450
                #extension GL_GOOGLE_include_directive : require
                #include "tint.glsl"
                layout(location = 0) out vec4 color;
                void main() { color = TINT; }
                """, shaderc_fragment_shader, "main.frag", options);
        shaderc_compile_options_release(options);
        assertEquals(List.of("tint.glsl " + shaderc_include_type_relative + " main.frag 1 42"),
                asked);
        assertEquals(1, released[0]);
        MemoryUtil.memFree(file);
        MemoryUtil.memFree(content);
        result.free();
    }

    @Test
    void reportsErrorsLikeGlslang() {
        long compiler = shaderc_compiler_initialize();
        long options = options();
        long result = shaderc_compile_into_spv(compiler, """
                #version 450
                void main() {
                    gl_Position = missing;
                }
                """, shaderc_vertex_shader, "broken.vert", "main", options);
        assertEquals(shaderc_compilation_status_compilation_error,
                shaderc_result_get_compilation_status(result));
        String message = shaderc_result_get_error_message(result);
        assertTrue(message.startsWith("broken.vert:3: error: 'missing' : undeclared identifier"),
                message);
        assertEquals(0, shaderc_result_get_length(result));
        shaderc_result_release(result);
        result = shaderc_compile_into_spv(compiler, "", shaderc_geometry_shader, "a.geom", "main",
                options);
        assertEquals(shaderc_compilation_status_invalid_stage,
                shaderc_result_get_compilation_status(result));
        shaderc_result_release(result);
        shaderc_compile_options_release(options);
        shaderc_compiler_release(compiler);
    }
}
