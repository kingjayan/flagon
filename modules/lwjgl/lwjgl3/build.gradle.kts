plugins {
    id("flagon.java")
}

// read by the surface tests, never loaded
val realJars = mapOf(
    "opengl" to libs.lwjgl3.opengl,
    "opengles" to libs.lwjgl3.opengles,
    "glfw" to libs.lwjgl3.glfw,
    "vulkan" to libs.lwjgl3.vulkan,
    "freetype" to libs.lwjgl3.freetype,
).mapValues { (name, library) ->
    configurations.create("real${name.replaceFirstChar(Char::uppercase)}") {
        isTransitive = false
    }.also { dependencies.add(it.name, library) }
}

dependencies {
    api(project(":lwjgl:core"))
    api(project(":lwjgl:lwjgl2"))
    testImplementation(project(path = ":lwjgl:core", configuration = "testFixtures"))
}

tasks.named<Test>("test") {
    val jars = realJars.mapValues { (_, configuration) -> files(configuration) }
    inputs.files(jars.values).withPropertyName("realLwjgl")
        .withNormalizer(ClasspathNormalizer::class)
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        jars.map { (name, jar) -> "-Dflagon.$name=${jar.singleFile}" }
    })
}
