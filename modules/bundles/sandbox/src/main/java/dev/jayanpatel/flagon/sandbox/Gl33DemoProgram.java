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
import org.lwjgl.system.MemoryStack;

/** an lwjgl 3 program on a gl 3.3 core context, by lwjgl 3's names, each result read back. */
public final class Gl33DemoProgram implements Program {

    private static final int SIZE = 64;
    private static final int FRAMES = 10;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 position;
            void main() {
                gl_Position = vec4(position, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            layout(std140) uniform Tint {
                vec4 tint;
            };
            uniform uint scale;
            layout(location = 0) out vec4 first;
            layout(location = 1) out vec4 second;
            void main() {
                first = tint * float(scale);
                second = vec4(0.0, 1.0, 0.0, 1.0);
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

        int program = link();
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

    /** a quad from client-side indices, which lwjgl 3 takes as a buffer */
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

    private static int link() {
        int program = glCreateProgram();
        glAttachShader(program, compile(GL_VERTEX_SHADER, VERTEX));
        glAttachShader(program, compile(GL_FRAGMENT_SHADER, FRAGMENT));
        glLinkProgram(program);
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
