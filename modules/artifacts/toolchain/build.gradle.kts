plugins {
    id("flagon.merged")
}

description = "the tools and TeaVM plugins a Flagon bundle builds with"

dependencies {
    merged(project(":toolchain:app-entry"))
    merged(project(":toolchain:classfile"))
    merged(project(":toolchain:jdk-shims"))
    merged(project(":toolchain:js-types"))
    merged(project(":toolchain:reflect-policy"))
    merged(project(":toolchain:resource-pack"))
}
