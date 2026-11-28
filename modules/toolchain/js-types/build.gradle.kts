plugins {
    id("flagon.java")
}

dependencies {
    testImplementation(libs.teavm.jso)
}

tasks.named<JavaCompile>("compileTestJava") {
    options.compilerArgs.add("-parameters")
}
