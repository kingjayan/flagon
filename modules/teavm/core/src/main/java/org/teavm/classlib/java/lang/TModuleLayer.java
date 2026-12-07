package org.teavm.classlib.java.lang;

import java.util.Optional;
import java.util.Set;

public final class TModuleLayer {
    private static final TModuleLayer BOOT = new TModuleLayer();

    private TModuleLayer() {
    }

    public static TModuleLayer boot() {
        return BOOT;
    }

    public Optional<TModule> findModule(String name) {
        return TModule.BASE.getName().equals(name) ? Optional.of(TModule.BASE) : Optional.empty();
    }

    public Set<TModule> modules() {
        return Set.of(TModule.BASE);
    }
}
