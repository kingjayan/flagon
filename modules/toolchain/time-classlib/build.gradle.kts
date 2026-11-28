plugins {
    id("flagon.classlib")
    id("flagon.java")
}

dependencies {
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
    compileOnly(libs.teavm.jso)
}
