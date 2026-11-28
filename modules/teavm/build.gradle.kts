import java.util.Properties

plugins {
    id("flagon.patched")
}

// a separate build reads no root gradle.properties. a provider keeps it tracked
val shared = providers.fileContents(
    layout.projectDirectory.dir("../..").file("gradle.properties"),
).asText.map { text -> Properties().apply { load(text.reader()) } }

group = shared.map { it.getProperty("group") }.get()
version = shared.map { it.getProperty("version") }.get()
description = "teavm-core and teavm-jso-impl 0.17.0, rebuilt with the fixes Flagon needs"

sourceSets {
    main {
        java.setSrcDirs(listOf("core/src/main/java", "jso/src/main/java"))
        resources.setSrcDirs(listOf("core/src/main/resources"))
    }
    test {
        java.setSrcDirs(listOf("core/src/test/java"))
    }
}

dependencies {
    "stock"(libs.teavm.core)
    "stock"(libs.teavm.jso.impl)
    compileOnly(libs.teavm.core)
    compileOnly(libs.teavm.jso.impl)
    compileOnly(libs.teavm.classlib)
    api(libs.teavm.interop)
    api(libs.teavm.metaprogramming.api)
    api(libs.teavm.extension.apis)
    api(libs.teavm.hppc)
    api(libs.teavm.extension.spi)
    api(libs.teavm.asm)
    api(libs.teavm.asm.tree)
    api(libs.teavm.asm.analysis)
    api(libs.teavm.asm.commons)
    api(libs.teavm.asm.util)
    api(libs.teavm.rhino)
    api(libs.teavm.jso)
}
