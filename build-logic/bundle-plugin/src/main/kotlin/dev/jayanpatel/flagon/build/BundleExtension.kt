package dev.jayanpatel.flagon.build

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property

interface BundleExtension {
    val bundleName: Property<String>

    val mainClass: Property<String>

    /** wasi main class; defaults to mainClass */
    val wasiMainClass: Property<String>

    val catalogClass: Property<String>

    val resourcesFrom: DirectoryProperty

    val reflectClasses: Property<String>

    val reflectProxies: Property<String>

    val reflectConverted: Property<String>

    /** globs of classes java serialization reads and writes; defaults to all */
    val reflectSerializable: Property<String>

    val compilerMemory: Property<Int>

    /** teavm's coarse analysis; fits large programs, release builds optimize less */
    val fastAnalysis: Property<Boolean>

    /** vorbis re-encode quality via ffmpeg; unset keeps originals */
    val vorbisQuality: Property<Int>

    /** min bytes for a loose resource; 0 packs all */
    val apartFrom: Property<Int>

    /** globs always loaded loose */
    val apart: Property<String>

    /** globs of classes only a classpath scan finds; defaults to -Pflagon.preserve */
    val preserve: Property<String>

    /** binaryen wasm-opt; defaults to -Pflagon.wasmOpt or PATH */
    val wasmOpt: RegularFileProperty

    /** also wasm-opt the coroutine build; crashes the app for now */
    val shrinkCoroutineWasm: Property<Boolean>

    /** also write single-file html; defaults to -Pflagon.html */
    val html: Property<Boolean>

    /** draw with WebGPU where the browser has it, else WebGL 2 */
    val webgpu: Property<Boolean>
}
