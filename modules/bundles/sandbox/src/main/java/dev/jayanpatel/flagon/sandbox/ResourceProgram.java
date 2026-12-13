package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class ResourceProgram implements Program {
    private static final String BESIDE = "greeting.txt";
    private static final String ABSOLUTE = "/dev/jayanpatel/flagon/sandbox/greeting.txt";

    @Override
    public String id() {
        return "resources";
    }

    @Override
    public String description() {
        return "reads a packed file as a stream and as a url";
    }

    @Override
    public void run(String[] arguments) throws IOException {
        ConsoleSink console = Platforms.get().console();
        console.info("resources: beside the class says " + read(getClass()
                .getResourceAsStream(BESIDE)));
        console.info("resources: the absolute name says " + read(getClass()
                .getResourceAsStream(ABSOLUTE)));
        console.info("resources: the loader says " + read(getClass().getClassLoader()
                .getResourceAsStream(ABSOLUTE.substring(1))));
        console.info("resources: a file nobody packed reads "
                + read(getClass().getResourceAsStream("/nothing-here.txt")));
        console.info("resources: the url beside the class opens "
                + read(open(getClass().getResource(BESIDE))));
        console.info("resources: the loader's url opens "
                + read(open(getClass().getClassLoader().getResource(ABSOLUTE.substring(1)))));
        console.info("resources: a file nobody packed has the url "
                + getClass().getResource("/nothing-here.txt"));
        walk();
        String[] apart = readApart().split("\n");
        console.info("resources: a file kept apart says " + apart[0] + " in " + apart.length
                + " lines");
    }

    private void walk() throws IOException {
        try {
            Path path = Path.of(getClass().getResource(BESIDE).toURI());
            console().info("resources: the url's path says " + Files.readString(path).trim());
            try (Stream<Path> beside = Files.walk(path.getParent())) {
                console().info("resources: the files beside it include "
                        + beside.filter(Files::isRegularFile).map(Path::getFileName)
                                .map(Path::toString).filter(name -> name.endsWith(".txt"))
                                .sorted().toList());
            }
            List<String> names = new ArrayList<>();
            for (Path name : path) {
                names.add(name.toString());
            }
            console().info("resources: the path's names are " + names);
            try (Stream<Path> found = Files.find(path.getParent(), 1,
                    (file, attributes) -> file.equals(path))) {
                console().info("resources: find sees the url's path " + found.count() + " time");
            }
            try (SeekableByteChannel channel = Files.newByteChannel(path)) {
                console().info("resources: a channel over it holds " + channel.size() + " bytes");
            }
        } catch (URISyntaxException invalid) {
            throw new IOException(invalid);
        }
    }

    private static ConsoleSink console() {
        return Platforms.get().console();
    }

    // loose files arrive late; reads fail until then
    private String readApart() throws IOException {
        for (int tries = 0; ; tries++) {
            try {
                return read(getClass().getResourceAsStream("apart.txt"));
            } catch (IOException early) {
                if (tries == 100) {
                    throw early;
                }
                sleep();
            }
        }
    }

    private static void sleep() throws IOException {
        try {
            Thread.sleep(50);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new IOException(stopped);
        }
    }

    private static InputStream open(URL url) throws IOException {
        return url == null ? null : url.openStream();
    }

    private static String read(InputStream stream) throws IOException {
        if (stream == null) {
            return "nothing";
        }
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).trim();
        }
    }
}
