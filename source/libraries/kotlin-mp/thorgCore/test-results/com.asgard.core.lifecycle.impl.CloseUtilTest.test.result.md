---
spec: "com.asgard.core.lifecycle.impl.CloseUtilTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- CloseUtil
  - closeIfErrorLogDontThrow
    - [PASS] if exception thrown should log an error
    - [PASS] should close AsgardCloseable
  - executeLogIfErrorDontThrow
    - [PASS] if exception thrown should log an error
    - [PASS] should execute block
