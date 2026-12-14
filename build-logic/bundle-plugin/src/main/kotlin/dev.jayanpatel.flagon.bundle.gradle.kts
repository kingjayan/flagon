import dev.jayanpatel.flagon.build.BundleExtension
import dev.jayanpatel.flagon.build.DownloadFile
import dev.jayanpatel.flagon.build.FlagonVersions
import dev.jayanpatel.flagon.build.LargeCompiles
import dev.jayanpatel.flagon.build.WASI_ADAPTER_SHA256
import dev.jayanpatel.flagon.build.WASI_ADAPTER_URL
import dev.jayanpatel.flagon.build.RunMain
import dev.jayanpatel.flagon.build.UntrackedArguments
import dev.jayanpatel.flagon.build.WASM_FEATURES
import dev.jayanpatel.flagon.build.WriteHtml
import dev.jayanpatel.flagon.build.wasmOpt
import dev.jayanpatel.flagon.build.wasmTools
import org.teavm.gradle.api.JSModuleType
import org.teavm.gradle.api.OptimizationLevel
import org.teavm.gradle.api.SourceFilePolicy
import org.teavm.gradle.tasks.GenerateJavaScriptTask
import org.teavm.gradle.tasks.GenerateWasmGCTask
import org.teavm.gradle.tasks.TeaVMTask

plugins {
    java
    id("org.teavm")
}

check(JavaVersion.current() >= JavaVersion.VERSION_25) {
    "a flagon bundle needs gradle on java 25, and this build runs java ${JavaVersion.current()}. " +
        "Set toolchainVersion=25 in gradle/gradle-daemon-jvm.properties, or JAVA_HOME"
}

val bundle = extensions.create<BundleExtension>("bundle")
val mainSources = the<SourceSetContainer>()["main"]

// param names for reflection and .d.ts
tasks.named<JavaCompile>("compileJava") {
    options.compilerArgs.add("-parameters")
}

bundle.bundleName.convention(project.name.removePrefix("bundle-"))
bundle.resourcesFrom.convention(
    layout.dir(provider { mainSources.output.resourcesDir }),
)
bundle.reflectClasses.convention("")
bundle.reflectProxies.convention("")
bundle.reflectConverted.convention("")
bundle.reflectSerializable.convention("**")
bundle.compilerMemory.convention(1024)
bundle.fastAnalysis.convention(false)
bundle.shrinkCoroutineWasm.convention(true)
bundle.apartFrom.convention(0)
bundle.apart.convention("")
bundle.preserve.convention(providers.gradleProperty("flagon.preserve").orElse(""))
bundle.wasmOpt.convention(layout.file(providers.gradleProperty("flagon.wasmOpt").map(::File)))

bundle.html.convention(providers.gradleProperty("flagon.html").isPresent)
bundle.webgpu.convention(false)

// the merged flagon artifact carries the backend; in-tree bundles add the module
configurations.named("implementation") {
    withDependencies {
        val module = rootProject.findProject(":platform:webgpu")
        if (bundle.webgpu.get() && module != null) {
            add(project.dependencies.create(project(module.path)))
        }
    }
}

val bundlesDir = layout.buildDirectory.dir("flagon")
val releaseBuild = providers.gradleProperty("flagon.release").isPresent
val debugBuild = providers.gradleProperty("flagon.debug").isPresent
// precise analysis is most of a compile
val fastAnalysis = providers.gradleProperty("flagon.fastAnalysis").isPresent
val backendNames = listOf("wasm", "jspi", "js")
val backends = providers.gradleProperty("flagon.backends").orNull
    ?.split(",")?.map(String::trim)?.filter(String::isNotEmpty)
    ?: backendNames
require(backends.isNotEmpty() && backendNames.containsAll(backends)) {
    "flagon.backends takes a comma list of ${backendNames.joinToString()}, not '$backends'"
}
// a debug build's source map fits only one module
val sharedAnalysis = !debugBuild && backends.containsAll(listOf("wasm", "jspi"))
// wasm-opt would drop debug info
val shrinking = releaseBuild && !debugBuild
fun shrinks(variant: String): Provider<Boolean> =
    if (variant == "wasm") bundle.shrinkCoroutineWasm.map { it && shrinking } else provider { shrinking }

fun wasmDir(variant: String) = shrinks(variant).flatMap {
    if (it) layout.buildDirectory.dir("teavm/$variant") else bundlesDir.map { dir -> dir.dir(variant) }
}

val teavmClasspath = configurations.named("teavmClasspath")
val bundleTools = configurations.create("bundleTools")
val typesTool = configurations.create("typesTool")

val teavmPatched = configurations.create("teavmPatched") {
    isTransitive = false
}

val teavmCompiler = configurations.create("teavmCompiler") {
    exclude(group = "org.teavm", module = "teavm-core")
    exclude(group = "org.teavm", module = "teavm-jso-impl")
}

fun toolchain(module: String): Any =
    rootProject.findProject(":toolchain:$module")?.takeIf { it.group == "dev.jayanpatel.flagon" }
        ?.let { project(it.path) }
        ?: "dev.jayanpatel.flagon:toolchain:${FlagonVersions.flagon}"

val resourcePack = toolchain("resource-pack")
val patched = "dev.jayanpatel.flagon:teavm:${FlagonVersions.flagon}"

dependencies {
    bundleTools(resourcePack)
    typesTool(toolchain("js-types"))
    compileOnly(resourcePack)
    compileOnly(patched)

    add(teavmClasspath.name, patched)
    add(teavmClasspath.name, resourcePack)
    teavmPatched(patched)

    teavmCompiler("org.teavm:teavm-tooling:${FlagonVersions.teavm}")
    teavmCompiler(patched)
}

teavmClasspath.configure {
    exclude(group = "org.teavm", module = "teavm-core")
    exclude(group = "org.teavm", module = "teavm-jso-impl")
}

val reflectionProperties = provider {
    mapOf(
        "flagon.reflect.classes" to bundle.reflectClasses.get(),
        "flagon.reflect.proxies" to bundle.reflectProxies.get(),
        "flagon.reflect.converted" to bundle.reflectConverted.get(),
        "flagon.reflect.serializable" to bundle.reflectSerializable.get(),
        "flagon.preserve" to bundle.preserve.get(),
        "flagon.webgpu" to bundle.webgpu.get().toString(),
    )
}

teavm {
    js {
        mainClass.set(bundle.mainClass)
        outputDir.set(bundlesDir.map { it.dir("js") })
        relativePathInOutputDir.set("")
        targetFileName.set(bundle.bundleName.map { "$it.js" })
        moduleType.set(JSModuleType.ES2015)
        optimization.set(
            if (releaseBuild) OptimizationLevel.BALANCED else OptimizationLevel.NONE,
        )
        obfuscated.set(releaseBuild)
        strict.set(true)
        asyncEnabled.set(true)
        sourceMap.set(false)
        debugInformation.set(false)
        properties.putAll(reflectionProperties)
    }
    wasmGC {
        mainClass.set(bundle.mainClass)
        outputDir.set(wasmDir("wasm"))
        relativePathInOutputDir.set("")
        targetFileName.set(bundle.bundleName.map { "$it.wasm" })
        optimization.set(
            if (releaseBuild) OptimizationLevel.BALANCED else OptimizationLevel.NONE,
        )
        obfuscated.set(releaseBuild && !debugBuild)
        strict.set(true)
        asyncEnabled.set(true)
        sourceMap.set(debugBuild)
        sourceFilePolicy.set(SourceFilePolicy.COPY)
        debugInformation.set(false)
        copyRuntime.set(false)
        properties.putAll(reflectionProperties)
    }
}

val generateWasmGC = tasks.named<GenerateWasmGCTask>("generateWasmGC")

// teavm keys sources by absolute path
if (!debugBuild) {
    tasks.withType<GenerateWasmGCTask>().configureEach { sourceFiles.setFrom() }
}
tasks.withType<GenerateJavaScriptTask>().configureEach { sourceFiles.setFrom() }

val generateWasmJspi = if (sharedAnalysis) generateWasmGC else tasks.register<GenerateWasmGCTask>("generateWasmJspi") {
    description = "compile this module to webassembly gc that pauses with jspi"
    // copy wasm's settings, not a mapped task provider: that would wait for the wasm compile
    val wasm = generateWasmGC.get()
    classpath.from(wasm.classpath)
    mainClass.set(wasm.mainClass)
    outputDir.set(wasmDir("jspi").map { it.asFile })
    targetFileName.set(bundle.bundleName.map { "$it.wasm" })
    optimization.set(wasm.optimization)
    obfuscated.set(wasm.obfuscated)
    strict.set(wasm.strict)
    asyncEnabled.set(wasm.asyncEnabled)
    sourceMap.set(wasm.sourceMap)
    sourceFilePolicy.set(wasm.sourceFilePolicy)
    sourceFiles.from(wasm.sourceFiles)
    debugInformation.set(false)
    properties.putAll(wasm.properties)
    properties.put("flagon.jspi", "true")
}

val largeCompiles = gradle.sharedServices.registerIfAbsent(LargeCompiles.NAME, LargeCompiles::class) {
    maxParallelUsages.set(1)
}
// the project script sets compilerMemory after this plugin applies
afterEvaluate {
    if (bundle.compilerMemory.get() > LargeCompiles.THRESHOLD) {
        tasks.withType<TeaVMTask>().configureEach { usesService(largeCompiles) }
    }
}

tasks.withType<TeaVMTask>().configureEach {
    outOfProcess.set(true)
    processMemory.set(bundle.compilerMemory)
    val fast = fastAnalysis
    fastGlobalAnalysis.set(bundle.fastAnalysis.map { it || fast })
    daemonClasspath.setFrom(teavmCompiler)
    outputs.cacheIf { true }
    val rest = classpath.from.toTypedArray()
    classpath.setFrom(teavmPatched, *rest)
    // don't ship a stale debug map
    val out = outputDir
    doFirst { out.get().deleteRecursively() }
}

val writeCatalog = tasks.register<RunMain>("writeCatalog") {
    description = "list the programs the bundle carries"
    val out = layout.buildDirectory.file(bundle.bundleName.map { "flagon/$it.catalog.json" })
    runtimeClasspath.from(mainSources.runtimeClasspath)
    mainClass.set(bundle.catalogClass)
    outputs.file(out)
    outputs.cacheIf { true }
    paths.add(out)
}

val writeResourcePack = tasks.register<RunMain>("writeResourcePack") {
    description = "pack the files the bundle serves beside its classes"
    val out = layout.buildDirectory.file(bundle.bundleName.map { "flagon/$it.pack" })
    // the program's classes don't change the pack
    runtimeClasspath.from(bundleTools)
    dependsOn(mainSources.processResourcesTaskName)
    mainClass.set("dev.jayanpatel.flagon.pack.WriteResourcePack")
    inputs.files(bundle.resourcesFrom).withPropertyName("resources").optional()
        .withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(out)
    outputs.dir(layout.buildDirectory.dir(bundle.bundleName.map { "flagon/$it.files" }))
    outputs.cacheIf { true }
    paths.add(bundle.resourcesFrom)
    paths.add(out)
    paths.add(layout.buildDirectory.dir("transcoded"))
    arguments.add(bundle.apartFrom.map { "--apart-from=$it" })
    inputs.property("apart", bundle.apart)
    arguments.add(bundle.apart.map { "--apart=$it" })
    arguments.addAll(bundle.vorbisQuality.map { listOf("--vorbis-quality=$it") }.orElse(listOf()))
}

// the two wasm builds differ only in how they write out one analyzed program
if (sharedAnalysis) {
    generateWasmGC.configure {
        val jspi = wasmDir("jspi").zip(bundle.bundleName) { dir, name -> dir.file("$name.wasm") }
        properties.put(
            "flagon.jspi.output",
            jspi.zip(wasmDir("wasm")) { file, dir ->
                file.asFile.relativeTo(dir.asFile).invariantSeparatorsPath
            },
        )
        val written = wasmDir("jspi")
        outputs.dir(written).withPropertyName("jspi")
        doFirst { written.get().asFile.deleteRecursively() }
    }
}

val typesDir = layout.buildDirectory.dir("types")
val writeTypes = tasks.register<RunMain>("writeTypes") {
    description = "declare the javascript module's exports for typescript"
    val out = typesDir.zip(bundle.bundleName) { dir, name -> dir.file("js/$name.d.ts") }
    runtimeClasspath.from(mainSources.runtimeClasspath, typesTool)
    mainClass.set("dev.jayanpatel.flagon.types.WriteTypes")
    outputs.file(out)
    outputs.cacheIf { true }
    paths.add(out)
    arguments.add(bundle.mainClass)
}

fun optimizing(variant: String, compile: TaskProvider<GenerateWasmGCTask>): Provider<out Task> {
    if (!shrinking) {
        return compile
    }
    val optimize = tasks.register<Exec>("optimize${variant.replaceFirstChar { it.uppercase() }}") {
        description = "shrink the release $variant webassembly with binaryen"
        val name = bundle.bundleName.map { "$it.wasm" }
        val emitted = wasmDir(variant).zip(name) { dir, file -> dir.file(file) }
        val optimized = bundlesDir.zip(name) { dir, file -> dir.dir(variant).file(file) }
        dependsOn(compile)
        inputs.file(emitted).withPropertyName("emitted").withPathSensitivity(PathSensitivity.NONE)
        inputs.file(bundle.wasmOpt).withPropertyName("wasmOpt")
            .withPathSensitivity(PathSensitivity.NONE).optional()
        inputs.property("features", WASM_FEATURES)
        outputs.file(optimized)
        outputs.cacheIf { true }
        argumentProviders.add(objects.newInstance<UntrackedArguments>().apply {
            arguments.set(
                emitted.zip(optimized) { from, to ->
                    listOf(from.asFile.absolutePath, "-o", to.asFile.absolutePath) +
                        WASM_FEATURES + "-Os"
                },
            )
        })
        val configured = bundle.wasmOpt
        doFirst {
            executable = wasmOpt(configured.orNull?.asFile)
            optimized.get().asFile.parentFile.run { deleteRecursively(); mkdirs() }
        }
    }
    return shrinks(variant).flatMap { if (it) optimize else compile }
}

val optimizedWasm = optimizing("wasm", generateWasmGC)
val optimizedJspi = optimizing("jspi", generateWasmJspi)
val generateJavaScript = tasks.named("generateJavaScript")

fun html(backend: String, compile: Any): Provider<List<TaskProvider<WriteHtml>>> {
    val write = tasks.register<WriteHtml>("write${backend.replaceFirstChar { it.uppercase() }}Html") {
        description = "write the $backend build as one html file"
        dependsOn(compile, writeResourcePack)
        val extension = if (backend == "js") "js" else "wasm"
        bundleName.set(bundle.bundleName)
        this.backend.set(backend)
        code.set(bundlesDir.zip(bundle.bundleName) { dir, name -> dir.file("$backend/$name.$extension") })
        pack.set(bundlesDir.zip(bundle.bundleName) { dir, name -> dir.file("$name.pack") })
        apart.set(bundlesDir.zip(bundle.bundleName) { dir, name -> dir.dir("$name.files") })
        teavm.from(teavmPatched)
        output.set(bundlesDir.zip(bundle.bundleName) { dir, name -> dir.file("html/$name.$backend.html") })
    }
    return bundle.html.map { if (it) listOf(write) else listOf() }
}

val backendTasks = mapOf(
    "wasm" to listOf(optimizedWasm, html("wasm", optimizedWasm)),
    "jspi" to listOf(optimizedJspi, html("jspi", optimizedJspi)),
    "js" to listOf(generateJavaScript, html("js", generateJavaScript), writeTypes),
)
tasks.register("bundle") {
    group = "flagon"
    description = "compile this module to webassembly gc and to javascript (-Pflagon.backends picks some)"
    dependsOn(writeCatalog, writeResourcePack, backends.map(backendTasks::getValue))
}

tasks.register("bundleFast") {
    group = "flagon"
    description = "compile this module to webassembly gc only"
    dependsOn(writeCatalog, writeResourcePack, backendTasks.getValue("wasm"), backendTasks.getValue("jspi"))
}

val wasiDir = layout.buildDirectory.dir("wasi")
val generateWasi = tasks.register<GenerateWasmGCTask>("generateWasi") {
    description = "compile this module to a webassembly gc core module that imports wasi preview 1"
    val wasm = generateWasmGC.get()
    classpath.from(wasm.classpath)
    mainClass.set(bundle.wasiMainClass.orElse(bundle.mainClass))
    outputDir.set(layout.buildDirectory.dir("teavm/wasi").map { it.asFile })
    targetFileName.set(bundle.bundleName.map { "$it.core.wasm" })
    optimization.set(wasm.optimization)
    // wasm-tools rejects teavm's name section
    obfuscated.set(true)
    strict.set(wasm.strict)
    asyncEnabled.set(wasm.asyncEnabled)
    sourceMap.set(false)
    debugInformation.set(false)
    properties.putAll(wasm.properties)
    properties.put("flagon.wasi", "true")
    properties.put("flagon.jspi.output", "")
}

val wasiAdapter = tasks.register<DownloadFile>("wasiAdapter") {
    description = "fetch the wasmtime adapter from wasi preview 1 to preview 2"
    url.set(WASI_ADAPTER_URL)
    sha256.set(WASI_ADAPTER_SHA256)
    output.set(layout.buildDirectory.file("wasi-adapter/wasi_snapshot_preview1.command.wasm"))
}

val wasmToolsPath = providers.gradleProperty("flagon.wasmTools")
val core = generateWasi.flatMap { task ->
    task.outputDir.zip(task.targetFileName) { dir, name -> File(dir, name) }
}
val embedded = layout.buildDirectory.file("teavm/wasi/embedded.wasm")
val embedWasi = tasks.register<Exec>("embedWasi") {
    description = "embed the wit world of the module's @Export methods"
    dependsOn(generateWasi)
    inputs.files(generateWasi).withPropertyName("core").withPathSensitivity(PathSensitivity.NONE)
    outputs.file(embedded)
    argumentProviders.add(objects.newInstance<UntrackedArguments>().apply {
        arguments.set(core.zip(embedded) { wasm, out ->
            listOf("component", "embed", wasm.path.removeSuffix(".wasm") + ".wit", wasm.path,
                "--world", "bundle", "-o", out.asFile.path)
        })
    })
    val tools = wasmToolsPath
    doFirst { executable = wasmTools(tools.orNull) }
}

tasks.register<Exec>("wasi") {
    group = "flagon"
    description = "build this module as a wasi preview 2 component, with no javascript in it"
    dependsOn(embedWasi, wasiAdapter)
    val component = wasiDir.zip(bundle.bundleName) { dir, name -> dir.file("$name.wasm") }
    inputs.files(embedWasi).withPropertyName("embedded").withPathSensitivity(PathSensitivity.NONE)
    inputs.files(wasiAdapter).withPropertyName("adapter").withPathSensitivity(PathSensitivity.NONE)
    outputs.file(component)
    argumentProviders.add(objects.newInstance<UntrackedArguments>().apply {
        arguments.set(component.zip(wasiAdapter.flatMap { it.output }) { out, adapter ->
            listOf("--adapt", "wasi_snapshot_preview1=" + adapter.asFile.path, "-o",
                out.asFile.path)
        }.zip(embedded) { rest, from -> listOf("component", "new", from.asFile.path) + rest })
    })
    val tools = wasmToolsPath
    doFirst { executable = wasmTools(tools.orNull) }
}
