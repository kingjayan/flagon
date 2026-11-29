package dev.jayanpatel.flagon.app;

import dev.jayanpatel.flagon.runtime.ProgramCatalog;

import java.io.IOException;

// run by the build, not the page
public final class AppCatalog {
    private AppCatalog() {
    }

    public static void main(String[] arguments) throws IOException {
        ProgramCatalog.writeTo(AppMain.registry(), arguments[0]);
    }
}
