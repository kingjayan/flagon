package dev.jayanpatel.flagon.runtime;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleStreamsTest {
    private final List<String> lines = new ArrayList<>();

    private final ConsoleSink console =
            (level, message, error) -> lines.add(level + ": " + message);

    @AfterEach
    void tearDown() {
        ConsoleStreams.restore();
    }

    @Test
    void mapsPrintln() {
        ConsoleStreams.install(console);
        System.out.println("hello from the application");

        assertEquals(List.of("INFO: hello from the application"), lines);
    }

    @Test
    void mapsStderr() {
        ConsoleStreams.install(console);
        System.err.println("something went wrong");

        assertEquals(List.of("ERROR: something went wrong"), lines);
    }

    @Test
    void joinsPartials() {
        ConsoleStreams.install(console);
        System.out.print("one ");
        System.out.print("line");
        assertTrue(lines.isEmpty(), "a line without an end was reported early");

        System.out.println();
        assertEquals(List.of("INFO: one line"), lines);
    }

    @Test
    void splitsLines() {
        ConsoleStreams.install(console);
        System.out.println("first\nsecond");

        assertEquals(List.of("INFO: first", "INFO: second"), lines);
    }

    @Test
    void splitsLongLines() {
        ConsoleStreams.install(console);
        System.out.print("a".repeat(8192) + "b\r\n");

        assertEquals(List.of("INFO: " + "a".repeat(8192), "INFO: b"), lines);
    }

    @Test
    void keepsMultibyte() {
        ConsoleStreams.install(console);
        System.out.println("héllo ☃");

        assertEquals(List.of("INFO: héllo ☃"), lines);
    }

    @Test
    void flushesTrailing() {
        ConsoleStreams.install(console);
        System.out.print("no newline here");
        ConsoleStreams.restore();

        assertEquals(List.of("INFO: no newline here"), lines);
    }

    @Test
    void restoresStreams() {
        java.io.PrintStream original = System.out;
        ConsoleStreams.install(console);
        assertNotSame(original, System.out);

        ConsoleStreams.restore();
        assertSame(original, System.out);
    }

    @Test
    void keepsOrigOnReinstall() {
        java.io.PrintStream original = System.out;
        ConsoleStreams.install(console);
        ConsoleStreams.install(console);
        ConsoleStreams.restore();

        assertSame(original, System.out);
    }
}
