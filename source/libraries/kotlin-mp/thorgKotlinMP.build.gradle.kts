import org.gradle.api.GradleException
import validation.CheckNoDevImportsTask
import java.lang.System.getenv
import java.nio.file.Path

/**
 * [thorgKotlinMP.build.gradle.kts](thorg://notes/wwk3grd4cyb9ida4o5vlobw)
 *
 * @AnchorPoint("anchor_point.5qif6U5EQw4fD8swOUuBEAtg")
 * */

val THORG_ROOT =
  getenv("THORG_ROOT")
    ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

apply(from = "CommonBuildConfig.gradle.kts")
apply(from = "gradle-includes/singleTest.gradle.kts")
apply(from = "gradle-includes/tasksJson.gradle.kts")
apply(from = "gradle-includes/vscTasks.gradle.kts")

plugins {
  alias(libs.plugins.kotlinMultiplatform)
  idea
}

// Configure IDEA to exclude certain directories from import
// This keeps IntelliJ IDEA from indexing temporary/build directories
idea {
  module {
    excludeDirs.addAll(
      listOf(
        file(".serena/cache"),
        file(".out"),
        file(".tmp"),
        file(".ai_out"),
        file("git_ignored"),
        file(".kotlin"),
        file(".gradle"),
        file(".gitlab-ci-local")
      )
    )
  }
}

// Reference: https://kotlinlang.org/docs/multiplatform-set-up-targets.html
//
// Added target in attempt to remove the following red exclamation mark on build
//    'Please initialize at least one Kotlin target in 'ThorgKotlinMP (:).'
kotlin {
  jvm()
}

// [disable-yarn-lock](thorg://notes/ma2pspql6fp1mzmhywcde75)
//
// Disable yarn lock file validation since we don't commit yarn.lock for libraries
// This prevents build failures in CI when the lock file is generated/modified
// Note: This configuration is for the root-level kotlinStoreYarnLock task
//
// @AnchorPoint("anchor_point.mNZMt5D0r3O9ge2BXVqXFvPW")
tasks.withType<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnLockStoreTask> {
  enabled = false
}

// [subProjectLibraryNames](thorg://notes/uce9wk5ft35vh9ekt3eat7c)
//
// @AnchorPoint("anchor_point.r1HFrOM8nHrhOdzHEnU6M5yC")
val subProjectLibraryNames =
  listOf(
    "asgardCore",
    "asgardCoreShared",
    "asgardCoreNodeJS",
    "asgardGit",
    "asgardGitDrivenTest",
    "asgardMock",
    "asgardTestTools",
    "thorgCore",
    "thorgCoreNodeJS",
    "thorgCoreShared",
    "thorgSandbox",
  )

// Kotlin JVM projects
val kotlinJvmProjects = listOf(
  "kotlin-jvm:asgardCoreJVM",
  "kotlin-jvm:thorgDevCli",
  "kotlin-jvm:thorgServer"
)


subprojects {
  // This task allows us to run multiple test classes from the command line without
  // running all the tests in the library.
  //
  // Arguments:
  // - testClasses: a comma-separated list of fully qualified test class names.
  //   Example:
  //   `-PtestClasses="com.thorg.core.index.impl.IndexSearcherImplTest,com.thorg.core.orchestration.impl.ThorgKernelOverseerTest"`
  tasks.register<Test>("multiTest") {
    useJUnitPlatform()

    doFirst {
      val testClassesProperty = project.findProperty("testClasses")?.toString()?.trim()
      if (testClassesProperty.isNullOrEmpty()) {
        throw IllegalArgumentException(
          "testClasses property must be set. " +
            "Example: '-PtestClasses=\"com.thorg.core.index.impl.IndexSearcherImplTest,com.thorg.core.orchestration.impl.ThorgKernelOverseerTest\"'",
        )
      }

      val testClasses = testClassesProperty.split(",").map { it.trim() }

      filter {
        // Include each specified test class
        testClasses.forEach { testClass ->
          includeTestsMatching(testClass)
        }
      }
    }
  }
}

repositories {
  gradlePluginPortal() // <2>
  mavenCentral()
  mavenLocal()
}

val TEST_TASK_NAMES_EXCLUDED_IN_BUILDS_WITHOUT_TESTS =
  setOf(
    "jvmTest",
  )

tasks.register("buildKotlinMpSkipTests") {
  val testTaskNamesToExclude = TEST_TASK_NAMES_EXCLUDED_IN_BUILDS_WITHOUT_TESTS

  subprojects {
    tasks.matching { testTaskNamesToExclude.contains(it.name) }.configureEach {
      enabled = false
    }
  }
  subProjectLibraryNames.forEach { subproject ->
    dependsOn(":$subproject:build")
  }
}


tasks.register("printProjects") {
  doLast {
    project.subprojects.forEach {
      println(it.name)
    }
  }
}

subprojects {
  // these are default values, and may be overridden in the build.gradle.kts file of the subproject
  group = "com.asgard"
  version = "1.0.0"

  // Without this extra logging configurations the tests silently passed and the output
  // was not visible in the console.
  // [ASGARD_TEST_CONSOLE_OUTPUT_ENABLED](thorg://notes/4r65w5u4fo9yplqfbshdwtp)
  // Can be controlled via ASGARD_TEST_CONSOLE_OUTPUT_ENABLED environment variable
  // @AnchorPoint("anchor_point.ddV4bQetce09wPhnyH58aHRA")
  val testConsoleOutputEnabled = getenv("ASGARD_TEST_CONSOLE_OUTPUT_ENABLED")?.toBoolean() ?: true

  if (testConsoleOutputEnabled) {
    tasks.withType<Test> {
      testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
        showExceptions = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = true
      }
    }
  }
}

// iOS support has been removed from the build


tasks.register("buildLibs") {
  subProjectLibraryNames.forEach { subproject ->
    dependsOn(":$subproject:build")
  }
}


/**
 * Helper function to add compilation dependencies for a subproject
 */
fun Task.addCompilationDependencies(
  subproject: String,
  includeJvm: Boolean = true,
  includeJs: Boolean = false
) {
  val subProj = project(":$subproject")

  if (includeJvm) {
    dependsOn(":$subproject:compileKotlinJvm")
    dependsOn(":$subproject:compileTestKotlinJvm")
  }

  if (includeJs) {
    val hasSharedJs = subProj.plugins.hasPlugin("buildlogic.kotlin-multiplatform-with-shared-js")
    val hasNodeJs = subProj.plugins.hasPlugin("buildlogic.kotlin-multiplatform-with-node-js")

    if (hasSharedJs || hasNodeJs) {
      dependsOn(":$subproject:compileKotlinJs")
      dependsOn(":$subproject:compileTestKotlinJs")

      // Note: if the typing does not work correctly with this look whether the generated
      // package.json has the 'types' field.
      dependsOn(":$subproject:jsProductionExecutableCompileSync")
    }
  }
}

/**
 * [compile](thorg://notes/8sq3tv4rf5f4f7dddd7bmx9)
 *
 * @AnchorPoint("anchor_point.oWBFsZKgVH4GoavLYMOonnfz")
 * */
tasks.register("compile") {
  subProjectLibraryNames.forEach { subproject ->
    addCompilationDependencies(
      subproject = subproject,
      includeJvm = true,
      includeJs = true
    )
  }
}

/**
 * [compile-js-only](thorg://notes/y94wjaduii2w5a3h25pr19v)
 *
 * @AnchorPoint("anchor_point.HWGNmcbywRKsgNR75mUMm3uD")
 * */
tasks.register("compile-js-only") {
  subProjectLibraryNames.forEach { subproject ->
    addCompilationDependencies(
      subproject = subproject,
      includeJvm = false,
      includeJs = true
    )
  }
}

// ### sanityCompile
// This task compiles kotlin-mp and kotlin-jvm
// - Includes test compilation.
// - Skips running tests.
// - Skips building shadow jars
//
// #### Example run command:
// ```
//  eai2 ./gradlew sanityCompile --parallel
// ```
tasks.register("sanityCompile") {
  description =
    "Compiles code and tests for all libraries (kotlin-mp and kotlin-jvm) without building shadow jars"
  group = "build"

  // Compile kotlin-mp libraries (code and tests)
  subProjectLibraryNames.forEach { subproject ->
    dependsOn(":$subproject:compileKotlinJvm")
    dependsOn(":$subproject:compileTestKotlinJvm")
  }

  // Compile kotlin-jvm projects (code and tests) but not shadow jars
  kotlinJvmProjects.forEach { subproject ->
    dependsOn(":$subproject:compileKotlin")
    dependsOn(":$subproject:compileTestKotlin")
    dependsOn(":$subproject:classes")
    dependsOn(":$subproject:testClasses")
  }
}

/**
 * See [CheckNoDevImportsTask] documentation for more information.
 *
 * [Custom Task Invocation](thorg://notes/574j8hquacwqrewhvuylxl4)
 */
tasks.register("checkForNoIllegalDevImports", CheckNoDevImportsTask::class)

tasks.matching { it.name == "assemble" }.configureEach {
  dependsOn("checkForNoIllegalDevImports")
}

// when we publish to maven local from the root project, we want it to execute only for each separate
// subproject. Disabling below prevents this command from publishing a bundled project artifact to maven local
tasks.withType<PublishToMavenLocal> {
  enabled = false
  dependsOn(gradle.includedBuild("asgardIncludedBuild").task(":asgardBuildConfig:publishToMavenLocal"))
}

// Test run markers path - built using File abstraction for cross-platform support
// Must match TestRanMarkerAdder.OUT_DIR and TEST_RUN_MARKERS_DIR in Kotlin code
val OUT_DIR = ".out"
val TEST_RUN_MARKERS_DIR = "test_run_markers"
val testRunMarkersDir = File(File(THORG_ROOT, OUT_DIR), TEST_RUN_MARKERS_DIR)

// Task to clean test run markers directory.
// Should run at beginning of release process.
// ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md
tasks.register<Delete>("cleanTestRunMarkers") {
  group = "verification"
  description = "Cleans the test run markers directory before running release tests."
  delete(testRunMarkersDir)
}

// Register the custom task to verify test run markers.
// ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md
tasks.register("verifySelectedKotlinMpProjectsTestsRan") {
  group = "verification"
  description = "Verifies that all required test markers are present after tests run in release."

  doLast {
    val thorgTestRunMarkers = testRunMarkersDir.absolutePath

    val selectedProjectsForVerification =
      listOf(
        "asgardCore",
        "asgardGit",
        "asgardTestTools",
        "thorgCore",
      )

    // List of marker types that each project should have.
    val markerTypes = mutableListOf("jvm-integ", "jvm-unit")
    // [ASGARD_LIGHT_RELEASE](thorg://notes/yhrvxgcjdxmv21mrgejpryt)
    // @AnchorPoint("anchor_point.Hik6lLRvQSqQcPtB8AD9ohnT.E")
    if (getenv("ASGARD_LIGHT_RELEASE") != "true"){
      markerTypes.add("jvm-load")
    }

    val missingMarkers = mutableListOf<String>()

    // Process each line in the known projects file.
    selectedProjectsForVerification.forEach { projectName ->
      println("Checking for project: $projectName")
      markerTypes.forEach { marker ->
        println("Checking for test marker: $projectName-$marker")
        val markerFile = File(Path.of(thorgTestRunMarkers, projectName, marker).toString())

        if (!markerFile.exists()) {
          missingMarkers.add("$projectName${File.separator}${markerFile.name}")
        }
      }
    }

    // If any markers are missing, fail the build with a detailed message.
    if (missingMarkers.isNotEmpty()) {
      val errorMsg =
        buildString {
          append("Missing test run markers detected:\n")
          missingMarkers.forEach { append(" - $it\n") }
        }
      throw GradleException(errorMsg)
    } else {
      println("All test run markers verified.")
    }
  }
}

// iOS support has been removed from the build - disableIosTests() function removed




