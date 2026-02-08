import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
  id("buildlogic.kotlin-jvm")
  alias(libs.plugins.kotlinSerialization)

  // Apply the java-library plugin for API and implementation separation.
  `java-library`

  // Apply the application plugin for running applications
  application
}

group = "com.thorg"
/**
 * IF revving this version look for [anchor_point.IPhsdFr5ZSImVKD8zvOWkiIS] to
 * update JS that looks for DEV CLI JAR. */
version = "1.0.0"

dependencies {
  implementation(libs.kotlin.reflect)
  // kotlin-stdlib-jdk8 is included automatically by Kotlin plugin
  implementation(libs.kotlin.coroutine.core)
  // Required after Kotlin 2.1 upgrade - kotlinx-datetime not transitively resolved from asgardCore
  implementation(libs.kotlinx.datetime)
  implementation(libs.kotlinx.serialization.json)
  implementation(project(":asgardCore"))
  implementation(project(":asgardGit"))
  implementation(project(":thorgCore"))

  implementation(libs.jcommander)
  implementation(project(":thorgCoreTestTools"))
  // Add Micronaut HTTP client for making HTTP requests
  implementation(libs.micronaut.http.client)

  testImplementation(project(":asgardTestTools"))
  testImplementation(libs.mockk)

  testImplementation(libs.kotest.runner.junit5)
  testImplementation(libs.kotest.framework.engine)
  testImplementation(libs.kotest.assertions.core)

  // Required after Kotlin 2.1 upgrade - kotlinx-datetime needed for test runtime
  testImplementation(libs.kotlinx.datetime)

  implementation(project(":kotlin-jvm:asgardCoreJVM"))
  // If our own local libraries use thorg dev CLI they need thorg server dependency as
  // thorg server interface currently lives there. Hence, exposing it as an 'api'
  api(project(":kotlin-jvm:thorgServer"))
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

// Configure the ShadowJar task
// [GradleUp/shadow](https://github.com/GradleUp/shadow)
tasks.withType<ShadowJar> {
  // Do not specify a main class in the manifest as we are going to calling this JAR
  // with different main classes.
  //  manifest {  attributes["Main-Class"] = "" }

  // Merge service files if needed
  // This is necessary for libraries that use the Java ServiceLoader mechanism to discover
  // and load implementations of interfaces or abstract classes at runtime. For example,
  // Micronaut, Picocli, and other frameworks use this mechanism to load extensions, plugins,
  // or other runtime components. If service files are not merged, the JAR may fail to load
  // these components, resulting in runtime errors like 'NoSuchBeanException' or missing functionality.
  // By calling mergeServiceFiles(), the Shadow plugin ensures that all service files from dependencies
  // are combined into a single file in the final JAR, preserving the ServiceLoader functionality.
  mergeServiceFiles()

  // Set the archive classifier to 'uberJar' to distinguish it from the default JAR
  // The classifier is a suffix added to the JAR filename to differentiate it from other artifacts.
  // By setting the classifier to 'uberJar', the final fat JAR will be named something like 'thorgDevCli-uberJar.jar',
  // making it clear that this JAR includes all dependencies (a "fat" JAR) as opposed to the default JAR,
  // which only contains the project's compiled classes and resources.
  // This is particularly useful when publishing or distributing the JAR, as it helps avoid confusion
  // between the fat/uberJar JAR and the regular JAR. For example:
  // - Default JAR: thorgDevCli-1.0.0.jar (contains only the project's classes)
  // - Fat JAR: thorgDevCli-1.0.0-uberJar.jar (contains the project's classes + all dependencies)
  // Without a classifier, the uber JAR would overwrite the default JAR, making it harder
  // to manage artifacts.
  archiveClassifier.set("uberJar")

  // Preserve Multi-Release JAR attribute required by Lucene 9.12.3+
  // Lucene uses version-specific implementations in META-INF/versions/{19,20,21}/
  // Without this attribute, Java 9+ (including 17, 21, etc.) cannot properly handle multi-release JARs
  // and will fail with: LinkageError: MemorySegmentIndexInputProvider is missing in Lucene JAR file
  manifest {
    attributes("Multi-Release" to "true")
  }
}

// Ensure the shadowJar task is part of the build process
tasks.named("build") {
  dependsOn("shadowJar")
}

tasks.register<JavaExec>("generateShellWrappers") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.thorg.devCli.internal.shell.wrapper.GenerateShellWrappersMain")
}

tasks.named("generateShellWrappers") {
  dependsOn("shadowJar")
}

// Dependencies between tasks are as follows:
//
// build -> generateShellWrappers -> shadowJar
// build -> shadowJar
//
// generateShellWrappers only runs on Unix-like systems (Linux, macOS)
// because the generated shell scripts are bash-based
if (CommonBuildConfig.Os.isUnix) {
    tasks.named("build") {
        dependsOn("generateShellWrappers")
    }
}

// Application plugin configuration
// Example usage:
//
// ./gradlew :thorgDevCli:run -PmainClass=com.thorg.devCli.shellWrapped.HiThorgMainKt
application {
  // The main class is configurable via the command line
  mainClass.set(project.findProperty("mainClass")?.toString()
    ?: "com.thorg.devCli.shellWrapped.HiThorgMainKt")
}
