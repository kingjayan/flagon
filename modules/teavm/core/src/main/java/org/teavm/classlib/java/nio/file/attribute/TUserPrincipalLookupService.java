package org.teavm.classlib.java.nio.file.attribute;

import java.io.IOException;

public abstract class TUserPrincipalLookupService {

    protected TUserPrincipalLookupService() {
    }

    public abstract TUserPrincipal lookupPrincipalByName(String name) throws IOException;

    public abstract TGroupPrincipal lookupPrincipalByGroupName(String group) throws IOException;
}
