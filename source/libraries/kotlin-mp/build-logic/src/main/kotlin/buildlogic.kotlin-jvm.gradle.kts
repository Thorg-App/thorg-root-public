repositories {
  gradlePluginPortal()
  mavenCentral()
  mavenLocal()
}

plugins {
  // Apply the org.jetbrains.kotlin.jvm Plugin to add support for Kotlin
  id("org.jetbrains.kotlin.jvm")
  id("com.gradleup.shadow")
}

// Register singleJvmTest task for kotlin-jvm projects using the shared function
registerSingleJvmTestTask()