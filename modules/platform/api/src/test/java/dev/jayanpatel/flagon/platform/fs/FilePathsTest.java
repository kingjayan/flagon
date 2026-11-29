package dev.jayanpatel.flagon.platform.fs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilePathsTest {

    @Test
    void keepsAbsolute() {
        assertEquals("/a/b/c", FilePaths.normalize("/a/b/c"));
    }

    @Test
    void collapsesSeps() {
        assertEquals("/a/b", FilePaths.normalize("//a///b/"));
    }

    @Test
    void resolvesDots() {
        assertEquals("/a/c", FilePaths.normalize("/a/b/../c"));
        assertEquals("/a/b", FilePaths.normalize("/a/./b"));
    }

    /** posix stops at the root rather than reporting an error, and so does this. */
    @Test
    void clampsAtRoot() {
        assertEquals("/", FilePaths.normalize("/../.."));
        assertEquals("/a", FilePaths.normalize("/../a"));
    }

    @Test
    void rootsRelative() {
        assertEquals("/a/b", FilePaths.normalize("a/b"));
    }

    @Test
    void mapsEmptyToRoot() {
        assertEquals("/", FilePaths.normalize(""));
        assertEquals("/", FilePaths.normalize(null));
        assertTrue(FilePaths.isRoot("/./"));
    }

    @Test
    void splitsParentName() {
        assertEquals("/a/b", FilePaths.parent("/a/b/c.txt"));
        assertEquals("c.txt", FilePaths.name("/a/b/c.txt"));
    }

    @Test
    void handlesRootParent() {
        assertEquals("/", FilePaths.parent("/"));
        assertEquals("", FilePaths.name("/"));
        assertEquals("/", FilePaths.parent("/a"));
    }

    @Test
    void normalizesJoin() {
        assertEquals("/a/b", FilePaths.join("/a/", "b"));
        assertEquals("/a", FilePaths.join("/a/b", ".."));
    }
}
