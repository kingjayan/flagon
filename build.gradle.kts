plugins {
    base
    // keeps build-logic changes off the teavm task classpath
    alias(libs.plugins.teavm) apply false
}

val programs = findProject(":vendor")?.childProjects?.keys.orEmpty().sorted()
// make app APP=<name> builds only that program
val chosenApp = providers.gradleProperty("flagon.app").orNull

val bundleProjects = listOf(
    ":bundles:sandbox",
    ":bundles:pausing",
    ":bundle-example",
).filter { chosenApp == null && findProject(it) != null } + programs.map { ":vendor:$it" }

val bundleFull = configurations.dependencyScope("bundleFull")
val bundleFast = configurations.dependencyScope("bundleFast")
val bundlesFull = configurations.resolvable("bundlesFull") { extendsFrom(bundleFull.get()) }
val bundlesFast = configurations.resolvable("bundlesFast") { extendsFrom(bundleFast.get()) }

dependencies {
    bundleProjects.forEach {
        bundleFull(project(it, "bundleFull"))
        bundleFast(project(it, "bundleFast"))
    }
}

// the page lists the programs from this
val listApps = tasks.register("listApps") {
    description = "write the names of the program bundles"
    val out = layout.buildDirectory.file("apps/apps.json")
    val names = programs
    inputs.property("apps", names)
    outputs.file(out)
    doLast {
        out.get().asFile.writeText(names.joinToString(",", "[", "]\n") { "\"$it\"" })
    }
}

fun Sync.intoWeb(bundles: Provider<ResolvableConfiguration>) {
    group = "flagon"
    from(bundles)
    from(listApps)
    from("modules/teavm/core/src/main/resources/org/teavm/backend/wasm/wasm-gc-module-runtime.js") {
        into("wasm")
    }
    into(layout.projectDirectory.dir("web/public/flagon"))
    val app = chosenApp
    if (app != null) {
        // the other bundles keep their last build
        preserve {
            include("**")
            exclude("$app.*", "$app.files/**", "*/$app.*")
        }
    }
}

val backendNames = listOf("wasm", "jspi", "js")
val skipped = providers.gradleProperty("flagon.backends").orNull
    ?.split(",")?.map(String::trim)?.filter(String::isNotEmpty)
    ?.let { backendNames - it.toSet() }.orEmpty()

tasks.register<Sync>("bundles") {
    description = "compile every bundle to webassembly gc and to javascript"
    intoWeb(bundlesFull)
    val web = layout.projectDirectory.dir("web/public/flagon").asFile
    val unbuilt = skipped
    doLast {
        val stale = unbuilt.filter { web.resolve(it).isDirectory }
        if (stale.isNotEmpty()) {
            logger.warn("flagon: ${stale.joinToString()} bundles are from an older build; "
                + "a browser may load them instead")
        }
    }
}

tasks.register<Sync>("bundlesFast") {
    description = "compile every bundle to webassembly gc only"
    intoWeb(bundlesFast)
}

tasks.register("lintJava") {
    group = "verification"
    description = "check java style in every module"
    dependsOn(
        subprojects
            .filter { it.buildFile.exists() && !it.path.startsWith(":artifacts:") }
            .flatMap { listOf("${it.path}:checkstyleMain", "${it.path}:checkstyleTest") },
    )
}

tasks.named("clean") {
    dependsOn(gradle.includedBuild("teavm").task(":clean"))
}

tasks.register("test") {
    group = "verification"
    description = "run the tests of the teavm patches"
    dependsOn(gradle.includedBuild("teavm").task(":test"))
}

fun includedPublish(task: String) = listOf(
    gradle.includedBuild("teavm").task(":$task"),
    gradle.includedBuild("build-logic").task(":bundle-plugin:$task"),
)

val publishAll = tasks.register("publish") {
    group = "publishing"
    description = "deploy every artifact to the package registry"
    dependsOn(includedPublish("publish"))
}

val publishLocal = tasks.register("publishToMavenLocal") {
    group = "publishing"
    description = "install every artifact in the local maven repository"
    dependsOn(includedPublish("publishToMavenLocal"))
}

subprojects {
    val module = this
    plugins.withId("flagon.merged") {
        publishAll.configure { dependsOn(module.tasks.named("publish")) }
        publishLocal.configure { dependsOn(module.tasks.named("publishToMavenLocal")) }
    }
}
