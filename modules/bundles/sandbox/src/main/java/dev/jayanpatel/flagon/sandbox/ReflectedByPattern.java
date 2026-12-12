package dev.jayanpatel.flagon.sandbox;

import java.util.List;
import org.example.library.Named;

public final class ReflectedByPattern {
    @Named("plain")
    public String greeting = "named by pattern";

    public List<String> names = List.of();

    public String greet() {
        return greeting;
    }
}
