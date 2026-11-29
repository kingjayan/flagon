package dev.jayanpatel.flagon.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassLoadersTest {

    private final ClassLoader loader = ClassLoadersTest.class.getClassLoader();

    @Test
    void findsKeptClass() throws Exception {
        String name = ClassLoaders.class.getName();

        assertEquals(ClassLoaders.class, ClassLoaders.loadClass(loader, name));
    }

    @Test
    void explainsMissingClass() {
        ClassNotFoundException thrown = assertThrows(ClassNotFoundException.class,
            () -> ClassLoaders.loadClass(loader, "com.example.NeverCompiled"));

        assertTrue(thrown.getMessage().contains("nothing is loaded at runtime"));
        assertTrue(thrown.getMessage().contains("flagon.reflect.classes"));
    }

    @Test
    void findsNoResCopies() {
        assertFalse(ClassLoaders.getResources(loader, "META-INF/services/anything")
                .hasMoreElements());
    }
}
