import org.gradle.kotlin.dsl.project

group = "com.asgard"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":asgardCore"))
                implementation(libs.asgard.build.config)

                implementation(libs.kotest.assertions.core)
                implementation(libs.kotest.framework.engine)
                implementation(libs.kotlinx.serialization.json)

                api(libs.kotlinx.datetime)
            }
        }
        val jvmMain by getting {
            dependencies {
                api(libs.kotlin.awaitility)

                implementation(libs.kotest.framework.engine.jvm)

                api(libs.kotlin.reflect)

                implementation(libs.kotest.runner.junit5)

                implementation(libs.kotlinx.serialization.json)

                api(project(":kotlin-jvm:asgardCoreJVM"))
            }
        }
    }
}
