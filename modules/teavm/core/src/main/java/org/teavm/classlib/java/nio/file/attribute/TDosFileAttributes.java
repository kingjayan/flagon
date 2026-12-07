package org.teavm.classlib.java.nio.file.attribute;

public interface TDosFileAttributes extends TBasicFileAttributes {

    boolean isReadOnly();

    boolean isHidden();

    boolean isArchive();

    boolean isSystem();
}
