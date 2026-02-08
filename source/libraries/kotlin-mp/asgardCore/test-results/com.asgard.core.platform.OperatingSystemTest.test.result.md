---
spec: "com.asgard.core.platform.OperatingSystemTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- getOperatingSystem
  - [PASS] should return a valid operating system
  - [PASS] should return android when jvm mobile is used
  - [PASS] should return consistent results on multiple calls
  - [PASS] should return one of the expected operating systems on JVM
