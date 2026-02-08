import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register

/**
 * Configures common settings for singleJvmTest task.
 * This function is shared between kotlin-multiplatform and kotlin-jvm projects
 * to avoid code duplication.
 *
 * Usage:
 * tasks.register<Test>("singleJvmTest") {
 *     configureSingleJvmTestTask(this)
 *     // Add platform-specific configuration here
 * }
 */
fun Project.configureSingleJvmTestTask(test: Test) {
  val maxHeapSizeValue = "2g"

  test.apply {
    // Increase heap size for tests, especially useful for integration tests
    maxHeapSize = maxHeapSizeValue

    useJUnitPlatform()

    // Force the test task to run every time, even if Gradle would otherwise consider it up-to-date
    // This is helpful to make sure when we switch environment variables and run particular
    // integration test, the test will actually run (and not be skipped because unit test run
    // has previously skipped that test run)
    outputs.upToDateWhen { false }

    // Logic to read the testClass property from the command line, should
    // happen at execution time, not configuration time
    doFirst {
      val testClassNullable = project.findProperty("testClass")?.toString()

      if (testClassNullable == null) {
        throw IllegalArgumentException(
          "testClass property must be set, example: '-PtestClass=\"com.example.TestClass\"'",
        )
      }

      filter {
        includeTestsMatching(testClassNullable)
      }
    }
  }
}

/**
 * Registers a singleJvmTest task for kotlin-jvm projects.
 * For kotlin-multiplatform projects, use configureSingleJvmTestTask instead and
 * add the multiplatform-specific classpath configuration.
 */
fun Project.registerSingleJvmTestTask() {
  tasks.register<Test>("singleJvmTest") {
    configureSingleJvmTestTask(this)

    // Configure classpath for JVM-only projects
    // This explicit configuration is required after Kotlin 2.1 upgrade
    val sourceSets = project.extensions.getByType<SourceSetContainer>()
    val testSourceSet = sourceSets.named("test").get()
    testClassesDirs = testSourceSet.output.classesDirs
    classpath = testSourceSet.runtimeClasspath
  }
}
