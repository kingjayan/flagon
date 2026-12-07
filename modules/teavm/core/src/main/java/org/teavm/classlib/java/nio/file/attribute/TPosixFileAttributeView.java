package org.teavm.classlib.java.nio.file.attribute;

import java.io.IOException;
import java.util.Set;

public interface TPosixFileAttributeView extends TBasicFileAttributeView {

    @Override
    TPosixFileAttributes readAttributes() throws IOException;

    void setPermissions(Set<TPosixFilePermission> permissions) throws IOException;

    TUserPrincipal getOwner() throws IOException;

    void setOwner(TUserPrincipal owner) throws IOException;

    void setGroup(TGroupPrincipal group) throws IOException;
}
