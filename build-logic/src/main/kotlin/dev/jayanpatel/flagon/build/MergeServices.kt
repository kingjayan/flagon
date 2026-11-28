package dev.jayanpatel.flagon.build

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.util.zip.ZipFile

/** joins the service files of several jars, so one jar can name every provider */
@CacheableTask
abstract class MergeServices : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val jars: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun merge() {
        val services = sortedMapOf<String, MutableList<String>>()
        jars.forEach { jar ->
            ZipFile(jar).use { zip ->
                zip.stream().filter { !it.isDirectory && it.name.startsWith("META-INF/services/") }
                    .forEach { entry ->
                        services.getOrPut(entry.name) { mutableListOf() } +=
                            zip.getInputStream(entry).reader().readLines().filter(String::isNotBlank)
                    }
            }
        }
        val root = output.get().asFile
        root.deleteRecursively()
        services.forEach { (name, providers) ->
            root.resolve(name).apply { parentFile.mkdirs() }
                .writeText(providers.joinToString("\n", postfix = "\n"))
        }
    }
}
