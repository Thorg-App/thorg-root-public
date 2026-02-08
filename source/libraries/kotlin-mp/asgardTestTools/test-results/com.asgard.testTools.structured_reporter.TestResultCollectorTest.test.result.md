---
spec: "com.asgard.testTools.structured_reporter.TestResultCollectorTest"
status: PASSED
total: 21
passed: 21
failed: 0
skipped: 0
---

- SpecTestResults
  - GIVEN empty results
    - [PASS] THEN all counts should be 0
    - [PASS] THEN overallStatus should be PASSED (no failures)
  - GIVEN results with all passing tests
    - [PASS] THEN failedCount should be 0
    - [PASS] THEN failedTests should be empty
    - [PASS] THEN overallStatus should be PASSED
    - [PASS] THEN passedCount should be 3
    - [PASS] THEN totalDuration should sum all durations
  - GIVEN results with only skipped tests
    - [PASS] THEN overallStatus should be SKIPPED
  - GIVEN results with some failing tests
    - [PASS] THEN failedCount should be 1
    - [PASS] THEN failedTests should contain the failed test
    - [PASS] THEN overallStatus should be FAILED
    - [PASS] THEN passedCount should be 1
    - [PASS] THEN skippedCount should be 1
- TestResultEntry
  - GIVEN a failed test result entry with error message
    - [PASS] THEN errorMessage should be populated
    - [PASS] THEN status should be FAILED
  - GIVEN a test result entry
    - [PASS] THEN containerPath should exclude the test name
    - [PASS] THEN durationMs should return milliseconds
    - [PASS] THEN fullPathAsString should join with ' > '
    - [PASS] THEN testName should be the last element of fullPath
- TestResultStatus
  - [PASS] THEN should have exactly 3 values
  - [PASS] THEN values should be PASSED, FAILED, SKIPPED
