package org.lwjgl.vulkan;

import java.util.HashSet;
import java.util.Set;
import org.lwjgl.PointerBuffer;

final class Handles {
    private Handles() {
    }

    static Set<String> names(PointerBuffer names) {
        Set<String> all = new HashSet<>();
        if (names != null) {
            for (int at = names.position(); at < names.limit(); at++) {
                all.add(org.lwjgl.system.MemoryUtil.memUTF8(names.get(at)));
            }
        }
        return all;
    }
}
