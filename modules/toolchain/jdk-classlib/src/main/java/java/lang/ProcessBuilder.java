package java.lang;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProcessBuilder {
    private List<String> command;
    private File directory;
    private boolean redirectErrorStream;
    private final Map<String, String> environment = new HashMap<>();

    public ProcessBuilder(List<String> command) {
        this.command = command;
    }

    public ProcessBuilder(String... command) {
        this.command = new ArrayList<>(List.of(command));
    }

    public ProcessBuilder command(List<String> command) {
        this.command = command;
        return this;
    }

    public ProcessBuilder command(String... command) {
        this.command = new ArrayList<>(List.of(command));
        return this;
    }

    public List<String> command() {
        return command;
    }

    public Map<String, String> environment() {
        return environment;
    }

    public File directory() {
        return directory;
    }

    public ProcessBuilder directory(File directory) {
        this.directory = directory;
        return this;
    }

    public boolean redirectErrorStream() {
        return redirectErrorStream;
    }

    public ProcessBuilder redirectErrorStream(boolean redirect) {
        redirectErrorStream = redirect;
        return this;
    }

    public Process start() throws IOException {
        throw new UnsupportedOperationException("a page starts no processes: there is no"
                + " operating system under it to start one on. see flagon-nu.vercel.app/docs");
    }
}
