plugins {
    `kotlin-dsl`
}

group = "dev.jayanpatel.flagon.build"
version = "0"

dependencies {
    implementation(project(":bundle-plugin"))

    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))
}
