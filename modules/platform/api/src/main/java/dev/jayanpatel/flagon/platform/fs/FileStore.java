package dev.jayanpatel.flagon.platform.fs;

import java.util.List;

public interface FileStore {
    String name();

    boolean exists(String path);

    boolean isDirectory(String path);

    boolean isFile(String path);

    String[] list(String path);

    int size(String path);

    long lastModified(String path);

    byte[] read(String path);

    // fewer bytes past the end
    byte[] read(String path, int offset, int count);

    void write(String path, byte[] data);

    // writes the parts in place, then ends the file at length
    void write(String path, List<FilePart> parts, int length);

    boolean createFile(String path);

    boolean createDirectory(String path);

    boolean delete(String path);

    boolean move(String from, String to);
}
