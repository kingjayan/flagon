package dev.jayanpatel.flagon.sandbox;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CryptoChecksTest {
    private static final Path FIXTURE = Path.of("src/test/resources/crypto.txt");

    @Test
    void matchesJdkFixture() throws IOException {
        List<String> lines = CryptoChecks.run();
        if (Boolean.getBoolean("flagon.crypto.update")) {
            Files.write(FIXTURE, lines);
        }
        assertEquals(Files.readAllLines(FIXTURE), lines);
    }
}
