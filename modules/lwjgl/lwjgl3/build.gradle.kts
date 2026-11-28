plugins {
    id("flagon.java")
}

dependencies {
    api(project(":lwjgl:core"))
    testImplementation(project(path = ":lwjgl:core", configuration = "testFixtures"))
}
