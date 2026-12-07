package org.teavm.classlib.java.nio.file.attribute;

import java.util.EnumSet;
import java.util.Set;

public final class TPosixFilePermissions {

    private static final String LETTERS = "rwxrwxrwx";

    private TPosixFilePermissions() {
    }

    public static String toString(Set<TPosixFilePermission> permissions) {
        StringBuilder text = new StringBuilder();
        for (TPosixFilePermission permission : TPosixFilePermission.values()) {
            text.append(permissions.contains(permission) ? LETTERS.charAt(permission.ordinal()) : '-');
        }
        return text.toString();
    }

    public static Set<TPosixFilePermission> fromString(String text) {
        if (text.length() != LETTERS.length()) {
            throw new IllegalArgumentException("Invalid mode");
        }
        Set<TPosixFilePermission> permissions = EnumSet.noneOf(TPosixFilePermission.class);
        for (TPosixFilePermission permission : TPosixFilePermission.values()) {
            char c = text.charAt(permission.ordinal());
            if (c == LETTERS.charAt(permission.ordinal())) {
                permissions.add(permission);
            } else if (c != '-') {
                throw new IllegalArgumentException("Invalid mode");
            }
        }
        return permissions;
    }

    public static TFileAttribute<Set<TPosixFilePermission>> asFileAttribute(
            Set<TPosixFilePermission> permissions) {
        Set<TPosixFilePermission> value = EnumSet.copyOf(permissions);
        return new TFileAttribute<>() {
            @Override
            public String name() {
                return "posix:permissions";
            }

            @Override
            public Set<TPosixFilePermission> value() {
                return value;
            }
        };
    }
}
