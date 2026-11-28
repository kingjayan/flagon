plugins {
    id("flagon.java")
}

dependencies {
    api(project(":platform:api"))
    compileOnly("dev.flagon:teavm:${project.version}")
}
