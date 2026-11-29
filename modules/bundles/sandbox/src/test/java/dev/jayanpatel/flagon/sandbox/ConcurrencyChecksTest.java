package dev.jayanpatel.flagon.sandbox;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConcurrencyChecksTest {
    private static final Path FIXTURE = Path.of("src/test/resources/concurrency.txt");

    @Test
    void matchesJdkFixture() throws IOException {
        List<String> lines = ConcurrencyChecks.run();
        if (Boolean.getBoolean("flagon.concurrency.update")) {
            Files.write(FIXTURE, lines);
        }
        assertEquals(Files.readAllLines(FIXTURE), lines);
    }
}
