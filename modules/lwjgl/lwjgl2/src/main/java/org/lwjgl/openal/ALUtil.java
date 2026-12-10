package org.lwjgl.openal;

import java.util.List;

public final class ALUtil {

    private ALUtil() {
    }

    // the page has one device of each kind, so a list holds at most one name
    public static List<String> getStringList(long deviceHandle, int token) {
        String names = ALC10.alcGetString(deviceHandle, token);
        return names == null ? null : names.isEmpty() ? List.of() : List.of(names);
    }
}
