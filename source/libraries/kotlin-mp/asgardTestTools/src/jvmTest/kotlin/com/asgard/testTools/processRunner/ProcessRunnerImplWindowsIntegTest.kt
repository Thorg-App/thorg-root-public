package com.asgard.testTools.processRunner

import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.processRunner.ProcessCommandFailedException
import com.asgard.core.processRunner.ProcessCommandTimeoutException
import com.asgard.core.processRunner.impl.ProcessRunnerImpl
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.extensionMethods.normalizeLineEndings
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldBeEmpty
import io.kotest.matchers.string.shouldContain
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class ProcessRunnerImplWindowsIntegTest :
  AsgardDescribeSpec({

    describe("ProcessRunnerImplWindowsIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Windows,
      ),
    ) {
      val processRunner = ProcessRunnerImpl(NoOpOutFactory())

      describe("runCommand") {
        it("HAPPY CASE: should run command") {
          val output = processRunner.runProcess("cmd", "/c", "echo hello")
          output.normalizeLineEndings() shouldBe "hello\n"
        }

        it("Unhappy Case: command does not exist THEN should throw exception") {
          val exception =
            shouldThrow<RuntimeException> {
              processRunner.runProcess("doesNotExist")
            }
          exception.message shouldContain "Failed to run command"
        }
      }

      describe("runProcessV2") {
        it("HAPPY CASE: should run command and return structured result") {
          val result = processRunner.runProcessV2(5.seconds, "cmd", "/c", "echo hello world")

          result.stdout.normalizeLineEndings() shouldBe "hello world\n"
          result.stderr.shouldBeEmpty()
          result.exitCode shouldBe 0
          result.executionTimeMs shouldBeGreaterThan 0
        }

        it("HAPPY CASE: should capture stderr output") {
          val result =
            processRunner.runProcessV2(
              5.seconds,
              "cmd",
              "/c",
              "echo to stdout && echo to stderr >&2",
            )

          result.stdout.normalizeLineEndings().trim() shouldBe "to stdout"
          result.stderr.normalizeLineEndings().trim() shouldBe "to stderr"
          result.exitCode shouldBe 0
        }

        it("Unhappy Case: timeout exceeded THEN should throw exception with partial result") {
          val exception =
            shouldThrow<ProcessCommandTimeoutException> {
              // Use PowerShell's Start-Sleep which reliably blocks without requiring console input
              // (Windows 'timeout' command requires console input and fails immediately in non-interactive contexts)
              processRunner.runProcessV2(100.milliseconds, "powershell", "-Command", "Start-Sleep -Seconds 5")
            }

          exception.message shouldContain "Command timed out"
          exception.message shouldContain "100ms"

          // Check that partial result is directly available
          exception.partialResult.stdout.shouldBeEmpty()
          exception.partialResult.stderr.shouldBeEmpty()
          exception.partialResult.executionTimeMs shouldBeGreaterThan 0
        }

        it("Unhappy Case: non-zero exit code THEN should throw exception with full result") {
          val exception =
            shouldThrow<ProcessCommandFailedException> {
              processRunner.runProcessV2(5.seconds, "cmd", "/c", "echo error output >&2 && exit /b 1")
            }

          exception.message shouldContain "Command failed with exit code 1"

          // Check that full result is directly available
          exception.result.stdout.shouldBeEmpty()
          exception.result.stderr
            .normalizeLineEndings()
            .trim() shouldBe "error output"
          exception.result.exitCode shouldBe 1
          exception.result.executionTimeMs shouldBeGreaterThan 0
        }

        it("Unhappy Case: command does not exist THEN should throw exception") {
          val exception =
            shouldThrow<RuntimeException> {
              processRunner.runProcessV2(5.seconds, "doesNotExist")
            }

          exception.message shouldContain "Failed to run command"
        }
      }
    }
  })
