plugins {
    id("flagon.classlib")
    id("flagon.java")
}

dependencies {
    api(project(":platform:api"))
    api(project(":runtime"))
}
