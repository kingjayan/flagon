package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;

class VulkanSurfaceTest {

    // every class in org.lwjgl.vulkan, generated or written, nested buffers included
    private static List<Class<?>> vulkanClasses() throws Exception {
        Path folder = Path.of(VK10.class.getProtectionDomain().getCodeSource().getLocation()
                .toURI()).resolve("org/lwjgl/vulkan");
        List<Class<?>> classes = new ArrayList<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith(".class") && (!name.contains("$")
                        || name.endsWith("$Buffer.class"))) {
                    classes.add(Class.forName("org.lwjgl.vulkan."
                            + name.substring(0, name.length() - 6)));
                }
            }
        }
        return classes;
    }

    @Test
    void matchesRealVulkan() throws Exception {
        List<String> wrong = new ArrayList<>();
        Set<String> ours = Set.of("Handles", "Strings");
        List<Class<?>> classes = vulkanClasses();
        assertTrue(classes.size() > 500, classes.size() + " classes");
        for (Class<?> type : classes) {
            if (!ours.contains(type.getSimpleName())) {
                wrong.addAll(RealSurface.strays(RealSurface.parse("flagon.vulkan", type), type));
            }
        }
        wrong.addAll(RealSurface.strays(
                RealSurface.parse("flagon.glfw", GLFWVulkan.class), GLFWVulkan.class));
        assertEquals(List.of(), wrong);
    }

    @Test
    void hasEveryCoreConstant() throws Exception {
        List<String> missing = new ArrayList<>();
        for (Class<?> ours : List.of(VK10.class, VK11.class, VK12.class, VK13.class)) {
            missing.addAll(RealSurface.missingConstants(
                    RealSurface.parse("flagon.vulkan", ours), ours));
        }
        assertEquals(List.of(), missing);
    }
}
