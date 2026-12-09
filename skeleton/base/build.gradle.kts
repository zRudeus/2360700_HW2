import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    kotlin("jvm") version "2.0.20" apply false
}

val coverageModules = setOf("grades-app", "books-app", "library")

subprojects {
    val measuresCoverage = name in coverageModules
    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(21)
        }

        dependencies {
            "testImplementation"("org.junit.jupiter:junit-jupiter:5.11.3")
            "testRuntimeOnly"("org.junit.jupiter:junit-jupiter-engine:5.11.3")
            "testImplementation"("com.natpryce:hamkrest:1.8.0.1")
            "testImplementation"("io.kotest:kotest-runner-junit5:5.9.1")
            "testImplementation"("io.kotest:kotest-assertions-core:5.9.1")
            "testImplementation"("io.kotest:kotest-property:5.9.1")
            "testImplementation"("io.mockk:mockk:1.13.13")
        }

        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        if (measuresCoverage) {
            apply(plugin = "jacoco")
            extensions.configure<JacocoPluginExtension> {
                toolVersion = "0.8.12"
            }
            val coverageReport = tasks.named<JacocoReport>("jacocoTestReport") {
                mustRunAfter("test")
                reports {
                    xml.required.set(true)
                    html.required.set(true)
                }
            }
            tasks.register("studentCoverage") {
                group = "verification"
                description = "Reports coverage from this module's unit tests."
                dependsOn("test", coverageReport)
            }
        }
    }
}

val studentUnitCoverage = tasks.register("studentUnitCoverage") {
    dependsOn(coverageModules.map { ":${it}:studentCoverage" })
}

tasks.register("studentCoverage") {
    group = "verification"
    description = "Reports coverage from the unit tests in the two apps and the library."
    dependsOn(studentUnitCoverage)
}

tasks.register<Zip>("submission") {
    group = "distribution"
    description = "Packages the Exercise 2 project for submission."
    archiveFileName.set("submission.zip")
    destinationDirectory.set(layout.projectDirectory)
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true

    from(layout.projectDirectory) {
        exclude("**/build/**", "**/out/**", "**/.gradle/**", "**/.idea/**", "**/.kotlin/**",
            "**/.git/**", "**/*.iml", "**/.DS_Store", "**/submission.zip")
    }
}
