package dev.jayanpatel.flagon.sandbox;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengles.GLES30.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import org.lwjgl.opengles.GLES;
import org.lwjgl.system.MemoryStack;

// gl es paths the other demos leave out; every check prints a yes or no
public final class GlesCoverageProgram implements Program {
    private static final int SIZE = 16;

    private static final String FLAT_VERTEX = """
            #version 300 es
            layout(location = 0) in vec2 position;
            void main() {
                gl_Position = vec4(position, 0.0, 1.0);
            }
            """;

    private static final String WHITE = """
            #version 300 es
            precision mediump float;
            out vec4 color;
            void main() {
                color = vec4(1.0);
            }
            """;

    private static final String POINT_VERTEX = """
            #version 300 es
            void main() {
                gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
                gl_PointSize = 8.0;
            }
            """;

    private static final String POINT_COORDINATES = """
            #version 300 es
            precision mediump float;
            out vec4 color;
            void main() {
                color = vec4(gl_PointCoord, 0.0, 1.0);
            }
            """;

    private static final String INSTANCED_VERTEX = """
            #version 300 es
            layout(location = 0) in vec2 position;
            layout(location = 1) in float shift;
            void main() {
                gl_Position = vec4(position * 0.25 + vec2(shift, 0.0), 0.0, 1.0);
            }
            """;

    private static final String UNSIGNED_TEXELS = """
            #version 300 es
            precision mediump float;
            precision highp usampler2D;
            uniform usampler2D texels;
            out vec4 color;
            void main() {
                uvec4 fetched = texelFetch(texels, ivec2(1, 0), 0);
                uvec4 sampled = texture(texels, vec2(0.25, 0.5));
                color = vec4(fetched.r, sampled.g, 0.0, 255.0) / 255.0;
            }
            """;

    private static final String SHADOW = """
            #version 300 es
            precision mediump float;
            precision highp sampler2DShadow;
            uniform sampler2DShadow depths;
            out vec4 color;
            void main() {
                float far = texture(depths, vec3(0.5, 0.5, 0.5));
                float near = texture(depths, vec3(0.5, 0.5, 0.1));
                color = vec4(far, near, 0.0, 1.0);
            }
            """;

    private static final String GREEN = """
            #version 300 es
            precision mediump float;
            out vec4 color;
            void main() {
                color = vec4(0.0, 1.0, 0.0, 1.0);
            }
            """;

    private static final String LEVEL_TWO = """
            #version 300 es
            precision mediump float;
            uniform sampler2D levels;
            out vec4 color;
            void main() {
                color = textureLod(levels, vec2(0.5), 2.0);
            }
            """;

    private static final String UNIFORMS = """
            #version 300 es
            precision mediump float;
            struct Light { float weights[3]; bool on; mat2 turn; };
            uniform Light light;
            out vec4 color;
            void main() {
                color = vec4(light.weights[1], light.on ? 1.0 : 0.0, light.turn[1][0], 1.0);
            }
            """;

    private ConsoleSink console;

    @Override
    public String id() {
        return "glescoverage";
    }

    @Override
    public String description() {
        return "draws gl es 3.0 paths the other demos leave out and reads each back";
    }

    @Override
    public void run(String[] arguments) {
        console = Platforms.get().console();
        glfwInit();
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_ES_API);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 0);
        long window = glfwCreateWindow(64, 64, "Flagon — gl es coverage", NULL, NULL);
        glfwMakeContextCurrent(window);
        GLES.createCapabilities();

        int target = target(GL_RGBA8);
        fanAndByteIndices();
        lineLoop();
        points();
        instances();
        unsignedTexels();
        shadow();
        stencil();
        mipmaps();
        floatReads();
        uniforms();
        unalignedWrites();
        glDeleteFramebuffers(target);

        int error = glGetError();
        console.info(error == GL_NO_ERROR ? "coverage: no gl errors"
                : "coverage: gl error 0x" + Integer.toHexString(error));
        glfwSwapBuffers(window);
        glfwDestroyWindow(window);
        glfwTerminate();
        console.info("coverage: done");
    }

    // a framebuffer with one color texture of the given format, bound and cleared
    private static int target(int format) {
        int framebuffer = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        int texture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexStorage2D(GL_TEXTURE_2D, 1, format, SIZE, SIZE);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);
        glViewport(0, 0, SIZE, SIZE);
        glClearColor(0, 0, 0, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        return framebuffer;
    }

    private static int positions(float... values) {
        int array = glGenVertexArrays();
        glBindVertexArray(array);
        glBindBuffer(GL_ARRAY_BUFFER, glGenBuffers());
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_ARRAY_BUFFER, stack.floats(values), GL_STATIC_DRAW);
        }
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0L);
        return array;
    }

    private static int[] pixel(int x, int y) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer rgba = stack.malloc(4);
            glReadPixels(x, y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, rgba);
            return new int[] {rgba.get(0) & 0xFF, rgba.get(1) & 0xFF, rgba.get(2) & 0xFF,
                rgba.get(3) & 0xFF};
        }
    }

    private static boolean lit(int[] pixel) {
        return pixel[0] > 200 && pixel[1] > 200 && pixel[2] > 200;
    }

    private static boolean dark(int[] pixel) {
        return pixel[0] < 40 && pixel[1] < 40 && pixel[2] < 40;
    }

    private static boolean near(int value, int expected) {
        return Math.abs(value - expected) <= 8;
    }

    private void fanAndByteIndices() {
        glUseProgram(link(FLAT_VERTEX, WHITE));
        positions(-1, -1, 1, -1, 1, 1, -1, 1);
        glDrawArrays(GL_TRIANGLE_FAN, 0, 4);
        boolean fan = lit(pixel(2, 13)) && lit(pixel(13, 2));
        glClear(GL_COLOR_BUFFER_BIT);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, glGenBuffers());
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, stack.bytes((byte) 0, (byte) 1, (byte) 2),
                    GL_STATIC_DRAW);
        }
        glDrawElements(GL_TRIANGLES, 3, GL_UNSIGNED_BYTE, 0L);
        boolean bytes = lit(pixel(13, 2)) && dark(pixel(2, 13));
        console.info("coverage: fan " + fan + ", byte indices " + bytes);
    }

    private void lineLoop() {
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(link(FLAT_VERTEX, WHITE));
        float low = -1 + 1f / SIZE;
        float high = 1 - 1f / SIZE;
        // the closing segment is the left edge
        positions(low, high, high, high, high, low, low, low);
        glDrawArrays(GL_LINE_LOOP, 0, 4);
        console.info("coverage: line loop closes " + lit(pixel(0, SIZE / 2)) + ", inside clear "
                + dark(pixel(SIZE / 2, SIZE / 2)));
    }

    private void points() {
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(link(POINT_VERTEX, POINT_COORDINATES));
        glBindVertexArray(glGenVertexArrays());
        glDrawArrays(GL_POINTS, 0, 1);
        int[] topLeft = pixel(SIZE / 2 - 3, SIZE / 2 + 2);
        int[] bottomRight = pixel(SIZE / 2 + 2, SIZE / 2 - 3);
        boolean covered = !dark(pixel(SIZE / 2, SIZE / 2));
        console.info("coverage: point covers " + covered + ", coordinates run right "
                + (bottomRight[0] > topLeft[0]) + " and down " + (bottomRight[1] > topLeft[1]));
    }

    private void instances() {
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(link(INSTANCED_VERTEX, WHITE));
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glBindBuffer(GL_ARRAY_BUFFER, glGenBuffers());
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_ARRAY_BUFFER, stack.floats(-0.5f, 0.5f), GL_STATIC_DRAW);
        }
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 1, GL_FLOAT, false, 0, 0L);
        // two instances share each shift
        glVertexAttribDivisor(1, 2);
        glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, 4);
        console.info("coverage: instances left " + lit(pixel(4, 8)) + ", right "
                + lit(pixel(12, 8)) + ", middle clear " + dark(pixel(8, 8)));
    }

    private void unsignedTexels() {
        glClear(GL_COLOR_BUFFER_BIT);
        int texture = glGenTextures();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8UI, 2, 1, 0, GL_RGBA_INTEGER,
                    GL_UNSIGNED_BYTE, stack.bytes((byte) 10, (byte) 200, (byte) 0, (byte) 0,
                            (byte) 90, (byte) 30, (byte) 0, (byte) 0));
        }
        int program = link(FLAT_VERTEX, UNSIGNED_TEXELS);
        glUseProgram(program);
        glUniform1i(glGetUniformLocation(program, "texels"), 0);
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        int[] read = pixel(8, 8);
        console.info("coverage: integer texels " + (near(read[0], 90) && near(read[1], 200)));
        glDeleteTextures(texture);
    }

    private void shadow() {
        int depth = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, depth);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, SIZE, SIZE, 0, GL_DEPTH_COMPONENT,
                GL_UNSIGNED_INT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);
        int depths = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, depths);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0);
        glDrawBuffers(GL_NONE);
        glClearDepthf(0.25f);
        glClear(GL_DEPTH_BUFFER_BIT);
        glClearDepthf(1);
        int framebuffer = target(GL_RGBA8);
        glBindTexture(GL_TEXTURE_2D, depth);
        int program = link(FLAT_VERTEX, SHADOW);
        glUseProgram(program);
        glUniform1i(glGetUniformLocation(program, "depths"), 0);
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        int[] read = pixel(8, 8);
        console.info("coverage: shadow compare behind " + (read[0] < 40) + ", in front "
                + (read[1] > 200));
        glDeleteFramebuffers(new int[] {depths, framebuffer});
    }

    private void stencil() {
        int framebuffer = target(GL_RGBA8);
        int stencil = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, stencil);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, SIZE, SIZE);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER,
                stencil);
        glClearStencil(0);
        glClear(GL_COLOR_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
        glEnable(GL_STENCIL_TEST);
        glUseProgram(link(FLAT_VERTEX, GREEN));
        // the left half marks the stencil without color
        positions(-1, -1, 0, -1, -1, 1, 0, 1);
        glStencilFunc(GL_ALWAYS, 1, 0xFF);
        glStencilOp(GL_KEEP, GL_KEEP, GL_REPLACE);
        glColorMask(false, false, false, false);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glColorMask(true, true, true, true);
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glStencilFunc(GL_EQUAL, 1, 0xFF);
        glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glDisable(GL_STENCIL_TEST);
        int[] left = pixel(4, 8);
        int[] right = pixel(12, 8);
        console.info("coverage: stencil passes " + (left[1] > 200) + ", stops "
                + (right[1] < 40));
        glDeleteFramebuffers(framebuffer);
        glDeleteRenderbuffers(stencil);
    }

    private void mipmaps() {
        int framebuffer = target(GL_RGBA8);
        int texture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texture);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer checker = stack.malloc(4 * 4 * 4);
            for (int texel = 0; texel < 16; texel++) {
                boolean red = (texel % 4 + texel / 4) % 2 == 0;
                checker.put((byte) (red ? 255 : 0)).put((byte) 0).put((byte) (red ? 0 : 255))
                        .put((byte) 255);
            }
            checker.flip();
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 4, 4, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                    checker);
        }
        glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        int program = link(FLAT_VERTEX, LEVEL_TWO);
        glUseProgram(program);
        glUniform1i(glGetUniformLocation(program, "levels"), 0);
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        int[] read = pixel(8, 8);
        console.info("coverage: mipmaps average " + (near(read[0], 128) && near(read[2], 128)));
        glDeleteTextures(texture);
        glDeleteFramebuffers(framebuffer);
    }

    private void floatReads() {
        int framebuffer = target(GL_RGBA32F);
        glClearColor(0.5f, 0.25f, 2.0f, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        glClearColor(0, 0, 0, 1);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer read = stack.mallocFloat(4);
            glReadPixels(1, 1, 1, 1, GL_RGBA, GL_FLOAT, read);
            console.info("coverage: float reads " + read.get(0) + " " + read.get(1) + " "
                    + read.get(2));
        }
        glDeleteFramebuffers(framebuffer);
    }

    private void uniforms() {
        int framebuffer = target(GL_RGBA8);
        int program = link(FLAT_VERTEX, UNIFORMS);
        glUseProgram(program);
        glUniform1f(glGetUniformLocation(program, "light.weights[1]"), 0.5f);
        glUniform1i(glGetUniformLocation(program, "light.on"), 1);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glUniformMatrix2fv(glGetUniformLocation(program, "light.turn"), false,
                    stack.floats(0, 0, 0.25f, 0));
        }
        positions(-1, -1, 1, -1, -1, 1, 1, 1);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        int[] read = pixel(8, 8);
        console.info("coverage: struct uniforms " + (near(read[0], 128) && read[1] > 240
                && near(read[2], 64)));
        glDeleteFramebuffers(framebuffer);
    }

    private void unalignedWrites() {
        int framebuffer = target(GL_RGBA8);
        glUseProgram(link(FLAT_VERTEX, WHITE));
        positions(-1, -1, 1, -1, 1, 1, -1, 1);
        int indices = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, indices);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, stack.bytes((byte) 0, (byte) 0, (byte) 0,
                    (byte) 0, (byte) 0), GL_DYNAMIC_DRAW);
            // three bytes at an odd offset make the bottom right triangle
            glBufferSubData(GL_ELEMENT_ARRAY_BUFFER, 1, stack.bytes((byte) 0, (byte) 1,
                    (byte) 2));
        }
        glDrawElements(GL_TRIANGLES, 3, GL_UNSIGNED_BYTE, 1L);
        console.info("coverage: odd buffer writes " + (lit(pixel(13, 2)) && dark(pixel(2, 13))));
        glDeleteFramebuffers(framebuffer);
    }

    private static int link(String vertex, String fragment) {
        int program = glCreateProgram();
        glAttachShader(program, compile(GL_VERTEX_SHADER, vertex));
        glAttachShader(program, compile(GL_FRAGMENT_SHADER, fragment));
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) != GL_TRUE) {
            throw new IllegalStateException("link failed: " + glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int compile(int stage, String source) {
        int shader = glCreateShader(stage);
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) != GL_TRUE) {
            throw new IllegalStateException("compile failed: " + glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
