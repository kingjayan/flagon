package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.util.shaderc.Shaderc;
import org.lwjgl.util.shaderc.ShadercIncludeResolve;
import org.lwjgl.util.shaderc.ShadercIncludeResolveI;
import org.lwjgl.util.shaderc.ShadercIncludeResult;
import org.lwjgl.util.shaderc.ShadercIncludeResultRelease;
import org.lwjgl.util.shaderc.ShadercIncludeResultReleaseI;
import org.lwjgl.util.spvc.Spvc;
import org.lwjgl.util.spvc.SpvcReflectedResource;

class ShaderSurfaceTest {

    private static List<String> strays(String jar, List<Class<?>> classes) throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : classes) {
            wrong.addAll(RealSurface.strays(RealSurface.parse(jar, ours), ours));
        }
        return wrong;
    }

    @Test
    void matchesRealShaderc() throws Exception {
        assertEquals(List.of(), strays("flagon.shaderc", List.of(Shaderc.class,
                ShadercIncludeResolve.class, ShadercIncludeResolveI.class,
                ShadercIncludeResult.class, ShadercIncludeResultRelease.class,
                ShadercIncludeResultReleaseI.class)));
    }

    @Test
    void matchesRealSpvc() throws Exception {
        assertEquals(List.of(), strays("flagon.spvc", List.of(Spvc.class,
                SpvcReflectedResource.class, SpvcReflectedResource.Buffer.class)));
    }

    @Test
    void hasEveryConstant() throws Exception {
        List<String> missing = new ArrayList<>();
        missing.addAll(RealSurface.missingConstants(
                RealSurface.parse("flagon.shaderc", Shaderc.class), Shaderc.class));
        missing.addAll(RealSurface.missingConstants(
                RealSurface.parse("flagon.spvc", Spvc.class), Spvc.class));
        assertEquals(List.of(), missing);
    }
}
