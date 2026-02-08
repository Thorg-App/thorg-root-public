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
                implementation(project(":asgardTestTools"))
                implementation(project(":asgardGit"))
                implementation(project(":asgardGitDrivenTest"))
                implementation(project(":asgardGit"))

                implementation(project(":thorgCore"))
                implementation(libs.kotlinx.serialization.json)
            }
        }
        val jvmMain by getting {
            dependencies {
                // jackson dependency
                implementation(libs.jackson.module.kotlin)

                implementation(libs.asgard.build.config)

                api(libs.lucene.core)
                api(libs.lucene.queryparser)
                implementation(libs.lucene.analysis.common)
                implementation(libs.methvin.directory.watcher)

                implementation(libs.tinkerpop.gremlin.core)
                implementation(libs.tinkerpop.tinkergraph.gremlin)

                implementation(libs.jcommander)

                implementation(project(mapOf("path" to ":asgardTestTools")))
                implementation(project(mapOf("path" to ":thorgCoreTestTools")))
                implementation(project(mapOf("path" to ":asgardCore")))

                implementation(libs.moshi)
                implementation(libs.moshi.kotlin)
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(project(mapOf("path" to ":asgardTestTools")))
            }
        }
    }
}
