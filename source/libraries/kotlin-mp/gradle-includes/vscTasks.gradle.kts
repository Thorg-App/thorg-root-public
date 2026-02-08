import org.gradle.api.GradleException

/**
 * VSCode-related Gradle tasks for copying build artifacts to thorg-vscode extension.
 */

val THORG_ROOT_FOR_VSC =
  System.getenv("THORG_ROOT")
    ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

/**
 * Copies Kotlin/JS build artifacts to VSCode extension's kotlin-libs directory.
 * Replaces the shell script copy_kotlin_js_libs_to_vsc.sh for Windows compatibility.
 *
 * This task:
 * - Depends on compile-js-only to ensure JS compilation happens first
 * - Copies package.json and kotlin/ directory for thorgCoreShared and thorgCoreNodeJS
 * - Cleans destination before copying to ensure clean state
 * - Fails with clear error if required source files don't exist
 *
 * @AnchorPoint("anchor_point.copyKotlinJsLibsToVsc")
 */
tasks.register("copyKotlinJsLibsToVsc") {
  description = "Copies Kotlin/JS artifacts to VSCode extension kotlin-libs directory"
  group = "build"

  dependsOn("compile-js-only")

  doLast {
    val thorgVscodeRoot = File(THORG_ROOT_FOR_VSC, "source/app/thorg-vscode")
    val kotlinMpBuildDir = File(project.projectDir, "build/js/packages")

    // Libraries to copy - matching the shell script
    val librariesToCopy = listOf("thorgCoreShared", "thorgCoreNodeJS")

    librariesToCopy.forEach { libName ->
      println("📁⇒📁 Copying [$libName] KotlinJS to VSC")

      // Source paths
      val sourceDir = File(kotlinMpBuildDir, "ThorgKotlinMP-$libName")
      val sourcePackageJson = File(sourceDir, "package.json")
      val sourceKotlinDir = File(sourceDir, "kotlin")

      // Destination paths
      val destDir = File(thorgVscodeRoot, "kotlin-libs/$libName")
      val destKotlinDir = File(destDir, "kotlin")

      // Validate source directory exists
      if (!sourceDir.exists()) {
        throw GradleException(
          "[${sourceDir.absolutePath}] is not available after compile. " +
          "Ensure compile-js-only completed successfully."
        )
      }

      // Validate package.json exists
      if (!sourcePackageJson.exists()) {
        throw GradleException(
          "src_package_json=[${sourcePackageJson.absolutePath}] not found after kotlin compile."
        )
      }

      // Validate kotlin/ directory exists (matching shell script behavior)
      if (!sourceKotlinDir.exists()) {
        throw GradleException(
          "⚠️  No kotlin/ directory found for [$libName] - library may be empty or have no JS sources. " +
          "Expected: ${sourceKotlinDir.absolutePath}"
        )
      }

      println("Copying Kotlin/JS artifacts from [${sourceDir.absolutePath}] to [${destDir.absolutePath}]...")

      // Clean destination directory (matching rm -rf behavior)
      project.delete(destDir)

      // Create destination directory
      destDir.mkdirs()

      // Copy package.json
      project.copy {
        from(sourcePackageJson)
        into(destDir)
      }

      // Post-process package.json: Transform to scoped npm package name and add "private": true
      // anchor_point.kotlinJsPackageNameMapping
      val packageNameMap = mapOf(
        "thorgCoreShared" to "@thorg/kotlin-core-shared",
        "thorgCoreNodeJS" to "@thorg/kotlin-core-nodejs"
      )

      val scopedName = packageNameMap[libName]
        ?: throw GradleException("Unknown library: [$libName] - add to packageNameMap in vscTasks.gradle.kts")

      val destPackageJson = File(destDir, "package.json")
      val originalContent = destPackageJson.readText()

      // Replace "name" field with scoped name and add "private": true
      val newContent = originalContent.replace(
        """"name": "ThorgKotlinMP-$libName"""",
        """"name": "$scopedName", "private": true"""
      )

      // Fail-fast: Ensure transformation actually occurred
      if (newContent == originalContent) {
        throw GradleException(
          "Failed to transform package.json for [$libName] - " +
          "expected pattern [\"name\": \"ThorgKotlinMP-$libName\"] not found"
        )
      }

      destPackageJson.writeText(newContent)
      println("📝 Transformed package name: [ThorgKotlinMP-$libName] -> [$scopedName] with private=true")

      // Copy kotlin/ directory
      project.copy {
        from(sourceKotlinDir)
        into(destKotlinDir)
      }

      println("✅ Successfully copied [$libName] to kotlin-libs")
    }

    println("🏁🏁🏁🏁")
    println("🏁 ✅ Finished copying KotlinJS to VSC [kotlin-libs] successfully.")
  }
}

/**
 * Copies the thorgServer uber JAR to VSCode extension's server directory.
 * Replaces [CopyUberServerJarToVscDirMain](thorg://notes/d4zlpfjpvm3kof80w26ms6n) Kotlin CLI command for consistency with other VSC tasks.
 *
 * This task:
 * - Derives paths from THORG_ROOT environment variable
 * - Finds the optimized uber JAR in thorgServer/build/libs/
 * - Copies it to thorg-vscode/server/thorgServer.jar
 * - Validates source exists and matches expected pattern
 *
 * Note: When using worktrees with thorg-vscode, this will pull the JAR from the original THORG_ROOT and not from work tree.
 * See [Git Worktree usage in thorg-vscode And Submodules](thorg://notes/7syzvbt7rrnf9w8alsbv08q)
 *
 * @AnchorPoint("anchor_point.iDRjrPgKQyJjCiyuqHhPuzl5")
 */
tasks.register("copyUberServerJarToVsc") {
  description = "Copies thorgServer uber JAR to VSCode extension server directory"
  group = "build"

  dependsOn(":kotlin-jvm:thorgServer:optimizedJitJarAll")

  doLast {
    println("📦⇒📁 Copying uber jar to VSC directory...")

    // Derive paths from THORG_ROOT (already validated at file level)
    val thorgServerRoot = File(THORG_ROOT_FOR_VSC, "source/libraries/kotlin-mp/kotlin-jvm/thorgServer")
    val vscodeDir = File(THORG_ROOT_FOR_VSC, "source/app/thorg-vscode")

    // Validate directories exist
    if (!thorgServerRoot.exists()) {
      throw GradleException("thorgServer directory does not exist: ${thorgServerRoot.absolutePath}")
    }
    if (!vscodeDir.exists()) {
      throw GradleException("thorg-vscode directory does not exist: ${vscodeDir.absolutePath}")
    }

    // Read version from version.txt to construct exact JAR filename
    val versionFile = File(thorgServerRoot, "src/main/resources/version.txt")
    if (!versionFile.exists()) {
      throw GradleException("Version file not found: ${versionFile.absolutePath}")
    }
    val version = versionFile.readText().trim()

    // Construct exact JAR filename using version
    val jarFileName = "thorgServer-$version-all-optimized.jar"
    val sourceJar = File(thorgServerRoot, "build/libs/$jarFileName")

    if (!sourceJar.exists()) {
      throw GradleException(
        "Expected JAR not found: ${sourceJar.absolutePath}. " +
        "Did you forget to build thorg server first?"
      )
    }
    println("Found source jar: ${sourceJar.absolutePath}")

    // Destination
    val destDir = File(vscodeDir, "server")
    val destJar = File(destDir, "thorgServer.jar")

    // Ensure destination directory exists
    destDir.mkdirs()

    // Copy JAR
    project.copy {
      from(sourceJar)
      into(destDir)
      rename { "thorgServer.jar" }
    }

    println("✅ Copied uber jar to VSC directory: ${destJar.absolutePath}")
  }
}

/**
 * Copies the thorgDevCli uberJar to VSCode extension's .dev_out directory.
 * This JAR is used by integration tests to set up the server if needed.
 *
 * This task:
 * - Builds thorgDevCli shadowJar if needed
 * - Copies thorgDevCli-1.0.0-uberJar.jar to thorg-vscode/.dev_out/
 * - Creates .dev_out directory if it doesn't exist
 *
 * @AnchorPoint("anchor_point.copyDevCliJarToVsc")
 */
tasks.register("copyDevCliJarToVsc") {
  description = "Copies thorgDevCli uberJar to VSCode extension .dev_out directory"
  group = "build"

  dependsOn(":kotlin-jvm:thorgDevCli:shadowJar")

  doLast {
    println("📦⇒📁 Copying DevCli uberJar to VSC .dev_out directory...")

    // Source JAR path
    val devCliModule = File(project.projectDir, "kotlin-jvm/thorgDevCli")
    val sourceJar = File(devCliModule, "build/libs/thorgDevCli-1.0.0-uberJar.jar")

    // Destination path
    val vscodeDir = File(THORG_ROOT_FOR_VSC, "source/app/thorg-vscode")
    val destDir = File(vscodeDir, ".dev_out")
    val destJar = File(destDir, "thorgDevCli-uberJar.jar")

    // Validate source JAR exists
    if (!sourceJar.exists()) {
      throw GradleException(
        "DevCli uberJar not found: ${sourceJar.absolutePath}. " +
        "The shadowJar task may have failed."
      )
    }
    println("Found source jar: ${sourceJar.absolutePath}")

    // Ensure destination directory exists
    destDir.mkdirs()

    // Copy JAR
    project.copy {
      from(sourceJar)
      into(destDir)
      rename { "thorgDevCli-uberJar.jar" }
    }

    println("✅ Copied DevCli uberJar to VSC directory: ${destJar.absolutePath}")
  }
}
