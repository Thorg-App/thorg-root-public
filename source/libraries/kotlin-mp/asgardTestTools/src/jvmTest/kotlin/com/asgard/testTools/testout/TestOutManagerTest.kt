package com.asgard.testTools.testout

import com.asgard.core.out.LogLevel
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class TestOutManagerTest :
  DescribeSpec({

    describe("WHEN using TestOutManager") {
      val testOutManager = TestOutManagerStatic.getInstance()
      val out = testOutManager.outFactory.getOutForClass(TestOutManagerTest::class)

      it("WHEN there is ERROR logged THEN it should be accumulated") {
        testOutManager.clearAccumulatedLines()

        out.error("error-msg-1")

        val accumulatedLines = testOutManager.accumulatedLines()
        accumulatedLines.size shouldBe 1
        val line = accumulatedLines.first()
        line.logLevel shouldBe LogLevel.ERROR
        line.message shouldBe "error-msg-1"
      }

      it("WHEN lines are cleared no line should be there") {
        // verify that there is a line to start
        testOutManager.accumulatedLines().isNotEmpty() shouldBe true

        // clear the lines
        testOutManager.clearAccumulatedLines()

        // verify that there are no lines
        testOutManager.accumulatedLines().isEmpty() shouldBe true
      }

      describe("verifyNoLinesAtOrAbove level of") {

        describe("GIVEN a line with WARN") {
          testOutManager.clearAccumulatedLines()
          out.warn("warn-msg-1")

          it("WHEN testing for INFO THEN throw") {
            shouldThrow<Exception> {
              testOutManager.verifyNoLinesAtOrAbove(LogLevel.INFO)
            }
          }

          it("WHEN testing for WARN THEN throw") {
            shouldThrow<Exception> {
              testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
            }
          }

          it("WHEN testing for ERROR THEN pass") {
            testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)
          }
        }
      }
    }

    afterSpec {
      // Make sure the test cleans up after itself.
      TestOutManagerStatic.getInstance().clearAccumulatedLines()
    }
  })
