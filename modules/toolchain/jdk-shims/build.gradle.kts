plugins {
    id("flagon.java")
}

dependencies {
    api(project(":toolchain:classfile"))
    // shipped together in the toolchain artifact
    compileOnly(project(":toolchain:reflect-policy"))
    api(libs.teavm.extension.apis)
    api(libs.teavm.extension.spi)
    api(libs.teavm.extension.spi.util)
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
    compileOnly(libs.teavm.classlib)
}

// JdkFormsTableTest reads jdk-classlib's source
tasks.test {
    inputs.file(rootProject.layout.projectDirectory.file("modules/toolchain/jdk-classlib/src/main/java/java/io/JdkForms.java"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// the patched upstream copy keeps teavm's style
tasks.withType<Checkstyle>().configureEach {
    exclude("org/teavm/**")
}
