plugins {
    id("flagon.classlib")
    id("flagon.java")
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("--limit-modules", "java.base"))
}

dependencies {
    api(project(":platform:api"))
}
