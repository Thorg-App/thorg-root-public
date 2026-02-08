plugins {
  alias(libs.plugins.kotlin.multiPlatform)
}

repositories {
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation(kotlin("gradle-plugin"))
} 