package com.asgard.core.processRunner.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.PartialProcessResult
import com.asgard.core.processRunner.ProcessCommandFailedException
import com.asgard.core.processRunner.ProcessCommandTimeoutException
import com.asgard.core.processRunner.ProcessResult
import com.asgard.core.processRunner.ProcessRunner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.time.Duration

class ProcessRunnerImpl(
  outFactory: OutFactory,
) : ProcessRunner {
  private val out = outFactory.getOutForClass(ProcessRunnerImpl::class)

  /** {@inheritDoc}  */
  override suspend fun runProcess(vararg input: String?): String {
    out.info(
      "Running shell command",
      Val(input.contentToString(), ValType.SHELL_COMMAND),
    )

    val processBuilder = ProcessBuilder(*input)

    // IF needed this how we can set the running directory:
    // processBuilder.directory(new File(System.getProperty("user.home")));

    val outputBuilder = StringBuilder()
    try {
      val process = processBuilder.start()
      val reader = BufferedReader(InputStreamReader(process.inputStream))

      reader.useLines { lines ->
        lines.forEach { line ->
          outputBuilder.appendLine(line)
        }
      }

      val exitCode = process.waitFor()

      if (exitCode != 0) {
        throw RuntimeException(
          String.format(
            "Had non zero exit code='%s' while running command='%s', output='%s'",
            exitCode,
            input.contentToString(),
            outputBuilder.toString(),
          ),
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw RuntimeException(String.format("Failed to run command [%s]", input.contentToString()), exc)
    }

    return outputBuilder.toString()
  }

  /**
   * Runs a script file.
   *
   * The provided [script] is an Asgard File that should represent an executable script.
   *
   * @param script the script file to execute.
   * @return the output of the script.
   */
  override suspend fun runScript(script: File): String {
    // Ensure the script file exists and is valid.
    script.verifyExists()

    if (!script.isFile) {
      throw RuntimeException("Provided path '${script.absoluteNormalizedPathStr}' is not a valid file.")
    }

    out.info(
      "running_script_file",
      Val(
        script,
        ValType.FILE,
      ),
    )

    // Assume the script is executable and has the correct shebang.
    return runProcess(script.absoluteNormalizedPathStr)
  }

  override suspend fun runProcessV2(
    timeout: Duration,
    vararg input: String?,
  ): ProcessResult {
    out.info(
      "Running shell command v2",
      Val(input.contentToString(), ValType.SHELL_COMMAND),
      Val(timeout.inWholeMilliseconds, ValType.METRIC_MILLIS),
    )

    val processBuilder = ProcessBuilder(*input)
    processBuilder.redirectErrorStream(false) // Keep stderr separate

    val stdoutBuilder = StringBuilder()
    val stderrBuilder = StringBuilder()
    var process: Process? = null
    var exitCode: Int? = null
    val startTimeMs = System.currentTimeMillis()

    try {
      withTimeout(timeout) {
        process = processBuilder.start()
        val proc = process!!

        coroutineScope {
          // Read stdout in parallel
          launch {
            BufferedReader(InputStreamReader(proc.inputStream)).useLines { lines ->
              lines.forEach { line ->
                stdoutBuilder.appendLine(line)
              }
            }
          }

          // Read stderr in parallel
          launch {
            BufferedReader(InputStreamReader(proc.errorStream)).useLines { lines ->
              lines.forEach { line ->
                stderrBuilder.appendLine(line)
              }
            }
          }
        }

        exitCode = proc.waitFor()
      }
    } catch (e: TimeoutCancellationException) {
      // Handle timeout BEFORE checking exit code - timeout takes precedence
      val actualExecutionTimeMs = System.currentTimeMillis() - startTimeMs

      val partialResult =
        PartialProcessResult(
          stdout = stdoutBuilder.toString(),
          stderr = stderrBuilder.toString(),
          executionTimeMs = actualExecutionTimeMs,
        )

      throw ProcessCommandTimeoutException(
        "Command timed out after $timeout: ${input.contentToString()}",
        partialResult,
        e,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw RuntimeException(
        "Failed to run command: ${input.contentToString()}",
        e,
      )
    } finally {
      // Ensure process cleanup
      process?.let { proc ->
        if (proc.isAlive) {
          proc.destroyForcibly()
        }
      }
    }

    // Check exit code AFTER timeout handling - this only runs if no timeout occurred
    val executionTimeMs = System.currentTimeMillis() - startTimeMs
    val result =
      ProcessResult(
        stdout = stdoutBuilder.toString(),
        stderr = stderrBuilder.toString(),
        exitCode = exitCode ?: -1,
        executionTimeMs = executionTimeMs,
      )

    if (exitCode != 0) {
      throw ProcessCommandFailedException(
        "Command failed with exit code $exitCode: ${input.contentToString()}",
        result,
      )
    }

    return result
  }
}
