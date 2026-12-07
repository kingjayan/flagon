package dev.jayanpatel.flagon.platform;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;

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

    private static UnsupportedCapabilityException refuse() {
        return new UnsupportedCapabilityException(
                "a page has no file handle to seek over: read the file as a stream instead. see"
                        + " flagon-nu.vercel.app/docs");
    }
}
