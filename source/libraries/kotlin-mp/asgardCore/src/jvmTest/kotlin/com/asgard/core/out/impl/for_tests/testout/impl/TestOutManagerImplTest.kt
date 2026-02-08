package com.asgard.core.out.impl.for_tests.testout.impl

import com.asgard.core.file.file
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * NOTE: must NOT use [com.asgard.testTools.describe_spec.AsgardDescribeSpec] here
 * as [com.asgard.core.out.impl.for_tests.testout.impl.TestOutManagerStaticWrapImpl] is a
 * dependency of [com.asgard.testTools.describe_spec.AsgardDescribeSpec]. */
class TestOutManagerImplTest : DescribeSpec({

  describe("TestOutManagerImpl") {
    val testOutManager = TestOutManagerStaticWrapImpl.standard()
    val out = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)

    describe("standard() factory method") {
      it("SHOULD return a TestOutManagerImpl instance") {
        testOutManager shouldBe io.kotest.matchers.types.instanceOf<TestOutManagerStaticWrapImpl>()
      }
    }

    describe("outFactory property") {
      it("SHOULD provide a valid OutFactory") {
        val outFromFactory = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)
        outFromFactory shouldBe io.kotest.matchers.types.instanceOf<com.asgard.core.out.Out>()
      }
    }

    describe("clearAccumulatedLines()") {
      it("GIVEN accumulated lines WHEN cleared THEN no lines should remain") {
        // GIVEN: Ensure there are lines
        testOutManager.clearAccumulatedLines()
        out.error("test-error-message")
        testOutManager.accumulatedLines().isNotEmpty() shouldBe true

        // WHEN: Clear the lines
        testOutManager.clearAccumulatedLines()

        // THEN: No lines should be there
        testOutManager.accumulatedLines().isEmpty() shouldBe true
      }

      it("WHEN cleared multiple times THEN should remain empty") {
        testOutManager.clearAccumulatedLines()
        testOutManager.clearAccumulatedLines()
        testOutManager.accumulatedLines().isEmpty() shouldBe true
      }
    }

    describe("accumulatedLines()") {
      it("GIVEN no logging WHEN checked THEN should return empty list") {
        testOutManager.clearAccumulatedLines()
        testOutManager.accumulatedLines().size shouldBe 0
      }

      it("GIVEN single ERROR log WHEN checked THEN should contain that line") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg-1")

        val lines = testOutManager.accumulatedLines()
        lines.size shouldBe 1
        lines.first().logLevel shouldBe LogLevel.ERROR
        lines.first().message shouldBe "error-msg-1"
      }

      it("GIVEN multiple log levels WHEN checked THEN should contain all lines in order") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")
        out.warn("warn-msg")
        out.error("error-msg")

        val lines = testOutManager.accumulatedLines()
        lines.size shouldBe 3
        lines[0].logLevel shouldBe LogLevel.INFO
        lines[0].message shouldBe "info-msg"
        lines[1].logLevel shouldBe LogLevel.WARN
        lines[1].message shouldBe "warn-msg"
        lines[2].logLevel shouldBe LogLevel.ERROR
        lines[2].message shouldBe "error-msg"
      }
    }

    describe("verifyNoLinesAtOrAbove()") {
      it("GIVEN no lines WHEN verify ERROR THEN should pass") {
        testOutManager.clearAccumulatedLines()
        testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)
      }

      it("GIVEN WARN line WHEN verify ERROR THEN should pass") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)
      }

      it("GIVEN ERROR line WHEN verify ERROR THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg")

        shouldThrow<Exception> {
          testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)
        }
      }

      it("GIVEN ERROR line WHEN verify WARN THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg")

        shouldThrow<Exception> {
          testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }

      it("GIVEN WARN line WHEN verify WARN THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")

        shouldThrow<Exception> {
          testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }

      it("GIVEN WARN line WHEN verify INFO THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")

        shouldThrow<Exception> {
          testOutManager.verifyNoLinesAtOrAbove(LogLevel.INFO)
        }
      }

      it("GIVEN INFO line WHEN verify WARN THEN should pass") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")
        testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
      }
    }

    describe("anyLinesAtOrAbove()") {
      it("GIVEN no lines WHEN check ERROR THEN should return false") {
        testOutManager.clearAccumulatedLines()
        testOutManager.anyLinesAtOrAbove(LogLevel.ERROR) shouldBe false
      }

      it("GIVEN ERROR line WHEN check ERROR THEN should return true") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.ERROR) shouldBe true
      }

      it("GIVEN WARN line WHEN check ERROR THEN should return false") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.ERROR) shouldBe false
      }

      it("GIVEN WARN line WHEN check WARN THEN should return true") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.WARN) shouldBe true
      }

      it("GIVEN ERROR line WHEN check WARN THEN should return true") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.WARN) shouldBe true
      }

      it("GIVEN INFO line WHEN check WARN THEN should return false") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.WARN) shouldBe false
      }

      it("GIVEN mixed levels WHEN check WARN THEN should return true if any WARN or above") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")
        out.warn("warn-msg")
        testOutManager.anyLinesAtOrAbove(LogLevel.WARN) shouldBe true
      }
    }

    describe("linesAtOrAbove()") {
      it("GIVEN no lines WHEN filter ERROR THEN should return empty list") {
        testOutManager.clearAccumulatedLines()
        testOutManager.linesAtOrAbove(LogLevel.ERROR).isEmpty() shouldBe true
      }

      it("GIVEN ERROR line WHEN filter ERROR THEN should return that line") {
        testOutManager.clearAccumulatedLines()
        out.error("error-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.ERROR)
        lines.size shouldBe 1
        lines.first().logLevel shouldBe LogLevel.ERROR
      }

      it("GIVEN WARN and ERROR WHEN filter ERROR THEN should return only ERROR") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        out.error("error-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.ERROR)
        lines.size shouldBe 1
        lines.first().logLevel shouldBe LogLevel.ERROR
      }

      it("GIVEN WARN and ERROR WHEN filter WARN THEN should return both") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        out.error("error-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.WARN)
        lines.size shouldBe 2
        lines[0].logLevel shouldBe LogLevel.WARN
        lines[1].logLevel shouldBe LogLevel.ERROR
      }

      it("GIVEN INFO WHEN filter WARN THEN should return empty") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.WARN)
        lines.isEmpty() shouldBe true
      }

      it("GIVEN FATAL line WHEN filter ERROR THEN should include FATAL") {
        testOutManager.clearAccumulatedLines()
        out.fatal("fatal-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.ERROR)
        lines.size shouldBe 1
        lines.first().logLevel shouldBe LogLevel.FATAL
      }

      it("GIVEN DATA_ERROR WHEN filter WARN THEN should return empty") {
        testOutManager.clearAccumulatedLines()
        out.dataError("data-error-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.WARN)
        lines.isEmpty() shouldBe true
      }

      it("GIVEN DATA_ERROR WHEN filter DATA_ERROR THEN should return that line") {
        testOutManager.clearAccumulatedLines()
        out.dataError("data-error-msg")

        val lines = testOutManager.linesAtOrAbove(LogLevel.DATA_ERROR)
        lines.size shouldBe 1
        lines.first().logLevel shouldBe LogLevel.DATA_ERROR
      }
    }

    describe("dumpAccumulatedLinesToTmpFile()") {
      it("GIVEN accumulated lines WHEN dumped THEN file should exist and contain content") {
        testOutManager.clearAccumulatedLines()
        out.error("error-for-dump")

        val dumpedFile = testOutManager.dumpAccumulatedLinesToTmpFile()

        dumpedFile.exists() shouldBe true
        val content = dumpedFile.readText()
        content shouldContain "error-for-dump"
      }

      it("GIVEN no lines WHEN dumped THEN file should exist but be minimal") {
        testOutManager.clearAccumulatedLines()

        val dumpedFile = testOutManager.dumpAccumulatedLinesToTmpFile()

        dumpedFile.exists() shouldBe true
      }

      it("GIVEN multiple calls WHEN dumped THEN each should create a file") {
        testOutManager.clearAccumulatedLines()
        out.error("error-1")

        val file1 = testOutManager.dumpAccumulatedLinesToTmpFile()
        val file2 = testOutManager.dumpAccumulatedLinesToTmpFile()

        file1.exists() shouldBe true
        file2.exists() shouldBe true
      }
    }

    describe("dumpAccumulatedLinesToFile()") {
      it("GIVEN accumulated lines WHEN dumped to specific file THEN should write to that file") {
        testOutManager.clearAccumulatedLines()
        out.error("error-for-specific-dump")

        val targetFile = file("./.tmp/test-dump-${System.currentTimeMillis()}.jsonl")
        targetFile.createParentDirectories()

        val resultFile = testOutManager.dumpAccumulatedLinesToFile(targetFile)

        resultFile shouldBe targetFile
        resultFile.exists() shouldBe true
        val content = resultFile.readText()
        content shouldContain "error-for-specific-dump"

        // Cleanup
        targetFile.delete()
      }

      it("GIVEN no lines WHEN dumped THEN file should be created") {
        testOutManager.clearAccumulatedLines()

        val targetFile = file("./.tmp/test-dump-empty-${System.currentTimeMillis()}.jsonl")
        targetFile.createParentDirectories()

        val resultFile = testOutManager.dumpAccumulatedLinesToFile(targetFile)

        resultFile.exists() shouldBe true

        // Cleanup
        targetFile.delete()
      }
    }

    describe("overrideLogLevelProvider() and resetLogLevelProvider()") {
      it("GIVEN override with WARN WHEN log INFO THEN should not accumulate") {
        testOutManager.clearAccumulatedLines()
        testOutManager.overrideLogLevelProvider(LogLevelProvider.WARN)

        // Create new Out instance AFTER override to pick up new log level
        val outAfterOverride = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)
        outAfterOverride.info("info-should-not-appear")

        testOutManager.accumulatedLines().isEmpty() shouldBe true

        // Reset for other tests
        testOutManager.resetLogLevelProvider()
      }

      it("GIVEN override with WARN WHEN log WARN THEN should accumulate") {
        testOutManager.clearAccumulatedLines()
        testOutManager.overrideLogLevelProvider(LogLevelProvider.WARN)

        // Create new Out instance AFTER override to pick up new log level
        val outAfterOverride = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)
        outAfterOverride.warn("warn-should-appear")

        val lines = testOutManager.accumulatedLines()
        lines.size shouldBe 1
        lines.first().message shouldBe "warn-should-appear"

        // Reset for other tests
        testOutManager.resetLogLevelProvider()
      }

      it("GIVEN override WHEN reset THEN should go back to default behavior") {
        testOutManager.clearAccumulatedLines()
        testOutManager.overrideLogLevelProvider(LogLevelProvider.WARN)

        // Create new Out instance AFTER override
        val outAfterOverride = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)
        outAfterOverride.info("info-should-not-appear-1")
        testOutManager.accumulatedLines().isEmpty() shouldBe true

        // Reset
        testOutManager.resetLogLevelProvider()
        testOutManager.clearAccumulatedLines()

        // Create new Out instance AFTER reset
        val outAfterReset = testOutManager.outFactory.getOutForClass(TestOutManagerImplTest::class)
        outAfterReset.info("info-should-appear-after-reset")
        val lines = testOutManager.accumulatedLines()
        lines.size shouldBe 1
        lines.first().message shouldBe "info-should-appear-after-reset"
      }
    }

    describe("createMessageForOffendingLinesBreachDumpsLogs()") {
      it("GIVEN offending ERROR line WHEN create message THEN should include details and dump file") {
        testOutManager.clearAccumulatedLines()
        out.error("offending-error-msg")

        val message = testOutManager.createMessageForOffendingLinesBreachDumpsLogs(LogLevel.ERROR)

        message shouldContain "ERROR"
        message shouldContain "offending-error-msg"
        message shouldContain "logs="
      }

      it("GIVEN offending WARN and ERROR WHEN create message for WARN THEN should include both levels") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")
        out.error("error-msg")

        val message = testOutManager.createMessageForOffendingLinesBreachDumpsLogs(LogLevel.WARN)

        message shouldContain "WARN"
        message shouldContain "ERROR"
      }

      it("GIVEN no offending lines WHEN create message THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.info("info-msg")

        val exception = shouldThrow<IllegalStateException> {
          testOutManager.createMessageForOffendingLinesBreachDumpsLogs(LogLevel.ERROR)
        }

        exception.message shouldContain "There were no offending lines"
        exception.message shouldContain "ERROR"
      }

      it("GIVEN WARN line WHEN create message for ERROR THEN should throw") {
        testOutManager.clearAccumulatedLines()
        out.warn("warn-msg")

        val exception = shouldThrow<IllegalStateException> {
          testOutManager.createMessageForOffendingLinesBreachDumpsLogs(LogLevel.ERROR)
        }

        exception.message shouldContain "There were no offending lines"
      }

      it("GIVEN multiple ERROR lines WHEN create message THEN should list all offending lines") {
        testOutManager.clearAccumulatedLines()
        out.error("error-1")
        out.error("error-2")

        val message = testOutManager.createMessageForOffendingLinesBreachDumpsLogs(LogLevel.ERROR)

        message shouldContain "error-1"
        message shouldContain "error-2"
      }
    }
  }

  afterSpec {
    // Cleanup after all tests
    TestOutManagerStatic.getInstance().clearAccumulatedLines()
    TestOutManagerStatic.getInstance().resetLogLevelProvider()
  }
})
