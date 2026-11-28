package dev.jayanpatel.flagon.build

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipFile

private const val LOADER = "org/teavm/backend/wasm/wasm-gc-module-runtime.js"

/** writes one build of a bundle as one html file, with its code and resources inside */
@CacheableTask
abstract class WriteHtml : DefaultTask() {

    @get:Input
    abstract val bundleName: Property<String>

    @get:Input
    abstract val backend: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val code: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val pack: RegularFileProperty

    @get:Internal
    abstract val apart: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    val apartFiles get() = apart.asFileTree

    /** the patched teavm, which holds the webassembly loader */
    @get:Classpath
    abstract val teavm: ConfigurableFileCollection

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun write() {
        val files = buildList {
            if (backend.get() != "js") {
                add(embed("id=\"loader\"", gzip(loader())))
            }
            add(embed("id=\"code\"", gzip(code.get().asFile.readBytes())))
            add(embed("id=\"pack\"", pack.get().asFile.readBytes().ifEmpty { gzip(ByteArray(0)) }))
            apartFiles.files.sortedBy(File::getName).forEach {
                add(embed("id=\"apart-${it.name}\" data-apart=\"${it.name}\"", gzip(it.readBytes())))
            }
        }
        val page = WriteHtml::class.java.getResource("page.html")!!.readText()
        output.get().asFile.writeText(
            page.replace("@title@", bundleName.get()).replace("@backend@", backend.get())
                .replace("@files@", files.joinToString("\n")),
        )
    }

    private fun loader(): ByteArray = teavm.files.firstNotNullOf { jar ->
        ZipFile(jar).use { zip -> zip.getEntry(LOADER)?.let { zip.getInputStream(it).readBytes() } }
    }

    private fun embed(attributes: String, bytes: ByteArray) =
        "<script type=\"text/plain\" $attributes>${Base64.getEncoder().encodeToString(bytes)}</script>"

    private fun ByteArray.ifEmpty(other: () -> ByteArray) = if (isEmpty()) other() else this

    private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(bytes) }
    }.toByteArray()
}
