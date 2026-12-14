plugins {
    id("flagon.java")
}

// read by the surface tests, never loaded
val realJars = mapOf(
    "lwjgl" to libs.lwjgl3,
    "opengl" to libs.lwjgl3.opengl,
    "opengles" to libs.lwjgl3.opengles,
    "glfw" to libs.lwjgl3.glfw,
    "vulkan" to libs.lwjgl3.vulkan,
    "shaderc" to libs.lwjgl3.shaderc,
    "spvc" to libs.lwjgl3.spvc,
    "vma" to libs.lwjgl3.vma,
    "freetype" to libs.lwjgl3.freetype,
    "sdl" to libs.lwjgl3.sdl,
    "stb" to libs.lwjgl3.stb,
).mapValues { (name, library) ->
    configurations.create("real${name.replaceFirstChar(Char::uppercase)}") {
        isTransitive = false
    }.also { dependencies.add(it.name, library) }
}

// org.lwjgl.vulkan structs and functions, written from the real jar
val generator = sourceSets.create("generator")
val vulkanSources = layout.buildDirectory.dir("generated/sources/vulkan")

val generateVulkan = tasks.register<JavaExec>("generateVulkan") {
    val jar = files(realJars.getValue("vulkan"))
    val target = vulkanSources
    classpath = generator.runtimeClasspath
    mainClass.set("dev.jayanpatel.flagon.lwjgl.generator.VulkanSources")
    inputs.files(jar).withPropertyName("realVulkan").withNormalizer(ClasspathNormalizer::class)
    outputs.dir(target)
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(jar.singleFile.path, target.get().asFile.path)
    })
}

sourceSets.main { java.srcDir(files(vulkanSources).builtBy(generateVulkan)) }

// spir-v for the translator tests and the sandbox demo; run by hand after editing a shader
val shaders = sourceSets.create("shaders")
val shadercNatives = configurations.create("shadercNatives") { isTransitive = false }
val nativesClassifier = run {
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch").contains("aarch64")
    when {
        os.contains("mac") -> if (arm) "natives-macos-arm64" else "natives-macos"
        os.contains("win") -> "natives-windows"
        else -> if (arm) "natives-linux-arm64" else "natives-linux"
    }
}

dependencies {
    "shadersImplementation"(libs.lwjgl3)
    "shadersImplementation"(libs.lwjgl3.shaderc)
    shadercNatives(variantOf(libs.lwjgl3) { classifier(nativesClassifier) })
    shadercNatives(variantOf(libs.lwjgl3.shaderc) { classifier(nativesClassifier) })
}

tasks.register<JavaExec>("spirv") {
    description = "compiles the glsl shaders beside the tests and the sandbox demo to spir-v"
    classpath = shaders.runtimeClasspath + shadercNatives
    mainClass.set("dev.jayanpatel.flagon.lwjgl.shaders.Glslc")
    args(layout.projectDirectory.dir("src/test/resources/spirv").asFile.path,
        rootProject.file("modules/bundles/sandbox/src/main/resources/dev/jayanpatel/flagon/sandbox/vulkan").path)
}

dependencies {
    api(project(":lwjgl:core"))
    api(project(":lwjgl:lwjgl2"))
    compileOnly(project(":toolchain:reflect-policy"))
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
    testImplementation(project(path = ":lwjgl:core", configuration = "testFixtures"))
}

tasks.named<Test>("test") {
    systemProperty("flagon.print", providers.systemProperty("flagon.print").getOrElse("false"))
    val jars = realJars.mapValues { (_, configuration) -> files(configuration) }
    inputs.files(jars.values).withPropertyName("realLwjgl")
        .withNormalizer(ClasspathNormalizer::class)
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        jars.map { (name, jar) -> "-Dflagon.$name=${jar.singleFile}" }
    })
}
