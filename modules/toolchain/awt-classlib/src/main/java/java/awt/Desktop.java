package java.awt;

import java.io.IOException;
import java.net.URI;

// a page opens links through the browser, not a desktop
public class Desktop {

    public enum Action {
        OPEN, EDIT, PRINT, MAIL, BROWSE, APP_EVENT_FOREGROUND, APP_EVENT_HIDDEN, APP_EVENT_REOPENED,
        APP_EVENT_SCREEN_SLEEP, APP_EVENT_SYSTEM_SLEEP, APP_EVENT_USER_SESSION, APP_ABOUT,
        APP_PREFERENCES, APP_OPEN_FILE, APP_PRINT_FILE, APP_OPEN_URI, APP_QUIT_HANDLER,
        APP_QUIT_STRATEGY, APP_SUDDEN_TERMINATION, APP_REQUEST_FOREGROUND, APP_HELP_VIEWER,
        APP_MENU_BAR, BROWSE_FILE_DIR, MOVE_TO_TRASH
    }

    private Desktop() {
    }

    public static boolean isDesktopSupported() {
        return false;
    }

    public static Desktop getDesktop() {
        throw new UnsupportedOperationException("a page has no desktop");
    }

    public boolean isSupported(Action action) {
        return false;
    }

    public void browse(URI uri) throws IOException {
        throw new UnsupportedOperationException("a page has no desktop");
    }
}
