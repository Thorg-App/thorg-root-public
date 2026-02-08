---
spec: "com.asgard.core.threading.SyncFlagsIntegTest"
status: PASSED
total: 19
passed: 19
failed: 0
skipped: 0
---

- SyncFlags tests with no-op Out
  - completeFlag
    - [PASS] should be a no-op if completing already completed flag
    - [PASS] should complete a registered flag
    - [PASS] should throw if trying to complete a non-registered flag
  - concurrency tests
    - [PASS] Be able to complete a flag on separate co-routine.
    - [PASS] re-registering a completed flag while waiting should not unblock until completed again
  - isFlagComplete
    - [PASS] returns false if flag not registered
    - [PASS] returns false if the flag is registered but not completed
    - [PASS] returns true if the flag is completed
  - registerIncompleteFlag
    - [PASS] should not switch out incomplete flag with a new one as someone could be waiting for it
    - [PASS] should register a new incomplete flag
    - [PASS] should reset a completed flag to incomplete when re-registered
  - waitForFlags
    - [PASS] should return immediately if the flags are already complete
    - [PASS] should suspend until the flags are completed
    - [PASS] should throw if any requested flag is not registered
- SyncFlags with SpyOut
  - waitForFlagsWithTimeout
    - [PASS] should log multiple times if flags take long to complete
    - [PASS] should return immediately if flags are already complete
    - [PASS] should throw if a flag is not registered
    - [PASS] should throw if totalTimeout expires
    - [PASS] should wait and then succeed before timeout
