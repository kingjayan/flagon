package org.teavm.classlib.java.nio.file.attribute;

import java.util.Set;

public interface TPosixFileAttributes extends TBasicFileAttributes {

    TUserPrincipal owner();

    TGroupPrincipal group();

    Set<TPosixFilePermission> permissions();
}
