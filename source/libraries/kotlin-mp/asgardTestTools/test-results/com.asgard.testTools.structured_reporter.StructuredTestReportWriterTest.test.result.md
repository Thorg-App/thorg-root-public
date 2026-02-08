---
spec: "com.asgard.testTools.structured_reporter.StructuredTestReportWriterTest"
status: PASSED
total: 27
passed: 27
failed: 0
skipped: 0
---

- StructuredTestReportWriter stability
  - GIVEN identical inputs
    - [PASS] THEN generateMarkdown produces identical output
- StructuredTestReportWriter.generateJson
  - GIVEN empty test results
    - [PASS] THEN JSON should have empty tests array
    - [PASS] THEN JSON should have zero counts
  - GIVEN test results with mixed statuses
    - [PASS] THEN JSON should contain correct counts
    - [PASS] THEN JSON should contain error messages for failed tests
    - [PASS] THEN JSON should contain overall status
    - [PASS] THEN JSON should contain per-test entries with durations
    - [PASS] THEN JSON should contain specClassName
    - [PASS] THEN JSON should contain timestamp in ISO 8601
    - [PASS] THEN JSON should contain totalDurationMs
- StructuredTestReportWriter.generateMarkdown
  - GIVEN empty test results
    - [PASS] THEN frontmatter should have PASSED status (no failures)
    - [PASS] THEN markdown should indicate no tests were run
  - GIVEN test results with all passing tests
    - [PASS] THEN frontmatter should contain spec class name
    - [PASS] THEN frontmatter should have PASSED overall status
    - [PASS] THEN frontmatter should show correct test counts
    - [PASS] THEN markdown should NOT contain old header format
    - [PASS] THEN markdown should NOT contain timestamps or durations
    - [PASS] THEN markdown should NOT have Failed Tests section
    - [PASS] THEN markdown should show [PASS] for each test
    - [PASS] THEN markdown should start with YAML frontmatter delimiters
  - GIVEN test results with nested hierarchy
    - [PASS] THEN markdown should NOT contain duration suffixes
    - [PASS] THEN markdown should show [SKIP] for skipped tests
    - [PASS] THEN markdown should show hierarchical structure
  - GIVEN test results with only skipped tests
    - [PASS] THEN frontmatter should have SKIPPED status
  - GIVEN test results with some failing tests
    - [PASS] THEN frontmatter should have FAILED overall status
    - [PASS] THEN markdown should have Failed Tests section with full path
    - [PASS] THEN markdown should show [FAIL] for failing test
