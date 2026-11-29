package dev.jayanpatel.flagon.sandbox;

public final class ConstructedByName {
    private final String label;

    public ConstructedByName() {
        this("unnamed");
    }

    public ConstructedByName(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
