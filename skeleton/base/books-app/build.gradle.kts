plugins {
    kotlin("jvm")
}

dependencies {
    api(project(":library"))

    // Only for the test that runs both applications on one storage.
    testImplementation(project(":grades-app"))
}
