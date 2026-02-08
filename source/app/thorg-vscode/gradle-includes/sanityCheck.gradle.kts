import org.gradle.api.GradleException

/**
 * Sanity check tasks for validating the thorg-vscode development environment.
 *
 * These tasks provide fast validation that all required artifacts are present
 * and basic functionality works, without running the full test suite.
 *
 * Self-healing: If artifacts are missing, they are automatically built and copied.
 */

// Helper for cross-platform commands - captured at configuration time
val isWindowsSanity: Boolean = System.getProperty("os.name").lowercase().contains("windows")
val npmCmdSanity: String = if (isWindowsSanity) "npm.cmd" else "npm"
val gradleWrapperCmdForSanity: String = if (isWindowsSanity) "gradlew.bat" else "./gradlew"

// Capture paths at configuration time for configuration cache compatibility
val kotlinMpDirPath: String = File(projectDir, "../../libraries/kotlin-mp").absolutePath

// =============================================================================
// Self-Healing "Ensure" Tasks
// =============================================================================

/**
 * Ensures Kotlin JS libs are present, building them if missing.
 * This is a self-healing version of validateKotlinJsLibsPresent.
 */
tasks.register("ensureKotlinJsLibs") {
    description = "Ensures Kotlin JS libs are present, building if missing"
    group = "verification"

    // Capture ALL values at configuration time for configuration cache compatibility
    val coreSharedPackageJson = File(projectDir, "kotlin-libs/thorgCoreShared/package.json").absolutePath
    val coreNodeJSPackageJson = File(projectDir, "kotlin-libs/thorgCoreNodeJS/package.json").absolutePath
    val coreSharedKotlinDir = File(projectDir, "kotlin-libs/thorgCoreShared/kotlin").absolutePath
    val coreNodeJSKotlinDir = File(projectDir, "kotlin-libs/thorgCoreNodeJS/kotlin").absolutePath
    val kotlinMpPath = kotlinMpDirPath
    val gradleCmd = gradleWrapperCmdForSanity

    doLast {
        val filesToCheck = listOf(
            coreSharedPackageJson to "kotlin-libs/thorgCoreShared/package.json",
            coreNodeJSPackageJson to "kotlin-libs/thorgCoreNodeJS/package.json",
            coreSharedKotlinDir to "kotlin-libs/thorgCoreShared/kotlin/",
            coreNodeJSKotlinDir to "kotlin-libs/thorgCoreNodeJS/kotlin/"
        )

        val missingItems = filesToCheck.filter { (path, _) ->
            val file = File(path)
            !file.exists() || (file.isDirectory && file.listFiles()?.isEmpty() != false)
        }.map { it.second }

        if (missingItems.isNotEmpty()) {
            println("Missing Kotlin JS libs: $missingItems")
            println("Building and copying from kotlin-mp...")
            println("Invoking kotlin-mp task: [copyKotlinJsLibsToVsc]...")

            val processBuilder = ProcessBuilder(gradleCmd, "copyKotlinJsLibsToVsc")
                .directory(File(kotlinMpPath))
                .inheritIO()

            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode != 0) {
                throw GradleException("kotlin-mp task [copyKotlinJsLibsToVsc] failed with exit code: $exitCode")
            }

            // Re-validate after build
            val stillMissing = filesToCheck.filter { (path, _) ->
                val file = File(path)
                !file.exists() || (file.isDirectory && file.listFiles()?.isEmpty() != false)
            }.map { it.second }

            if (stillMissing.isNotEmpty()) {
                throw GradleException(
                    """
                    |Self-heal failed: Kotlin JS libs still missing after build.
                    |Missing: $stillMissing
                    |
                    |The kotlin-mp build may have failed. Check the build output above.
                    """.trimMargin()
                )
            }
            println("Self-heal successful: Kotlin JS libs now present")
        }
        println("[OK] Kotlin JS libs present in [kotlin-libs/]")
    }
}

/**
 * Ensures server JAR is present, building it if missing.
 * This is a self-healing task for the server JAR.
 */
tasks.register("ensureServerJar") {
    description = "Ensures server JAR is present, building if missing"
    group = "verification"

    // Capture ALL values at configuration time for configuration cache compatibility
    val serverJarPath = File(projectDir, "server/thorgServer.jar").absolutePath
    val kotlinMpPath = kotlinMpDirPath
    val gradleCmd = gradleWrapperCmdForSanity

    doLast {
        val serverJar = File(serverJarPath)
        if (!serverJar.exists()) {
            println("Server JAR missing at [$serverJarPath]")
            println("Building and copying from kotlin-mp...")
            println("Invoking kotlin-mp task: [copyUberServerJarToVsc]...")

            val processBuilder = ProcessBuilder(gradleCmd, "copyUberServerJarToVsc")
                .directory(File(kotlinMpPath))
                .inheritIO()

            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode != 0) {
                throw GradleException("kotlin-mp task [copyUberServerJarToVsc] failed with exit code: $exitCode")
            }

            // Re-validate after build
            if (!serverJar.exists()) {
                throw GradleException(
                    """
                    |Self-heal failed: Server JAR still missing after build.
                    |Expected: $serverJarPath
                    |
                    |The kotlin-mp build may have failed. Check the build output above.
                    """.trimMargin()
                )
            }
            println("Self-heal successful: Server JAR now present")
        }
        println("[OK] Server JAR present at [$serverJarPath]")
    }
}

/**
 * Ensures DevCli JAR is present, building it if missing.
 * This is a self-healing version of validateDevCliJarPresent.
 */
tasks.register("ensureDevCliJar") {
    description = "Ensures DevCli JAR is present, building if missing"
    group = "verification"

    // Capture ALL values at configuration time for configuration cache compatibility
    val devCliJarPath = File(projectDir, ".dev_out/thorgDevCli-uberJar.jar").absolutePath
    val kotlinMpPath = kotlinMpDirPath
    val gradleCmd = gradleWrapperCmdForSanity

    doLast {
        val devCliJar = File(devCliJarPath)
        if (!devCliJar.exists()) {
            println("DevCli JAR missing at [$devCliJarPath]")
            println("Building and copying from kotlin-mp...")
            println("Invoking kotlin-mp task: [copyDevCliJarToVsc]...")

            val processBuilder = ProcessBuilder(gradleCmd, "copyDevCliJarToVsc")
                .directory(File(kotlinMpPath))
                .inheritIO()

            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode != 0) {
                throw GradleException("kotlin-mp task [copyDevCliJarToVsc] failed with exit code: $exitCode")
            }

            // Re-validate after build
            if (!devCliJar.exists()) {
                throw GradleException(
                    """
                    |Self-heal failed: DevCli JAR still missing after build.
                    |Expected: $devCliJarPath
                    |
                    |The kotlin-mp build may have failed. Check the build output above.
                    """.trimMargin()
                )
            }
            println("Self-heal successful: DevCli JAR now present")
        }
        println("[OK] DevCli JAR present at [$devCliJarPath]")
    }
}

// =============================================================================
// Legacy Validation Tasks (kept for backward compatibility)
// =============================================================================

/**
 * Validates that Kotlin JS libs are present in the kotlin-libs directory.
 * These are required for TypeScript compilation and test execution.
 *
 * @deprecated Use ensureKotlinJsLibs for self-healing behavior
 */
tasks.register("validateKotlinJsLibsPresent") {
    description = "Validates that Kotlin JS libs are present in kotlin-libs directory"
    group = "verification"

    // Capture paths at configuration time for configuration cache compatibility
    val coreSharedPackageJson = File(projectDir, "kotlin-libs/thorgCoreShared/package.json")
    val coreNodeJSPackageJson = File(projectDir, "kotlin-libs/thorgCoreNodeJS/package.json")
    val coreSharedKotlinDir = File(projectDir, "kotlin-libs/thorgCoreShared/kotlin")
    val coreNodeJSKotlinDir = File(projectDir, "kotlin-libs/thorgCoreNodeJS/kotlin")

    doLast {
        val missingItems = mutableListOf<String>()

        if (!coreSharedPackageJson.exists()) {
            missingItems.add("kotlin-libs/thorgCoreShared/package.json")
        }
        if (!coreNodeJSPackageJson.exists()) {
            missingItems.add("kotlin-libs/thorgCoreNodeJS/package.json")
        }
        if (!coreSharedKotlinDir.exists() || !coreSharedKotlinDir.isDirectory) {
            missingItems.add("kotlin-libs/thorgCoreShared/kotlin/")
        }
        if (!coreNodeJSKotlinDir.exists() || !coreNodeJSKotlinDir.isDirectory) {
            missingItems.add("kotlin-libs/thorgCoreNodeJS/kotlin/")
        }

        if (missingItems.isNotEmpty()) {
            throw GradleException(
                """
                |Error: Kotlin JS libs not found. Missing items:
                |${missingItems.joinToString("\n|  - ", prefix = "  - ")}
                |
                |Resolution: Run [./gradlew copyKotlinArtifacts] or [./copy_kotlin_js_libs_to_vsc.sh]
                """.trimMargin()
            )
        }
        println("[OK] Kotlin JS libs found in [kotlin-libs/]")
    }
}

/**
 * Validates that the DevCli uberJar is present for integration tests.
 * This JAR is used by integration tests to set up the server if needed.
 *
 * @deprecated Use ensureDevCliJar for self-healing behavior
 */
tasks.register("validateDevCliJarPresent") {
    description = "Validates that thorgDevCli uberJar is present for integration tests"
    group = "verification"

    // Capture paths at configuration time for configuration cache compatibility
    val devCliJar = File(projectDir, ".dev_out/thorgDevCli-uberJar.jar")

    doLast {
        if (!devCliJar.exists()) {
            throw GradleException(
                """
                |Error: DevCli JAR not found at [${devCliJar.absolutePath}]
                |
                |Resolution: Build the DevCli JAR from kotlin-mp project:
                |  cd ../../libraries/kotlin-mp && ./gradlew :kotlin-jvm:thorgDevCli:build
                |
                |Then run any integration test to trigger caching, or manually copy:
                |  mkdir -p .dev_out
                |  cp ../../libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-*-uberJar.jar .dev_out/thorgDevCli-uberJar.jar
                """.trimMargin()
            )
        }
        println("[OK] DevCli JAR found at [${devCliJar.absolutePath}]")
    }
}

// =============================================================================
// Test Tasks
// =============================================================================

/**
 * Runs shallow check integration tests using vitest.
 * These tests verify basic server client functionality without full integration test overhead.
 */
tasks.register<Exec>("runShallowCheckTests") {
    description = "Runs shallow check integration tests for basic server client validation"
    group = "verification"

    workingDir = projectDir
    commandLine(npmCmdSanity, "run", "integtest:sanity")
}

// =============================================================================
// Sanity Check Task (Main Entry Point)
// =============================================================================

/**
 * Sanity check task that validates and self-heals the development environment.
 *
 * This task:
 * 1. Ensures server JAR is present (builds if missing)
 * 2. Ensures Kotlin JS libs are present (builds if missing)
 * 3. Ensures DevCli JAR is present (builds if missing)
 * 4. Runs basic server client tests (shallow check)
 *
 * Run this after pulling changes or before full test runs to catch configuration issues early.
 * Self-healing behavior means missing artifacts are automatically built.
 */
tasks.register("sanityCheck") {
    description = "Validates and self-heals development environment: ensures artifacts present + basic server functionality"
    group = "verification"

    dependsOn("ensureServerJar")
    dependsOn("ensureKotlinJsLibs")
    dependsOn("ensureDevCliJar")
    dependsOn("runShallowCheckTests")

    // Enforce execution order: ensure tasks first, then tests
    tasks.named("runShallowCheckTests").get().mustRunAfter(
        "ensureServerJar",
        "ensureKotlinJsLibs",
        "ensureDevCliJar"
    )

    doLast {
        println("")
        println("========================================")
        println("[OK] SANITY CHECK PASSED")
        println("========================================")
    }
}
