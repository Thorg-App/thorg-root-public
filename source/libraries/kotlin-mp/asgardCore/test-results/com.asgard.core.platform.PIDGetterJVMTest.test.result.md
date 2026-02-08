---
spec: "com.asgard.core.platform.PIDGetterJVMTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- PIDGetterJVM
  - [PASS] should match ProcessHandle.current().pid()
  - [PASS] should return a valid positive PID
  - [PASS] should return consistent PID on multiple calls (caching works)
