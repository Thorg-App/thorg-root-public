---
spec: "com.asgard.testTools.structured_reporter.StructuredTestReporterIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- StructuredTestReporter end-to-end
  - GIVEN a spec with structured test reporter enabled
    - [PASS] THEN file naming follows pattern {SpecClassName}.test.result.md
    - [PASS] THEN markdown format includes required sections
    - [PASS] THEN output directory should be .out/test-results
  - GIVEN markdown file written by reporter
    - [PASS] WHEN file is overwritten THEN new content replaces old
    - [PASS] WHEN writing a test report THEN file is created with expected content
