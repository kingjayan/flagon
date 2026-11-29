package dev.jayanpatel.flagon.types;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WriteTypes {
    private WriteTypes() {
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out.getParent());
        Files.writeString(out, new Declarations(WriteTypes.class.getClassLoader()).module(args[1]));
    }
}
