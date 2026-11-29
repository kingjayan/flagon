// standalone build; make standalone installs its deps to maven local
pluginManagement {
    // a real project names a release here
    val flagon = java.util.Properties().apply {
        settingsDir.resolve("../../gradle.properties").reader().use { load(it) }
    }.getProperty("version")

    repositories {
        mavenLocal()
        gradlePluginPortal()
    }
    plugins {
        id("dev.jayanpatel.flagon.bundle") version flagon
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        mavenCentral()
    }
}

rootProject.name = "standalone"
