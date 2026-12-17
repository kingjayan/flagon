plugins {
    id("flagon.java")
}

dependencies {
    api(libs.teavm.extension.apis)
    api(libs.teavm.extension.spi)
    api(libs.teavm.extension.spi.util)
    // shipped together in the toolchain artifact
    compileOnly(project(":toolchain:jdk-shims"))
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
}
