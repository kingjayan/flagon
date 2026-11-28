plugins {
    id("flagon.java")
}

dependencies {
    compileOnly("dev.flagon:teavm:${project.version}")
    testImplementation("dev.flagon:teavm:${project.version}")
}
