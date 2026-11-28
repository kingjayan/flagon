plugins {
    id("flagon.classlib")
    id("flagon.java")
}

classlib {
    module.set("java.net.http")
}

dependencies {
    api(project(":platform:api"))
    api(project(":runtime"))
}
