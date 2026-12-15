package dev.jayanpatel.flagon.build

import org.gradle.api.file.FileTree

class Patches(java: FileTree, resources: FileTree) {
    private val classes = HashSet<String>()
    private val files = HashSet<String>()

    init {
        java.visit { if (!isDirectory) classes += relativePath.pathString.removeSuffix(".java") }
        resources.visit { if (!isDirectory) files += relativePath.pathString }
    }

    fun replaces(path: String): Boolean {
        if (path in files) return true
        if (!path.endsWith(".class")) return false
        val name = path.removeSuffix(".class")
        return name in classes || name.substringBefore('$') in classes
    }
}
