package com.asgard.testTools.kotlinScript

import com.asgard.core.file.dev_only.SdkManCandidatesDirectory
import com.asgard.core.platform.SimplifiedOS
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

/**
 * Manages execution of Kotlin scripts in tests via the `kotlin -e` command.
 *
 * This is a singleton that checks for Kotlin availability on first access and provides
 * methods to run Kotlin scripts as subprocesses.
 *
 * Usage:
 * ```kotlin
 * // Start a script and get Process handle for manual control
 * val process = KotlinTestScriptRunner.get().startKotlinScript("println(\"Hello\")")
 *
 * // Run a script and wait for completion with timeout
 * val result = KotlinTestScriptRunner.get().runKotlinScript(
 *   script = "println(\"Hello\")",
 *   timeout = Duration.seconds(30)
 * )
 * println("Exit code: ${result.exitCode}")
 * println("Output: ${result.stdout}")
 * ```
 *
 * @throws IllegalStateException if Kotlin is not available on PATH
 */
class KotlinTestScriptRunner private constructor() {
  init {
    // Verify kotlin is available on initialization
    verifyKotlinAvailable()
  }

  /**
   * Result of a completed Kotlin script execution.
   *
   * @property stdout Combined stdout/stderr output from the process
   * @property exitCode Process exit code (0 = success)
   */
  data class KotlinScriptResult(
    val stdout: String,
    val exitCode: Int,
  )

  /**
   * Starts a Kotlin script as a subprocess and returns the Process handle.
   *
   * The caller is responsible for managing the process lifecycle (waiting, destroying, etc).
   *
   * @param script The Kotlin code to execute
   * @return The started Process
   */
  fun startKotlinScript(script: String): Process =
    ProcessBuilder("kotlin", "-e", script)
      .redirectErrorStream(true)
      .start()

  /**
   * Runs a Kotlin script and waits for completion with the specified timeout.
   *
   * @param script The Kotlin code to execute
   * @param timeout Maximum time to wait for script completion
   * @return KotlinScriptResult containing output and exit code
   * @throws KotlinScriptTimeoutException if script execution exceeds timeout
   */
  fun runKotlinScript(
    script: String,
    timeout: Duration,
  ): KotlinScriptResult {
    val process = startKotlinScript(script)

    val completed = process.waitFor(timeout.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    if (!completed) {
      process.destroyForcibly()
      process.waitFor(5, TimeUnit.SECONDS)
      throw KotlinScriptTimeoutException(
        timeout = timeout,
        scriptSnippet = script.take(100), // First 100 chars for context
      )
    }

    val stdout = process.inputStream.bufferedReader().use { it.readText() }
    return KotlinScriptResult(
      stdout = stdout,
      exitCode = process.exitValue(),
    )
  }

  companion object {
    private val instance: KotlinTestScriptRunner by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
      KotlinTestScriptRunner()
    }

    /**
     * Gets the singleton instance of KotlinTestScriptRunner.
     *
     * On first call, verifies that Kotlin is available on PATH.
     *
     * @return The singleton instance
     * @throws IllegalStateException if Kotlin is not available
     */
    fun get(): KotlinTestScriptRunner = instance

    /**
     * Verifies that the `kotlin` command is available and functional.
     *
     * This checks both that `kotlin -version` succeeds AND that `kotlin -e` works
     * by running a simple test script.
     *
     * @throws IllegalStateException if kotlin is not available or doesn't work
     */
    private fun verifyKotlinAvailable() {
      val kotlinPath = getKotlinPath()

      // First check: kotlin -version
      try {
        val versionProcess =
          ProcessBuilder(kotlinPath, "-version")
            .redirectErrorStream(true)
            .start()
        val exited = versionProcess.waitFor(10, TimeUnit.SECONDS)
        if (!exited) {
          versionProcess.destroyForcibly()
          throw IllegalStateException("([$kotlinPath -version] timed out)")
        }

        if (versionProcess.exitValue() != 0) {
          throw IllegalStateException(
            "($kotlinPath -version exit code: ${versionProcess.exitValue()})",
          )
        }
      } catch (e: Exception) {
        throw IllegalStateException("(${e.message})", e)
      }

      // Second check: kotlin -e works with a simple script
      try {
        val testScript =
          """
          fun main() { println("test") }; 
          main()
          """.trimIndent()
        val testProcess =
          ProcessBuilder(kotlinPath, "-e", testScript)
            .redirectErrorStream(true)
            .start()
        val exited = testProcess.waitFor(120, TimeUnit.SECONDS)
        if (!exited) {
          testProcess.destroyForcibly()
          throw IllegalStateException("TIMED_OUT: [$kotlinPath -e $testScript]")
        }
        if (testProcess.exitValue() != 0) {
          val output = testProcess.inputStream.bufferedReader().use { it.readText() }
          throw IllegalStateException(
            "(kotlin -e test failed with exit code ${testProcess.exitValue()}). Output: $output",
          )
        }
      } catch (e: Exception) {
        throw IllegalStateException("($kotlinPath -e test error: ${e.message})", e)
      }
    }

    private fun getKotlinPath(): String {
      when (
        SimplifiedOS.CURRENT
      ) {
        SimplifiedOS.Windows -> throw IllegalStateException("[kotlin is not implemented for windows yet]")
        SimplifiedOS.Unixy -> return SdkManCandidatesDirectory.INSTANCE.kotlinBin.absoluteNormalizedPathStr
      }
    }
  }
}
