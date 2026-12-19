plugins {
    kotlin("jvm")
}

dependencies {
    testImplementation(project(":grades-app"))
    testImplementation(project(":library"))
}
