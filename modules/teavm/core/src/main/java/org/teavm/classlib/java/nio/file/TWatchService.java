package org.teavm.classlib.java.nio.file;

import java.io.Closeable;
import java.util.concurrent.TimeUnit;

public interface TWatchService extends Closeable {

    TWatchKey poll();

    TWatchKey poll(long timeout, TimeUnit unit) throws InterruptedException;

    TWatchKey take() throws InterruptedException;
}
