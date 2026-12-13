package dev.jayanpatel.flagon.platform;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.FileSystems;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Set;

public final class Files {

    private Files() {
    }

    public static FileChannel getChannel(FileInputStream stream) {
        throw refuse();
    }

    public static FileChannel getChannel(FileOutputStream stream) {
        throw refuse();
    }

    public static FileChannel getChannel(RandomAccessFile file) {
        throw refuse();
    }

    public static SeekableByteChannel newByteChannel(Path path, OpenOption... options)
            throws IOException {
        return newByteChannel(path, Set.of(options));
    }

    public static SeekableByteChannel newByteChannel(Path path,
            Set<? extends OpenOption> options, FileAttribute<?>... attributes) throws IOException {
        if (path.getFileSystem() != FileSystems.getDefault()) {
            return path.getFileSystem().provider().newByteChannel(path, options, attributes);
        }
        return FileChannel.open(path, options, attributes);
    }

    private static UnsupportedCapabilityException refuse() {
        return new UnsupportedCapabilityException(
                "a page has no file handle to seek over: read the file as a stream instead. see"
                        + " flagon-nu.vercel.app/docs");
    }
}
