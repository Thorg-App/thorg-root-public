package com.asgard.testTools.describe_spec.structured_reporter.data

/**
 * Status of a test result.
 *
 * Merged ERROR into FAILED for simplicity - the distinction between assertion
 * failures and exceptions is rarely useful in test reports.
 */
enum class TestResultStatus {
  PASSED,
  FAILED,
  SKIPPED,
}
