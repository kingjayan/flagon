package dev.jayanpatel.flagon.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReflectionWatchTest {
    @SuppressWarnings("unused")
    private static final class Sample {
        private int count;

        private Sample() {
        }

        void step() {
            count++;
        }
    }

    @Test
    void matchesDeclared() {
        assertEquals(Sample.class.getDeclaredMethods().length,
                ReflectionWatch.declaredMethods(Sample.class).length);
        assertEquals(Sample.class.getDeclaredFields().length,
                ReflectionWatch.declaredFields(Sample.class).length);
        assertEquals(Sample.class.getDeclaredConstructors().length,
                ReflectionWatch.declaredConstructors(Sample.class).length);
    }

    @Test
    void matchesPublic() {
        assertEquals(String.class.getMethods().length,
                ReflectionWatch.methods(String.class).length);
        assertEquals(String.class.getFields().length, ReflectionWatch.fields(String.class).length);
        assertEquals(String.class.getConstructors().length,
                ReflectionWatch.constructors(String.class).length);
    }

    // interfaces have no ctors either
    @Test
    void keepsEmptyIface() {
        assertEquals(0, ReflectionWatch.declaredMethods(Marker.class).length);
        assertTrue(Marker.class.isInterface());
    }

    interface Marker {
    }
}
