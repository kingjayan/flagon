plugins {
    id("flagon.classlib")
    id("flagon.java")
}

dependencies {
    compileOnly("dev.flagon:teavm:${project.version}")
    compileOnly(libs.teavm.jso)
}
