package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.runtime.ProgramCatalog;

import java.io.IOException;

// run by the build, not the page
public final class SandboxCatalog {
    private SandboxCatalog() {
    }

    public static void main(String[] arguments) throws IOException {
        ProgramCatalog.writeTo(SandboxMain.registry(), arguments[0]);
    }
}
