package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocationCreateInfo;
import org.lwjgl.util.vma.VmaAllocationInfo;
import org.lwjgl.util.vma.VmaAllocatorCreateInfo;
import org.lwjgl.util.vma.VmaVulkanFunctions;

class VmaSurfaceTest {

    @Test
    void matchesRealVma() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (Class<?> ours : List.of(Vma.class, VmaAllocationCreateInfo.class,
                VmaAllocationInfo.class, VmaAllocatorCreateInfo.class, VmaVulkanFunctions.class)) {
            wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.vma", ours), ours));
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryConstant() throws Exception {
        assertEquals(List.of(), RealSurface.missingConstants(
                RealSurface.parse("flagon.vma", Vma.class), Vma.class));
    }
}
