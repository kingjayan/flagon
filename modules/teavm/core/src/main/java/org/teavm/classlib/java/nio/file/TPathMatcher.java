package org.teavm.classlib.java.nio.file;

@FunctionalInterface
public interface TPathMatcher {

    boolean matches(TPath path);
}
