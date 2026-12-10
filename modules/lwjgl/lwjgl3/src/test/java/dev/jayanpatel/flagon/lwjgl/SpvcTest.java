package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.util.spvc.Spvc.*;

import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import java.io.IOException;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.Shaderc;
import org.lwjgl.util.spvc.SpvcReflectedResource;

class SpvcTest {
    private MemoryStack stack;
    private long context;

    @BeforeEach
    void setUp() {
        stack = MemoryStack.stackPush();
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(SPVC_SUCCESS, spvc_context_create(handle));
        context = handle.get(0);
    }

    @AfterEach
    void tearDown() {
        spvc_context_destroy(context);
        stack.close();
    }

    private long compiler(int[] words) {
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(SPVC_SUCCESS, spvc_context_parse_spirv(context, stack.ints(words),
                words.length, handle));
        long ir = handle.get(0);
        assertEquals(SPVC_SUCCESS, spvc_context_create_compiler(context, SPVC_BACKEND_GLSL, ir,
                SPVC_CAPTURE_MODE_TAKE_OWNERSHIP, handle));
        return handle.get(0);
    }

    private static SpvcReflectedResource.Buffer resources(long compiler, int type) {
        try (MemoryStack frame = MemoryStack.stackPush()) {
            PointerBuffer handle = frame.mallocPointer(1);
            PointerBuffer count = frame.mallocPointer(1);
            assertEquals(SPVC_SUCCESS, spvc_compiler_create_shader_resources(compiler, handle));
            assertEquals(SPVC_SUCCESS, spvc_resources_get_resource_list_for_type(handle.get(0),
                    type, handle, count));
            return SpvcReflectedResource.create(handle.get(0), (int) count.get(0));
        }
    }

    // glsl 330 as minecraft asks for it, or null with the error in last
    private String glsl(long compiler) {
        PointerBuffer handle = stack.mallocPointer(1);
        assertEquals(SPVC_SUCCESS, spvc_compiler_create_compiler_options(compiler, handle));
        long options = handle.get(0);
        spvc_compiler_options_set_uint(options, SPVC_COMPILER_OPTION_GLSL_VERSION, 330);
        spvc_compiler_options_set_bool(options, SPVC_COMPILER_OPTION_GLSL_ES, false);
        spvc_compiler_options_set_bool(options,
                SPVC_COMPILER_OPTION_GLSL_EMIT_PUSH_CONSTANT_AS_UNIFORM_BUFFER, true);
        assertEquals(SPVC_SUCCESS, spvc_compiler_install_compiler_options(compiler, options));
        if (spvc_compiler_compile(compiler, handle) != SPVC_SUCCESS) {
            return null;
        }
        String code = MemoryUtil.memUTF8(handle.get(0));
        if (Boolean.getBoolean("flagon.print")) {
            System.out.println(code);
        }
        return code;
    }

    private static int[] fragment(String source) {
        long options = ShadercTest.options();
        int[] words = ShadercTest.compile(source, Shaderc.shaderc_fragment_shader, "test.frag",
                options);
        Shaderc.shaderc_compile_options_release(options);
        return words;
    }

    @Test
    void reflectsBlocksAndInputs() throws IOException {
        long compiler = compiler(ShadercTest.glslang("basic.vert"));
        SpvcReflectedResource.Buffer blocks = resources(compiler,
                SPVC_RESOURCE_TYPE_UNIFORM_BUFFER);
        assertEquals(1, blocks.remaining());
        SpvcReflectedResource frame = blocks.get(0);
        assertEquals("Frame", frame.nameString());
        assertEquals(0, spvc_compiler_get_decoration(compiler, frame.id(),
                Op.BINDING));
        long type = spvc_compiler_get_type_handle(compiler, frame.base_type_id());
        assertEquals(SPVC_BASETYPE_STRUCT, spvc_type_get_basetype(type));
        assertEquals(2, spvc_type_get_num_member_types(type));
        assertEquals("tint", spvc_compiler_get_member_name(compiler, frame.base_type_id(), 1));
        PointerBuffer size = stack.mallocPointer(1);
        assertEquals(SPVC_SUCCESS, spvc_compiler_get_declared_struct_size(compiler, type, size));
        assertEquals(80, size.get(0));
        IntBuffer offset = stack.mallocInt(1);
        assertEquals(SPVC_SUCCESS, spvc_compiler_type_struct_member_offset(compiler, type, 1,
                offset));
        assertEquals(64, offset.get(0));

        assertEquals("push", resources(compiler, SPVC_RESOURCE_TYPE_PUSH_CONSTANT).get(0)
                .nameString());
        List<String> inputs = new ArrayList<>();
        for (SpvcReflectedResource input : resources(compiler,
                SPVC_RESOURCE_TYPE_STAGE_INPUT)) {
            inputs.add(input.nameString() + "@" + spvc_compiler_get_decoration(compiler,
                    input.id(), Op.LOCATION));
        }
        assertEquals(List.of("position@0", "color@1", "uv@2"), inputs.stream().sorted(
                (a, b) -> a.substring(a.indexOf('@')).compareTo(b.substring(b.indexOf('@'))))
                .toList());
        assertEquals(0, resources(compiler, SPVC_RESOURCE_TYPE_STORAGE_BUFFER).remaining());
    }

    @Test
    void writesRenamedGlsl330() throws IOException {
        long compiler = compiler(ShadercTest.glslang("basic.vert"));
        SpvcReflectedResource frame = resources(compiler, SPVC_RESOURCE_TYPE_UNIFORM_BUFFER)
                .get(0);
        spvc_compiler_set_name(compiler, frame.base_type_id(), "_uniform_00_00");
        spvc_compiler_set_name(compiler, frame.id(), "_uniform_instance_00_00");
        SpvcReflectedResource push = resources(compiler, SPVC_RESOURCE_TYPE_PUSH_CONSTANT)
                .get(0);
        spvc_compiler_set_name(compiler, push.base_type_id(), "_push_constants");
        for (SpvcReflectedResource input : resources(compiler,
                SPVC_RESOURCE_TYPE_STAGE_INPUT)) {
            spvc_compiler_set_name(compiler, input.id(), String.format("_vert_input_%02d",
                    spvc_compiler_get_decoration(compiler, input.id(),
                            Op.LOCATION)));
        }
        assertEquals("_uniform_00_00", spvc_compiler_get_name(compiler, frame.base_type_id()));
        String code = glsl(compiler);
        assertTrue(code.startsWith("#version 330\n"), code);
        assertTrue(code.contains("uniform _uniform_00_00"), code);
        assertTrue(code.contains("uniform _push_constants"), code);
        assertTrue(code.contains("in vec2 _vert_input_00;"), code);
        assertTrue(code.contains("flat out int index;"), code);
        assertTrue(code.contains("gl_VertexID"), code);
    }

    @Test
    void structuresControlFlow() {
        String code = glsl(compiler(fragment("""
                #version 450
                layout(location = 0) in vec2 uv;
                layout(location = 0) out vec4 color;
                layout(set = 0, binding = 0) uniform sampler2D image;
                void main() {
                    float sum = 0.0;
                    for (int k = 0; k < 8; k++) {
                        if (k == 2) {
                            continue;
                        }
                        vec4 texel = texture(image, uv * float(k));
                        if (texel.a < 0.1) {
                            break;
                        }
                        switch (k) {
                        case 0: sum += texel.r; break;
                        case 1: sum += texel.g; break;
                        default: sum -= texel.b; break;
                        }
                    }
                    if (sum > 4.0) {
                        discard;
                    }
                    color = vec4(sum, uv, sum > 1.0 ? 1.0 : 0.0);
                }
                """)));
        assertTrue(code.contains("uniform sampler2D image;"), code);
        assertTrue(code.contains("for (;;)") || code.contains("while (true)"), code);
        assertTrue(code.contains("switch ("), code);
        assertTrue(code.contains("default:"), code);
        assertTrue(code.contains("break;"), code);
        assertTrue(code.contains("discard;"), code);
        assertTrue(code.contains("texture(image, "), code);
    }

    @Test
    void rejectsSeparateImages() throws IOException {
        assertEquals(null, glsl(compiler(ShadercTest.glslang("shadow.frag"))));
        assertTrue(spvc_context_get_last_error_string(context).contains("no separate images"));
    }
}
