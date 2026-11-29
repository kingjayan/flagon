plugins {
    id("flagon.java")
    id("dev.jayanpatel.flagon.bundle")
}

// own group so :bundles:wasi and :platform:wasi don't clash
group = "dev.jayanpatel.flagon.bundles"

val web = rootProject.layout.projectDirectory.dir("web")
val bundle = the<dev.jayanpatel.flagon.build.BundleExtension>()
bundle.wasmOpt.set(web.file("node_modules/.bin/wasm-opt"))

tasks.withType<Exec>().matching { it.name.startsWith("optimize") }.configureEach {
    // wrapper script, stable across binaryen versions
    inputs.file(web.file("node_modules/binaryen/package.json")).withPropertyName("binaryen")
        .withPathSensitivity(PathSensitivity.NONE).optional()
    val wasmOpt = web.file("node_modules/.bin/wasm-opt").asFile
    doFirst { check(wasmOpt.exists()) { "wasm-opt is missing. Run make deps." } }
}

val bundlesDir = layout.buildDirectory.dir("flagon")

configurations.consumable("bundleFull")
configurations.consumable("bundleFast")

artifacts {
    add("bundleFull", bundlesDir) { builtBy("bundle") }
    add("bundleFull", layout.buildDirectory.dir("types")) { builtBy("bundle") }
    add("bundleFast", bundlesDir) { builtBy("bundleFast") }
}
