package dev.jayanpatel.flagon.sandbox;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphicsChecksTest {
    private static final Path FIXTURE = Path.of("src/test/resources/graphics.txt");

    @Test
    void matchesJdkFixture() throws IOException {
        List<String> lines = GraphicsChecks.run();
        if (Boolean.getBoolean("flagon.graphics.update")) {
            Files.write(FIXTURE, lines);
        }
        assertEquals(Files.readAllLines(FIXTURE), lines);
    }
}
