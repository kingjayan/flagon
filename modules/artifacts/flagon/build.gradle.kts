plugins {
    id("flagon.merged")
}

description = "the Flagon runtime, platforms, LWJGL and class libraries"

dependencies {
    merged(project(":platform:api"))
    merged(project(":platform:browser"))
    merged(project(":platform:wasi"))
    merged(project(":platform:web"))
    merged(project(":platform:webgpu"))
    merged(project(":runtime"))
    merged(project(":lwjgl:core"))
    merged(project(":lwjgl:lwjgl2"))
    merged(project(":lwjgl:lwjgl3"))
    merged(project(":toolchain:awt-classlib"))
    merged(project(":toolchain:concurrent-classlib"))
    merged(project(":toolchain:crypto-classlib"))
    merged(project(":toolchain:http-classlib"))
    merged(project(":toolchain:jdk-classlib"))
    merged(project(":toolchain:nio-classlib"))
    merged(project(":toolchain:socket-classlib"))
    merged(project(":toolchain:sound-classlib"))
    merged(project(":toolchain:time-classlib"))
}
