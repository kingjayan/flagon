package org.lwjgl.system;

import dev.jayanpatel.flagon.reflect.Reflectable;

final class MemoryManage {

    private MemoryManage() {
    }

    // minecraft untracks memory through this by reflection; the page allocator tracks nothing
    @Reflectable
    static final class DebugAllocator {

        private DebugAllocator() {
        }

        static long untrack(long address) {
            return 0L;
        }
    }
}
