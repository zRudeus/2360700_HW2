plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "base"
include("books-app")
include("books-test")
include("grades-app")
include("grades-test")
include("library")
