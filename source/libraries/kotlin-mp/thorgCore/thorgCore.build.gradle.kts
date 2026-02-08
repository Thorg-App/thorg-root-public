group = "com.thorg"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {
  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(libs.kotlinx.datetime)
        implementation(libs.kotlinx.serialization.json)

        api(project(":asgardGit"))
        api(project(":asgardCore"))

        implementation(project(":asgardCoreShared"))
        implementation(project(":thorgCoreShared"))
        implementation(project(":asgardCoreNodeJS"))
        implementation(project(":thorgCoreNodeJS"))
      }
    }
    val commonTest by getting {
      dependencies {

      }
    }
    val jvmMain by getting {
      dependencies {
        // https://mvnrepository.com/artifact/org.json/json
        implementation(libs.org.json)


        // Marking as API so that thorg-server is able to use dependencies from lucene
        // for dev controllers.
        // Note: Using official Apache Lucene from Maven Central
        api(libs.lucene.core)
        api(libs.lucene.queryparser)
        api(libs.lucene.analysis.common)

        // [Flexmark Java](thorg://notes/bzvcajfwuthz5mz4sz56qh5) for Markdown parsing
        // Note: flexmark-all includes all modules, but individual modules needed for API exposure
        api(libs.flexmark)
        api(libs.flexmark.util.ast)
        api(libs.flexmark.util)
        api(libs.flexmark.ext.yaml.front.matter)
        api(libs.flexmark.ext.tables)
        api(libs.flexmark.ext.footnotes)
        api(project(":kotlin-jvm:asgardCoreJVM"))

        // Jackson for DevLuceneIndexReader
        implementation(libs.jackson.databind)
        implementation(libs.jackson.module.kotlin)

        // Caffeine for echo detection cache
        implementation(libs.caffeine)
      }
    }
    val jvmTest by getting {
      dependencies {
        implementation(project(":asgardGit"))
        implementation(project(":asgardMock"))
        implementation(project(":asgardGitDrivenTest"))
        implementation(project(":asgardTestTools"))
        implementation(project(":thorgCoreTestTools"))

        implementation(libs.kotlinx.coroutines.test)

        implementation(libs.methvin.directory.watcher)

        // Refer to libs.jackson.module.kotlin for more info.
        implementation(libs.jackson.module.kotlin)
      }
    }
  }
}
