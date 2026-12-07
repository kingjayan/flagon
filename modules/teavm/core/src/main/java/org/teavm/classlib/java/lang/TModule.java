package org.teavm.classlib.java.lang;

import java.util.Set;

// java.base, and one unnamed module for the program
public final class TModule {
    static final TModule BASE = new TModule("java.base");
    static final TModule UNNAMED = new TModule(null);

    private final String name;

    private TModule(String name) {
        this.name = name;
    }

    static TModule of(String className) {
        return className.startsWith("java.") || className.startsWith("javax.") ? BASE : UNNAMED;
    }

    public String getName() {
        return name;
    }

    public boolean isNamed() {
        return name != null;
    }

    public TModuleLayer getLayer() {
        return isNamed() ? TModuleLayer.boot() : null;
    }

    public TClassLoader getClassLoader() {
        return isNamed() ? null : TClassLoader.getSystemClassLoader();
    }

    public boolean isExported(String packageName) {
        return true;
    }

    public boolean isOpen(String packageName) {
        return true;
    }

    public boolean canRead(TModule other) {
        return true;
    }

    public Set<String> getPackages() {
        return Set.of();
    }

    @Override
    public String toString() {
        return isNamed() ? "module " + name : "unnamed module";
    }
}
