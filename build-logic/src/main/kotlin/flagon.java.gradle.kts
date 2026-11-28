import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("flagon.toolchain")
    checkstyle
    eclipse
}

val libs = the<LibrariesForLibs>()

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xlint:all,-serial,-processing")
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
    configFile = rootProject.file("modules/toolchain/checkstyle/checkstyle.xml")
}

tasks.withType<Checkstyle>().configureEach {
    val generated = layout.buildDirectory.get().asFile
    setSource(source.filter { !it.startsWith(generated) })
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

configurations.named("testCompileOnly") { extendsFrom(configurations["compileOnly"]) }
configurations.named("testRuntimeOnly") { extendsFrom(configurations["compileOnly"]) }

// the ide sees the patched teavm as a project, without the stock jars it patches
val stockTeavm = configurations.create("stockTeavm") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies {
    stockTeavm(libs.teavm.core)
    stockTeavm(libs.teavm.jso.impl)
    stockTeavm(libs.teavm.classlib)
}
afterEvaluate {
    val patched = configurations["compileOnly"].dependencies.any { it.group == "dev.jayanpatel.flagon" && it.name == "teavm" }
    if (patched) {
        eclipse.classpath.plusConfigurations.add(stockTeavm)
    }
}
