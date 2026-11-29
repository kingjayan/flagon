package dev.jayanpatel.flagon.pausing;

import dev.jayanpatel.flagon.runtime.ProgramCatalog;

import java.io.IOException;

public final class PausingCatalog {
    private PausingCatalog() {
    }

    public static void main(String[] arguments) throws IOException {
        ProgramCatalog.writeTo(PausingMain.registry(), arguments[0]);
    }
}
