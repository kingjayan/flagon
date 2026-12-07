package org.teavm.classlib.java.nio.file;

import java.io.IOException;

public interface TWatchable {

    TWatchKey register(TWatchService watcher, TWatchEvent.Kind<?>... events) throws IOException;
}
