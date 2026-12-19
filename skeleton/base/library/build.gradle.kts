plugins {
    kotlin("jvm")
}

dependencies {
    api("dev.misfitlabs.kotlinguice4:kotlin-guice:3.0.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")

}

tasks.test {
    useJUnitPlatform()
}
