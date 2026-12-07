package dev.jayanpatel.flagon.platform;

import java.util.function.Predicate;
import java.util.regex.Pattern;

// teavm's Pattern stops at java 8
public final class Patterns {

    private Patterns() {
    }

    public static Predicate<String> asPredicate(Pattern pattern) {
        return text -> pattern.matcher(text).find();
    }

    public static Predicate<String> asMatchPredicate(Pattern pattern) {
        return text -> pattern.matcher(text).matches();
    }
}
