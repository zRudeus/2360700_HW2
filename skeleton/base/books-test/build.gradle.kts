plugins {
    kotlin("jvm")
}

dependencies {
    testImplementation(project(":books-app"))
    testImplementation(project(":library"))
}
