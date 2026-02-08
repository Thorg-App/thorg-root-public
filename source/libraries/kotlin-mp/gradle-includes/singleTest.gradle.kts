/**
 * Helper function to convert test class FQN to file path.
 * Example: com.thorg.server.Foo -> com/thorg/server/Foo.kt
 */
fun createTestClassPath(testClassFqn: String): String {
  return testClassFqn.replace('.', '/') + ".kt"
}

/**
 * Smart test task that automatically finds which module contains a test class
 * and runs singleJvmTest on that module.
 *
 * Usage:
 * ./gradlew singleJvmTestAuto -PtestClass=com.thorg.server.ControllerGetNotesSanityIntegTest
 *
 * This task searches all subprojects (both kotlin-mp and kotlin-jvm modules) for the test class
 * and automatically delegates to the appropriate module's singleJvmTest task.
 */
tasks.register("singleJvmTestAuto") {
  group = "verification"
  description = "Automatically finds and runs a single test class across all modules"

  // Only configure dependencies when testClass property is provided
  // This prevents IntelliJ startup failures during Gradle configuration
  if (project.hasProperty("testClass")) {
    val testClassFqn = project.findProperty("testClass")?.toString()
      ?: throw IllegalArgumentException(
        "testClass property must be set. Example: '-PtestClass=\"com.thorg.server.ControllerGetNotesSanityIntegTest\"'"
      )

    val testClassPath = createTestClassPath(testClassFqn)
    val searchResult = project.findModuleAndSourceSetForTestClass(testClassPath)
      ?: throw GradleException(
        "Test class '$testClassFqn' not found in any subproject.\n" +
          "Searched in src/test/kotlin, src/jvmTest/kotlin, src/commonTest/kotlin, " +
          "and src/jvmMain/kotlin directories."
      )

    val (matchingProject, sourceSet) = searchResult
    logger.lifecycle("Found test class in module: ${matchingProject.path} (sourceSet: $sourceSet)")
    logger.lifecycle("Delegating to: ${matchingProject.path}:singleJvmTest")

    // Properly delegate to the target task within the same Gradle build
    val targetTask = matchingProject.tasks.getByName("singleJvmTest")

    // If the test is in commonTest, we need to add a wildcard pattern
    // because Kotest test classes in the same file have different names
    // (e.g., SampleClassTest.kt contains SampleClass__method1__Test, SampleClass__method2__Test, etc.)
    // Note: The file name ends with "Test" but the actual class names have "__*__Test" pattern
    // They have different naming due to [Kotest JS: does NOT support nested tests](thorg://notes/xarnujw1n9wca0bo5dsevp5)
    if (sourceSet == "commonTest") {
      logger.lifecycle("Test is in commonTest - using wildcard pattern for matching")
      // Remove "Test" suffix and add wildcard to match all test classes in the file
      // E.g., "com.foo.MyTest" -> "com.foo.My*"
      val baseName = if (testClassFqn.endsWith("Test")) {
        testClassFqn.substringBeforeLast("Test")
      } else {
        testClassFqn
      }
      val wildcardPattern = "${baseName}*"
      logger.lifecycle("Using pattern: $wildcardPattern")
      matchingProject.setProperty("testClass", wildcardPattern)
    }

    dependsOn(targetTask)
  }
}

/**
 * Data class to hold the result of finding a test class.
 * @param project The project where the test class was found
 * @param sourceSet The source set name where the test was found (e.g., "test", "jvmTest", "commonTest", "jvmMain")
 */
data class TestClassLocation(val project: Project, val sourceSet: String)

/**
 * Find which module contains a test class and which source set it belongs to.
 * This is useful for determining if special handling is needed (e.g., wildcard matching for commonTest).
 *
 * @param testClassPath The test class file path (e.g., com/thorg/server/Foo.kt)
 * @return TestClassLocation containing the project and source set, or null if not found
 */
fun Project.findModuleAndSourceSetForTestClass(testClassPath: String): TestClassLocation? {
  val searchDirs = linkedMapOf(
    "src/commonTest/kotlin" to "commonTest",
    "src/jvmTest/kotlin" to "jvmTest",
    "src/jvmMain/kotlin" to "jvmMain",
    "src/test/kotlin" to "test",
  )

  for (subproject in subprojects) {
    for ((searchDir, sourceSet) in searchDirs) {
      val testFile = subproject.file("$searchDir/$testClassPath")
      if (testFile.exists()) {
        return TestClassLocation(subproject, sourceSet)  // Short-circuit: return immediately when found
      }
    }
  }

  return null  // Not found in any subproject
}

/**
 * Legacy function for backward compatibility.
 * Use findModuleAndSourceSetForTestClass for more detailed information.
 */
fun Project.findFirstModuleForTestClass(testClassPath: String): Project? {
  return findModuleAndSourceSetForTestClass(testClassPath)?.project
}