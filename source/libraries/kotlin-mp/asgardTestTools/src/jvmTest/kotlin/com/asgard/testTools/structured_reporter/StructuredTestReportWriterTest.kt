@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.structured_reporter

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.structured_reporter.SpecTestResultsJson
import com.asgard.testTools.describe_spec.structured_reporter.StructuredTestReportWriter
import com.asgard.testTools.describe_spec.structured_reporter.data.SpecTestResults
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultEntry
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultStatus
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class StructuredTestReportWriterTest : AsgardDescribeSpec({

  describe("StructuredTestReportWriter.generateMarkdown") {

    describe("GIVEN test results with all passing tests") {
      val results = SpecTestResults(
        specClassName = "MyPassingSpec",
        results = listOf(
          TestResultEntry(
            testName = "should pass test 1",
            fullPath = listOf("describe block", "should pass test 1"),
            status = TestResultStatus.PASSED,
            duration = 100.milliseconds,
          ),
          TestResultEntry(
            testName = "should pass test 2",
            fullPath = listOf("describe block", "should pass test 2"),
            status = TestResultStatus.PASSED,
            duration = 50.milliseconds,
          ),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN markdown should start with YAML frontmatter delimiters") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldStartWith "---\n"
      }

      it("THEN frontmatter should contain spec class name") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "spec: \"MyPassingSpec\""
      }

      it("THEN frontmatter should have PASSED overall status") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "status: PASSED"
      }

      it("THEN frontmatter should show correct test counts") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "total: 2"
        markdown shouldContain "passed: 2"
        markdown shouldContain "failed: 0"
        markdown shouldContain "skipped: 0"
      }

      it("THEN markdown should NOT have Failed Tests section") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldNotContain "## Failed Tests"
      }

      it("THEN markdown should show [PASS] for each test") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "[PASS] should pass test 1"
        markdown shouldContain "[PASS] should pass test 2"
      }

      it("THEN markdown should NOT contain timestamps or durations") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldNotContain "ms)"
        markdown shouldNotContain "Run at:"
        markdown shouldNotContain "Duration:"
      }

      it("THEN markdown should NOT contain old header format") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldNotContain "# Test Results:"
        markdown shouldNotContain "**Status:**"
        markdown shouldNotContain "**Tests:**"
      }
    }

    describe("GIVEN test results with some failing tests") {
      val results = SpecTestResults(
        specClassName = "MyMixedSpec",
        results = listOf(
          TestResultEntry(
            testName = "passing test",
            fullPath = listOf("describe block", "passing test"),
            status = TestResultStatus.PASSED,
            duration = 100.milliseconds,
          ),
          TestResultEntry(
            testName = "failing test",
            fullPath = listOf("describe block", "context block", "failing test"),
            status = TestResultStatus.FAILED,
            duration = 50.milliseconds,
            errorMessage = "Expected 1 but got 2",
          ),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN frontmatter should have FAILED overall status") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "status: FAILED"
      }

      it("THEN markdown should have Failed Tests section with full path") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "## Failed Tests"
        markdown shouldContain "describe block > context block > failing test"
        markdown shouldContain "Error: Expected 1 but got 2"
      }

      it("THEN markdown should show [FAIL] for failing test") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "[FAIL] failing test"
      }
    }

    describe("GIVEN test results with nested hierarchy") {
      val results = SpecTestResults(
        specClassName = "NestedSpec",
        results = listOf(
          TestResultEntry(
            testName = "test at level 1",
            fullPath = listOf("level1", "test at level 1"),
            status = TestResultStatus.PASSED,
            duration = 10.milliseconds,
          ),
          TestResultEntry(
            testName = "test at level 2",
            fullPath = listOf("level1", "level2", "test at level 2"),
            status = TestResultStatus.PASSED,
            duration = 20.milliseconds,
          ),
          TestResultEntry(
            testName = "another test at level 2",
            fullPath = listOf("level1", "level2", "another test at level 2"),
            status = TestResultStatus.FAILED,
            duration = 30.milliseconds,
            errorMessage = "Oops",
          ),
          TestResultEntry(
            testName = "test at different level 2",
            fullPath = listOf("level1", "different-level2", "test at different level 2"),
            status = TestResultStatus.SKIPPED,
            duration = 0.milliseconds,
          ),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN markdown should show hierarchical structure") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "- level1"
        markdown shouldContain "- level2"
        markdown shouldContain "- different-level2"
      }

      it("THEN markdown should show [SKIP] for skipped tests") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "[SKIP]"
      }

      it("THEN markdown should NOT contain duration suffixes") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldNotContain "ms)"
      }
    }

    describe("GIVEN empty test results") {
      val results = SpecTestResults(
        specClassName = "EmptySpec",
        results = emptyList(),
        timestamp = Clock.System.now(),
      )

      it("THEN markdown should indicate no tests were run") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "*No tests were run*"
      }

      it("THEN frontmatter should have PASSED status (no failures)") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "status: PASSED"
      }
    }

    describe("GIVEN test results with only skipped tests") {
      val results = SpecTestResults(
        specClassName = "AllSkippedSpec",
        results = listOf(
          TestResultEntry(
            testName = "skipped test 1",
            fullPath = listOf("describe", "skipped test 1"),
            status = TestResultStatus.SKIPPED,
            duration = 0.milliseconds,
          ),
          TestResultEntry(
            testName = "skipped test 2",
            fullPath = listOf("describe", "skipped test 2"),
            status = TestResultStatus.SKIPPED,
            duration = 0.milliseconds,
          ),
        ),
        timestamp = Clock.System.now(),
      )

      it("THEN frontmatter should have SKIPPED status") {
        val markdown = StructuredTestReportWriter.generateMarkdown(results)

        markdown shouldContain "status: SKIPPED"
      }
    }
  }

  describe("StructuredTestReportWriter.generateJson") {

    describe("GIVEN test results with mixed statuses") {
      val fixedTimestamp = Instant.fromEpochMilliseconds(1700000000000)
      val results = SpecTestResults(
        specClassName = "MixedJsonSpec",
        results = listOf(
          TestResultEntry(
            testName = "passing test",
            fullPath = listOf("suite", "passing test"),
            status = TestResultStatus.PASSED,
            duration = 120.milliseconds,
          ),
          TestResultEntry(
            testName = "failing test",
            fullPath = listOf("suite", "context", "failing test"),
            status = TestResultStatus.FAILED,
            duration = 45.milliseconds,
            errorMessage = "assertion failed",
          ),
          TestResultEntry(
            testName = "skipped test",
            fullPath = listOf("suite", "skipped test"),
            status = TestResultStatus.SKIPPED,
            duration = 0.milliseconds,
          ),
        ),
        timestamp = fixedTimestamp,
      )

      val json = StructuredTestReportWriter.generateJson(results)
      val parsed = Json.decodeFromString<SpecTestResultsJson>(json)

      it("THEN JSON should contain specClassName") {
        parsed.specClassName shouldBe "MixedJsonSpec"
      }

      it("THEN JSON should contain timestamp in ISO 8601") {
        parsed.timestamp shouldBe fixedTimestamp.toString()
      }

      it("THEN JSON should contain totalDurationMs") {
        parsed.totalDurationMs shouldBe 165L
      }

      it("THEN JSON should contain overall status") {
        parsed.overallStatus shouldBe "FAILED"
      }

      it("THEN JSON should contain correct counts") {
        parsed.passed shouldBe 1
        parsed.failed shouldBe 1
        parsed.skipped shouldBe 1
      }

      it("THEN JSON should contain per-test entries with durations") {
        parsed.tests shouldHaveSize 3

        val passingTest = parsed.tests.first { it.testName == "passing test" }
        passingTest.durationMs shouldBe 120L
        passingTest.status shouldBe "PASSED"
        passingTest.fullPath shouldBe listOf("suite", "passing test")
      }

      it("THEN JSON should contain error messages for failed tests") {
        val failingTest = parsed.tests.first { it.testName == "failing test" }
        failingTest.errorMessage shouldBe "assertion failed"
        failingTest.fullPath shouldBe listOf("suite", "context", "failing test")
      }
    }

    describe("GIVEN empty test results") {
      val results = SpecTestResults(
        specClassName = "EmptyJsonSpec",
        results = emptyList(),
        timestamp = Instant.fromEpochMilliseconds(1700000000000),
      )

      val json = StructuredTestReportWriter.generateJson(results)
      val parsed = Json.decodeFromString<SpecTestResultsJson>(json)

      it("THEN JSON should have empty tests array") {
        parsed.tests shouldHaveSize 0
      }

      it("THEN JSON should have zero counts") {
        parsed.passed shouldBe 0
        parsed.failed shouldBe 0
        parsed.skipped shouldBe 0
      }
    }
  }

  describe("StructuredTestReportWriter stability") {

    describe("GIVEN identical inputs") {
      it("THEN generateMarkdown produces identical output") {
        val fixedTimestamp = Instant.fromEpochMilliseconds(1700000000000)
        val results = SpecTestResults(
          specClassName = "StabilitySpec",
          results = listOf(
            TestResultEntry(
              testName = "test A",
              fullPath = listOf("group", "test A"),
              status = TestResultStatus.PASSED,
              duration = 100.milliseconds,
            ),
            TestResultEntry(
              testName = "test B",
              fullPath = listOf("group", "test B"),
              status = TestResultStatus.FAILED,
              duration = 200.milliseconds,
              errorMessage = "boom",
            ),
          ),
          timestamp = fixedTimestamp,
        )

        val markdown1 = StructuredTestReportWriter.generateMarkdown(results)
        val markdown2 = StructuredTestReportWriter.generateMarkdown(results)

        markdown1 shouldBe markdown2
      }
    }
  }
})
