plugins {
    id("flagon.java")
}

dependencies {
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
    testImplementation("dev.jayanpatel.flagon:teavm:${project.version}")
}
