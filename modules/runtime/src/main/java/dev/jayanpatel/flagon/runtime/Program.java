package dev.jayanpatel.flagon.runtime;

public interface Program {
    String id();

    String description();

    void run(String[] arguments) throws Exception;
}
