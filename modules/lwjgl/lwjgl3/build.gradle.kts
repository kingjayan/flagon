plugins {
    id("flagon.published")
}

// the real gl and gl es classes, which the surface tests read and never load
val realGl = configurations.create("realGl") { isTransitive = false }
val realGles = configurations.create("realGles") { isTransitive = false }

dependencies {
    api(project(":lwjgl:core"))
    api(project(":lwjgl:lwjgl2"))
    testImplementation(project(path = ":lwjgl:core", configuration = "testFixtures"))
    realGl(libs.lwjgl3.opengl)
    realGles(libs.lwjgl3.opengles)
}

tasks.named<Test>("test") {
    val gl = files(realGl)
    val gles = files(realGles)
    inputs.files(gl, gles).withPropertyName("realLwjgl").withNormalizer(ClasspathNormalizer::class)
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Dflagon.opengl=${gl.singleFile}", "-Dflagon.opengles=${gles.singleFile}")
    })
}

publishing.publications.named<MavenPublication>("maven") {
    artifactId = "lwjgl3-compat"
}
