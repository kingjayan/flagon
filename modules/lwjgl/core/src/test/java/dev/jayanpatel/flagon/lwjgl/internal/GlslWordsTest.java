package dev.jayanpatel.flagon.lwjgl.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class GlslWordsTest {

    @Test
    void replacesWholeWords() {
        assertEquals("b b b", GlslTranslator.replaceWord("a a a", "a", "b"));
    }

    @Test
    void skipsPartialWords() {
        assertEquals("ab ba a_b b", GlslTranslator.replaceWord("ab ba a_b a", "a", "b"));
    }

    @Test
    void returnsSameText() {
        String source = "void main() { }";

        assertSame(source, GlslTranslator.replaceWord(source, "a", "b"));
    }

    @Test
    void skipsReplacement() {
        assertEquals("texture_x(uv)", GlslTranslator.replaceWord("texture(uv)", "texture",
                "texture_x"));
    }

    @Test
    void keepsSurroundings() {
        assertEquals("f(x); g(x); h(x);",
                GlslTranslator.replaceWord("f(v); g(v); h(v);", "v", "x"));
    }

    @Test
    void replacesAtEdges() {
        assertEquals("x b x", GlslTranslator.replaceWord("a b a", "a", "x"));
    }
}
