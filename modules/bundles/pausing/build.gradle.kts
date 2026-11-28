plugins {
    id("flagon.bundle")
}

dependencies {
    implementation(project(":runtime"))
    implementation(project(":platform:browser"))
}

bundle {
    mainClass.set("dev.jayanpatel.flagon.pausing.PausingMain")
    catalogClass.set("dev.jayanpatel.flagon.pausing.PausingCatalog")
    html.set(true)
}
