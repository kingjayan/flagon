package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jayanpatel.flagon.lwjgl.internal.Framebuffers;
import dev.jayanpatel.flagon.lwjgl.internal.GLState;
import dev.jayanpatel.flagon.platform.graphics.EsContext;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

class CoreProfileTest {

    private RecordingGraphicsDevice device;

    @BeforeEach
    void setUp() {
        device = new RecordingGraphicsDevice();
        GLState.attach(device);
    }

    @AfterEach
    void tearDown() {
        GLState.detach();
    }

    @Test
    void bindsVao() {
        int array = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(array);
        assertEquals(array, GL30.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING));
        assertTrue(GL30.glIsVertexArray(array));
        GL30.glDeleteVertexArrays(array);
        assertEquals(0, GL30.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING));
        assertFalse(GL30.glIsVertexArray(array));
    }

    @Test
    void reportsGl32() {
        assertEquals(3, GL30.glGetInteger(GL30.GL_MAJOR_VERSION));
        assertEquals(2, GL30.glGetInteger(GL30.GL_MINOR_VERSION));
    }

    @Test
    void readsLimits() {
        device.es = (EsContext) Proxy.newProxyInstance(EsContext.class.getClassLoader(),
                new Class<?>[] {EsContext.class}, (proxy, method, arguments) ->
                        new double[] {(int) arguments[0] == 0x8A34 ? 256 : 0});
        assertEquals(256, GL30.glGetInteger(GL31.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT));
        assertEquals(4096, GL30.glGetInteger(GL30.GL_MAX_TEXTURE_SIZE));
    }

    @Test
    void tracksSwitchlessCaps() {
        GL30.glEnable(GL32.GL_TEXTURE_CUBE_MAP_SEAMLESS);
        GL30.glEnable(GL32.GL_PROGRAM_POINT_SIZE);
        GL30.glDisable(GL32.GL_PROGRAM_POINT_SIZE);
        assertTrue(GL30.glIsEnabled(GL32.GL_TEXTURE_CUBE_MAP_SEAMLESS));
        assertFalse(GL30.glIsEnabled(GL32.GL_PROGRAM_POINT_SIZE));
    }

    @Test
    void indexesExts() {
        device.extensions = "EXT_one EXT_two";
        assertEquals(2, GL30.glGetInteger(GL30.GL_NUM_EXTENSIONS));
        assertEquals("EXT_one", GL30.glGetStringi(GL30.GL_EXTENSIONS, 0));
        assertEquals("EXT_two", GL30.glGetStringi(GL30.GL_EXTENSIONS, 1));
        assertThrows(IndexOutOfBoundsException.class,
                () -> GL30.glGetStringi(GL30.GL_EXTENSIONS, 2));
    }

    @Test
    void reportsCapExts() {
        device.extensions = "EXT_one EXT_two";
        GLCapabilities capabilities = GL.createCapabilities();
        assertTrue(capabilities.OpenGL32);
        assertTrue(capabilities.hasExtension("EXT_two"));
        assertFalse(capabilities.hasExtension("EXT_three"));
        assertEquals(capabilities, GL.getCapabilities());
    }

    @Test
    void setsIntAttrib() {
        int program = program();
        int buffer = device.createBuffer();
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        bindArrayBuffer(buffer);
        GL30.glVertexAttribIPointer(0, 2, GL_INT, 8, 0L);
        GLState.get().attributes().slot(0).setEnabled(true);
        GL31.glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 4);
        assertTrue(recorded("integerAttributePointer 0 2 INT 8 0"));
        assertTrue(recorded("drawArraysInstanced TRIANGLES 0 3 4"));
        assertEquals(program, GLState.get().program());
    }

    @Test
    void setsDivisor() {
        program();
        int buffer = device.createBuffer();
        bindArrayBuffer(buffer);
        GL30.glVertexAttribIPointer(1, 1, GL_INT, 4, 0L);
        GLState.get().attributes().slot(1).setEnabled(true);
        GL33.glVertexAttribDivisor(1, 1);
        GL31.glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 2);
        assertTrue(recorded("attributeDivisor 1 1"));
    }

    @Test
    void rendersToFb() {
        int framebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        assertEquals(framebuffer, GL30.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING));
        assertTrue(GL30.glIsFramebuffer(framebuffer));

        int texture = device.createTexture();
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                GL30.GL_TEXTURE_2D, texture, 0);

        int renderbuffer = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, renderbuffer);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, 64, 64);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_RENDERBUFFER, renderbuffer);

        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE,
                GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        assertTrue(recorded("framebufferTexture COLOR " + texture + " 0"));
        assertTrue(recorded("renderbufferStorage DEPTH24 64x64"));
        assertTrue(recorded("framebufferRenderbuffer DEPTH " + renderbuffer));

        GL30.glDeleteFramebuffers(framebuffer);
        assertEquals(0, GL30.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING));
    }

    @Test
    void reportsIncompleteFb() {
        device.status =
                dev.jayanpatel.flagon.platform.graphics.FramebufferStatus.INCOMPLETE_ATTACHMENT;
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, GL30.glGenFramebuffers());
        assertEquals(GL30.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT,
                GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
    }

    @Test
    void rejectsSecondColorAttachment() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, GL30.glGenFramebuffers());
        assertThrows(UnsupportedOperationException.class,
                () -> GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,
                        GL30.GL_COLOR_ATTACHMENT0 + 1, GL30.GL_TEXTURE_2D, 1, 0));
    }

    @Test
    void rejectsNegDivisor() {
        assertThrows(IllegalArgumentException.class, () -> GL33.glVertexAttribDivisor(0, -1));
    }

    @Test
    void rejectsInstancedNoProgram() {
        assertThrows(UnsupportedOperationException.class,
                () -> GL31.glDrawArraysInstanced(GL_TRIANGLES, 0, 3, 2));
    }

    @Test
    void shiftsBaseVertex() {
        program();
        bindArrayBuffer(device.createBuffer());
        GL30.glVertexAttribIPointer(0, 2, GL_INT, 8, 0L);
        GL30.glVertexAttribIPointer(1, 1, GL_INT, 4, 0L);
        GLState.get().attributes().slot(0).setEnabled(true);
        GLState.get().attributes().slot(1).setEnabled(true);
        GL33.glVertexAttribDivisor(1, 1);
        GLState.get().bindBuffer(dev.jayanpatel.flagon.platform.graphics.BufferTarget.ELEMENT,
                device.createBuffer());
        GL32.glDrawElementsInstancedBaseVertex(GL_TRIANGLES, 3, GL_UNSIGNED_SHORT, 6L, 2, 5);
        assertTrue(recorded("integerAttributePointer 0 2 INT 8 40"));
        assertTrue(recorded("integerAttributePointer 1 1 INT 4 0"));
        assertTrue(recorded("drawElementsInstanced TRIANGLES 3 UNSIGNED_SHORT 6 2"));
    }

    @Test
    void fillsBufferTextureByRows() {
        RecordingEs es = new RecordingEs();
        device.es = es.context;
        es.answers.put("getBufferParameter", 2050L * Integer.BYTES);
        GL31.glBindTexture(GL31.GL_TEXTURE_BUFFER, device.createTexture());
        GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_R32I, 9);
        assertTrue(es.calls.contains("texImage2D 3553 0 33333 2048 2 0 36244 5124 null"),
                es.calls.toString());
        assertTrue(es.calls.contains("texSubImage2D 3553 0 0 0 2048 1 36244 5124 0"));
        assertTrue(es.calls.contains("texSubImage2D 3553 0 0 1 2 1 36244 5124 8192"));
    }

    @Test
    void keepsTextureBufferApartFromCopyWrite() {
        RecordingEs es = new RecordingEs();
        device.es = es.context;
        GL31.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 7);
        GL31.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 8);
        es.calls.clear();
        GL31.glBufferData(GL31.GL_COPY_WRITE_BUFFER, 4, GL31.GL_STATIC_DRAW);
        GL31.glBufferData(GL31.GL_TEXTURE_BUFFER, 8, GL31.GL_STATIC_DRAW);
        GL31.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
        assertEquals(List.of("bindBuffer 36663 7", "bufferData 36663 4 35044",
                "bindBuffer 36663 8", "bufferData 36663 8 35044", "bindBuffer 36663 7"), es.calls);
        GL31.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
    }

    @Test
    void bindsTexturesPastFixedUnits() {
        GL30.glActiveTexture(GL30.GL_TEXTURE0 + 9);
        GL30.glBindTexture(GL30.GL_TEXTURE_2D, device.createTexture());
        assertFalse(GL30.glIsEnabled(GL30.GL_TEXTURE_2D));
        assertThrows(UnsupportedOperationException.class,
                () -> GL30.glEnable(GL30.GL_TEXTURE_2D));
        GL30.glActiveTexture(GL30.GL_TEXTURE0);
    }

    @Test
    void uploadsCubeFaces() {
        RecordingEs es = new RecordingEs();
        device.es = es.context;
        int cube = device.createTexture();
        GL30.glBindTexture(GL30.GL_TEXTURE_CUBE_MAP, cube);
        GL30.glTexParameteri(GL30.GL_TEXTURE_CUBE_MAP, GL30.GL_TEXTURE_MIN_FILTER,
                GL30.GL_NEAREST);
        GL30.glTexImage2D(GL30.GL_TEXTURE_CUBE_MAP_POSITIVE_X + 1, 0, GL30.GL_RGBA8, 4, 2, 0,
                GL30.GL_RGBA, GL30.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        Framebuffers.attachTexture(Framebuffers.FRAMEBUFFER, Framebuffers.COLOR_ATTACHMENT0,
                GL30.GL_TEXTURE_CUBE_MAP_POSITIVE_X + 1, cube, 0, "glFramebufferTexture2D");
        assertTrue(es.calls.contains("bindTexture 34067 " + cube), es.calls.toString());
        assertTrue(es.calls.contains("texParameteri 34067 10241 9728"));
        assertTrue(es.calls.contains("texImage2D 34070 0 32856 4 2 0 6408 5121 null"));
        assertTrue(es.calls.contains("framebufferTexture2D 36160 36064 34070 " + cube + " 0"));
        assertEquals(cube, GL30.glGetInteger(GL30.GL_TEXTURE_BINDING_CUBE_MAP));
        assertEquals(4, GL30.glGetTexLevelParameteri(GL30.GL_TEXTURE_CUBE_MAP_POSITIVE_X, 0,
                GL30.GL_TEXTURE_WIDTH));
    }

    @Test
    void setsCompareMode() {
        RecordingEs es = new RecordingEs();
        device.es = es.context;
        GL30.glBindTexture(GL30.GL_TEXTURE_2D, device.createTexture());
        GL30.glTexImage2D(GL30.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32, 1, 1, 0,
                GL30.GL_DEPTH_COMPONENT, GL30.GL_FLOAT, (ByteBuffer) null);
        GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_COMPARE_MODE,
                GL30.GL_COMPARE_REF_TO_TEXTURE);
        assertTrue(es.calls.contains("texImage2D 3553 0 36012 1 1 0 6402 5126 null"),
                es.calls.toString());
        assertTrue(es.calls.contains("texParameteri 3553 34892 34894"));
    }

    @Test
    void cropsUnpackedRows() {
        GL30.glBindTexture(GL30.GL_TEXTURE_2D, device.createTexture());
        GL30.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, 2);
        GL30.glPixelStorei(GL30.GL_UNPACK_SKIP_PIXELS, 1);
        ByteBuffer pixels = ByteBuffer.allocateDirect(16);
        for (int i = 0; i < 16; i++) {
            pixels.put(i, (byte) i);
        }
        GL30.glTexSubImage2D(GL30.GL_TEXTURE_2D, 0, 0, 0, 1, 2, GL30.GL_RGBA,
                GL30.GL_UNSIGNED_BYTE, pixels);
        GL30.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, 0);
        GL30.glPixelStorei(GL30.GL_UNPACK_SKIP_PIXELS, 0);
        assertArrayEquals(new byte[] {4, 5, 6, 7, 12, 13, 14, 15}, device.lastRgba);
    }

    @Test
    void stampsTimestampQuery() {
        device.es = new RecordingEs().context;
        int query = GL33.glGenQueries();
        GL33.glQueryCounter(query, GL33.GL_TIMESTAMP);
        assertEquals(1, GL33.glGetQueryObjecti(query, GL33.GL_QUERY_RESULT_AVAILABLE));
        assertTrue(GL33.glGetQueryObjectui64(query, GL33.GL_QUERY_RESULT) > 0);
        GL33.glDeleteQueries(query);
    }

    @Test
    void rejectsFragOutputRename() {
        assertThrows(UnsupportedOperationException.class,
                () -> GL30.glBindFragDataLocation(1, 1, "colour"));
    }

    private static final int GL_TRIANGLES = 0x0004;
    private static final int GL_INT = 0x1404;
    private static final int GL_UNSIGNED_SHORT = 0x1403;

    private int program() {
        int program = device.createProgram();
        GLState.get().useProgram(program);
        return program;
    }

    private void bindArrayBuffer(int buffer) {
        GLState.get().bindBuffer(dev.jayanpatel.flagon.platform.graphics.BufferTarget.ARRAY,
                buffer);
    }

    private boolean recorded(String call) {
        List<String> calls = device.calls;
        return calls.contains(call);
    }
}
