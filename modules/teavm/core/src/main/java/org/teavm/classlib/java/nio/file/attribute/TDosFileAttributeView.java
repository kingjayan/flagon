package org.teavm.classlib.java.nio.file.attribute;

import java.io.IOException;

public interface TDosFileAttributeView extends TBasicFileAttributeView {

    void setReadOnly(boolean value) throws IOException;

    void setHidden(boolean value) throws IOException;

    void setSystem(boolean value) throws IOException;

    void setArchive(boolean value) throws IOException;
}
