group = "com.asgard"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {

  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(libs.asgard.build.config)
        api(libs.atomicfu)

        // Mark as 'api' as I was getting class not found issue in intellij in
        // tests when serialization of logged lines was being done (when tests failed).
        // Marking it as API here instead of at only asgard test tools to avoid odd issues
        // of not being able to serialize the logged lines and other objects in dependent libraries.
        api(libs.kotlinx.serialization.json)

        // https://mvnrepository.com/artifact/org.jetbrains.kotlinx/kotlinx-datetime
        implementation(libs.kotlinx.datetime)

        // https://github.com/irgaly/kfswatch
        api(libs.kfswatch)

        // kotlinx-io for multiplatform file operations
        api(libs.kotlinx.io)

        api(project(":asgardCoreShared"))
        api(project(":asgardCoreNodeJS"))
      }
    }
    val commonTest by getting {
      dependencies {
        implementation(project(":asgardMock"))
        implementation(project(":asgardTestTools"))
      }
    }
    val jvmMain by getting {
      dependencies {
        implementation(libs.methvin.directory.watcher)

        api(libs.commons.io)

        // Caffeine cache - used by ThreadSafeTtlCache wrapper
        implementation(libs.caffeine)

        // SnakeYAML is used by YamlMapperDefault which is exposed through yamlMapper() factory
        // Marking as 'api' so that dependent modules (like thorgCore tests) can access it
        // Without this, IntelliJ test runner fails with NoClassDefFoundError
        api(libs.snakeyaml)
      }
    }
    val jvmTest by getting {
      dependencies {
        implementation(libs.kotlinx.coroutines.test)

        // Adding Jackson as test dependency, to make it easier to do some JSON related
        // validation with a familiar relatively easy to use library.
        implementation(libs.jackson.module.kotlin.test)

      }
    }
  }
}
