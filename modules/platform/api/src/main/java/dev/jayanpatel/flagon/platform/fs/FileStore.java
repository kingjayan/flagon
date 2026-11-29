package dev.jayanpatel.flagon.platform.fs;

public interface FileStore {
    String name();

    boolean exists(String path);

    boolean isDirectory(String path);

    boolean isFile(String path);

    String[] list(String path);

    int size(String path);

    long lastModified(String path);

    byte[] read(String path);

    void write(String path, byte[] data);

    boolean createFile(String path);

    boolean createDirectory(String path);

    boolean delete(String path);

    boolean move(String from, String to);
}
