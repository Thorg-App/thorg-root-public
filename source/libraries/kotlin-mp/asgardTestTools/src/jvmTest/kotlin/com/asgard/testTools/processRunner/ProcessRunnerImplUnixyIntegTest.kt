package com.asgard.testTools.processRunner

import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.processRunner.ProcessCommandFailedException
import com.asgard.core.processRunner.ProcessCommandTimeoutException
import com.asgard.core.processRunner.impl.ProcessRunnerImpl
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class ProcessRunnerImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("ShellRunnerImplIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val shellRunner = ProcessRunnerImpl(NoOpOutFactory())

      describe("runCommand") {
        it("HAPPY CASE: should run command") {
          val output = shellRunner.runProcess("echo", "hello\nhi")
          output shouldBe "hello\nhi\n"
        }

        it("Unhappy Case: command does not exist THEN should throw exception") {
          val exception =
            shouldThrow<RuntimeException> {
              shellRunner.runProcess("doesNotExist")
            }
          exception.message shouldContain "Failed to run command"
        }
      }

      describe("runShellCommandV2") {
        it("HAPPY CASE: should run command and return structured result") {
          val result = shellRunner.runProcessV2(5.seconds, "echo", "hello world")

          result.stdout shouldBe "hello world\n"
          result.stderr shouldBe ""
          result.exitCode shouldBe 0
          result.executionTimeMs shouldBeGreaterThan 0
        }

        it("HAPPY CASE: should capture stderr output") {
          val result = shellRunner.runProcessV2(5.seconds, "sh", "-c", "echo 'to stdout' && echo 'to stderr' >&2")

          result.stdout shouldBe "to stdout\n"
          result.stderr shouldBe "to stderr\n"
          result.exitCode shouldBe 0
        }

        it("Unhappy Case: timeout exceeded THEN should throw exception with partial result") {
          val exception =
            shouldThrow<ProcessCommandTimeoutException> {
              shellRunner.runProcessV2(100.milliseconds, "sleep", "2")
            }

          exception.message shouldContain "Command timed out"
          exception.message shouldContain "100ms"

          // Check that partial result is directly available
          exception.partialResult.stdout shouldBe ""
          exception.partialResult.stderr shouldBe ""
          exception.partialResult.executionTimeMs shouldBeGreaterThan 0
        }

        it("Unhappy Case: non-zero exit code THEN should throw exception with full result") {
          val exception =
            shouldThrow<ProcessCommandFailedException> {
              shellRunner.runProcessV2(5.seconds, "sh", "-c", "echo 'error output' >&2 && exit 1")
            }

          exception.message shouldContain "Command failed with exit code 1"

          // Check that full result is directly available
          exception.result.stdout shouldBe ""
          exception.result.stderr shouldBe "error output\n"
          exception.result.exitCode shouldBe 1
          exception.result.executionTimeMs shouldBeGreaterThan 0
        }

        it("Unhappy Case: command does not exist THEN should throw exception") {
          val exception =
            shouldThrow<RuntimeException> {
              shellRunner.runProcessV2(5.seconds, "doesNotExist")
            }

          exception.message shouldContain "Failed to run command"
        }
      }
    }
  })
