package dev.jayanpatel.flagon.lwjgl;

import dev.jayanpatel.flagon.lwjgl.internal.GlslTranslator;
import dev.jayanpatel.flagon.platform.graphics.ShaderStage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlslTranslatorTest {
    @Test
    void dropsDesktopVersion() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                attribute vec3 position;
                void main() { gl_Position = vec4(position, 1.0); }
                """, ShaderStage.VERTEX);

        assertFalse(translated.contains("#version 120"), translated);
        assertTrue(translated.startsWith("#version 300 es\n"), translated);
        assertTrue(translated.contains("in vec3 position;"), translated);
    }

    @Test
    void upgradesLegacyToEs300() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                uniform sampler2D DiffuseSampler;
                uniform float Radius;
                varying vec2 texCoord;
                void main() {
                    vec4 blurred = vec4(0.0);
                    for (float r = -Radius; r <= Radius; r += 1.0) {
                        vec4 sample = texture2D(DiffuseSampler, texCoord + r);
                        blurred += sample;
                    }
                    gl_FragColor = blurred;
                }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("#version 300 es\n"), translated);
        assertTrue(translated.contains("in vec2 texCoord;"), translated);
        assertTrue(translated.contains("vec4 flagon_sample = texture(DiffuseSampler"), translated);
        assertTrue(translated.contains("blurred += flagon_sample;"), translated);
        assertTrue(translated.contains("flagon_FragColor = blurred;"), translated);
    }

    @Test
    void keepsLegacyNames() {
        String translated = GlslTranslator.toGlslEs("""
                #version 110
                uniform float flat;
                void main() { gl_Position = vec4(flat); }
                """, ShaderStage.VERTEX);

        assertTrue(translated.contains("uniform float flagon_flat;"), translated);
    }

    @Test
    void renamesEsReserved() {
        String translated = GlslTranslator.toGlslEs("""
                #version 330 core
                layout(location = 0) in vec3 position;
                flat out int patch;
                void main() { patch = 1; gl_Position = vec4(position, 1.0); }
                """, ShaderStage.VERTEX);

        assertTrue(translated.contains("layout(location = 0) in vec3 position;"), translated);
        assertTrue(translated.contains("flat out int flagon_patch;"), translated);
    }

    @Test
    void keepsEsVersion() {
        String source = """
                #version 300 es
                in vec3 position;
                void main() { gl_Position = vec4(position, 1.0); }
                """;

        assertEquals(source, GlslTranslator.toGlslEs(source, ShaderStage.VERTEX));
    }

    @Test
    void addsFragPrecision() {
        String translated = GlslTranslator.toGlslEs("""
                void main() { gl_FragColor = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("precision mediump float;"), translated);
    }

    @Test
    void keepsOwnPrecision() {
        String translated = GlslTranslator.toGlslEs("""
                precision highp float;
                void main() { gl_FragColor = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertFalse(translated.contains("mediump"), translated);
    }

    @Test
    void skipsVertPrecision() {
        String translated = GlslTranslator.toGlslEs(
                "void main() { gl_Position = vec4(0.0); }", ShaderStage.VERTEX);

        assertFalse(translated.contains("precision"), translated);
    }

    @Test
    void mapsBuiltinsToUniforms() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                void main() { gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }
                """, ShaderStage.VERTEX);

        assertTrue(translated.startsWith("#version 300 es"), translated);
        assertTrue(translated.contains("uniform mat4 u_modelView;"), translated);
        assertTrue(translated.contains("uniform mat4 u_projection;"), translated);
        assertTrue(translated.contains("layout(location = 0) in vec3 in_position;"), translated);
        assertTrue(translated.contains("(u_projection * u_modelView) * vec4(in_position, 1.0)"),
                translated);
        assertFalse(translated.contains("gl_Vertex"), translated);
    }

    @Test
    void mapsFtransform() {
        String translated = GlslTranslator.toGlslEs(
                "void main() { gl_Position = ftransform(); }", ShaderStage.VERTEX);

        assertTrue(translated.contains("vec4 flagon_ftransform()"), translated);
        assertTrue(translated.contains(
                "return u_projection * u_modelView * vec4(in_position, 1.0);"), translated);
        assertTrue(translated.contains("gl_Position = flagon_ftransform();"), translated);
    }

    @Test
    void detectsFixedFn() {
        assertTrue(GlslTranslator.readsFixedFunction(
                "void main() { gl_Position = ftransform(); }"));
        assertFalse(GlslTranslator.readsFixedFunction(
                "in vec4 a; void main() { gl_Position = a; }"));
    }

    @Test
    void rejectsUnbackedState() {
        UnsupportedOperationException thrown = assertThrows(UnsupportedOperationException.class,
                () -> GlslTranslator.toGlslEs("""
                        #version 120
                        void main() { gl_Position = gl_LightSource[0].position; }
                        """, ShaderStage.VERTEX));

        assertTrue(thrown.getMessage().contains("gl_LightSource"), thrown.getMessage());
    }

    @Test
    void linksVaryings() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                void main() { gl_FragColor = gl_Color * gl_TexCoord[0]; }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.contains("in vec4 flagon_frontColor;"), translated);
        assertTrue(translated.contains("in vec4 flagon_texCoord[4];"), translated);
        assertTrue(translated.contains("flagon_FragColor = flagon_frontColor * flagon_texCoord[0]"),
                translated);
    }

    @Test
    void mapsFogStruct() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                void main() { gl_FragColor = vec4(gl_Fog.color.rgb, gl_Fog.density); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.contains("uniform flagon_FogParameters u_fog;"), translated);
        assertTrue(translated.contains("u_fog.color.rgb"), translated);
    }

    @Test
    void mapsGlsl120Keywords() {
        String vertex = GlslTranslator.toGlslEs("""
                #version 120
                attribute float extra;
                varying vec2 uv;
                void main() { uv = gl_MultiTexCoord0.st; gl_Position = ftransform() * extra; }
                """, ShaderStage.VERTEX);

        assertTrue(vertex.contains("in float extra;"), vertex);
        assertTrue(vertex.contains("out vec2 uv;"), vertex);
    }

    @Test
    void keepsLookalikeIdent() {
        String source = "attribute vec4 gl_VertexOfMine;\nvoid main() { gl_Position = vec4(0.0); }";

        assertEquals(source, GlslTranslator.toGlslEs(source, ShaderStage.VERTEX));
    }

    @Test
    void ignoresLineComment() {
        String source = """
                #version 120
                // ported from gl_Vertex, which this no longer uses
                attribute vec3 position;
                void main() { gl_Position = vec4(position, 1.0); }
                """;

        String translated = GlslTranslator.toGlslEs(source, ShaderStage.VERTEX);

        assertTrue(translated.contains("// ported from gl_Vertex"), translated);
    }

    @Test
    void ignoresBlockComment() {
        String source = """
                /* the desktop original multiplied by gl_ModelViewProjectionMatrix
                   and read gl_Color */
                attribute vec3 position;
                void main() { gl_Position = vec4(position, 1.0); }
                """;

        assertEquals(source, GlslTranslator.toGlslEs(source, ShaderStage.VERTEX));
    }

    @Test
    void ignoresContinuedComment() {
        String source = "// the original read \\\ngl_Vertex\n"
                + "void main() { gl_Position = vec4(0.0); }";

        assertEquals(source, GlslTranslator.toGlslEs(source, ShaderStage.VERTEX));
    }

    @Test
    void ignoresCommentedVersion() {
        String translated = GlslTranslator.toGlslEs("""
                // this was #version 330 core on the desktop
                #version 120
                void main() { gl_FragColor = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("#version 300 es\n"), translated);
        assertFalse(translated.contains("#version 120"), translated);
        assertTrue(translated.contains("#version 330 core"), translated);
    }

    @Test
    void ignoresCommentedPrecision() {
        String translated = GlslTranslator.toGlslEs("""
                /* precision highp float; */
                void main() { gl_FragColor = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("precision mediump float;"), translated);
    }

    @Test
    void endsAtOpenComment() {
        String source = "void main() { gl_FragColor = vec4(1.0); }\n/* gl_Color";

        assertEquals(source, GlslTranslator.toGlslEs(source, ShaderStage.VERTEX));
    }

    @Test
    void keepsDivision() {
        String translated = GlslTranslator.toGlslEs(
                "void main() { gl_Position = gl_Vertex / 2.0; }", ShaderStage.VERTEX);

        assertTrue(translated.contains("vec4(in_position, 1.0) / 2.0"), translated);
    }

    @Test
    void upgradesCoreVert() {
        String translated = GlslTranslator.toGlslEs("""
                #version 150 core
                in vec3 position;
                out vec2 uv;
                void main() { gl_Position = vec4(position, 1.0); }
                """, ShaderStage.VERTEX);

        assertTrue(translated.startsWith("#version 300 es\n"), translated);
        assertFalse(translated.contains("150"), translated);
        assertTrue(translated.contains("in vec3 position;"), translated);
        assertFalse(translated.contains("precision"), translated);
    }

    @Test
    void upgradesCoreFrag() {
        String translated = GlslTranslator.toGlslEs("""
                #version 150 core
                uniform sampler2D atlas;
                in vec2 uv;
                void main() { gl_FragColor = texture2D(atlas, uv); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("#version 300 es\nprecision highp float;\n"), translated);
        assertTrue(translated.contains("out vec4 flagon_FragColor;"), translated);
        assertTrue(translated.contains("flagon_FragColor = texture(atlas, uv);"), translated);
        assertFalse(translated.contains("gl_FragColor"), translated);
        assertFalse(translated.contains("texture2D("), translated);
    }

    @Test
    void keepsOwnOutput() {
        String translated = GlslTranslator.toGlslEs("""
                #version 150 core
                precision mediump float;
                out vec4 colour;
                void main() { colour = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertFalse(translated.contains("flagon_FragColor"), translated);
        assertFalse(translated.contains("precision highp float;"), translated);
    }

    @Test
    void keepsExtFirst() {
        String translated = GlslTranslator.toGlslEs("""
                #version 150 core
                #extension GL_ARB_explicit_attrib_location : require
                in vec2 uv;
                void main() { gl_FragColor = vec4(uv, 0.0, 1.0); }
                """, ShaderStage.FRAGMENT);

        int extension = translated.indexOf("#extension");
        assertTrue(extension >= 0, translated);
        assertTrue(extension < translated.indexOf("precision highp float;"), translated);
        assertTrue(extension < translated.indexOf("out vec4 flagon_FragColor;"), translated);
    }

    @Test
    void capsAtGlsl330() {
        assertTrue(GlslTranslator.toGlslEs("#version 330 core\nvoid main() {}\n",
                ShaderStage.VERTEX).startsWith("#version 300 es"));

        UnsupportedOperationException thrown = assertThrows(UnsupportedOperationException.class,
                () -> GlslTranslator.toGlslEs("#version 400 core\nvoid main() {}\n",
                        ShaderStage.VERTEX));
        assertTrue(thrown.getMessage().contains("400"), thrown.getMessage());
    }

    @Test
    void mapsFragData() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                void main() { gl_FragData[0] = vec4(1.0); gl_FragData[1] = vec4(0.5); }
                """, ShaderStage.FRAGMENT);
        assertTrue(translated.contains("layout(location = 0) out vec4 flagon_FragData[4];"),
                translated);
        assertTrue(translated.contains("flagon_FragData[1] = vec4(0.5)"), translated);
    }

    @Test
    void widensIntLiteral() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                uniform sampler2D DiffuseSampler;
                varying vec2 texCoord;
                float half(float h) { return 2; }
                void main() {
                    vec4 c = texture2D(DiffuseSampler, texCoord);
                    float f = 1;
                    float g = 2 - abs(f * 6.0 - 2.0);
                    if (f != 0) { g *= half(1) * -3; }
                    vec4 color = c * clamp(f, 0.5, 2) + pow(g, 2);
                    gl_FragColor = vec4(color.rgb, 1);
                }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.contains("{ return 2.0; }"), translated);
        assertTrue(translated.contains("float f = 1.0;"), translated);
        assertTrue(translated.contains("float g = 2.0 - abs"), translated);
        assertTrue(translated.contains("if (f != 0.0) { g *= half(1.0) * -3.0; }"), translated);
        assertTrue(translated.contains("clamp(f, 0.5, 2.0) + pow(g, 2.0)"), translated);
        assertTrue(translated.contains("vec4(color.rgb, 1)"), translated);
    }

    @Test
    void placesPrecisionAfterExt() {
        String translated = GlslTranslator.toGlslEs("""
                #extension GL_EXT_gpu_shader4 : enable
                void main() { gl_FragColor = vec4(1.0); }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.startsWith("#extension GL_EXT_gpu_shader4 : enable\n"
                + "precision mediump float;\n"), translated);
    }

    @Test
    void keepsIntLiteral() {
        String translated = GlslTranslator.toGlslEs("""
                #version 120
                uniform float weights[4];
                uniform int count;
                varying float shade;
                void main() {
                    float sum = 0.0;
                    for (int i = 0; i < 4; i++) {
                        sum += weights[i + 1] * float(count / 2);
                    }
                    gl_FragColor = vec4(sum * shade, max(count, 1), 0.0, 1.0);
                }
                """, ShaderStage.FRAGMENT);

        assertTrue(translated.contains("for (int i = 0; i < 4; i++)"), translated);
        assertTrue(translated.contains("weights[i + 1] * float(count / 2)"), translated);
        assertTrue(translated.contains("max(count, 1)"), translated);
    }

    @Test
    void readsBufferSamplerAsTexture() {
        String translated = GlslTranslator.toGlslEs("""
                #version 330
                uniform isamplerBuffer Faces;
                uniform sampler2D Other;
                void main() {
                    int cell = texelFetch(Faces, gl_VertexID).r + texelFetch( Faces , 1).g;
                    gl_Position = texelFetch(Other, ivec2(0), 0) * float(cell);
                }
                """, ShaderStage.VERTEX);

        assertTrue(translated.contains("uniform isampler2D Faces;"), translated);
        assertTrue(translated.contains("precision highp isampler2D;"), translated);
        assertTrue(translated.contains("flagon_texelFetch(Faces, gl_VertexID)"), translated);
        assertTrue(translated.contains("flagon_texelFetch( Faces , 1)"), translated);
        assertTrue(translated.contains(" texelFetch(Other, ivec2(0), 0)"), translated);
        assertFalse(translated.contains("samplerBuffer"), translated);
    }

    @Test
    void copiesOutputsIndexedByVariable() {
        String fragment = GlslTranslator.toGlslEs("""
                #version 330 core
                layout(location = 0) out vec4 targets[2];
                void main() {
                    for (int i = 0; i < 2; i++) {
                        targets[i] = vec4(float(i));
                    }
                }
                """, ShaderStage.FRAGMENT);

        assertTrue(fragment.contains("layout(location = 0) out vec4 targets[2]; "
                + "vec4 flagonHeldtargets[2];"), fragment);
        assertTrue(fragment.contains("flagonHeldtargets[i] = vec4(float(i));"), fragment);
        assertTrue(fragment.contains("targets[1] = flagonHeldtargets[1];"), fragment);
        assertTrue(fragment.contains("void flagon_main() {"), fragment);
    }

    @Test
    void keepsOutputsIndexedByConstant() {
        String fragment = GlslTranslator.toGlslEs("""
                #version 330 core
                layout(location = 0) out vec4 targets[2];
                void main() {
                    targets[0] = vec4(1.0);
                }
                """, ShaderStage.FRAGMENT);

        assertFalse(fragment.contains("flagonHeld"), fragment);
        assertTrue(fragment.contains("precision highp int;"), fragment);
    }

    @Test
    void rejectsNullSrc() {
        assertThrows(IllegalArgumentException.class,
                () -> GlslTranslator.toGlslEs(null, ShaderStage.VERTEX));
    }
}
