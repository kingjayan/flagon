plugins {
    id("flagon.java")
}

description = "a WebGPU graphics backend with a GLSL to WGSL compiler"

dependencies {
    api(project(":platform:browser"))
    compileOnly("dev.jayanpatel.flagon:teavm:${project.version}")
}
