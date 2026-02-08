plugins {
    id("build-logic.kotlin-jvm")

    // Apply the java-library plugin for API and implementation separation.
    `java-library`
}

group = "com.thorg"
version = "1.0.0"

dependencies {
    implementation(project(":asgardCoreJVM"))

    implementation(project(":asgardCore"))
    implementation(project(":thorgCore"))

    implementation(libs.kotlin.reflect)
    // kotlin-stdlib-jdk8 is included automatically by Kotlin plugin
    implementation(libs.kotlin.coroutine.core)

    implementation(libs.jackson.databind)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.jackson.datatype.jsr310)

    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.framework.engine)
    testImplementation(libs.kotest.assertions.core)
}

// Apply a specific Java toolchain to ease working on different environments.
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jvm.get()))
    }
}

tasks.named<Test>("test") {
    // Use JUnit Platform for unit tests.
    useJUnitPlatform()

    // Without this extra logging configurations the tests silently passed and the output
    // was not visible in the console.
    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
        showExceptions = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = true
    }
}

