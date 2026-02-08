---
spec: "com.asgard.core.util.StopwatchIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- Stopwatch functionality
  - [PASS] GIVEN a new stopwatch WHEN started THEN isRunning should be true
  - [PASS] GIVEN a running stopwatch WHEN stopped THEN isRunning should be false
  - [PASS] GIVEN a stopwatch WHEN measuring elapsed time THEN elapsed time should be within expected range
  - [PASS] GIVEN a stopwatch WHEN reset THEN elapsed time should be zero and not running
  - [PASS] GIVEN a stopwatch WHEN started and stopped multiple times THEN elapsed time is cumulative within expected range
