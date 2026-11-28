plugins {
    id("flagon.java")
}

dependencies {
    api(project(":platform:api"))
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
}
