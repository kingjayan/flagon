import dev.jayanpatel.flagon.build.UntrackedArguments
import java.util.Properties

// the build of every program in vendor/<name>/, named by settings.gradle.kts
plugins {
    id("flagon.bundle")
}

val appDir = rootProject.layout.projectDirectory.dir("modules/bundles/app")
val vendorDir = layout.projectDirectory
layout.buildDirectory.set(appDir.dir("build/${project.name}"))

// the program's jars win over its deps
fun programJars(): List<File> = listOf("*.jar", "deps/*.jar").flatMap { glob ->
    vendorDir.asFileTree.matching { include(glob) }.files.sorted()
}

val vendorJar = tasks.register<Zip>("vendorJar") {
    description = "fold the program's jars into one"
    from(provider { programJars().map { zipTree(it) } })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/*.EC")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    destinationDirectory.set(layout.buildDirectory.dir("vendor"))
    archiveFileName.set("app.jar")
}

val appEntry = configurations.create("appEntry")

sourceSets["main"].java.srcDir(appDir.dir("src/main/java"))

dependencies {
    implementation(project(":runtime"))
    implementation(project(":platform:browser"))

    implementation(project(":lwjgl:lwjgl2"))
    implementation(project(":lwjgl:lwjgl3"))
    implementation(project(":toolchain:socket-classlib"))
    implementation(project(":toolchain:http-classlib"))
    implementation(project(":toolchain:jdk-classlib"))
    implementation(project(":toolchain:nio-classlib"))
    implementation(project(":toolchain:awt-classlib"))
    implementation(project(":toolchain:sound-classlib"))
    implementation(project(":toolchain:crypto-classlib"))
    implementation(project(":toolchain:concurrent-classlib"))
    implementation(project(":toolchain:time-classlib"))
    implementation(project(":toolchain:reflect-policy"))
    implementation(project(":toolchain:jdk-shims"))
    implementation(files(vendorJar))
    appEntry(project(":toolchain:app-entry"))
    compileOnly(project(":toolchain:app-entry"))
}

val generatedSources = layout.buildDirectory.dir("generated/app")
val generatedResources = layout.buildDirectory.dir("generated/appResources")
val constructed = generatedResources.map { it.file("META-INF/flagon/constructed.txt") }

val writeAppEntry = tasks.register<JavaExec>("writeAppEntry") {
    description = "write the entry point from what the program's jars say about themselves"
    classpath = appEntry
    mainClass.set("dev.jayanpatel.flagon.appentry.WriteAppEntry")
    inputs.files(vendorDir.asFileTree.matching { include("*.jar", "deps/*.jar") })
        .withPropertyName("vendor").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(vendorDir.asFileTree.matching { include("assets/indexes/*.json") })
        .withPropertyName("assetIndexes").withPathSensitivity(PathSensitivity.NAME_ONLY)
    outputs.dir(generatedSources)
    outputs.dir(generatedResources)
    outputs.cacheIf { true }

    val reflect = providers.gradleProperty("flagon.app.reflect").orElse("")
    inputs.property("reflect", reflect)
    argumentProviders.add(objects.newInstance<UntrackedArguments>().apply {
        arguments.set(
            generatedSources.zip(constructed) { generated, classList ->
                listOf(
                    vendorDir.asFile.absolutePath,
                    generated.asFile.absolutePath,
                    classList.asFile.absolutePath,
                )
            }.zip(reflect) { paths, narrowing -> paths + narrowing },
        )
    })
}

sourceSets["main"].java.srcDir(writeAppEntry.map { generatedSources })
sourceSets["main"].resources.srcDir(writeAppEntry.map { generatedResources })

// key=value lines
fun vendorSetting(key: String): Provider<String> =
    providers.fileContents(vendorDir.file("bundle.properties")).asText.map { text ->
        Properties().apply { load(text.reader()) }.getProperty(key) ?: ""
    }.filter { it.isNotEmpty() }

// one glob per line
fun vendorGlobs(name: String, absent: String = ""): Provider<String> =
    providers.fileContents(vendorDir.file(name)).asText
        .map { text ->
            text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
                .joinToString(",")
        }.orElse(absent)

bundle {
    mainClass.set("dev.jayanpatel.flagon.app.AppMain")
    catalogClass.set("dev.jayanpatel.flagon.app.AppCatalog")
    resourcesFrom.set(vendorDir)
    compilerMemory.set(vendorSetting("compilerMemory").map(String::toInt).orElse(4096))
    fastAnalysis.set(vendorSetting("fastAnalysis").map(String::toBoolean).orElse(false))
    webgpu.set(vendorSetting("webgpu").map(String::toBoolean).orElse(false))
    shrinkCoroutineWasm.set(false)
    vorbisQuality.set(0)
    apartFrom.set(256 * 1024)
    apart.set(vendorGlobs("apart.txt"))
    reflectClasses.set(vendorGlobs("reflect.txt"))
    reflectSerializable.set(vendorGlobs("serial.txt", absent = "**"))
    preserve.set(providers.gradleProperty("flagon.preserve").orElse(vendorGlobs("preserve.txt")))
    reflectConverted.set(
        "java.lang.Boolean, java.lang.Byte, java.lang.Short, java.lang.Integer, "
            + "java.lang.Long, java.lang.Float, java.lang.Double, java.lang.String, java.io.File",
    )
}
