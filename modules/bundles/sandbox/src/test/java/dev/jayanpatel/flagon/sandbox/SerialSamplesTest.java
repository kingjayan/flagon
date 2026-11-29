package dev.jayanpatel.flagon.sandbox;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SerialSamplesTest {
    private static final Path FIXTURE =
            Path.of("src/main/resources/dev/jayanpatel/flagon/sandbox/serial.bin");

    @Test
    void matchesJvmFixture() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(SerialSamples.graph());
        }
        if (Boolean.getBoolean("flagon.serial.update")) {
            Files.write(FIXTURE, bytes.toByteArray());
        }
        try (InputStream in = Files.newInputStream(FIXTURE)) {
            assertArrayEquals(in.readAllBytes(), bytes.toByteArray());
        }
    }
}
