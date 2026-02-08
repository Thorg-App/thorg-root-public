package com.asgard.core.processRunner

import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.impl.ProcessRunnerImpl
import kotlin.time.Duration

data class ProcessResult(
  val stdout: String,
  val stderr: String,
  val exitCode: Int,
  val executionTimeMs: Long,
)

data class PartialProcessResult(
  val stdout: String,
  val stderr: String,
  val executionTimeMs: Long,
)

class ProcessCommandTimeoutException(
  message: String,
  val partialResult: PartialProcessResult,
  cause: Throwable? = null,
) : RuntimeException(message, cause)

class ProcessCommandFailedException(
  message: String,
  val result: ProcessResult,
  cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * Here for navigation purposes. See [ProcessRunner] instead.
 *
 * The rename from [ShellRunner] to [ProcessRunner] happened to better communicate
 * functionality as [ProcessRunner] can work without shell on Windows. */
interface ShellRunner

interface ProcessRunner {
  companion object {
    fun standard(outFactory: OutFactory): ProcessRunner = ProcessRunnerImpl(outFactory)
  }

  /**
   * // Example commands:
   * final String[] command = {"ping", "google.com"};
   * final String[] command = {"ping", "-c", "3", "google.com"};
   *
   * Note on interrupt usage: the current standard implementation ignores interrupts
   * like 'kill -INT -$$'. Hence, make sure your interrupts are follows up with 'exit 1'.
   */
  suspend fun runProcess(vararg input: String?): String

  /**
   * Runs a script file.
   *
   * The provided [script] is an Asgard File that should represent an executable script.
   *
   * @param script the script file to execute.
   * @return the output of the script.
   */
  suspend fun runScript(script: File): String

  /**
   * Runs a shell command with timeout support and structured result.
   *
   * @param timeout the maximum duration to wait for the command to complete
   * @param input the command and arguments to execute
   * @return ShellResult containing stdout, stderr, exit code and execution time
   * @throws ProcessCommandTimeoutException if timeout is exceeded
   * @throws ProcessCommandFailedException if exit code is non-zero
   * @throws RuntimeException for other errors
   */
  suspend fun runProcessV2(
    timeout: Duration,
    vararg input: String?,
  ): ProcessResult
}
