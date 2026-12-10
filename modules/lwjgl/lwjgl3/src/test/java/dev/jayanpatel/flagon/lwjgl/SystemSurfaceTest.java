package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.Library;
import org.lwjgl.system.Platform;

class SystemSurfaceTest {

    @Test
    void matchesRealSystem() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : List.of(Configuration.class, Library.class, Platform.class,
                Platform.Architecture.class)) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.lwjgl", ours), ours));
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryConfiguration() throws Exception {
        assertEquals(List.of(), RealSurface.missingFields(
                RealSurface.parse("flagon.lwjgl", Configuration.class), Configuration.class));
    }

    @Test
    void keepsWhatIsSet() {
        assertNull(Configuration.SHARED_LIBRARY_EXTRACT_PATH.get());
        assertEquals("/tmp", Configuration.SHARED_LIBRARY_EXTRACT_PATH.get("/tmp"));

        Configuration.DEBUG_LOADER.set(true);

        assertEquals(true, Configuration.DEBUG_LOADER.get());
        Configuration.DEBUG_LOADER.set(null);
    }

    @Test
    void loadsLibrariesFromThePage() {
        Library.initialize();

        assertEquals("SDL3", Library.loadNative(Library.class, "org.lwjgl.sdl", "SDL3")
                .getName());
    }
}
