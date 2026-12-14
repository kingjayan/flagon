package dev.jayanpatel.flagon.sandbox;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class Gl33DemoProgram implements Program {
    private static final int SIZE = 64;
    private static final int FRAMES = 10;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 position;
            uniform int shift;
            void main() {
                gl_Position = vec4(position + float(shift), 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            layout(std140) uniform Tint {
                vec4 tint;
            };
            uniform uint scale;
            uniform int shift;
            layout(location = 0) out vec4 targets[2];
            void main() {
                for (int at = 0; at < 2; at++) {
                    targets[at + shift] = at == 0 ? tint * float(scale)
                            : vec4(0.0, 1.0, 0.0, 1.0);
                }
            }
            """;

    private static final String TEXTURED = """
            #version 330 core
            uniform samplerCube faces;
            uniform sampler2DShadow depths;
            uniform samplerBuffer texels;
            uniform sampler2D cropped;
            out vec4 color;
            void main() {
                float near = texture(depths, vec3(0.5, 0.5, 0.25));
                float far = texture(depths, vec3(0.5, 0.5, 0.75));
                color = vec4(texture(faces, vec3(0.0, 1.0, 0.0)).g, near - far,
                        texelFetch(texels, 1).r, texture(cropped, vec2(0.5)).r);
            }
            """;

    private ConsoleSink console;

    @Override
    public String id() {
        return "gl33";
    }

    @Override
    public String description() {
        return "draws on a gl 3.3 core context through lwjgl 3's names and reads the results back";
    }

    @Override
    public void run(String[] arguments) {
        console = Platforms.get().console();
        glfwInit();
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        long window = glfwCreateWindow(SIZE, SIZE, "Flagon — gl 3.3", NULL, NULL);
        glfwMakeContextCurrent(window);
        GL.createCapabilities();

        int program = link(FRAGMENT);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer linked = stack.mallocInt(1);
            glGetProgramiv(program, GL_LINK_STATUS, linked);
            console.info("gl33: linked " + (linked.get(0) == GL_TRUE));
        }
        glUseProgram(program);
        int tint = uniformBlock(program);
        glUniform1ui(glGetUniformLocation(program, "scale"), 1);

        int array = glGenVertexArrays();
        glBindVertexArray(array);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBindBuffer(GL_ARRAY_BUFFER, glGenBuffers());
            glBufferData(GL_ARRAY_BUFFER, stack.floats(-1, -1, 1, -1, 1, 1, -1, 1),
                    GL_STATIC_DRAW);
        }
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0L);

        int framebuffer = twoTargets();
        draw();
        glReadBuffer(GL_COLOR_ATTACHMENT0);
        String first = pixel();
        glReadBuffer(GL_COLOR_ATTACHMENT1);
        console.info("gl33: targets read " + first + " and " + pixel());
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glClearBufferfv(GL_COLOR, 1, stack.floats(1, 1, 0, 1));
        }
        console.info("gl33: cleared target reads " + pixel());

        glBindBuffer(GL_UNIFORM_BUFFER, tint);
        ByteBuffer mapped = glMapBufferRange(GL_UNIFORM_BUFFER, 0, 16,
                GL_MAP_WRITE_BIT | GL_MAP_INVALIDATE_BUFFER_BIT);
        mapped.asFloatBuffer().put(new float[] {1, 0, 0, 1});
        glUnmapBuffer(GL_UNIFORM_BUFFER);
        draw();
        glReadBuffer(GL_COLOR_ATTACHMENT0);
        console.info("gl33: mapped block reads " + pixel());

        sampler();
        query();
        fence();
        textures();

        glBindFramebuffer(GL_READ_FRAMEBUFFER, framebuffer);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
        glBlitFramebuffer(0, 0, SIZE, SIZE, 0, 0, SIZE, SIZE, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glReadBuffer(GL_BACK);
        console.info("gl33: blit reads " + pixel());

        for (int frame = 0; frame < FRAMES && !glfwWindowShouldClose(window); frame++) {
            glfwSwapBuffers(window);
            glfwPollEvents();
        }
        int error = glGetError();
        console.info(error == GL_NO_ERROR ? "gl33: no gl errors"
                : "gl33: gl error 0x" + Integer.toHexString(error));
        glfwDestroyWindow(window);
        glfwTerminate();
        console.info("gl33: done");
    }

    private int uniformBlock(int program) {
        int block = glGetUniformBlockIndex(program, "Tint");
        glUniformBlockBinding(program, block, 0);
        int buffer = glGenBuffers();
        glBindBuffer(GL_UNIFORM_BUFFER, buffer);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_UNIFORM_BUFFER, stack.floats(0, 0, 1, 1), GL_DYNAMIC_DRAW);
        }
        glBindBufferBase(GL_UNIFORM_BUFFER, 0, buffer);
        console.info("gl33: block " + block + " of size "
                + glGetActiveUniformBlocki(program, block, GL_UNIFORM_BLOCK_DATA_SIZE));
        return buffer;
    }

    private int twoTargets() {
        int framebuffer = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        for (int target = 0; target < 2; target++) {
            int texture = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, texture);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, SIZE, SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0 + target, GL_TEXTURE_2D,
                    texture, 0);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glDrawBuffers(stack.ints(GL_COLOR_ATTACHMENT0, GL_COLOR_ATTACHMENT1));
        }
        console.info("gl33: framebuffer complete "
                + (glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE));
        glViewport(0, 0, SIZE, SIZE);
        return framebuffer;
    }

    private static void draw() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glDrawElements(GL_TRIANGLES, stack.shorts((short) 0, (short) 1, (short) 2,
                    (short) 0, (short) 2, (short) 3));
        }
    }

    private void sampler() {
        int sampler = glGenSamplers();
        glSamplerParameteri(sampler, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glBindSampler(0, sampler);
        console.info("gl33: sampler filter nearest "
                + (glGetSamplerParameteri(sampler, GL_TEXTURE_MIN_FILTER) == GL_NEAREST));
        glBindSampler(0, 0);
    }

    private void query() {
        int query = glGenQueries();
        glBeginQuery(GL_ANY_SAMPLES_PASSED, query);
        draw();
        glEndQuery(GL_ANY_SAMPLES_PASSED);
        console.info("gl33: samples passed " + glGetQueryObjectui(query, GL_QUERY_RESULT));
        glDeleteQueries(query);
    }

    private void textures() {
        int program = link(TEXTURED);
        glUseProgram(program);
        String[] names = {"faces", "depths", "texels", "cropped"};
        for (int unit = 0; unit < names.length; unit++) {
            glUniform1i(glGetUniformLocation(program, names[unit]), unit);
        }
        glActiveTexture(GL_TEXTURE0);
        cubeMap();
        glActiveTexture(GL_TEXTURE1);
        depthTexture();
        glActiveTexture(GL_TEXTURE2);
        textureBuffer();
        glActiveTexture(GL_TEXTURE3);
        croppedTexture();

        glBindFramebuffer(GL_FRAMEBUFFER, glGenFramebuffers());
        int target = glGenTextures();
        glActiveTexture(GL_TEXTURE4);
        glBindTexture(GL_TEXTURE_2D, target);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, SIZE, SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target, 0);
        draw();
        console.info("gl33: textures read " + pixel());
        glActiveTexture(GL_TEXTURE0);
    }

    private static void cubeMap() {
        glBindTexture(GL_TEXTURE_CUBE_MAP, glGenTextures());
        glTexParameteri(GL_TEXTURE_CUBE_MAP, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_CUBE_MAP, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_CUBE_MAP, GL_TEXTURE_WRAP_R, GL_CLAMP_TO_EDGE);
        int pixels = glGenBuffers();
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pixels);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer faces = stack.malloc(6 * 4);
            for (int face = 0; face < 6; face++) {
                faces.putInt(face * 4, face << 13);
            }
            glBufferData(GL_PIXEL_UNPACK_BUFFER, faces, GL_STATIC_DRAW);
        }
        for (int face = 0; face < 6; face++) {
            glTexImage2D(GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, 0, GL_RGBA8, 1, 1, 0, GL_RGBA,
                    GL_UNSIGNED_BYTE, face * 4L);
        }
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
    }

    private static void depthTexture() {
        int depths = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, depths);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT32, 1, 1, 0, GL_DEPTH_COMPONENT,
                GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);
        glBindFramebuffer(GL_FRAMEBUFFER, glGenFramebuffers());
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depths, 0);
        glClearDepth(0.5);
        glClear(GL_DEPTH_BUFFER_BIT);
    }

    private static void textureBuffer() {
        int buffer = glGenBuffers();
        glBindBuffer(GL_TEXTURE_BUFFER, buffer);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glBufferData(GL_TEXTURE_BUFFER, stack.bytes((byte) 10, (byte) 20), GL_STATIC_DRAW);
        }
        glBindTexture(GL_TEXTURE_BUFFER, glGenTextures());
        glTexBuffer(GL_TEXTURE_BUFFER, GL_R8, buffer);
    }

    private static void croppedTexture() {
        glBindTexture(GL_TEXTURE_2D, glGenTextures());
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 3);
        glPixelStorei(GL_UNPACK_SKIP_ROWS, 1);
        glPixelStorei(GL_UNPACK_SKIP_PIXELS, 2);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glTexImage2D(GL_TEXTURE_2D, 0, GL_R8, 1, 1, 0, GL_RED, GL_UNSIGNED_BYTE,
                    stack.bytes((byte) 1, (byte) 2, (byte) 3, (byte) 4, (byte) 5, (byte) 30));
        }
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glPixelStorei(GL_UNPACK_SKIP_ROWS, 0);
        glPixelStorei(GL_UNPACK_SKIP_PIXELS, 0);
    }

    private void fence() {
        long sync = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        int status = glClientWaitSync(sync, GL_SYNC_FLUSH_COMMANDS_BIT, 2_000_000_000L);
        console.info("gl33: fence signaled "
                + (status == GL_ALREADY_SIGNALED || status == GL_CONDITION_SATISFIED));
        glDeleteSync(sync);
    }

    private static String pixel() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer rgba = stack.malloc(4);
            glReadPixels(SIZE / 2, SIZE / 2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, rgba);
            return (rgba.get(0) & 0xFF) + " " + (rgba.get(1) & 0xFF) + " "
                    + (rgba.get(2) & 0xFF) + " " + (rgba.get(3) & 0xFF);
        }
    }

    private static int link(String fragmentSource) {
        int program = glCreateProgram();
        glAttachShader(program, compile(GL_VERTEX_SHADER, VERTEX));
        glAttachShader(program, compile(GL_FRAGMENT_SHADER, fragmentSource));
        glLinkProgram(program);
        return program;
    }

    private static int compile(int stage, String source) {
        int shader = glCreateShader(stage);
        ByteBuffer text = MemoryUtil.memUTF8(source);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            GL33C.nglShaderSource(shader, 1, stack.mallocPointer(1).put(0, text).address(), NULL);
        }
        MemoryUtil.memFree(text);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) != GL_TRUE) {
            throw new IllegalStateException("compile failed: " + glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
