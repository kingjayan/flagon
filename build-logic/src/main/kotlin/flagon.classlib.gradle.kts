import dev.jayanpatel.flagon.build.ClasslibExtension
import dev.jayanpatel.flagon.build.UntrackedArguments

import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Container

plugins {
    id("flagon.java")
    eclipse
}

val classlib = extensions.create<ClasslibExtension>("classlib")
classlib.module.convention("java.base")

tasks.withType<JavaCompile>().configureEach {
    options.release.set(null as Int?)
    sourceCompatibility = "25"
    targetCompatibility = "25"
    val patched = layout.projectDirectory.dir("src/main/java").asFile.absolutePath
    options.compilerArgumentProviders.add(objects.newInstance<UntrackedArguments>().apply {
        arguments.set(classlib.module.map {
            listOf("--add-reads", "$it=ALL-UNNAMED", "--patch-module", "$it=$patched")
        })
    })
}

// the ide reads no compiler arguments, so its model patches the module the same way
eclipse.classpath.file.whenMerged {
    val module = classlib.module.get()
    (this as Classpath).entries.filterIsInstance<Container>()
        .filter { it.path.startsWith("org.eclipse.jdt.launching.JRE_CONTAINER") }
        .forEach {
            it.entryAttributes["module"] = "true"
            it.entryAttributes["patch-module"] = "$module=${eclipse.project.name}"
            it.entryAttributes["add-reads"] = "$module=ALL-UNNAMED"
        }
}
