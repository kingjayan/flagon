package org.example.library;

import org.example.absent.MissingFactory;

public final class Factories {
    private static final MissingFactory MADE = () -> "made";

    private Factories() {
    }

    public static boolean made() {
        return MADE != null;
    }
}
