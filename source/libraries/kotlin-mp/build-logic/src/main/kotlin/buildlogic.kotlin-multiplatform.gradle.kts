import org.gradle.api.tasks.testing.Test

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

/**
 * [maxHeapSize-is-not-always-picked-up-from-gradle-properties](thorg://notes/osv64gow4smce5ya0fk226g)
 * So setting it here to be more explicit.
 * */
val maxHeapSizeValue = "2g"

// [buildlogic.kotlin-multiplatform.gradle.kts](thorg://notes/nvywbgsf6tgve3grm9h99mt)
//
// @AnchorPoint("anchor_point.MW8KszhnMgX7zCy72VSJTnXW")
plugins {
  id("org.jetbrains.kotlin.multiplatform")
  // TODO: We don't need to apply serialization plugin to every subproject, but gradle fails when
  // we try to apply in the build.gradle.kts file of the subproject. We should move this out to
  // the subprojects that need it.
  id("org.jetbrains.kotlin.plugin.serialization")
  id("org.jetbrains.kotlinx.kover")
}

repositories {
  mavenLocal()
  mavenCentral()
  gradlePluginPortal()
}

koverReport {
  filters {
    excludes {
      classes(*CommonBuildConfig.Coverage.EXCLUDED_CLASSES.toTypedArray())
    }
  }
}

kotlin {
  sourceSets.all {
    languageSettings {
      languageVersion = libs.findVersion("kotlinCompiler").get().toString()
    }
  }

  // As of kotlin 2.0.0, `jvmToolchain` needs to be configured outside of the `jvm` scope.
  // See https://slack-chats.kotlinlang.org/t/18846574/while-migrating-to-kotlin-2-0-0-i-got-this-error-on-this-lin
  jvmToolchain(libs.findVersion("jvm").get().toString().toInt())

  // [Suppress Expect Actual Classes Warning](thorg://notes/x35qx1kdgwr1crrzhc9dua6)
  // Apply the compiler flag to each subproject
  targets.configureEach {
    compilations.configureEach {
      compileTaskProvider.get().compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
      }
    }
  }

  jvm {
    testRuns["test"].executionTask.configure {
      // [kotest parallel](thorg://notes/jwvm4eneles49leq7kkgojb)/ap.jwvm4eneles
      //
      // Increasing parallelism breaks local integ test execution tested with:
      // ```bash
      //  export ASGARD_RUN_INTEG_TESTS=true
      //  cdi "${THORG_KOTLIN_MP_ROOT:?}"
      //  eai2 ./clean.sh
      //  time ./gradlew thorgCore:jvmTest
      // ```
      //
      // systemProperty("kotest.framework.parallelism", 10)


      this.maxHeapSize = maxHeapSizeValue
      useJUnitPlatform()
    }
  }

  // iOS support has been removed from the build

  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(kotlin("stdlib-common"))
        implementation(libs.findLibrary("kotlin-coroutine-core").get())
        /**
         * Most libraries do not need asgardBuildConfig. However, without this line, we see this bug:
         * [dependency-issue-AsgardEnvironment-is-not-found](thorg://notes/mgde39vswl2i2owlhfflwfe/)
         */
        implementation(libs.findLibrary("asgard-build-config").get())
      }
    }
    val commonTest by getting {
      dependencies {
        implementation(kotlin("test"))

        implementation(libs.findLibrary("kotest-framework-engine").get())
        implementation(libs.findLibrary("kotest-assertions-core").get())
        implementation(libs.findLibrary("kotlin-coroutine-core").get())
      }
    }
    val jvmMain by getting {
      dependencies {
        implementation(libs.findLibrary("guava").get())
      }
    }
    val jvmTest by getting {
      dependencies {
        // asgardTestTools is JVM-only (not compatible with JS target)
        implementation(project(":asgardTestTools"))

        implementation(libs.findLibrary("kotest-runner-junit5").get())

        // TODO: see if we can remove this and only depend on mockk through asgardMock.
        implementation(libs.findLibrary("mockk").get())
      }
    }

  }
}

// Register the singleJvmTest task for multiplatform projects
// Doc note: [singleTest](thorg://notes/xqpk6y1qwyh2k25d1j0gdrs)
// Known bug for test class NOT found: [bug-singleJvmTest-passes-when-test-not-found](thorg://notes/ap32l9q30hwpn88w3jh6cb4)
tasks.register<Test>("singleJvmTest") {
    configureSingleJvmTestTask(this)

    // Configure classpath for multiplatform projects
    // This is specific to multiplatform and must be done here where kotlin extension is available
    val jvmTestTarget = kotlin.targets
        .getByName("jvm")
        .compilations
        .getByName("test")
    testClassesDirs = jvmTestTarget.output.classesDirs
    classpath = jvmTestTarget.runtimeDependencyFiles
        ?: throw IllegalStateException("runtimeDependencyFiles is null for JVM test target '${jvmTestTarget.name}'")
}