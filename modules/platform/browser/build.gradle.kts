plugins {
    id("flagon.java")
}

dependencies {
    api(project(":platform:api"))
    api(libs.teavm.jso.apis)
    api(libs.teavm.platform)
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
}

// ApiReferenceTest reads api.md and the sources
tasks.test {
    val root = rootProject.layout.projectDirectory
    inputs.file(root.file("web/docs/api.md")).withPathSensitivity(PathSensitivity.RELATIVE)
    listOf(
        "runtime", "platform/api", "platform/browser", "platform/wasi", "platform/web",
        "toolchain/reflect-policy",
    ).forEach {
        inputs.dir(root.dir("modules/$it/src/main/java")).withPathSensitivity(PathSensitivity.RELATIVE)
    }
}
