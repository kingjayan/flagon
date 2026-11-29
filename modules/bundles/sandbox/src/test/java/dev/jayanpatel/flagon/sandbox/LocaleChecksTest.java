package dev.jayanpatel.flagon.sandbox;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocaleChecksTest {
    private static final Path FIXTURE = Path.of("src/test/resources/locale.txt");

    @Test
    void matchesJdkFixture() throws IOException {
        List<String> lines = LocaleChecks.run();
        if (Boolean.getBoolean("flagon.locale.update")) {
            Files.write(FIXTURE, lines);
        }
        assertEquals(Files.readAllLines(FIXTURE), lines);
    }
}
