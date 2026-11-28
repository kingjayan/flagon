import dev.jayanpatel.flagon.build.FlagonVersions

plugins {
    id("dev.jayanpatel.flagon.bundle")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation("dev.jayanpatel.flagon:flagon:${FlagonVersions.flagon}")
}

bundle {
    mainClass.set("org.example.standalone.StandaloneMain")
    catalogClass.set("org.example.standalone.StandaloneCatalog")
}
