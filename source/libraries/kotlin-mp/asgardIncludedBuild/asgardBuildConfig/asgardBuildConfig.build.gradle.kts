val THORG_ROOT = System.getenv("THORG_ROOT") ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

group = "com.asgard"
version = "1.0.0"

val kotestVersion: String = libs.versions.kotest.get()
val kotlinCompilerVersion: String = libs.versions.kotlinCompiler.get()

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    id("maven-publish")
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

kotlin {

    sourceSets.all {
        languageSettings {
            languageVersion = kotlinCompilerVersion
        }
    }

    jvm {
        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
        }
    }

    js {
        browser {
            binaries.executable()
        }
    }

    // iOS support has been removed from the build

    sourceSets {
        val commonMain by getting

        val jvmTest by getting {
            dependencies {
                implementation("io.kotest:kotest-framework-engine:${kotestVersion}")
                implementation("io.kotest:kotest-assertions-core:${kotestVersion}")
                implementation("io.kotest:kotest-runner-junit5:${kotestVersion}")
            }
        }
    }
}