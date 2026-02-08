---
spec: "com.asgard.testTools.AsgardDescribeSpec__AutoFailOnError__Test"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- AsgardDescribeSpec auto-fail on error mechanism
  - GIVEN error logged via out.error
    - [PASS] WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should throw
  - GIVEN multiple log levels
    - [PASS] WHEN ERROR and WARN logged and verifyNoLinesAtOrAbove(WARN) called THEN exception mentions both
  - GIVEN only info logged via out.info
    - [PASS] WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should pass
    - [PASS] WHEN verifyNoLinesAtOrAbove(WARN) is called THEN it should pass
  - GIVEN warning logged via out.warn
    - [PASS] WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should pass (WARN is below ERROR)
    - [PASS] WHEN verifyNoLinesAtOrAbove(WARN) is called THEN it should throw
