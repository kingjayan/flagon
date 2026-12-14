package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

public final class FileSystemDemoProgram implements Program {
    private static final String HOME = "/flagon";
    private static final String COUNTER = HOME + "/runs.txt";

    @Override
    public String id() {
        return "files";
    }

    @Override
    public String description() {
        return "reads and writes files through java.io";
    }

    @Override
    public void run(String[] arguments) throws Exception {
        ConsoleSink console = Platforms.get().console();
        console.info("file store: " + Platforms.get().files().name());

        File home = new File(HOME);
        if (!home.exists() && !home.mkdir()) {
            throw new IllegalStateException("could not create " + HOME);
        }

        int run = count();
        console.info("run " + run);
        world(console, run);
        streams(console);
        randomAccess(console);
        channels(console);
        directories(console);
        console.info("files: done");
    }

    private int count() throws Exception {
        File counter = new File(COUNTER);
        int previous = 0;
        if (counter.isFile()) {
            previous = Integer.parseInt(read(counter).trim());
        }
        int run = previous + 1;
        try (FileOutputStream out = new FileOutputStream(counter)) {
            out.write(Integer.toString(run).getBytes(StandardCharsets.UTF_8));
        }
        return run;
    }

    private void streams(ConsoleSink console) throws Exception {
        File notes = new File(HOME, "notes.txt");
        try (FileOutputStream out = new FileOutputStream(notes)) {
            out.write("hello from java.io".getBytes(StandardCharsets.UTF_8));
        }
        console.info("wrote " + notes.getPath() + " (" + notes.length() + " bytes)");
        console.info("read back: " + read(notes));
    }

    private void randomAccess(ConsoleSink console) throws Exception {
        File notes = new File(HOME, "notes.txt");
        try (RandomAccessFile file = new RandomAccessFile(notes, "rw")) {
            file.seek(6);
            file.write("java.io says".getBytes(StandardCharsets.UTF_8));
        }
        console.info("after seek: " + read(notes));

        // like minecraft's region files
        File region = new File(HOME, "region.mca");
        if (region.exists() && !region.delete()) {
            throw new IllegalStateException("could not clear " + region.getPath());
        }
        try (RandomAccessFile file = new RandomAccessFile(region, "rw")) {
            file.writeInt(8192);
            file.seek(0);
            console.info("a missing file opened to write is made: " + region.exists()
                    + ", holding " + file.readInt());
        }
    }

    // too big to rewrite for one changed chunk
    private void world(ConsoleSink console, int run) throws Exception {
        try (RandomAccessFile file = new RandomAccessFile(new File(HOME, "world.mca"), "rw")) {
            if (file.length() == 0) {
                file.setLength(200_000);
            }
            file.seek(150_000);
            console.info("the chunk was saved by run " + file.readInt() + " of "
                    + file.length() + " bytes");
            file.seek(150_000);
            file.writeInt(run);
        }
    }

    private void channels(ConsoleSink console) throws Exception {
        try (SeekableByteChannel channel = Files.newByteChannel(Path.of(HOME, "notes.txt"))) {
            ByteBuffer word = ByteBuffer.allocate(7);
            channel.position(6).read(word);
            console.info("channel read: " + new String(word.array(), StandardCharsets.UTF_8));
        }

        // like minecraft's session.lock
        Path lock = Path.of(HOME, "session.lock");
        try (FileChannel channel = FileChannel.open(lock, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE); FileLock held = channel.tryLock()) {
            channel.truncate(0);
            channel.write(ByteBuffer.wrap("locked".getBytes(StandardCharsets.UTF_8)));
            console.info("lock held: " + held.isValid() + ", " + channel.size() + " bytes");
        }
    }

    private void directories(ConsoleSink console) throws Exception {
        File saves = new File(HOME, "saves");
        if (!saves.exists() && !saves.mkdir()) {
            throw new IllegalStateException("could not create " + saves.getPath());
        }
        File scratch = new File(HOME, "scratch.dat");
        try (FileOutputStream out = new FileOutputStream(scratch)) {
            out.write(new byte[] {1, 2, 3, 4});
        }

        File kept = new File(saves, "kept.dat");
        if (kept.exists() && !kept.delete()) {
            throw new IllegalStateException("could not clear " + kept.getPath());
        }
        console.info("renamed: " + scratch.renameTo(kept));

        String[] names = saves.list();
        Arrays.sort(names);
        console.info("saves holds " + Arrays.toString(names));
        console.info("scratch is gone: " + !scratch.exists());
        console.info("deleted kept.dat: " + kept.delete());
    }

    private static String read(File file) throws Exception {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int read = in.read(data);
            return new String(data, 0, Math.max(read, 0), StandardCharsets.UTF_8);
        }
    }
}
