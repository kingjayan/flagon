import dev.jayanpatel.flagon.build.RunMain
plugins {
    id("flagon.bundle")
}

val absent = sourceSets.create("absent") {
    java.setSrcDirs(listOf("src/main/java"))
    java.include("org/example/absent/**")
}

sourceSets["main"].java.exclude("org/example/absent/**")

dependencies {
    implementation(project(":runtime"))
    implementation(project(":platform:browser"))
    implementation(project(":platform:web"))
    implementation(project(":lwjgl:lwjgl2"))
    implementation(project(":lwjgl:lwjgl3"))
    // the freetype demo's font
    implementation(project(path = ":lwjgl:core", configuration = "testFixtures"))
    implementation(project(":toolchain:socket-classlib"))
    implementation(project(":toolchain:nio-classlib"))
    implementation(project(":toolchain:jdk-classlib"))
    implementation(project(":toolchain:awt-classlib"))
    implementation(project(":toolchain:crypto-classlib"))
    implementation(project(":toolchain:concurrent-classlib"))
    implementation(project(":toolchain:http-classlib"))
    implementation(project(":toolchain:time-classlib"))
    implementation(project(":toolchain:reflect-policy"))
    implementation(project(":toolchain:jdk-shims"))
    compileOnly(absent.output)
}

bundle {
    mainClass.set("dev.jayanpatel.flagon.sandbox.SandboxMain")
    webgpu.set(true)
    catalogClass.set("dev.jayanpatel.flagon.sandbox.SandboxCatalog")
    reflectClasses.set("dev.jayanpatel.flagon.sandbox.ReflectedBy*")
    reflectProxies.set("dev.jayanpatel.flagon.sandbox.Proxied")
    reflectConverted.set("java.lang.Integer")
    apart.set("dev/jayanpatel/flagon/sandbox/apart.txt")
}

tasks.named<Test>("test") {
    systemProperty("flagon.serial.update",
        providers.systemProperty("flagon.serial.update").getOrElse("false"))
    systemProperty("flagon.concurrency.update",
        providers.systemProperty("flagon.concurrency.update").getOrElse("false"))
    systemProperty("flagon.crypto.update",
        providers.systemProperty("flagon.crypto.update").getOrElse("false"))
    systemProperty("flagon.graphics.update",
        providers.systemProperty("flagon.graphics.update").getOrElse("false"))
    systemProperty("flagon.locale.update",
        providers.systemProperty("flagon.locale.update").getOrElse("false"))
}

tasks.named<RunMain>("writeCatalog") {
    runtimeClasspath.from(absent.output)
}
