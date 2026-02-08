---
spec: "com.asgard.core.threading.AwaitableExtensionsIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- GIVEN a list of Awaitable objects
  - WHEN all awaitables complete within timeout
    - [PASS] THEN awaitAllShareTimeout completes all items successfully
  - WHEN an awaitable throws a non-timeout exception
    - [PASS] THEN propagates the original exception
  - WHEN an awaitable times out due to withTimeout
    - [PASS] THEN throws AsgardTimeoutException
  - WHEN remaining time becomes negative
    - [PASS] THEN throws AsgardTimeoutException
  - WHEN the list is empty
    - [PASS] THEN awaitAllShareTimeout completes immediately without exception
  - WHEN using minimum delays
    - [PASS] THEN all awaitables complete successfully with minimal delay
