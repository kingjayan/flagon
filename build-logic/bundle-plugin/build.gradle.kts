import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    `kotlin-dsl`
    `maven-publish`
}

// separate build, so no root gradle.properties
val shared = providers.fileContents(
    layout.projectDirectory.dir("../..").file("gradle.properties"),
).asText.map { text -> Properties().apply { load(text.reader()) } }

group = shared.map { it.getProperty("group") }.get()
version = shared.map { it.getProperty("version") }.get()
description = "Gradle plugin that compiles a module to a Flagon bundle"

// gradle 9 runs on java 17
java {
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    // exposes the teavm plugin to consumers
    implementation("org.teavm:teavm-gradle-plugin:${libs.versions.teavm.get()}")
}

val versions = tasks.register<WriteProperties>("writeVersions") {
    destinationFile = layout.buildDirectory.file("versions/dev/jayanpatel/flagon/build/versions.properties")
    property("flagon", version)
    property("teavm", libs.versions.teavm.get())
}

sourceSets.main {
    resources.srcDir(files(layout.buildDirectory.dir("versions")).builtBy(versions))
}

publishing {
    publications.withType<MavenPublication>().matching { it.name == "pluginMaven" }.configureEach {
        groupId = "dev.jayanpatel.flagon.bundle"
        artifactId = "dev.jayanpatel.flagon.bundle.gradle.plugin"
    }
    repositories {
        maven {
            name = "github"
            url = uri("https://maven.pkg.github.com/KingJayan/flagon")
            credentials {
                username = providers.gradleProperty("githubUser")
                    .orElse(providers.environmentVariable("MAVEN_USERNAME")).orNull
                password = providers.gradleProperty("githubToken")
                    .orElse(providers.environmentVariable("MAVEN_TOKEN")).orNull
            }
        }
    }
}

tasks.withType<AbstractPublishToMaven>().configureEach {
    enabled = !name.contains("PluginMarker")
}
