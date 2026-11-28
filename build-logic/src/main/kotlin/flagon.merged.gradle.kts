import dev.jayanpatel.flagon.build.MergeServices

// publishes the modules in `merged` as one artifact
plugins {
    id("flagon.toolchain")
    id("flagon.publishing")
}

val merged = configurations.create("merged") {
    isTransitive = false
}
val modules = provider { merged.dependencies.map { project((it as ProjectDependency).path) } }

configurations.named("api") {
    dependencies.addAllLater(
        modules.map { all ->
            all.onEach { evaluationDependsOn(it.path) }
                .flatMap { it.configurations["api"].dependencies.withType<ExternalDependency>() }
        },
    )
}

val services = tasks.register<MergeServices>("mergeServices") {
    jars.from(merged)
    output = layout.buildDirectory.dir("services")
}

tasks.named<Jar>("jar") {
    duplicatesStrategy = DuplicatesStrategy.FAIL
    from(provider { merged.map { zipTree(it) } }) {
        exclude("META-INF/MANIFEST.MF", "META-INF/services/**")
    }
    from(services)
}

tasks.named<Jar>("sourcesJar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(modules.map { all -> all.map { it.the<SourceSetContainer>()["main"].allSource } })
}
