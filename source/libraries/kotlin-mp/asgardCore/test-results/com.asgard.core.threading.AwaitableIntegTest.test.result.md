---
spec: "com.asgard.core.threading.AwaitableIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- AwaitableIntegTest
  - await with timeout
    - [PASS] should suspend until countdown reaches zero within the timeout
    - [PASS] should throw AsgardTimeoutException if timeout is exceeded
