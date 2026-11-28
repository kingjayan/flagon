package dev.jayanpatel.flagon.app;

import dev.jayanpatel.flagon.platform.browser.BrowserPlatform;
import dev.jayanpatel.flagon.runtime.FlagonRuntime;
import dev.jayanpatel.flagon.runtime.ProgramRegistry;

/**
 * entry point of bundle
 */
public final class AppMain {

    private AppMain() {
    }

    public static void main(String[] arguments) {
        FlagonRuntime.boot(BrowserPlatform.create(arguments), registry());
    }

    public static ProgramRegistry registry() {
        return AppEntry.registry();
    }
}
