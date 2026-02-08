@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.structured_reporter

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.structured_reporter.data.SpecTestResults
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultEntry
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultStatus
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * Tests for TestResultEntry, SpecTestResults, and TestResultStatus data structures.
 *
 * Note: TestResultCollector cannot be easily unit tested in isolation because
 * Kotest's TestCase is a final class that cannot be mocked. Instead, the collector
 * is tested via integration tests that run actual specs.
 */
class TestResultCollectorTest : AsgardDescribeSpec({

  describe("TestResultEntry") {

    describe("GIVEN a test result entry") {
      val entry = TestResultEntry(
        testName = "should do something",
        fullPath = listOf("describe block", "context block", "should do something"),
        status = TestResultStatus.PASSED,
        duration = 150.milliseconds,
        errorMessage = null,
      )

      it("THEN testName should be the last element of fullPath") {
        entry.testName shouldBe entry.fullPath.last()
      }

      it("THEN containerPath should exclude the test name") {
        entry.containerPath shouldBe listOf("describe block", "context block")
      }

      it("THEN fullPathAsString should join with ' > '") {
        entry.fullPathAsString() shouldBe "describe block > context block > should do something"
      }

      it("THEN durationMs should return milliseconds") {
        entry.durationMs shouldBe 150
      }
    }

    describe("GIVEN a failed test result entry with error message") {
      val entry = TestResultEntry(
        testName = "failing test",
        fullPath = listOf("describe", "failing test"),
        status = TestResultStatus.FAILED,
        duration = 50.milliseconds,
        errorMessage = "Expected 1 but got 2",
      )

      it("THEN errorMessage should be populated") {
        entry.errorMessage shouldBe "Expected 1 but got 2"
      }

      it("THEN status should be FAILED") {
        entry.status shouldBe TestResultStatus.FAILED
      }
    }
  }

  describe("SpecTestResults") {

    describe("GIVEN results with all passing tests") {
      val results = SpecTestResults(
        specClassName = "MySpec",
        results = listOf(
          TestResultEntry("test1", listOf("d", "test1"), TestResultStatus.PASSED, 10.milliseconds),
          TestResultEntry("test2", listOf("d", "test2"), TestResultStatus.PASSED, 20.milliseconds),
          TestResultEntry("test3", listOf("d", "test3"), TestResultStatus.PASSED, 30.milliseconds),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN overallStatus should be PASSED") {
        results.overallStatus shouldBe TestResultStatus.PASSED
      }

      it("THEN passedCount should be 3") {
        results.passedCount shouldBe 3
      }

      it("THEN failedCount should be 0") {
        results.failedCount shouldBe 0
      }

      it("THEN failedTests should be empty") {
        results.failedTests shouldHaveSize 0
      }

      it("THEN totalDuration should sum all durations") {
        results.totalDuration.inWholeMilliseconds shouldBe 60
      }
    }

    describe("GIVEN results with some failing tests") {
      val results = SpecTestResults(
        specClassName = "MixedSpec",
        results = listOf(
          TestResultEntry("pass", listOf("d", "pass"), TestResultStatus.PASSED, 10.milliseconds),
          TestResultEntry("fail", listOf("d", "fail"), TestResultStatus.FAILED, 20.milliseconds, "oops"),
          TestResultEntry("skip", listOf("d", "skip"), TestResultStatus.SKIPPED, 0.milliseconds),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN overallStatus should be FAILED") {
        results.overallStatus shouldBe TestResultStatus.FAILED
      }

      it("THEN passedCount should be 1") {
        results.passedCount shouldBe 1
      }

      it("THEN failedCount should be 1") {
        results.failedCount shouldBe 1
      }

      it("THEN skippedCount should be 1") {
        results.skippedCount shouldBe 1
      }

      it("THEN failedTests should contain the failed test") {
        results.failedTests shouldHaveSize 1
        results.failedTests[0].testName shouldBe "fail"
      }
    }

    describe("GIVEN results with only skipped tests") {
      val results = SpecTestResults(
        specClassName = "SkippedSpec",
        results = listOf(
          TestResultEntry("skip1", listOf("d", "skip1"), TestResultStatus.SKIPPED, 0.milliseconds),
          TestResultEntry("skip2", listOf("d", "skip2"), TestResultStatus.SKIPPED, 0.milliseconds),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN overallStatus should be SKIPPED") {
        results.overallStatus shouldBe TestResultStatus.SKIPPED
      }
    }

    describe("GIVEN empty results") {
      val results = SpecTestResults(
        specClassName = "EmptySpec",
        results = emptyList(),
        timestamp = Clock.System.now(),
      )

      it("THEN overallStatus should be PASSED (no failures)") {
        results.overallStatus shouldBe TestResultStatus.PASSED
      }

      it("THEN all counts should be 0") {
        results.passedCount shouldBe 0
        results.failedCount shouldBe 0
        results.skippedCount shouldBe 0
      }
    }
  }

  describe("TestResultStatus") {

    it("THEN should have exactly 3 values") {
      TestResultStatus.entries shouldHaveSize 3
    }

    it("THEN values should be PASSED, FAILED, SKIPPED") {
      TestResultStatus.entries.map { it.name } shouldBe listOf("PASSED", "FAILED", "SKIPPED")
    }
  }
})
