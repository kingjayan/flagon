package dev.jayanpatel.flagon.platform.webgpu.glsl;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramTest {

    private static final String VERTEX = """
            #version 300 es
            in vec3 position;
            in vec2 uv;
            out vec2 v_uv;
            uniform mat4 transform;
            void main() {
                v_uv = uv;
                gl_Position = transform * vec4(position, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 300 es
            precision mediump float;
            in vec2 v_uv;
            uniform sampler2D image;
            uniform vec4 tint[2];
            out vec4 color;
            void main() {
                color = texture(image, v_uv) * tint[1];
            }
            """;

    private static Program link(String vertex, String fragment) {
        return link(vertex, fragment, Map.of(), null);
    }

    private static Program link(String vertex, String fragment, Map<String, Integer> bound,
                                List<String> feedback) {
        Limits limits = new Limits();
        return Program.link(Parser.parse(vertex, true, limits),
                Parser.parse(fragment, false, limits), bound, feedback, false, limits);
    }

    private static Program.Uniform uniform(Program program, String name) {
        return program.uniforms.stream().filter(u -> u.name.equals(name)).findFirst()
                .orElseThrow();
    }

    @Test
    void reflectsAttributesUniformsAndSamplers() {
        Program program = link(VERTEX, FRAGMENT, Map.of("uv", 5), null);
        assertEquals(2, program.attributes.size());
        Program.Attribute uv = program.attributes.stream()
                .filter(a -> a.name.equals("uv")).findFirst().orElseThrow();
        assertEquals(5, uv.location);
        assertEquals(2, uniform(program, "tint[0]").size);
        assertEquals(1, program.samplers.size());
        assertEquals("image", program.samplers.get(0).path);
        assertTrue(program.samplers.get(0).fragment);
        assertEquals("color", program.outputs.get(0).name);
    }

    @Test
    void laysOutBlocksWithStd140() {
        String vertex = """
                #version 300 es
                layout(std140) uniform Scene {
                    float scale;
                    vec3 offset;
                    float extra;
                    mat3 rotation;
                    float weights[2];
                };
                in vec4 position;
                void main() {
                    gl_Position = vec4(rotation * (position.xyz * scale + offset),
                            extra + weights[1]);
                }
                """;
        String fragment = """
                #version 300 es
                precision mediump float;
                out vec4 color;
                void main() { color = vec4(1.0); }
                """;
        Program program = link(vertex, fragment);
        assertEquals(1, program.blocks.size());
        assertEquals(0, uniform(program, "scale").offset);
        assertEquals(16, uniform(program, "offset").offset);
        assertEquals(28, uniform(program, "extra").offset);
        assertEquals(32, uniform(program, "rotation").offset);
        assertEquals(16, uniform(program, "rotation").matrixStride);
        assertEquals(80, uniform(program, "weights[0]").offset);
        assertEquals(16, uniform(program, "weights[0]").arrayStride);
        assertEquals(112, program.blocks.get(0).size);
    }

    @Test
    void dropsPaddingAfterLastMember() {
        String vertex = """
                #version 300 es
                layout(std140) uniform Sprite {
                    mat4 placement;
                    int level;
                };
                in vec4 position;
                out vec2 v_uv;
                void main() {
                    v_uv = position.xy;
                    gl_Position = placement * position * float(level);
                }
                """;
        Program.Block block = link(vertex, FRAGMENT).blocks.get(0);
        assertEquals(68, block.minSize);
        assertEquals(80, block.size);
    }

    @Test
    void writesModules() {
        Program program = link(VERTEX, FRAGMENT);
        int[] kinds = new int[program.attributes.size()];
        String vertex = program.vertexModule(kinds, false, false);
        String fragment = program.fragmentModule(new int[] {0});
        assertTrue(vertex.contains("@vertex"), vertex);
        assertTrue(fragment.contains("@fragment"), fragment);
        assertTrue(fragment.contains("textureSample"), fragment);
    }

    @Test
    void capturesFeedback() {
        String vertex = """
                #version 300 es
                in float value;
                out float doubled;
                void main() {
                    doubled = value * 2.0;
                    gl_Position = vec4(0.0);
                }
                """;
        String fragment = """
                #version 300 es
                precision mediump float;
                out vec4 color;
                void main() { color = vec4(1.0); }
                """;
        Program program = link(vertex, fragment, Map.of(), List.of("doubled"));
        assertEquals(1, program.feedback.size());
        assertTrue(program.feedbackModule().contains("@compute"));
    }

    @Test
    void reportsParseErrorsWithLines() {
        ShaderError error = assertThrows(ShaderError.class, () -> Parser.parse("""
                #version 300 es
                void main() {
                    float x = undefined;
                }
                """, true, new Limits()));
        assertTrue(error.getMessage().contains("3"), error.getMessage());
        assertTrue(error.getMessage().contains("undefined"), error.getMessage());
    }

    @Test
    void rejectsTypeMismatches() {
        assertThrows(ShaderError.class, () -> Parser.parse("""
                #version 300 es
                void main() { vec3 v = vec2(1.0); gl_Position = vec4(v, 1.0); }
                """, true, new Limits()));
    }

    @Test
    void rejectsUnmatchedVaryings() {
        String fragment = """
                #version 300 es
                precision mediump float;
                in vec2 missing;
                out vec4 color;
                void main() { color = vec4(missing, 0.0, 1.0); }
                """;
        assertThrows(ShaderError.class, () -> link(VERTEX, fragment));
    }

    @Test
    void rejectsVersionMismatch() {
        String fragment = """
                #version 100
                precision mediump float;
                void main() { gl_FragColor = vec4(1.0); }
                """;
        assertThrows(ShaderError.class, () -> link(VERTEX, fragment));
    }

    @Test
    void acceptsEs1() {
        Program program = link("""
                attribute vec2 position;
                varying vec2 v;
                void main() { v = position; gl_Position = vec4(position, 0.0, 1.0); }
                """, """
                precision mediump float;
                varying vec2 v;
                void main() { gl_FragColor = vec4(v, 0.0, 1.0); }
                """);
        assertEquals("position", program.attributes.get(0).name);
    }
}
