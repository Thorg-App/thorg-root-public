---
spec: "com.asgard.testTools.asgardDescribeSpec.AsgardDescribeSpec__VerifyAndClearLogs__Test"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- verifyAndClearLogs()
  - GIVEN config with VerifyNoLinesAtOrAbove(DATA_ERROR)
    - WHEN issue logs are present
      - [PASS] THEN throws AssertionError AND clears logs (try/finally behavior)
    - WHEN only clean logs are present
      - [PASS] THEN succeeds AND clears logs
