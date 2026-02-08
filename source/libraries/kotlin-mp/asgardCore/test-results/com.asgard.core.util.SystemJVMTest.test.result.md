---
spec: "com.asgard.core.util.SystemJVMTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- currentTimeMillis
  - [PASS] should return the current time in milliseconds
- getEnvVariable
  - [PASS] should return null if the env variable does not exist
  - [PASS] should return the env variable if it exists
- getPropertyOrNull
  - [PASS] should return null if the property does not exist
  - [PASS] should return the property value if it exists
- getPropertyOrThrow
  - [PASS] should return the property value if it exists
  - [PASS] should throw an exception if the property does not exist
